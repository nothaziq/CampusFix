# CampusFix

AI-assisted campus issue reporting and management. Students report problems
(broken light, leaking tap, dead Wi-Fi) with a location and an optional photo.
The ticket is analysed by AI, routed to the right department and staff member,
resolved, and confirmed by the student. One Android app serves three roles
(Student, Staff, Admin) and a Java Spring Boot backend sits behind it.

## Courses

This one project is graded by two courses.

| Course | Instructor | Covers |
|---|---|---|
| Mobile Application Development (MAD) | Miss Iqra Riaz | Android app (`android/`) |
| Software Construction and Development (SCD, SE 321) | SCD instructor | Spring Boot backend (`backend/`) |

## Team

| Member | Courses |
|---|---|
| Muhammad Haziq Shahid | MAD and SCD |
| Hareem Shakeel | MAD and SCD |
| Muhammad Shozab | SCD |
| Asif Khattak | MAD |

## Repository layout

- `android/` Android Studio project (Java, XML, MVVM). Open this folder, not the repo root.
- `backend/` Spring Boot backend (Java 25, Maven).
- `docs/` design notes, test plan, patterns and reports.

## Requirements

- JDK 25 on every machine.
- Android Studio (open `android/`) and IntelliJ IDEA Community (open `backend/`).

## Rules

- Never commit secrets (Gemini key, `google-services.json`, `local.properties`).
- No direct pushes to `main`. Use branches and pull requests (merge commit, not squash).
- Commit prefixes: `feat:`, `fix:`, `test:`, `refactor:`, `docs:`.

More sections (setup, run, dark mode rules, build badge) are added as the project grows.