# CampusFix
[![Backend CI](https://github.com/nothaziq/CampusFix/actions/workflows/build.yml/badge.svg)](https://github.com/nothaziq/CampusFix/actions/workflows/build.yml)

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

## Dark mode rules (Android)

Dark mode follows the system setting. Colours switch automatically because every colour
has a light value in `res/values/colors.xml` and a dark value in `res/values-night/colors.xml`.

- Never write a hex colour in a layout, style or drawable. Use theme attributes only,
  for example `?attr/colorSurface`, `?attr/colorOnSurface` or `?attr/colorOutlineVariant`.
- Do not reference `@color/cf_...` directly from a layout. Go through the theme attribute.
- Success and warning colours are custom attributes: `colorSuccessContainer`,
  `colorOnSuccessContainer`, `colorWarningContainer` and `colorOnWarningContainer`.
- Use the shared styles: `Widget.CampusFix.Card` and `Widget.CampusFix.StatusBadge.*`
  (`Neutral`, `Info`, `Success`, `Warning`, `Error`).
- Use the spacing and radius values in `res/values/dimens.xml` instead of raw numbers.
- Every Android pull request shows one screenshot in light mode and one in dark mode.

## Data folder and file formats

The backend keeps its files under one data folder, set with `CAMPUSFIX_DATA_DIR`
(default: `data`, next to where the backend is started; it is git-ignored).

| Folder | Contents | Format |
|---|---|---|
| `data/attachments/` | Photos sent with a report | One JPEG or PNG file per photo, named with a random UUID (for example `3f2a...c9.jpg`). Only JPEG and PNG, at most 5 MB. |
| `data/exports/` | Analytics CSV exports | CSV text file, one `analytics-<date>-<time>.csv` per export |

Photos are never public. The database stores only the file name, type and kind
(`REPORT` or `RESOLUTION`). The app downloads a photo with
`GET /api/attachments/{id}` and its bearer token, and only the reporter, the
assigned staff member and admins are allowed to see it.

## Database setup

By default the backend uses an in-memory H2 database. It needs no setup, and it forgets
all data (including accounts) every time the backend stops. The tests always use H2.

For persistent data, use the `mysql` profile with MySQL 8 or newer.

1. Install MySQL Server and create the database and a dedicated user (not root):

   ```sql
   CREATE DATABASE campusfix CHARACTER SET utf8mb4;
   CREATE USER 'campusfix'@'localhost' IDENTIFIED BY '<choose-a-password>';
   GRANT ALL PRIVILEGES ON campusfix.* TO 'campusfix'@'localhost';
   ```

2. Set the environment variables in the window that starts the backend (PowerShell):

   ```powershell
   $env:SPRING_PROFILES_ACTIVE = "mysql"
   $env:DB_PASSWORD = "<the password from step 1>"
   $env:ADMIN_PASSWORD = "<first admin password, 8 or more characters>"
   cd backend
   .\mvnw.cmd spring-boot:run
   ```

3. On the first start the backend creates its tables and the admin account. Data now
   survives restarts.

| Variable | Default | Meaning |
|---|---|---|
| `SPRING_PROFILES_ACTIVE` | none (H2) | Set to `mysql` to use MySQL |
| `DB_URL` | `jdbc:mysql://localhost:3306/campusfix` | Database address |
| `DB_USER` | `campusfix` | Database user |
| `DB_PASSWORD` | empty | Database password. Never commit it. |

The password and the other secrets only ever live in environment variables, never in
the repository.

More sections (setup, run, build badge) are added as the project grows.