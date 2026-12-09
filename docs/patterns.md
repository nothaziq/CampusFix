# Design patterns

The SCD requirement is at least three patterns: one creational, one structural and one
behavioral. Each pattern must solve a real problem in CampusFix. Rows are filled in as
the code is written.

| Pattern | Category | Classes involved | Problem it solves | Status |
|---|---|---|---|---|
| Factory | Creational | `UserFactory`, `NewUserData`, `User`, `Student`, `Staff`, `Admin` | Creating the right kind of user from a role in one place, so the rest of the code never repeats `if role == ...` | Implemented (Hareem) |
| Adapter | Structural | `AIServiceGateway`, `NotificationGateway` | Hides the external Gemini and FCM services behind our own interfaces, so the provider can be swapped by changing one class | Planned |
| Observer | Behavioral | Ticket status events and their listeners (backend), `LiveData` (Android) | Notifying the student, staff and admin when a ticket changes status without the ticket knowing who is listening | Planned |

## Factory: UserFactory

Registration creates students, and admins create staff and admin accounts. Each kind of user
is a different class with different fields. `UserFactory.create(role, data)` is the only place
that chooses the class, so adding or changing a role touches one method.

- Input: a `Role` and a `NewUserData` holding all possible fields. Fields that do not apply
  to the role are ignored.
- Output: a `Student`, `Staff` or `Admin`, returned as a `User`.
- Precondition: the role must not be null. A null role throws `IllegalArgumentException`.
- Tests: `UserFactoryTest` covers each role and the null role.
- Location: `backend/src/main/java/com/campusfix/factory/`.

## Notes

- Class names match the UML in the design document.
- Update the Status column and add a short code reference when each pattern is merged.