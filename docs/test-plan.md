# Test plan

## Scope

CampusFix is tested at three levels: JUnit tests on the backend, a Playwright suite against the REST API, and manual test cases on a real Android phone. The full quality documents (plan, execution reports, defect report) are kept with the SQE submission; this file is the developer view.

| Level | Tool | What it covers | Size |
|---|---|---|---|
| Unit and integration | JUnit 4, Mockito, Spring tests, JaCoCo | Entities, controllers, gateways, the auto-close scheduler, security classes | 368 tests in 47 classes (17 Dec), plus 60 Android unit tests run in CI |
| System, REST API | Playwright Test in `automation/` | Registration, login, reporting, AI routing, life cycle, admin, security, input limits | 71 tests |
| Manual, Android phone | Written cases, run in light and dark mode | Student, staff and admin flows, keyboard, themes, push messages | 43 cases (41 run on 17 Dec, plus TC-REP-08 and TC-STF-05 added on 19 Dec) |

To run the API suite, start the backend with an admin password set in `ADMIN_PASSWORD`, then run `npm install` and `npx playwright test` inside `automation/`. Every test creates its own users, so the suite can run on a fresh backend.

Not tested: iOS or web clients, load above 50 concurrent users, outside penetration testing, HTTPS, and Android versions other than the team's phone and the CI emulator.

## Test-first pairs

Each pair is a `test:` commit followed directly by the `feat:` commit that makes it pass.

| # | Behaviour | test: commit | feat: commit | Owner |
|---|---|---|---|---|
| 1 | Health endpoint returns UP | test: add failing test for health status response | feat: add health endpoint returning status UP | Shozab |
| 2 | UserFactory creates the right user by role | test: add failing test for creating user by role | feat: add UserFactory to create users by role | Hareem |
| 3 | UserFactory rejects an unknown role | test: add failing test for unknown role | feat: reject unknown roles in UserFactory | Hareem |
| 4 | Ticket rejects an invalid status transition | test: add failing test for invalid ticket status transition | feat: enforce ticket status transition rules | Haziq |
| 5 | Only a RESOLVED ticket can be reopened | test: add failing test for reopen only while resolved | feat: restrict reopen to resolved tickets | Haziq |
| 6 | Resolving needs a resolution note | test: add failing test for resolve requires note | feat: require resolution note when resolving | Haziq |
| 7 | changeStatus rejects a null status | test: add failing test for changeStatus null precondition | feat: add preconditions and postconditions to Ticket.changeStatus | Haziq |
| 8 | Passwords are stored as BCrypt hashes | test: add failing test for password hashing | feat: add BCrypt password hashing | Haziq |
| 9 | Register accepts a request without a semester | test: expect register to accept a missing semester | fix: accept register requests without a semester | Haziq |
| 10 | Routing picks the least-loaded available staff | test: add failing test for least-loaded staff selection | feat: select least-loaded available staff | Shozab |
| 11 | Routing maps a category to a department | test: add failing test for department by category | feat: map category to department | Shozab |
| 12 | Rejecting a ticket needs a reason | test: add failing test for reject requires reason | feat: add AdminController assign and reject | Shozab |
| 13 | A new ticket is saved with status REPORTED | test: add failing test for creating a ticket with status REPORTED | feat: add TicketController.submitTicket saving a REPORTED ticket | Haziq |
| 14 | Ticket list depends on role and status filter | test: add failing tests for role-based ticket list with status filter | feat: list tickets by role with an optional status filter | Haziq |
| 15 | Another student cannot open a ticket | test: add failing test for ticket access by another student | feat: forbid access to tickets of other students | Haziq |
| 16 | Every status change is recorded in the history | test: add failing test for ticket status history | feat: add status timeline to ticket detail | Haziq |
| 17 | Admin cannot assign a ticket to unavailable staff | test: add failing test for assign to unavailable staff | feat: refuse assignment to unavailable staff | Shozab |
| 18 | A failed push is retried up to the limit, then given up | test: add failing test for notification retry on failure | feat: add FcmNotificationGateway with retry limit | Shozab |
| 19 | Analytics counts tickets per status, with 0 for unused statuses | test: add failing test for ticket counts by status | feat: add analytics grouping by status and category using streams | Shozab |
| 20 | AI accuracy is measured against 50 labelled reports (target 80%) | test: add 50 labelled sample reports for the ai accuracy check | feat: add accuracy checker comparing ai category with the label | Shozab |
| 21 | Only the assigned staff member can start a ticket | test: add failing test for staff starting an assigned ticket | feat: let the assigned staff member start a ticket | Haziq |
| 22 | Resolving needs a note and the assigned staff member | test: add failing test for staff resolving a ticket with a note | feat: let the assigned staff member resolve a ticket with a note | Haziq |
| 23 | Rating must be 1 to 5 to confirm (boundaries 0 and 6 rejected) | test: add failing test for student confirming a resolved ticket | feat: let the reporter confirm a resolved ticket with a rating | Haziq |
| 24 | Reopen needs a reason and a RESOLVED ticket | test: add failing test for student reopening a resolved ticket with a reason | feat: let the reporter reopen a resolved ticket with a reason | Haziq |
| 25 | Status changes publish events after saving | test: add failing test for publishing events after status changes | feat: publish events after staff and student status changes | Haziq |
| 26 | Ticket list, detail and create are reachable as REST endpoints | test: add failing test for ticket list, detail and create endpoints | feat: add ticket list, detail and create endpoints | Haziq |
| 27 | Start, resolve, confirm and reopen are reachable as REST endpoints | test: add failing test for start, resolve, confirm and reopen endpoints | feat: add start, resolve, confirm and reopen endpoints | Haziq |
| 28 | An account locks for 15 minutes after five failed logins | test: add failing test for lockout after five failed logins | feat: lock account for 15 minutes after five failed logins | Haziq |
| 29 | AI confidence of 0.70 counts as confident, 0.69 does not | test: add failing test for confidence threshold of 0.70 | feat: add AIAnalysis.isConfident | Haziq |
| 30 | Uploads accept only JPEG and PNG photos up to 5 MB | test: add failing test for unsupported file type | feat: validate image type and size on upload | Hareem |
| 31 | A ticket with a blank title, description, building or category is rejected | test: add failing test for blank ticket title returning 400 | fix: reject blank title, description, building and category | Haziq |
| 32 | registerFailedLogin rejects a null time | test: add failing test for null time in registerFailedLogin | fix: reject a null time in registerFailedLogin | Haziq |
| 33 | A CLOSED or REJECTED ticket gives a clear message | test: add failing test for message on a CLOSED or REJECTED ticket | fix: say a CLOSED or REJECTED ticket cannot be changed | Haziq |
| 34 | A comment can be posted through the API (defect D-05) | test: add failing test for posting a comment through the api | fix: add the endpoint for posting a comment on a ticket | Shozab |

## Equivalence partitions and boundaries

| Unit | Input | Partition | Boundary values | Expected result |
|---|---|---|---|---|
| UploadValidator.validate | content type and size | JPEG or PNG; other type; missing type; empty; normal; too large | 0 and 1 byte; 5242880 bytes (accepted); 5242881 bytes (rejected) | accepted, or ValidationException on field "image" |
| Ticket.changeStatus | current status and requested status | allowed move; move not in the table; REOPENED from a state other than RESOLVED | all 63 pairs except IN_PROGRESS to RESOLVED (which also needs a note); CLOSED and REJECTED as dead ends | allowed: new status, one history entry, one event; otherwise ReopenWindowException or InvalidStatusTransitionException and nothing changes |
| Ticket.confirm | rating | below range; in range; above range; ticket not RESOLVED | 0, 1, 5, 6 | 0 and 6: IllegalArgumentException; 1 and 5: CLOSED with that rating; not RESOLVED: InvalidStatusTransitionException and no rating |
| User.registerFailedLogin | consecutive failures and time | 1 to 4; 5th; after the lock expired; null time | 4 and 5 failures; 14 min 59 s and 15 min after the lock | locked from the 5th failure for 15 minutes; null: IllegalArgumentException |
| JwtService.isValid | token | fresh; expired; wrong secret; garbage; empty; null; tampered; unsigned; truncated | expiry of -1 and 60 minutes | true only for a fresh token signed with the right secret |
| AIAnalysis.isConfident | confidence against 0.70 | below; at; above | 0.69, 0.70 | true when confidence is at or above the threshold |
| AutoCloseScheduler.closeExpired | time since the ticket was resolved | under 72 hours; exactly 72 hours; over 72 hours; not RESOLVED (REPORTED, REOPENED) | 71 h 59 min (stays RESOLVED); 72 h 0 min and 72 h 1 min (CLOSED) | CLOSED only when RESOLVED for 72 hours or more; any other ticket is unchanged |
| FcmNotificationGateway.sendPush | failures before success, retry limit 2 | succeeds first time; fails then succeeds; always fails; no device token | 0, 2 and unlimited failures (1, 3 and 3 attempts); null token (0 attempts) | true on success; false after 1 + 2 attempts; false without a call when there is no token |
| AIAccuracyChecker.check | share of reports the AI gets right, target 80% | below target; at target; above target | 4 of 5 (80%, met); 3 of 50 (6%, not met); 50 of 50 (100%) | meetsTarget is true from exactly 80% |
| AdminController.createStaff | password length and department | too short; long enough; known department; unknown department | 7 characters (refused), 8 characters (accepted); "plumbing" (accepted, any case), "Kitchen" (refused) | ValidationException on field password or department; otherwise a saved staff member |
| AnalyticsCalculator.averageResolutionHoursByDepartment | resolution time and department | resolved with a department; resolved without one; not resolved | 20 minutes (rounds to 0.3 h); 2 h and 5 h (average 3.5 h) | averages per department rounded to one decimal; tickets without a department or not resolved are left out |

## Coverage

JaCoCo report: `docs/coverage/`. Target: 70% or more on core logic.

## Results

| Date | Tests run | Passed | Failed | Coverage |
|---|---|---|---|---|
| 2026-12-12 | 321 | 321 | 0 | 88% instructions, 77% branches (JaCoCo, whole backend) |
| 2026-12-13 | 360 | 359 | 0 | 91.4% lines on core logic, 89.0% lines on the whole backend (1 skipped: the Gemini run needs a key); see `docs/coverage/README.md` |
| 2026-12-17 | 368 | 367 | 0 | 1 skipped (the Gemini run needs a key); coverage unchanged from 13 Dec |

## System and manual test results

| Date | Suite | Run | Passed | Failed | Notes |
|---|---|---|---|---|---|
| 2026-12-17 | Playwright API suite (`automation/`) | 71 | 61 | 10 | 0 flaky in 10 repeated runs; every failure is a confirmed defect (table below) |
| 2026-12-17 | Manual phone cases | 41 | 39 | 2 | TC-REP-07 (D-12) and TC-NOT-02 (D-24) |
| 2026-12-19 | Playwright API suite (`automation/`) after D-21 and D-22 fixes | 71 | 64 | 7 | The 7 failures are the open defects D-19 (six tests) and D-20 (AT-08b); AT-61 to AT-63 now pass |
| 2026-12-19 | Playwright API suite (`automation/`) after D-19 and D-20 fixes | 71 | 71 | 0 | AT-08b, AT-18, AT-19, AT-52, AT-53, AT-54 and AT-60 now pass; no API test fails |
| 2026-12-19 | Manual phone cases TC-REP-08 and TC-STF-05 | 2 | 2 | 0 | TC-STF-05 first failed (D-29) and passed after fix d4afd94 |
| 2026-12-20 | Manual phone case TC-NOT-02 after the D-24 fix | 1 | 1 | 0 | no push to logged-out accounts; one push per ticket event |

## Known failing API tests

These tests fail on purpose until the defect is fixed. Open defects are listed in `docs/defects.md`.

None. All 71 API tests passed on 2026-12-19. The only open defect, D-12, is a manual phone case (TC-REP-07). D-23 was found by the load test (`automation/perf/load-test.js`) and D-24 by a manual phone case; both are fixed.

## Manual cases added on 19 December

| ID | Type | Title | Steps | Expected result | Requirement |
|---|---|---|---|---|---|
| TC-REP-08 | Positive | Report photo kept after rotation or theme change | On Report an Issue choose a gallery photo, then rotate the phone and switch between light and dark mode. Repeat with a camera photo. | The photo preview is still shown and the photo is sent with the report. | FR-REP-02 |
| TC-STF-05 | Positive | Resolution photo kept after rotation or theme change | On an IN_PROGRESS ticket as staff, choose a gallery photo, then rotate the phone and switch theme. Repeat with a camera photo. Resolve the ticket. | The preview comes back after each change and the photo appears on the resolved ticket. | FR-STF-03 |