
# Defect log

Severity: Critical (blocks use), High (major feature broken), Medium (workaround exists), Low (cosmetic).

Baseline backend flow test, 12 Dec 2026: 34 API checks (login, register, report, AI routing, start, resolve, confirm, reopen, reject, permissions, validation, lockout, analytics, CSV, notifications) all passed against the MySQL profile. The entries below are small issues seen in the backend log during that run. The Android flows on the emulator and a real phone are tested separately.

Student flow on a real phone (Samsung SM-S928B, backend on the H2 profile with the mock AI), 13 Dec 2026, Haziq: register, sign in, five wrong passwords lock the account, empty and over-length validation, report with a gallery and a camera photo, draft saved across swipe-away and rotation, My Tickets filters and empty state, ticket detail with timeline, comment, AI summary, confirm and reopen on tickets resolved through the API. Defects D-05 to D-10 came out of this pass. Screenshots are documentd for now and are on Haziq's Local device in the form of a pdf and a complete Zip file.

| ID | Date | Found by | Description | Severity | Status | Fix commit |
|---|---|---|---|---|---|---|
| D-01 | 2026-12-12 | Haziq | The admin reject log line says "Ticket rejected by admin" without the ticket id, so a rejection cannot be traced in the log (`AdminController.rejectTicket`). | Low | Fixed | 0cb15ba |
| D-02 | 2026-12-12 | Haziq | Confirming an already CLOSED ticket returns 409 with the message "Ticket cannot move from CLOSED to CLOSED", which reads oddly to a user (`Ticket.changeStatus`). | Low | Fixed | 973ad89 |
| D-03 | 2026-12-12 | Haziq | Categories SECURITY and OTHER have no department, so the AI can be 100% confident and the ticket still goes to manual review ("No department for category SECURITY"). This is safe, but it is not written in `decisions.md`. | Low | Fixed | b70ebdf |
| D-04 | 2026-12-12 | Haziq | `User.registerFailedLogin` accepted a null time and failed with a NullPointerException only on the fifth failure. Found while writing `docs/specifications.md`. | Low | Fixed | b0bc30a |
| D-05 | 2026-12-13 | Shozab | Posting a comment on the ticket detail screen fails: the backend had `TicketController.addComment` but no REST endpoint, so `POST /api/tickets/{id}/comments` was never answered (FR9). Found in the phone integration pass. | High | Fixed | 279010e |
| D-06 | 2026-12-13 | Shozab | When a comment cannot be sent, the ticket detail screen says "Could not load your tickets. Please try again.", because the comment call reuses the ticket-loading error text (`TicketDetailViewModel`). | Low | Open | |
| D-07 | 2026-12-13 | Shozab | The student Profile tab only shows the word "Profile": there is no user name and no way to log out, so the phone cannot switch to another role without clearing the app's data (`StudentProfileFragment`). | High | Open | |
| D-08 | 2026-12-13 | Haziq | The Report an Issue title field stops silently at 100 characters and shows no error, but the test list expects a length error. The description field does show its 2000-character error. | Low | Open | |
| D-09 | 2026-12-13 | Haziq | On a real phone (Samsung SM-S928B) the keyboard covers about 40% of the Report an Issue and Register screens and the form cannot scroll, so fields below Building (Register: below Student ID) are hidden and typing cannot be seen. Submitting a report took 8 interactions, against the target of 4 or fewer. | Medium | Open | |
| D-10 | 2026-12-13 | Haziq | After the backend is restarted (the default H2 database is wiped, so the saved user no longer exists), ticket detail shows "unknown user" and the app stays signed in instead of returning to Login, even after the app is reopened. The app should treat an authentication error as an expired session. | Medium | Open | |
