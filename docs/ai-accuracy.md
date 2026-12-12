# AI accuracy check

Objective from the approved proposal: the AI's category agrees with a human label on **80%
or more of 50 sample reports**.

## Method

- **Sample:** 50 reports written as students would type them, each labelled by a person with
  the correct category: `backend/src/test/resources/ai/sample-reports.csv`. All 8 categories
  appear (Electrical 8, Plumbing 8, Network/IT 8, HVAC 6, Furniture 6, Cleaning 6, Security 5,
  Other 3).
- **What the AI sees:** only the title and the description. The label and the student's
  category hint are not passed in, so the score measures the text analysis alone. In the
  real app the student's hint is also passed in and can only help.
- **Scoring:** `AIAccuracyChecker.check` counts the reports where the predicted category
  equals the label. The target is met at exactly 80% or more.
- **How to run:** from `backend/`, `.\mvnw.cmd test -Dtest=AIAccuracyRunTest`. The mock run
  always happens. The Gemini run happens only when `GEMINI_API_KEY` is set (and optionally
  `GEMINI_MODEL`), so CI skips it. Mismatches are written to the log.

## Results

| Gateway | Date | Correct | Accuracy | Target met |
|---|---|---|---|---|
| `MockAIServiceGateway` (rule-based) | 12 Dec 2026 | 50 of 50 | 100.0% | Yes |
| `GeminiAIServiceGateway` | not run yet | | | |

### How to read the mock result

The mock's keyword lists were written after the sample reports existed (11 Dec, about five
hours later), so its words match these 50 reports closely. Its 100% shows that the check,
the loading and the scoring work end to end, but it overstates how the mock would do on new
reports. It is not evidence for the 80% objective.

The Gemini run is the real measure, because Gemini has never seen these reports. Record it
here with the model name once it has been run with a key.

## What happens below the target

Whatever the score, a ticket only gets routed automatically when the AI's confidence is at
least 0.70. Less confident answers send the ticket to an admin for review, so a wrong guess
costs an admin a click, not a wrongly routed ticket (see `AIAnalysisController`).
