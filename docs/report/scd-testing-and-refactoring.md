# SCD final report: testing and refactoring sections

Draft by Muhammad Shozab for the SCD final report (Phases B and C). Every number below comes
from the repository on 13 Dec 2026; the source of each is named so it can be checked.

---

## 5. Testing

### 5.1 Approach

The backend is tested with **JUnit 4.13.2**, as the SCD instructor requires. Spring Boot 4
brings JUnit 5, so the `junit-vintage-engine` runs the JUnit 4 tests under Maven Surefire.
Tests live in `backend/src/test/java` in the same packages as the code they test, and use
plain objects and Mockito fakes, so almost all of them run in milliseconds without a
database or a network. Test names follow `method_condition_expectedResult`, every test
asserts, and no test depends on another.

At the end of the project the suite has **360 tests in 47 test classes**; all pass, and one is
skipped on purpose because it needs a Gemini API key (`AIAccuracyRunTest`, section 5.6).

### 5.2 Test-first development

On every branch that adds a rule, the failing test was committed first (`test:`), and the
commit that makes it pass came directly after it (`feat:` or `fix:`). Pull requests were
merged with a merge commit, not squashed, so each pair is still visible in the history. CI
is red on the `test:` commit, which shows that the test really failed before the code
existed.

`docs/test-plan.md` lists **34 test-first pairs** from the whole team; the phase document
asks for 3. Examples from my branches:

| Behaviour | `test:` commit | then |
|---|---|---|
| Routing picks the least-loaded available staff | add failing test for least-loaded staff selection | feat: select least-loaded available staff |
| Rejecting a ticket needs a reason | add failing test for reject requires reason | feat: add AdminController assign and reject |
| A failed push is retried up to the limit | add failing test for notification retry on failure | feat: add FcmNotificationGateway with retry limit |
| A comment can be posted (defect D-05) | add failing test for posting a comment through the api | fix: add the endpoint for posting a comment on a ticket |

### 5.3 Black-box tests: partitions and boundaries

Inputs were split into equivalence partitions, and each boundary was tested on both sides.
The full table is in `docs/test-plan.md`; the key boundaries are:

| Rule | Boundary values tested | Expected result |
|---|---|---|
| Auto-close after 72 hours (`AutoCloseScheduler`) | 71 h 59 min; 72 h 0 min; 72 h 1 min | stays RESOLVED; CLOSED; CLOSED |
| AI confidence threshold 0.70 (`AIAnalysis`) | 0.69; 0.70; 0.71 | manual review; routed; routed |
| Rating 1 to 5 (`Ticket.confirm`) | 0; 1; 5; 6 | refused; accepted; accepted; refused |
| Lockout after 5 failed logins (`User`) | 4 and 5 failures; 14 min 59 s and 15 min after the lock | open, locked; still locked, open again |
| Photo size limit 5 MB (`UploadValidator`) | 0 bytes; 5,242,880 bytes; 5,242,881 bytes | refused; accepted; refused |
| Password length 8 (`InputRules`) | 7 and 8 characters | refused; accepted |
| AI accuracy target 80% (`AIAccuracyChecker`) | 4 of 5 (80%); 3 of 50 (6%) | met; not met |

### 5.4 White-box tests: every branch and path

After the black-box tests, the JaCoCo report showed which branches were still unreached, and
tests were added for them. For example, `AdminController` stood at 69.6% line coverage
because the id-based reject, the analytics and the staff list had no tests; ten tests in
`AdminControllerPathsTest` (blank reason, unknown ticket, a user who is not staff, staff
sorted by availability and name, and others) brought it to 98.9%. The concurrent code has its
own white-box tests: `AutoCloseSchedulerTest.concurrentRunsCloseTheTicketExactlyOnce` starts
eight threads on one ticket and checks that exactly one closes it.

### 5.5 Exceptions and specifications

Every custom exception is tested where it is thrown (`InvalidStatusTransitionException`,
`ReopenWindowException`, `ValidationException`, `NotFoundException`,
`AccountLockedException`), and `GlobalExceptionHandlerTest` checks the HTTP status and error
body each one becomes. The preconditions, postconditions and invariants in
`docs/specifications.md` each name the tests that break them on purpose, for example
`AdminControllerTest.rejectWithoutReasonIsRefused` for the precondition of
`AdminController.rejectTicket`.

### 5.6 Coverage, AI accuracy and defects

- **Coverage** (JaCoCo 0.8.14, `docs/coverage/README.md`): **91.4% of lines and 80.1% of
  branches on core logic** (target 70%), 89.0% of lines on the whole backend. The only core
  classes below 70% are the two HTTP clients for Gemini and Firebase, which unit tests
  replace with fakes.
- **AI accuracy** (`docs/ai-accuracy.md`): the proposal's objective is that the AI agrees with
  a human label on 80% of 50 sample reports. Gemini (`gemini-3.1-flash-lite`) got **50 of 50
  (100%)**, seeing only the title and description. The report states the limits: the sample
  was written by the team and is clearer than real reports.
- **Defects** (`docs/defects.md`): 7 logged with a severity, 5 fixed. The most serious was
  found in the phone integration pass: comments could not be posted, because the backend had
  the logic but no endpoint (D-05, High). It was fixed test-first.
- **CI** (`.github/workflows/build.yml` and `android.yml`): every push and pull request builds
  and tests the backend and the Android app; a failing test fails the build.

---

## 6. Refactoring

### 6.1 Process

Refactoring started only once every test was green. Before it, **Checkstyle 14.5, PMD 7 (with
the copy-paste detector CPD) and SpotBugs 4.10** were added to the Maven build, and their
reports were saved in `docs/quality/before/`. Each member refactored their own classes; every
commit holds one refactoring, uses the `refactor:` prefix, and was checked by the full test
suite and by CI. Afterwards the same tools ran again (`docs/quality/after/`). Both summaries
come from one script, `docs/quality/summarize.py`, so they are measured the same way.

### 6.2 Results

| Metric | Before (12 Dec) | After (13 Dec) |
|---|---|---|
| Checkstyle warnings | 28 | 13 |
| Duplicated blocks (CPD) | 1 (10 lines) | 0 |
| `TicketController.toDetail` | 27 lines | 21 lines |
| PMD violations | 43 | 43 |
| SpotBugs findings | 40 | 40 |
| Core line coverage | 87.8% | 89.2% |
| Tests | 246 | 349 |

Eleven `refactor:` commits removed smells across the backend (5 by Haziq, 3 by Hareem, 3 by
me): duplicated code, long methods, data in the wrong class, magic numbers and strings, and a
complicated conditional. PMD and SpotBugs stayed the same because the refactoring targeted
the smells named in the phase document; their remaining findings (logging style, the empty
constructors JPA needs, records that return their lists) are listed with the reason in
`docs/refactoring-report.md`. Features still landed between the two measurements, which is
why the test count rose.

### 6.3 Three smells in detail

**Duplicated code: Extract class.** `AdminController`, `AuthController` and `AdminSeeder` each
had their own copy of the same input checks: a `requireText` method, the 8-character password
rule and the email clean-up. A change to the password rule meant editing three files. The
checks moved into one class, `InputRules`, and the callers now read
`InputRules.requirePassword(request.password())`: 40 lines removed, 14 added in the callers.

**Data in the wrong class: Move field and method.** Which department handles a category was
kept in a map inside `RoutingController`, so `AdminController` had to ask the routing class
for department names. Each `Category` constant now carries its department
(`PLUMBING("Plumbing")`, `SECURITY(null)`), routing asks `category.departmentName()`, and the
admin code no longer depends on routing. Adding a category now forces a decision about its
department, because the compiler asks for the constructor argument.

**Complicated stream: Downstream collector.** The analytics grouped tickets into averages per
department and then streamed the result a second time only to round each value.
`Collectors.collectingAndThen(averagingDouble(...), AnalyticsCalculator::round)` now rounds as
each group finishes: one pass instead of two, and the 11 analytics tests pass unchanged.

The before and after code of all three is in `docs/refactoring-report.md`.

### 6.4 What is next

`Ticket.changeStatus` and `AuthController.login` (28 lines each) are now the longest methods
and the next candidates for Extract method; `TicketApi.create` (8 parameters) would gain from
a parameter object.

---

## 7. Release (my part)

The backend builds into one executable JAR with `mvnw clean package`. Its manifest has
`Main-Class: org.springframework.boot.loader.launch.JarLauncher` and
`Start-Class: com.campusfix.CampusfixBackendApplication`. On 13 Dec the JAR was built from
`main` with all tests passing, started with `java -jar`, answered `GET /api/health` with
`{"status":"UP"}`, and accepted a login from the seeded admin. It is tested on a second
computer before the `v1.0.0` tag (result: _to be filled in at release_).
