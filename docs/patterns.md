# Design patterns

The SCD requirement is at least three patterns: one creational, one structural and one
behavioral. Each pattern must solve a real problem in CampusFix. All three are implemented and tested.

| Pattern | Category | Classes involved | Problem it solves | Status |
|---|---|---|---|---|
| Factory | Creational | `UserFactory`, `NewUserData`, `User`, `Student`, `Staff`, `Admin` | Creating the right kind of user from a role in one place, so the rest of the code never repeats `if role == ...` | Implemented (Hareem); `UserFactoryTest` |
| Adapter | Structural | `AIServiceGateway`, `NotificationGateway` | Hides the external Gemini and FCM services behind our own interfaces, so the provider can be swapped by changing one class | Implemented (Haziq: AI; Shozab: notifications); gateway tests |
| Observer | Behavioral | `TicketEventPublisher`, `TicketListener`, `TicketEvent`, `LoggingTicketListener`, `Ticket` (backend); `LiveData` (Android) | Notifying the student, staff and admin when a ticket changes status without the ticket knowing who is listening | Implemented (Shozab, backend); `TicketEventPublisherTest` |

## Factory: UserFactory

Registration creates students, and admins create staff and admin accounts. Each kind of user
is a different class with different fields. `UserFactory.create(role, data)` is the only place
that chooses the class, so adding or changing a role touches one method.

- Input: a `Role` and a `NewUserData` holding all possible fields. Fields that do not apply
  to the role are ignored.
- Output: a `Student`, `Staff` or `Admin`, returned as a `User`.
- Precondition: the role must not be null. A null role throws `IllegalArgumentException`.
- Tests: `UserFactoryTest` covers each role and the null role.
- Location: `../backend/src/main/java/com/campusfix/factory`.

## Observer: ticket status events

When a ticket changes status, several parts of the system must react: push notifications,
the log, and later analytics. If `Ticket` or each control class called all of them directly,
every new reaction would mean editing that code. With Observer, the ticket only records what
happened, and anything interested subscribes.

- Subject: `TicketEventPublisher` keeps the listeners in a `CopyOnWriteArrayList` and calls
  each one. Spring passes in every `TicketListener` bean at start-up; `subscribe` adds more.
- Observers: the `TicketListener` interface with one method, `onStatusChanged(TicketEvent)`.
  Two classes implement it: `LoggingTicketListener` writes every change to the log, and
  `NotificationController` works out who must be told (FR12), stores the notification and
  sends a push through the notification adapter.
- Event: `TicketEvent` is a record holding the ticket id, the old and new status and the time.
  Listeners get this read-only snapshot, never the ticket, so they cannot change it.
- Flow: `Ticket.changeStatus` records an event in memory (not in the database). After the
  control class saves the ticket it calls `TicketEventPublisher.publishPending(ticket)`, which
  takes the events with `Ticket.drainEvents()` and sends each one once. A change that fails
  or is not saved is never announced.
- A listener that throws is logged and skipped, so a broken push service cannot stop the
  others or undo the status change (NFR3: the ticket is saved first).
- Publishers: every place that changes a status and saves the ticket calls
  `publishPending` right after saving: `AdminController` (assign, reject), `TicketController`
  (staff start and resolve, student confirm and reopen), `TicketAiWorker` (AI routing or
  manual review) and `AutoCloseJob` (closing after 72 hours). None of them knows that
  notifications exist.
- What it bought us: push notifications were added on 12 Dec as a new listener, without
  editing any of the publishers above.
- Tests: `TicketEventPublisherTest`, `TicketEventRecordingTest`,
  `AdminControllerTest.assignTicketById_availableStaff_publishesOneAssignedEvent`,
  `NotificationControllerTest` (who is told for each status) and `AutoCloseJobTest`.
- Location: `../backend/src/main/java/com/campusfix/event`.

On Android the same idea is `LiveData`: the screen observes a ViewModel and redraws when
the data changes, without the ViewModel knowing which screen is showing it.

## Adapter: AI and notification gateways

Gemini and Firebase Cloud Messaging each have their own request and reply formats. If the
control classes spoke those formats directly, switching or mocking a provider would mean
editing the business logic. The adapters translate each provider into our own types.

- Target interface: `AIServiceGateway.analyze(title, description, category)` returns an
  `AIAnalysis`. `NotificationGateway` plays the same role for push messages.
- Adapters: `GeminiAIServiceGateway` builds the prompt, calls Gemini through a
  `GeminiTransport`, and checks the reply (valid JSON, known category and priority,
  confidence from 0.0 to 1.0) before it becomes an `AIAnalysis`. `MockAIServiceGateway` is a
  rule-based stand-in.
- Notification side: `NotificationGateway.sendPush(token, title, body)` is the target and
  returns `true` or `false` instead of throwing, so a push problem never undoes a ticket
  change. `FcmNotificationGateway` adapts Firebase and adds a retry limit (2 retries by
  default). The raw call is the adaptee interface `PushClient`, implemented by
  `FirebasePushClient` with the Firebase Admin SDK, which turns `FirebaseMessagingException`
  into our `PushDeliveryException`. `LoggingNotificationGateway` is used when Firebase is not
  set up.
- Swapping: `AIConfig` picks Gemini when `GEMINI_API_KEY` is set and the mock otherwise;
  `NotificationConfig` picks FCM when `FCM_CREDENTIALS_FILE` points to a readable
  service-account file and the logging gateway otherwise. Nothing else changes (NFR7).
- Failure: any problem throws `AIServiceException`, and `AIAnalysisController` retries and
  then sends the ticket to manual review.
- Tests: `GeminiAIServiceGatewayTest` (offline, with a fake transport),
  `MockAIServiceGatewayTest`, `FcmNotificationGatewayTest` (retries, with a fake push
  client) and `NotificationConfigTest` (falls back to logging without credentials).
- Location: `../backend/src/main/java/com/campusfix/gateway`.

## How the three work together

A status change shows all three patterns in one flow. A staff member resolves a ticket:
`Ticket.changeStatus` records the event, `TicketController` saves the ticket and publishes it
(Observer), `NotificationController` receives it and loads the reporting student, a user that
was created by `UserFactory` when they registered (Factory), and the push goes out through
`NotificationGateway`, which hides whether FCM or the log is behind it (Adapter).

## Notes

- Class names match the UML in the design document.
- Every pattern above has its own tests, listed in its section.