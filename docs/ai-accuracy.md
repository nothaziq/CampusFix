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
  `GEMINI_MODEL` and `GEMINI_PAUSE_MS`), so CI skips it. Mismatches and unanswered reports
  are written to the log.

## Results

| Gateway | Date | Correct | Accuracy | Target met |
|---|---|---|---|---|
| `MockAIServiceGateway` (rule-based) | 12 Dec 2026 | 50 of 50 | 100.0% | Yes |
| `GeminiAIServiceGateway`, model `gemini-3.1-flash-lite` | 13 Dec 2026 | 50 of 50 | 100.0% | Yes |

### How to read the mock result

The mock's keyword lists were written after the sample reports existed (11 Dec, about five
hours later), so its words match these 50 reports closely. Its 100% shows that the check,
the loading and the scoring work end to end, but it overstates how the mock would do on new
reports. It is not evidence for the 80% objective.

### How to read the Gemini result

The Gemini run is the real measure, because Gemini has never seen these reports. It put all
50 in the labelled category, with every call answered (no time-outs and no rate-limit
retries), so the 80% objective is met.

Two limits keep this honest:

- The 50 reports were written by the team, so each one describes a single, clear problem.
  Real student reports are often vaguer or mix two problems, and accuracy on them will be
  lower. That is why routing also requires a confidence of 0.70 (below).
- This is one run on 13 Dec 2026. Gemini is not deterministic, so a repeat run can differ
  by a report or two.

The run asks Gemini once per report and pauses 4.5 seconds between calls to stay under the
free-tier rate limit (about 4 minutes for 50 reports). If Gemini still answers HTTP 429, the
run waits 30 seconds and asks again, up to 3 times; a report that never gets an answer counts
as wrong and is logged as "no answer".

## What happens below the target

Whatever the score, a ticket only gets routed automatically when the AI's confidence is at
least 0.70. Less confident answers send the ticket to an admin for review, so a wrong guess
costs an admin a click, not a wrongly routed ticket (see `AIAnalysisController`).
