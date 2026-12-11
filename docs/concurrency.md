# Concurrency

## Where threads meet

The auto-close scheduler runs on its own thread. At the same time a student can confirm or
reopen a ticket, and the AI worker can change a ticket's status. Two threads can therefore
act on the same ticket.

## The race

Both threads read the status, decide, and then change it. Without a lock, the scheduler can
see RESOLVED, a student can reopen the ticket, and the scheduler then closes a ticket that
is no longer RESOLVED. This is a check-then-act race.

## Approach

- `Ticket.changeStatus`, `resolve`, `reject` and `getStatus` are `synchronized`, so each
  ticket object has one lock for its status.
- `AutoCloseScheduler.closeExpired` holds the ticket's lock while it checks the 72-hour rule
  and closes the ticket, so the check and the change are one step.
- The scheduler takes the current time as a parameter, so the rule can be tested without
  waiting.

## Test

`AutoCloseSchedulerTest.concurrentRunsCloseTheTicketExactlyOnce` starts eight threads on the
same resolved ticket. Exactly one closes it; the others find it already closed.

## Limits

The locks protect threads that share the same `Ticket` object in one JVM. Two database
transactions load separate objects, so a database-level guard (optimistic locking with a
version column) is the next step if the backend runs more than one instance. The AI worker
is covered in the same way when it is added.