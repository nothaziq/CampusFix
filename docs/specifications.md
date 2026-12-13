# Specifications

Each method below lists what must be true before it runs (precondition), what is true
after it returns (postcondition), and what is always true of the object (invariant). The
last column says where the code checks it. Checks that throw are covered by the tests named
at the end of each section.

## Ticket.changeStatus(TicketStatus newStatus)

Class: `com.campusfix.entity.Ticket`. Moves the ticket along its life cycle.

| Kind | Rule | Checked by |
|---|---|---|
| Precondition | `newStatus` is not null | `IllegalArgumentException` |
| Precondition | `newStatus` is REOPENED only if the status is RESOLVED | `ReopenWindowException` |
| Precondition | the move is in the allowed-transitions table (below) | `InvalidStatusTransitionException` |
| Precondition | moving to RESOLVED needs a non-blank resolution note | `IllegalArgumentException` |
| Postcondition | `getStatus()` equals `newStatus` | `checkPostconditions`, `IllegalStateException` |
| Postcondition | one `StatusChange` is added to the history and one `TicketEvent` is queued | by construction |
| Invariant | a RESOLVED ticket always has a non-blank resolution note | `checkPostconditions` |
| Invariant | CLOSED and REJECTED have no way out | allowed-transitions table |

If a precondition fails, the status, history and event queue are left unchanged. The method
is `synchronized`, so two threads cannot interleave a status change.

Allowed transitions:

| From | To |
|---|---|
| REPORTED | ASSIGNED, UNDER_REVIEW |
| UNDER_REVIEW | ASSIGNED, REJECTED |
| ASSIGNED | IN_PROGRESS |
| IN_PROGRESS | RESOLVED |
| RESOLVED | CLOSED, REOPENED |
| REOPENED | IN_PROGRESS |
| CLOSED, REJECTED | none |

Tests: `TicketSpecificationTest`, `TicketStatusTransitionTest`, `TicketReopenRuleTest`,
`TicketResolveRuleTest`.

## Ticket.confirm(int rating)

Class: `com.campusfix.entity.Ticket`. The student accepts the fix and rates it.

| Kind | Rule | Checked by |
|---|---|---|
| Precondition | `MIN_RATING` (1) <= `rating` <= `MAX_RATING` (5) | `IllegalArgumentException` |
| Precondition | the ticket is RESOLVED | `changeStatus`, `InvalidStatusTransitionException` |
| Postcondition | the status is CLOSED | `changeStatus` |
| Postcondition | `getRating()` equals `rating` | by construction |
| Invariant | a stored rating is always from 1 to 5, and is set only on a CLOSED ticket | the status change runs before the rating is stored |

If the ticket is not RESOLVED the exception is thrown before the rating is stored, so a
failed confirmation leaves the ticket as it was.

Tests: `TicketApiTest` (the confirm endpoint).

## User.registerFailedLogin(LocalDateTime now)

Class: `com.campusfix.entity.User`. Counts one wrong password and locks the account after
too many.

| Kind | Rule | Checked by |
|---|---|---|
| Precondition | `now` is not null | `IllegalArgumentException` |
| Precondition | the caller has already refused the login if `isLockedAt(now)` | `AuthController` calls `isLockedAt` first |
| Postcondition | if an earlier lock had run out, the count restarts from 1 | by construction |
| Postcondition | after the 5th failure in a row (`MAX_FAILED_LOGINS`), `lockedUntil` is `now` plus 15 minutes (`LOCK_MINUTES`) | by construction |
| Invariant | `lockedUntil` is not null only when the count has reached `MAX_FAILED_LOGINS` | by construction |
| Invariant | `resetLoginFailures()` after a successful login sets the count to 0 and clears the lock | by construction |

Tests: `UserLockoutTest`.

## AIAnalysis (constructor and isConfident)

Class: `com.campusfix.entity.AIAnalysis`. The AI's answer for one report.

| Kind | Rule | Checked by |
|---|---|---|
| Precondition (constructor) | `predictedCategory` and `predictedPriority` are not null | `IllegalArgumentException` |
| Precondition (constructor) | `0.0 <= confidence <= 1.0` and it is not NaN | `IllegalArgumentException` |
| Precondition (`isConfident`) | `0.0 <= threshold <= 1.0` and it is not NaN | `IllegalArgumentException` |
| Postcondition (`isConfident`) | returns true exactly when `confidence >= threshold` | by construction |
| Invariant | category and priority are never null, and the confidence is always from 0.0 to 1.0 | no setters; set once in the constructor |

`AIAnalysisController` calls `isConfident(0.70)` (`CONFIDENCE_THRESHOLD`) to decide between
automatic routing and manual review.

Tests: `AIAnalysisTest`, `AIAnalysisConfidenceTest`.

## AdminController.rejectTicket(Ticket ticket, String reason)

Class: `com.campusfix.control.AdminController`. An admin rejects a ticket from the review queue.

| Kind | Rule | Checked by |
|---|---|---|
| Precondition | `ticket` is not null | `IllegalArgumentException` |
| Precondition | `reason` is not null or blank | `Ticket.reject`, `IllegalArgumentException` (the REST call checks it first and answers 400) |
| Precondition | the ticket is UNDER_REVIEW | `changeStatus`, `InvalidStatusTransitionException` |
| Postcondition | the status is REJECTED | explicit check after the change, `IllegalStateException` |
| Postcondition | `getRejectionReason()` equals the trimmed `reason` | by construction in `Ticket.reject` |
| Invariant | a REJECTED ticket always has a rejection reason, and REJECTED is final | the reason is required before the move; the transition table has no way out |

The status changes before the reason is stored, so a refused move leaves no reason behind.

Tests: `AdminControllerTest.rejectWithoutReasonIsRefused`.

## AdminController.assignTicket(Ticket ticket, Staff staff)

Class: `com.campusfix.control.AdminController`. An admin gives a ticket to a staff member.

| Kind | Rule | Checked by |
|---|---|---|
| Precondition | `staff` is not null and `staff.isAvailable()` | `ValidationException` (field `staffId`, HTTP 400) |
| Precondition | the ticket is REPORTED or UNDER_REVIEW | `changeStatus`, `InvalidStatusTransitionException` |
| Postcondition | the status is ASSIGNED and `getAssignee()` is `staff` | `changeStatus` postcondition; by construction |
| Invariant | an ASSIGNED ticket always has an assignee | the status changes first, then the assignee is set, so a refused move never leaves a half-assigned ticket |

Tests: `AdminControllerTest.assignTicket_unavailableStaff_isRefusedAndTicketStaysUnderReview`,
`AdminControllerTest.assignTicketById_availableStaff_publishesOneAssignedEvent`.

## RoutingController.selectLeastLoadedStaff(Department department)

Class: `com.campusfix.control.RoutingController`. Picks who gets an automatically routed
ticket.

| Kind | Rule | Checked by |
|---|---|---|
| Precondition | `department` is not null | not checked: a null department fails with `NullPointerException`; the only caller, `routeTicket`, passes a department it has just found |
| Postcondition | the result is empty exactly when the department has no available staff | by construction: `filter(Staff::isAvailable)` then `min` |
| Postcondition | a returned staff member is available, belongs to `department`, and has no more active tickets than any other available member of it | by construction: `min(comparingInt(activeTickets))` over the filtered staff |
| Invariant | an unavailable or deactivated staff member is never chosen | the availability filter; `AdminController.deactivateUser` also makes deactivated staff unavailable |

The result is an `Optional`, not a possibly-null `Staff`, so "nobody is available" cannot
turn into a `NullPointerException` in the caller.

Tests: `RoutingControllerTest.selectsAvailableStaffWithFewestActiveTickets`,
`RoutingControllerTest.skipsUnavailableStaffAndReturnsEmptyWhenNobodyIsAvailable`.

## AutoCloseScheduler.closeExpired(Collection<Ticket> tickets, LocalDateTime now)

Class: `com.campusfix.scheduler.AutoCloseScheduler`. Closes tickets that the student has not
answered within 72 hours.

| Kind | Rule | Checked by |
|---|---|---|
| Precondition | `tickets` and `now` are not null | not checked: the only caller, `AutoCloseJob`, passes a repository result and the clock |
| Postcondition | every ticket that was RESOLVED with `resolvedAt + 72 h <= now` is CLOSED | by construction; the 72-hour boundary itself counts as expired |
| Postcondition | every other ticket is unchanged | only tickets that pass `isExpired` are touched |
| Postcondition | the return value is the number of tickets closed by this call | counted as they are closed |
| Invariant | a ticket is never closed twice, even when two threads run at once | the check and the change happen while holding the ticket's lock |

Tests: `AutoCloseSchedulerTest` (exactly 72 hours, one minute before and after, a reopened
ticket, a mixed batch, and eight threads on one ticket) and `AutoCloseJobTest`.
