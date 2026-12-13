# Test coverage (JaCoCo)

Measured on 13 Dec 2026 on `main` plus `test/admin-controller-coverage`, with
`.\mvnw.cmd clean verify` in `backend/` (360 tests, 1 skipped because it needs a Gemini key).
JaCoCo 0.8.14 writes the full report to `backend/target/site/jacoco/index.html`; the
screenshots in this folder show it.

## Result against the target

The SCD target is **70% or more line coverage on core logic**. Core logic is the business
code: the packages `control`, `entity`, `scheduler`, `event`, `gateway`, `ai` and `factory`.

| Scope | Line coverage | Branch coverage |
|---|---|---|
| **Core logic** | **91.4%** (1123 of 1229 lines) | 80.1% |
| All backend code | 89.0% (1329 of 1493 lines) | 79.8% |

The target is met.

## Per package

| Package | Line coverage | Branch coverage |
|---|---|---|
| `(root: main class)` | 33.3% | no branches |
| `ai` (core) | 92.0% | 64.3% |
| `api` | 63.5% | 70.0% |
| `config` | 84.1% | 75.0% |
| `control` (core) | 96.6% | 83.9% |
| `dto` | 84.6% | no branches |
| `entity` (core) | 92.2% | 84.3% |
| `event` (core) | 88.0% | 100.0% |
| `exception` | 100.0% | no branches |
| `factory` (core) | 100.0% | 100.0% |
| `gateway` (core) | 75.9% | 68.8% |
| `scheduler` (core) | 94.1% | 93.8% |
| `security` | 100.0% | 83.3% |

## Gaps that are left on purpose

- `gateway.HttpGeminiTransport` and `gateway.FirebasePushClient` (0%): they only send HTTP
  requests to Gemini and Firebase. Unit tests replace them with fakes (`GeminiTransport`,
  `PushClient`), so the code around them is fully tested. The Gemini transport was run for
  real in the AI accuracy check (`docs/ai-accuracy.md`).
- `api` (thin REST classes, about 64%): they only pass requests to the control classes, which
  carry the logic and are tested directly. The error handler is tested on its own.
- The root package is only `CampusfixBackendApplication.main`, which starts Spring.

## History

| Date | Core line coverage | Tests | Note |
|---|---|---|---|
| 12 Dec | 87.8% | 246 | Before the refactoring (`docs/quality/before/`) |
| 13 Dec | 89.2% | 349 | After the refactoring (`docs/quality/after/`) |
| 13 Dec | 91.4% | 360 | Tests added for the uncovered paths in `AdminController` (69.6% to 98.9%) |
