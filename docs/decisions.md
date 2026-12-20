# Design decisions log

Decisions already made. Reopening one needs the team's agreement and a pull request.

## Process and tooling

1. JDK 25 on every machine, Spring Boot 4.0.10. This replaced JDK 17 in the proposal.
   The Android build uses the Gradle toolchain pinned to 25, with Java 11 source level.
2. Backend tests use JUnit 4.13.2 with `junit-vintage-engine`, as the SCD instructor requires.
3. Pull requests are merged with a merge commit, not squash, so test-first pairs stay visible.

## Backend design

1. Save first, analyse later. `submitTicket` saves the ticket as `REPORTED` and returns at once.
   AI analysis runs on a background worker (8 second timeout, 2 retries).
2. The student's category is a hint. The AI's predicted category drives routing when confident.
3. Identity comes from the JWT, never from request parameters.
4. Public registration creates Students only. Admins create Staff and Admin accounts.
5. Five failed logins lock the account for 15 minutes, tracked on the server.
   The JWT lives 24 hours. Logout is client-side.
6. `ASSIGNED` and `REOPENED` are real waiting states. Staff press "Start work" to move to `IN_PROGRESS`.
7. Resolve is one request with the status, a required note and an optional photo.
8. Confirm needs a rating from 1 to 5. Reopen needs a reason, saved as a comment.
9. Reopen is only possible while the ticket is `RESOLVED` (the 72 hour window). `CLOSED` is final.
   The "7 days" wording in the diagrams is unreachable.
10. Additions to the UML data model: `TicketStatusHistory`, `Ticket.rating`, `Ticket.resolutionNote`,
    `Ticket.rejectionReason`, `User.fcmToken` and login attempt tracking.
11. Entities keep rules about their own data. Actor operations (assign, reject, confirm) live in the Control classes.
12. Superseded by decision 19. Photos were first stored on disk by the backend. They are now stored in the
    database. They are still served only through an authenticated endpoint.
13. MySQL in production and H2 in development and tests, plus real file I/O (the CSV export).
14. FCM uses a Firebase service-account credential. Without it, notifications are logged and shown in-app.
15. AI sits behind `AIServiceGateway`: a Gemini implementation and a rule-based mock for tests and fallback.
16. Error codes: 400 validation, 401 bad credentials or no token, 403 forbidden, 404 not found, 409 invalid status transition.
17. Ticket ids are shown as `CF-XXXX`.
18. The categories SECURITY and OTHER have no department. A ticket the AI puts in one of them goes
    to manual review (`UNDER_REVIEW`) even when the AI is confident, so an admin decides who
    handles it. The backend log shows "No department for category ...".
19. Photos are stored in the database, in their own table, so one database backup holds all the data, and the app never writes loose image files. The picture bytes are kept apart from the attachment row so listing a ticket's photos does not read them.

## Android design

1. Dark mode follows the system setting. Colours live in `values/colors.xml` and `values-night/colors.xml`.
2. Layouts use theme attributes only. No hex colours.
3. Cards use `colorOutlineVariant` as the 1dp hairline border, with no shadow.
4. Status pill mapping: `RESOLVED` success; `REPORTED`, `UNDER_REVIEW` and `REOPENED` warning;
   `REJECTED` error; `ASSIGNED` and `IN_PROGRESS` info; `CLOSED` neutral.

## Out of scope

GPS check-in, offline mode, Urdu and English, "me too" upvotes, a department management screen, duplicate detection
(`AIAnalysis.duplicateOfId` stays null, so the "no duplicate" routing condition is always true).