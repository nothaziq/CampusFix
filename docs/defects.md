
# Defect log

Severity: Critical (blocks use), High (major feature broken), Medium (workaround exists), Low (cosmetic).

Baseline backend flow test, 12 Dec 2026: 34 API checks (login, register, report, AI routing, start, resolve, confirm, reopen, reject, permissions, validation, lockout, analytics, CSV, notifications) all passed against the MySQL profile. The entries below are small issues seen in the backend log during that run. The Android flows on the emulator and a real phone are tested separately.

| ID | Date | Found by | Description | Severity | Status | Fix commit |
|---|---|---|---|---|---|---|
| D-01 | 2026-12-12 | Haziq | The admin reject log line says "Ticket rejected by admin" without the ticket id, so a rejection cannot be traced in the log (`AdminController.rejectTicket`). | Low | Fixed | 0cb15ba |
| D-02 | 2026-12-12 | Haziq | Confirming an already CLOSED ticket returns 409 with the message "Ticket cannot move from CLOSED to CLOSED", which reads oddly to a user (`Ticket.changeStatus`). | Low | Fixed | 973ad89 |
| D-03 | 2026-12-12 | Haziq | Categories SECURITY and OTHER have no department, so the AI can be 100% confident and the ticket still goes to manual review ("No department for category SECURITY"). This is safe, but it is not written in `decisions.md`. | Low | Fixed | b70ebdf |
| D-04 | 2026-12-12 | Haziq | `User.registerFailedLogin` accepted a null time and failed with a NullPointerException only on the fifth failure. Found while writing `docs/specifications.md`. | Low | Fixed | b0bc30a |