# Concurrency

CampusFix has two concurrent features: the AI worker, which analyses new tickets on
background threads, and the auto-close job, which closes resolved tickets on a timer. Both
change tickets while students, staff and admins change them through the API. This file
explains which threads exist, where they meet, and how shared data is kept safe.

## The threads

| Thread | Created by | Runs | How many |
|---|---|---|---|
| `http-nio-*` | Tomcat | Every API request (submit, assign, start, resolve, confirm, reopen) | One per request |
| `ai-worker` | `TicketAiWorker` | One AI analysis per new ticket, inside its own transaction | Fixed pool of 2 |
| `ai-call` | `AIAnalysisController` | One call to the AI gateway, so it can be given a time limit | Cached pool, one per call |
| `scheduling-1` | Spring (`SchedulingConfig`, `@EnableScheduling`) | `AutoCloseJob.run`, every hour | 1 |

All of them are daemon threads or are managed by Spring, so they never keep the JVM alive.

## The AI worker

The student must not wait for the AI (NFR3), so submitting a ticket and analysing it happen
on different threads:

1. `TicketController.submitTicket` saves the ticket as `REPORTED`. The save is committed
   before the method returns.
2. `TicketApi` answers `201` and then calls `TicketAiWorker.analyzeLater(ticketId)`, which
   hands the id to the `ai-worker` pool and returns at once.
3. On an `ai-worker` thread, `analyze` opens its own transaction (`TransactionTemplate`),
   loads the ticket again by id, asks `AIAnalysisController.processTicket`, routes the ticket
   when the AI is confident, saves it and publishes the status change.
4. `AIAnalysisController.tryOnce` runs each gateway call on an `ai-call` thread and waits at
   most 8 seconds with `Future.get(timeout)`. A call that is too slow is cancelled with
   `cancel(true)`. After 3 failed attempts the ticket goes to `UNDER_REVIEW`.

Why this is safe:

- **Only the id crosses threads.** The worker never touches the `Ticket` object the request
  thread created; it loads its own copy in its own transaction. Request-scoped JPA objects
  are therefore never shared between threads.
- **The ticket exists before the worker starts.** It is committed in step 1 and the worker
  is started in step 2, so the worker cannot read a ticket that is not saved yet.
- **A failure stays on the worker thread.** `analyze` catches and logs every
  `RuntimeException`, so a crash cannot kill the pool thread or reach the student.
- **Interrupts are respected.** A cancelled or interrupted call restores the interrupt flag
  and stops retrying.
- **The pool is bounded.** Two worker threads mean at most two AI analyses at once, so a burst
  of new tickets cannot flood the AI provider or the database.

## The auto-close job

`AutoCloseJob.run` is a `@Scheduled` method: first one minute after start-up, then one hour
after the previous run finished (`fixedDelay`, so two runs never overlap). Inside one
transaction it loads the `RESOLVED` tickets, lets `AutoCloseScheduler.closeExpired` close
those resolved 72 hours ago or more, saves them and publishes a `CLOSED` event for each.

`AutoCloseScheduler.closeExpired` takes the current time as a parameter, so the 72-hour
boundary is tested without waiting (`AutoCloseSchedulerTest`).

## Shared data and how it is protected

| Shared data | Who uses it at the same time | Protection |
|---|---|---|
| A `Ticket`'s status | Code that checks the status and then changes it | `changeStatus`, `resolve`, `reject`, `confirm`, `drainEvents` and `getStatus` are `synchronized`. `closeExpired` holds the ticket's lock while it checks the 72-hour rule and closes the ticket, so the check and the change are one atomic step |
| The listener list in `TicketEventPublisher` | Request threads, `ai-worker` and `scheduling-1` all publish events | `CopyOnWriteArrayList`: publishing iterates over a snapshot, so a listener added at the same time never causes a `ConcurrentModificationException` |
| A ticket's pending events | The thread that changed the ticket, then the publisher | Recorded inside the `synchronized` `changeStatus`; `drainEvents` copies and clears them under the same lock, so each event is published exactly once |
| The control classes, gateways and repositories | Every thread | Stateless Spring singletons: their fields are `final` and set once in the constructor, so there is nothing to race on |

## The check-then-act race

The classic race in CampusFix is check-then-act: one thread reads `RESOLVED` and decides to
close the ticket while another reopens it. Inside one JVM, on one ticket object, the
`synchronized` methods prevent it: `AutoCloseSchedulerTest.concurrentRunsCloseTheTicketExactlyOnce`
starts eight threads on the same resolved ticket, and exactly one of them closes it.

## Limits

The locks protect threads that share the same `Ticket` object. Different transactions load
different objects for the same database row: the auto-close job and a student's reopen
request, for example, each have their own copy. If both commit at the same moment, the
later save wins. The window is small (the job runs once an hour and only touches tickets
that have been resolved for 72 hours), but the full fix is optimistic locking: a `@Version`
column on `Ticket`, so the second commit fails with a conflict instead of overwriting the
first. That is the next step if the backend runs more than one instance or the window ever
matters.

## Tests

- `AutoCloseSchedulerTest`: the 72-hour boundary and the eight-thread test above.
- `AutoCloseJobTest`: only expired tickets are saved and announced.
- `TicketAiWorkerTest.analyzeLater_runsTheAnalysisOnAnotherThread`: the analysis really
  runs off the request thread, and a failure is logged, not thrown.
- `AIAnalysisControllerTest`: timeout, retries and the fallback to manual review.
- `TicketEventPublisherTest`: a failing listener does not stop the others.
