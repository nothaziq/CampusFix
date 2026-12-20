# CampusFix
[![Backend CI](https://github.com/nothaziq/CampusFix/actions/workflows/build.yml/badge.svg)](https://github.com/nothaziq/CampusFix/actions/workflows/build.yml)
[![Android CI](https://github.com/nothaziq/CampusFix/actions/workflows/android.yml/badge.svg)](https://github.com/nothaziq/CampusFix/actions/workflows/android.yml)

AI-assisted campus issue reporting and management. Students report problems
(broken light, leaking tap, dead Wi-Fi) with a location and an optional photo.
The ticket is analysed by AI, routed to the right department and staff member,
resolved, and confirmed by the student. One Android app serves three roles
(Student, Staff, Admin) and a Java Spring Boot backend sits behind it.

Current version: **1.0.0**. See `CHANGELOG.md` and `docs/release-notes.md`.

## Features

- Register and log in with JWT and three roles (Student, Staff, Admin).
- Report an issue with a location and an optional photo. The ticket is saved first and
  analysed in the background.
- AI triage (Gemini, or a rule-based mock) suggests a category, a priority and a summary.
  With confidence of 0.70 or more the ticket is routed to the least-loaded staff member of
  the department. Otherwise it goes to the admin review queue.
- Staff start work and resolve a ticket with a note and an optional photo. The student
  confirms with a rating or reopens. A resolved ticket closes by itself after 72 hours.
- Admin review queue, staff management and analytics with a CSV export.
- Push notifications through FCM, and light and dark mode.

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
- `automation/` Playwright API tests and the load-test scripts.
- `docs/` design notes, test plan, patterns and reports (see "Documentation" below).

## Requirements

- JDK 25 on every machine.
- Android Studio (open `android/`) and IntelliJ IDEA Community (open `backend/`).

## Quick start

### 1. Start the backend

```powershell
cd backend
$env:ADMIN_PASSWORD = "<first admin password, 8 or more characters>"
$env:JWT_SECRET = "<at least 32 characters>"
.\mvnw.cmd spring-boot:run
```

Or build and run the executable JAR:

```powershell
cd backend
.\mvnw.cmd clean package
java -jar target\campusfix-backend-1.0.0.jar
```

Set the same variables before `java -jar`. Then open `http://localhost:8080/api/health`: it
answers `UP`.

| Variable | Default | Meaning |
|---|---|---|
| `ADMIN_PASSWORD` | none | Password of the admin account created at start-up |
| `ADMIN_EMAIL` | `admin@example.edu` | Email of the admin account |
| `JWT_SECRET` | random for each run | Signs login tokens. At least 32 characters. If it is not set, everyone must log in again after a restart. |
| `GEMINI_API_KEY` | empty | Empty uses the rule-based mock AI. Set it to use Gemini. |
| `FCM_CREDENTIALS_FILE` | empty | Firebase service-account JSON. Empty means notifications are only logged and stored. |
| `CAMPUSFIX_DATA_DIR` | `data` | Folder for exported files |

By default the backend uses an in-memory H2 database. See "Database setup" for MySQL.

### 2. Run the Android app

Open `android/` in Android Studio and run it on the emulator, or on a phone as described in
"Pointing the app at your laptop" below. To install the release build, see "Install the
Android app (APK)" at the end.

### 3. Sign in

- Admin: `admin@example.edu` with the password set in `ADMIN_PASSWORD`.
- Staff: created by the admin on the **Users** screen.
- Student: registered on the app's **Register** screen with an `@example.edu` email.

A short guide for each role is in `docs/user-guide.md`.

## Running the tests

```powershell
cd backend
.\mvnw.cmd verify
```

This runs the JUnit tests, the JaCoCo coverage check and the static analysis. The coverage
report is summarised in `docs/coverage/`.

```powershell
cd android
.\gradlew.bat testDebugUnitTest
```

The API tests in `automation/` need the backend running:

```powershell
cd automation
npm install
npx playwright test
```

## Documentation

| File | Contents |
|---|---|
| `CHANGELOG.md` | What changed in each version |
| `docs/release-notes.md` | Features, fixed defects, known issues and run instructions |
| `docs/user-guide.md` | One-page guide for students, staff and admins |
| `docs/api-contract.md` | The REST API |
| `docs/decisions.md` | Design decisions and why they were made |
| `docs/patterns.md` | Design patterns used and the problem each one solves |
| `docs/specifications.md` | Preconditions, postconditions and invariants |
| `docs/error-handling.md` | Exceptions, error codes and logging |
| `docs/concurrency.md` | The AI worker and the auto-close job, and how races are avoided |
| `docs/test-plan.md` | Test approach, test-first pairs and manual test cases |
| `docs/defects.md` | Defect log with severity and status |
| `docs/coverage/` | JaCoCo coverage report |
| `docs/refactoring-report.md` | Code smells, refactorings and the before and after numbers |
| `docs/quality/` | Checkstyle, PMD and SpotBugs reports before and after refactoring |
| `docs/ai-accuracy.md` | AI accuracy on 50 labelled reports |
| `docs/report/` | Report sections for the SCD final report |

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

The backend keeps its exported files under one data folder, set with `CAMPUSFIX_DATA_DIR`
(default: `data`, next to where the backend is started; it is git-ignored).

| Folder | Contents | Format |
|---|---|---|
| `data/exports/` | Analytics CSV exports | CSV text file, one `analytics-<date>-<time>.csv` per export |

Tickets, comments, notifications and photos are stored in the database, so they survive a
restart when the `mysql` profile is used.

Photos are never public. The photo bytes are stored in the database, in their own table
(`AttachmentData`), and the attachment record keeps the file name, type and kind (`REPORT`
or `RESOLUTION`). The app downloads a photo with `GET /api/attachments/{id}` and its bearer
token, and only the reporter, the assigned staff member and admins are allowed to see it.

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

## HTTPS for local development

The backend can serve HTTPS on port 8443 with the `https` profile. It is off by default, so
normal HTTP on port 8080 keeps working. The keystore and its password are never committed:
`*.p12` is git-ignored and the password lives in an environment variable.

1. Create a local keystore in the `backend` folder (PowerShell). Use the `keytool` that comes
   with your JDK; if PowerShell cannot find it, call it with its full path using `&`.

   ```powershell
   cd backend
   $env:HTTPS_KEYSTORE_PASSWORD = "<choose a password, 6 or more characters>"
   keytool -genkeypair -alias campusfix -keyalg RSA -keysize 2048 -validity 365 -storetype PKCS12 -keystore campusfix-dev.p12 -storepass $env:HTTPS_KEYSTORE_PASSWORD -dname "CN=localhost" -ext "SAN=dns:localhost,ip:127.0.0.1,ip:10.0.2.2"
   ```

2. Start the backend with the profile, in the same window:

   ```powershell
   $env:SPRING_PROFILES_ACTIVE = "https"
   .\mvnw.cmd spring-boot:run
   ```

   To keep using MySQL, set the profile to `"mysql,https"` and set `DB_PASSWORD` as usual.

3. Check it from a second window:

   ```powershell
   curl.exe -k https://localhost:8443/api/health
   ```

   The answer is `{"status":"UP"}`. The `-k` flag is needed because the certificate is
   self-signed.

| Variable | Default | Meaning |
|---|---|---|
| `HTTPS_KEYSTORE_PASSWORD` | none | Password of the keystore. Required by the `https` profile. Never commit it. |
| `HTTPS_KEYSTORE` | `file:./campusfix-dev.p12` | Location of the keystore |

### Android debug builds

Debug builds trust the development certificate through
`android/app/src/debug/res/xml/network_security_config.xml`. Release builds do not include it.
The app still uses HTTP on port 8080 until `BASE_URL` in `ApiClient.java` is changed to
`https://...:8443/`.

The certificate in `android/app/src/debug/res/raw/campusfix_dev.pem` belongs to one
keystore. If you create your own keystore, export its public certificate over that file
and do not commit the change:

```powershell
keytool -exportcert -rfc -alias campusfix -keystore backend\campusfix-dev.p12 -storepass $env:HTTPS_KEYSTORE_PASSWORD -file android\app\src\debug\res\raw\campusfix_dev.pem
```

To test from a real phone over USB, forward the port and use `localhost` in `BASE_URL`:

```powershell
adb reverse tcp:8443 tcp:8443
```

#### Pointing the app at your laptop

The backend address is set at build time. The default, `http://10.0.2.2:8080/`, works in the
emulator. For a real phone over USB (after `adb reverse tcp:8080 tcp:8080`), create the file
`%USERPROFILE%\.gradle\gradle.properties` with one line:

```
campusfix.baseUrl=http://localhost:8080/
```

Use `https://localhost:8443/` for the HTTPS profile. This file lives outside the repository, so
it is never committed. Rebuild the app after changing it.

`adb` is in `%LOCALAPPDATA%\Android\Sdk\platform-tools` and is not on the PATH by default.

## Install the Android app (APK)

The release APK is attached to the GitHub Release as `campusfix-v1.0.0.apk`. It needs Android 8.0 (API 26) or newer.

1. Start the backend (see "Quick start" above) and check that `http://<laptop-ip>:8080/api/health` answers with `UP` from the phone's browser.
2. Put the phone on the same Wi-Fi network as the laptop that runs the backend.
3. Copy `campusfix-v1.0.0.apk` to the phone and open it. If Android asks, allow installing apps from that source.
4. Tap **Install**, then **Open**, and sign in (accounts are listed under "Sign in" above).

The APK has the backend address built in. The Android emulator reaches the laptop at `10.0.2.2`. For a real phone, build with the laptop's address:

    .\gradlew.bat assembleRelease "-Pcampusfix.baseUrl=http://<laptop-ip>:8080/"

Never commit the signing key or its password.