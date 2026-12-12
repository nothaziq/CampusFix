# Error handling and logging

How the backend reports problems to the caller and to the people running it. The rules come
from the SCD phase document: at least two custom exceptions, no empty `catch` blocks, and a
logging framework with levels instead of `System.out.println`.

## Custom exceptions

All live in `com.campusfix.exception` and extend `RuntimeException`, so the control classes
stay free of `throws` lists and the error travels up to one central handler.

| Exception | Thrown when | Thrown by | HTTP |
|---|---|---|---|
| `ValidationException` | One field of a request is missing or not acceptable. It carries the field name | `AuthController`, `TicketController`, `AdminController`, `NotificationController` | 400 |
| `InvalidCredentialsException` | The email or password is wrong, or the account is deactivated | `AuthController.login` | 401 |
| `AccountLockedException` | Five failed logins locked the account for 15 minutes | `AuthController.login` | 401 |
| `NotFoundException` | A ticket, user or staff member does not exist | Control classes | 404 |
| `InvalidStatusTransitionException` | A ticket is asked to move to a status the state machine does not allow | `Ticket.changeStatus` | 409 |
| `ReopenWindowException` | A student reopens a ticket that is not `RESOLVED` | `Ticket.changeStatus` | 409 |
| `AIServiceException` | The AI provider gives no usable answer | `GeminiAIServiceGateway` | none: handled inside the AI worker |

Spring's own `AccessDeniedException` is used for "authenticated but not allowed" (wrong role,
or not your ticket) and becomes 403.

`IllegalArgumentException` and `IllegalStateException` are used for programming errors that
a correct caller never triggers, mainly broken preconditions and postconditions in entity
methods (see `docs/specifications.md`). Controllers check user input first and throw
`ValidationException`, so a user never sees these.

## One central handler

`com.campusfix.api.GlobalExceptionHandler` is a `@RestControllerAdvice`. It turns each
exception above into the error body from `docs/api-contract.md`:

```json
{ "status": 409, "error": "INVALID_STATUS_TRANSITION",
  "message": "Ticket cannot move from ASSIGNED to RESOLVED" }
```

A 400 also has `fieldErrors`, mapping the field name to its message, so the Android app can
show the message under the right input. The REST classes in `com.campusfix.api` therefore
contain no `try`/`catch` for business errors. The only ones they have deal with file I/O
(reading an uploaded photo, saving the analytics CSV).

## Checked exceptions are translated

Library calls that throw checked exceptions are wrapped where they happen, so the cause is
kept and the caller sees one meaningful exception:

- `IOException` from the photo storage becomes `UncheckedIOException`, after the error is
  logged (`AttachmentStorage`, `TicketApi`). It has no handler of its own, so the caller gets
  Spring's 500 response.
- Network, parsing and number errors from the Gemini reply become `AIServiceException`
  (`HttpGeminiTransport`, `GeminiAIServiceGateway`), which the AI controller then treats as
  a failed attempt.
- `FirebaseMessagingException` becomes `PushDeliveryException` (`FirebasePushClient`), which
  the FCM gateway retries.
- `Ticket.resolve` catches a refused status change only to restore the old resolution note
  before rethrowing, so a failed resolve leaves the ticket unchanged.

## Failures that must not reach the user

Some work happens after the user's request is already answered. Its failures are caught,
logged and turned into a safe fallback, so they never undo a saved ticket (NFR3):

| Where | Failure | What happens instead |
|---|---|---|
| `AIAnalysisController.tryOnce` | The AI call times out (8 s), fails or is interrupted | Logged at WARN, retried up to 2 more times |
| `AIAnalysisController.processTicket` | All 3 attempts fail, or confidence is below 0.70 | `fallbackToManual`: the ticket goes to `UNDER_REVIEW` for an admin |
| `TicketAiWorker.analyze` | Anything else goes wrong in the background run | Logged at ERROR with the stack trace; the ticket stays `REPORTED` |
| `TicketEventPublisher.publish` | One listener throws | Logged at ERROR; the other listeners still run |
| `FcmNotificationGateway.sendPush` | FCM refuses or cannot be reached | Logged at WARN, retried up to the limit, then `false` is returned |
| `NotificationConfig` | The Firebase credentials file cannot be read | Logged at ERROR; notifications are only logged and stored |
| `AdminApi.exportAnalytics` | The CSV copy cannot be written to disk | Logged at ERROR; the download still works |

Every `catch` block in the backend logs the problem or rethrows it: there are no empty
`catch` blocks. An interrupted thread restores its interrupt flag before returning.

## Logging

The backend logs through SLF4J with Logback, the Spring Boot default. Each class has one
logger, `private static final Logger log = LoggerFactory.getLogger(MyClass.class)`, and
uses `{}` placeholders so a message is only built when its level is enabled. There is no
`System.out.println` or `printStackTrace` in the backend code.

| Level | Used for | Examples |
|---|---|---|
| ERROR | Something failed and needs a person to look at it | AI worker crashed, FCM credentials unreadable, a listener threw |
| WARN | A user or outside service did something wrong, and the backend coped | Validation failed, failed login, access denied, AI timeout, push retry |
| INFO | A normal business event worth keeping | Ticket reported, admin assigned or rejected, staff created, auto-close ran |
| DEBUG | Detail for developers | Least-loaded staff choice, push delivered on attempt 2 |

`application.properties` sets `com.campusfix` to DEBUG and everything else to INFO, and the
console pattern shows the time, level, thread and logger:

```
20:36:01.671 INFO  [ai-worker] c.c.control.TicketAiWorker - ...
```

The thread name (`ai-worker`, `ai-call`, `scheduling-1`) makes background work easy to
follow in the log. Passwords and tokens are never logged; users are logged by id.

## Tests

- `GlobalExceptionHandlerTest` checks the status codes and error bodies.
- `AIAnalysisControllerTest` covers the timeout, retry and low-confidence fallbacks.
- `TicketAiWorkerTest.analyze_processingFails_exceptionIsLoggedNotThrown` checks that a
  background failure never escapes.
- `TicketEventPublisherTest.publish_failingListener_otherListenersStillReceiveTheEvent` and
  `FcmNotificationGatewayTest` cover the listener and push fallbacks.
