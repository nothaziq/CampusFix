# Changelog

All notable changes to CampusFix are listed here. The project follows
[Semantic Versioning](https://semver.org/). Defect numbers (D-xx) refer to `docs/defects.md`.

## [1.0.0] - 2026-12-20

First stable release. Work ran from 7 to 20 December 2026.

### Added

**Accounts and security**
- Register (students only, `@example.edu` email) and login with BCrypt password hashing and
  JWT tokens. Access is limited by role (Student, Staff, Admin).
- The account locks for 15 minutes after five failed logins.
- One admin account is created at start-up from `ADMIN_EMAIL` and `ADMIN_PASSWORD`.

**Tickets**
- Report an issue with a location and an optional photo (camera or gallery, compressed
  before upload). The ticket is saved as `REPORTED` and analysed in the background.
- Ticket list by role with a status filter, ticket detail with a status timeline, and
  comments (internal comments are hidden from students).
- Staff start work and resolve a ticket with a required note and an optional photo.
- The student confirms a resolved ticket with a 1 to 5 rating, or reopens it with a reason.
- Resolved tickets close by themselves after 72 hours (a job that runs every hour).
- Photos are checked for type and size, kept in the database and served only through an
  authenticated endpoint.

**AI triage and routing**
- `AIServiceGateway` with a rule-based mock and a Gemini gateway (key from `GEMINI_API_KEY`).
  The analysis runs on a worker thread with an 8-second timeout and two retries.
- A ticket is routed automatically when the AI confidence is 0.70 or higher. Otherwise, or if
  the AI fails, it goes to manual review (`UNDER_REVIEW`).
- Least-loaded available staff member is chosen inside the department for the category.
- Accuracy check on 50 labelled sample reports: 50 of 50 for both gateways
  (`docs/ai-accuracy.md`).

**Admin**
- Review queue, assign to staff, reject with a required reason.
- Create and deactivate staff accounts.
- Analytics by status, category and department (average resolution time), and a CSV export
  through `GET /api/admin/analytics/export`.

**Notifications**
- Push notifications through FCM on assignment, status change, rejection and reopening,
  stored per user, with a retry limit. Without FCM credentials they are written to the log.
- A phone's push token is registered at login and forgotten at logout.

**Android app**
- Student: register, login, home, report an issue, My Tickets with a status filter and a
  Room cache, ticket detail with the AI suggestion and its confidence bar, comments,
  confirm and rate, reopen, profile with log out. A report draft is saved in `onPause`.
- Staff: assigned queue and a ticket screen to start work and resolve.
- Admin: overview, review queue and review screen (assign or reject), Users (add and
  deactivate staff) and Analytics.
- Light and dark mode on every screen, splash screen and launcher icon.

**Engineering**
- Patterns: Factory (`UserFactory`), Adapter (`AIServiceGateway`, `NotificationGateway`) and
  Observer (`TicketEvent`, `TicketListener`), described in `docs/patterns.md`.
- JUnit 4 suite with test-first pairs, 91.4% line coverage on core logic (JaCoCo),
  Checkstyle, PMD and SpotBugs reports before and after refactoring.
- GitHub Actions workflows for the backend and the Android app, an executable JAR, a MySQL
  profile and an HTTPS profile for local development.

### Changed
- Refactored the backend in single-change commits with tests green before and after
  (`docs/refactoring-report.md`).

### Fixed
- Security: tokens are no longer signed with a public fallback secret, so admin tokens cannot
  be forged (D-21). Tokens of unknown or deactivated users are refused (D-22).
- Text longer than its database column now returns 400 instead of 500 (D-19). The fifth failed
  login now reports a locked account (D-20).
- A shared phone no longer receives push messages for accounts that logged out (D-24).
- Admin ticket list and analytics are faster under load. With 50 concurrent users and 2,400
  seeded tickets (4,120 at the end of the run), the p95 fell from 959 to 620 ms for the list
  and from 915 to 516 ms for analytics (D-23). Results are in `docs/perf/`.
- Comments can be posted and appear in the ticket detail (D-05, D-11). The app returns to
  Login when the session expires (D-10).
- Keyboard handling and scrolling on every form (D-09, D-13, D-25, D-26). Staff screen crash
  and the lost resolution photo after rotation (D-27, D-29).
- Admin and staff screens have a logout button (D-14), and the admin Review, Users and
  Analytics tabs and the staff and admin ticket actions work in the app (D-15, D-18).
- The release APK starts without crashing (R8 optimization is off, D-30). On Android 17 the
    app asks for local network access so it can reach the backend (D-31).

### Known issues
- Submitting a report takes 8 interactions on a phone, not the 4 in the proposal, because the
  form has six required fields (D-12).
- The CSV export is available through the API only; the app has no export button.
- The default H2 database is in memory: accounts and tickets are lost when the backend stops.
  Use the `mysql` profile for persistent data.
- Not included: GPS check-in, offline mode, Urdu and English, "me too" upvotes and duplicate
  detection.

[1.0.0]: https://github.com/nothaziq/CampusFix/releases/tag/v1.0.0