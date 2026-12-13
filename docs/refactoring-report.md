# Refactoring report

Phase C of the SCD phase document: find code smells with static analysis, remove them one
refactoring per commit with all tests green before and after, and show the effect in numbers.
This report covers the Spring Boot backend.

## Process

1. **Before:** after the feature work of 12 Dec, Checkstyle, PMD (with CPD) and SpotBugs were
   added to the Maven build (`feature/static-analysis`) and their reports were saved in
   `docs/quality/before/`.
2. **Refactor:** each member refactored their own classes on a `refactor/` branch. Every
   commit holds one refactoring and uses the `refactor:` prefix. The full JUnit suite was run
   before each commit, and CI checked every branch before it was merged.
3. **After:** the same tools were run again on the merged code and the reports were saved in
   `docs/quality/after/`. Both summaries come from the same script,
   `docs/quality/summarize.py`, so the numbers are measured the same way.

Behaviour did not change: no test was edited by a refactoring commit, and the same tests pass
before and after (349 tests at the end, 1 skipped because it needs a Gemini key).

## Metrics

| Metric | Before (12 Dec) | After (13 Dec) | Change |
|---|---|---|---|
| Checkstyle warnings | 28 | 13 | -15 |
| PMD violations | 43 | 43 | 0 |
| SpotBugs findings | 40 | 40 | 0 |
| Duplicated blocks (CPD, 50 tokens) | 1 (10 lines) | 0 | -1 |
| Longest method | `AuthController.login`, 28 lines | `Ticket.changeStatus` and `AuthController.login`, 28 lines | same |
| `TicketController.toDetail` | 27 lines | 21 lines | -6 |
| Copies of the input checks (`requireText`, password length, email clean-up) | 3 classes each | 1 class (`InputRules`), plus `TicketController.requireText` | -2 copies |
| Places that map a category to a department | `RoutingController` (a map) | `Category` itself | moved |
| Line coverage, core logic | 87.8% | 89.2% | +1.4 points |
| Tests | 246 | 349 | +103 |

How to read the table:

- The before reports were taken on 12 Dec and the after reports on 13 Dec. Between the two,
  features still landed (photo upload checks, the AI worker, the auto-close job), so the code
  measured after is larger. That is why the test count rose and why the PMD and SpotBugs
  totals did not fall even though no refactoring added a finding.
- **PMD and SpotBugs stayed the same** because the refactorings targeted the smells the
  phase document names, not these rule families. The remaining findings are listed below,
  with the reason they were left.
- `Ticket.changeStatus` grew from 24 to 28 lines between the two dates because recording the
  status history and the pending events were added to it as features. It is now the longest
  method and the first candidate for the next refactoring.

## Smells removed

Eleven `refactor:` commits, grouped by the smell they remove. Three smells are described in
full below; the table lists all of them.

| # | Smell | Where | Technique | Commit | Author |
|---|---|---|---|---|---|
| 1 | Duplicated code | `AdminController`, `AuthController`, `AdminSeeder` | Extract class | `refactor: extract duplicated input checks into one helper` | Shozab |
| 2 | Feature envy / data in the wrong class | `RoutingController` | Move field and method | `refactor: move department lookup into Category` | Shozab |
| 3 | Complicated stream (two passes) | `AnalyticsCalculator` | Replace the second pass with a downstream collector | `refactor: round department averages inside the grouping collector` | Shozab |
| 4 | Duplicated code | `TicketController`, `AttachmentController` | Extract class | `refactor: move the ticket visibility rule into one class` | Haziq |
| 5 | Duplicated code | `TicketController` (4 copies) | Extract method | `refactor: extract findTicket from the repeated lookup` | Haziq |
| 6 | Long method | `TicketController.submitTicket` | Extract method | `refactor: extract validation from submitTicket` | Haziq |
| 7 | Long method | `TicketController.toDetail` | Extract method | `refactor: split toDetail into smaller mappers` | Haziq |
| 8 | Magic strings, long lines | `TicketController` | Replace literal with named constant | `refactor: name the long access messages as constants` | Haziq |
| 9 | Complicated conditional | `Comment.isVisibleTo` | Consolidate conditional expression | `refactor: simplify comment visibility check` | Hareem |
| 10 | Magic numbers | `UploadValidator` | Replace magic number with named constant | `refactor: replace magic numbers in photo size limits with constants` | Hareem |
| 11 | Long method | `TicketApi.create` | Extract method | `refactor: extract file type check from the upload endpoint` | Hareem |

### Smell 1: duplicated input checks (Extract class)

**Problem.** Three classes that create accounts each had their own copy of the same rules:
a `requireText` method, a `MIN_PASSWORD_LENGTH = 8` constant with its check, and the same
email clean-up. Changing the password rule meant finding and editing all three, and a missed
copy would make staff, students and the seeded admin follow different rules.

Before, in `AdminController.createStaff` (and the same in `AuthController.register`):

```java
private static final int MIN_PASSWORD_LENGTH = 8;
...
String email = request.email() == null ? "" : request.email().trim().toLowerCase(Locale.ROOT);
requireText("email", email, "Email is required");
if (request.password() == null || request.password().length() < MIN_PASSWORD_LENGTH) {
    throw new ValidationException("password",
            "Use at least " + MIN_PASSWORD_LENGTH + " characters");
}
...
private static void requireText(String field, String value, String message) { ... }
```

After: the rules live once in the new class `InputRules`, and each caller states what it needs.

```java
String email = InputRules.normalizeEmail(request.email());
InputRules.requireText("email", email, "Email is required");
InputRules.requirePassword(request.password());
```

**Effect.** 40 lines removed and 14 added across the three callers; the password rule has
one definition, `InputRules.MIN_PASSWORD_LENGTH`, which `AdminSeeder` also uses in its
warning. `TicketController` keeps its own `requireText` for now, because Haziq was refactoring
that class at the same time.

### Smell 2: department lookup in the wrong class (Move field and method)

**Problem.** Which department handles a category is a fact about the category, but it was
kept in a map inside `RoutingController`. `AdminController` therefore had to ask the routing
class for the list of departments (`RoutingController.departmentNames()`), so a class about
users depended on the routing class for data that had nothing to do with routing.

Before, in `RoutingController`:

```java
private static final Map<Category, String> DEPARTMENT_NAMES = new EnumMap<>(Category.class);
static {
    DEPARTMENT_NAMES.put(Category.ELECTRICAL, "Electrical");
    ... six entries ...
}
public Optional<Department> findDepartment(Category category, List<Department> departments) {
    String name = DEPARTMENT_NAMES.get(category);
    if (name == null) {
        return Optional.empty();
    }
    return departments.stream().filter(d -> name.equalsIgnoreCase(d.getName())).findFirst();
}
```

After: each enum constant carries its department, and both callers ask `Category`.

```java
public enum Category {
    ELECTRICAL("Electrical"), PLUMBING("Plumbing"), NETWORK_IT("IT"), HVAC("HVAC"),
    FURNITURE("Furniture"), CLEANING("Cleaning"), SECURITY(null), OTHER(null);
    ...
    public Optional<String> departmentName() { return Optional.ofNullable(departmentName); }
}

public Optional<Department> findDepartment(Category category, List<Department> departments) {
    return category.departmentName()
            .flatMap(name -> departments.stream()
                    .filter(d -> name.equalsIgnoreCase(d.getName()))
                    .findFirst());
}
```

**Effect.** The static map, its initialiser and four imports left `RoutingController`;
`AdminController` no longer depends on `RoutingController`. A new category now cannot be added
without deciding its department, because the compiler asks for the constructor argument.

### Smell 3: a second stream pass only to round (Downstream collector)

**Problem.** `AnalyticsCalculator.averageResolutionHoursByDepartment` grouped the tickets
into a map of averages and then streamed that map again, rebuilding it only to round each
value. Two passes and a merge function that can never run made a simple rule hard to read.

Before:

```java
.collect(Collectors.groupingBy(ticket -> departmentOf(ticket).getName(), TreeMap::new,
        Collectors.averagingDouble(AnalyticsCalculator::resolutionHours)))
.entrySet().stream()
.collect(Collectors.toMap(Map.Entry::getKey, entry -> round(entry.getValue()),
        (first, second) -> first, TreeMap::new));
```

After: one pass, rounding as each group finishes.

```java
.collect(Collectors.groupingBy(ticket -> departmentOf(ticket).getName(), TreeMap::new,
        Collectors.collectingAndThen(
                Collectors.averagingDouble(AnalyticsCalculator::resolutionHours),
                AnalyticsCalculator::round)));
```

**Effect.** One stream pass instead of two, and no unused merge function. The 11 tests in
`AnalyticsCalculatorTest`, including the rounding and sorting edge cases, pass unchanged.

## Findings left on purpose

| Tool | Finding | Count | Why it was left |
|---|---|---|---|
| PMD | `GuardLogStatement` | 29 | SLF4J `{}` placeholders already avoid building the message when the level is off; an `isDebugEnabled()` guard on every log line would add noise for no gain |
| PMD | `UncommentedEmptyConstructor` | 12 | The protected no-argument constructors JPA needs on every entity |
| SpotBugs | `EI_EXPOSE_REP`, `EI_EXPOSE_REP2` | 27 | DTO records and entities that hold lists and maps. Entities already return unmodifiable views; the DTOs are short-lived reply objects built per request |
| SpotBugs | `CT_CONSTRUCTOR_THROW` | 6 | Constructors that check their arguments (preconditions) and throw, which is intended |
| SpotBugs | `IS2_INCONSISTENT_SYNC` | 4 | `Ticket` fields read by unsynchronised getters; the status, which is what threads race on, is synchronised (see `docs/concurrency.md`) |
| Checkstyle | `ParameterNumber` | 3 | `TicketApi.create` (one parameter per form field), `TicketAiWorker` and `Student` constructors (dependencies and fields) |

## Next steps

- `Ticket.changeStatus` (28 lines): extract the precondition checks into a private method.
- `AuthController.login` (28 lines): extract the lockout bookkeeping.
- `TicketController.requireText`: switch to `InputRules.requireText` and delete the last copy.
- `TicketApi.create`: introduce a parameter object for the form fields.
