# CampusFix 1.0.0 release notes

Release date: 20 December 2026.

CampusFix is a campus issue reporting system: an Android app for students, staff and admins,
and a Spring Boot backend that triages reports with Gemini, routes tickets to departments
and notifies users through FCM.

## What is in this release

- **Student:** register, sign in, report an issue with a location and an optional photo,
  follow tickets with a status filter, read the status timeline and the AI suggestion,
  comment, confirm and rate a fix, or reopen the ticket.
- **Staff:** see the assigned queue, start work and resolve a ticket with a required note
  and an optional photo.
- **Admin:** overview, review queue (assign a ticket to staff or reject it with a reason),
  Users (add and deactivate staff) and Analytics. The CSV export is available through the
  API.
- **AI triage and routing:** the ticket is saved first and analysed in the background. With
  confidence of 0.70 or more it goes to the least-loaded staff member of the department,
  otherwise to admin review. A resolved ticket closes by itself after 72 hours.
- **Push notifications** through FCM, and light and dark mode on every screen.

The full list is in `CHANGELOG.md`. A short guide for each role is in `docs/user-guide.md`.

## Fixed in this release

Defects D-01 to D-29 were logged in `docs/defects.md`. All are fixed except D-12 (see below).
The most important fixes:

- Security: no public fallback secret for JWT (D-21), tokens of unknown or deactivated users
  are refused (D-22), and a shared phone no longer receives push for logged-out accounts
  (D-24).
- Text longer than its column returns 400 instead of 500 (D-19). The fifth failed login
  reports a locked account (D-20).
- The admin ticket list and analytics are faster under load (D-23).
- Comments work (D-05, D-11), the app returns to Login when the session expires (D-10), and
  keyboard and scrolling work on every form.
- Admin and staff screens have a logout button (D-14). The admin Review, Users and Analytics
  tabs and the staff and admin ticket actions work in the app (D-15, D-18).

## Known issues

- **D-12:** submitting a report takes 8 interactions on a phone, not the 4 in the proposal,
  because the form has six required fields.
- The CSV export is available through the API only; the app has no export button.
- The default H2 database is in memory: accounts and tickets are lost when the backend
  stops. Use the `mysql` profile for persistent data.
- Duplicate detection is not built. `AIAnalysis.duplicateOfId` is always empty.
- Not included: GPS check-in, offline mode, Urdu and English, "me too" upvotes and a
  department management screen.
- HTTPS is an optional profile (port 8443). The default is HTTP on port 8080.

## Run instructions

Requirements: JDK 25, Android Studio and a phone with USB debugging. `adb` is in
`%LOCALAPPDATA%\Android\Sdk\platform-tools`; it is not on the PATH by default.

### 1. Start the backend

Run it from source:

```powershell
cd backend
$env:ADMIN_PASSWORD="<8 or more characters>"
$env:JWT_SECRET="<at least 32 characters>"
.\mvnw.cmd spring-boot:run
```

Or run the executable JAR:

```powershell
cd backend
.\mvnw.cmd clean package
java -jar target\campusfix-backend-1.0.0.jar
```

Set the same two variables before `java -jar`. The admin email is `admin@example.edu` unless
you set `ADMIN_EMAIL`.

`JWT_SECRET` signs the login tokens. If you leave it out, the backend uses a random secret
for that run, so everyone has to log in again after a restart. If you set it, it must be at
least 32 characters long, otherwise the backend stops with an error.

By default the backend uses the in-memory H2 database and the mock AI. Set `GEMINI_API_KEY`
to use Gemini, or `SPRING_PROFILES_ACTIVE=mysql` for MySQL (see the README, "Database
setup"). Check that `http://localhost:8080/api/health` answers `UP`.

### 2. Point the phone at the laptop

```powershell
& "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" reverse tcp:8080 tcp:8080
```

Create `%USERPROFILE%\.gradle\gradle.properties` with one line, then rebuild the app:

```
campusfix.baseUrl=http://localhost:8080/
```

### 3. Build and install the app

```powershell
cd android
.\gradlew.bat :app:assembleDebug
& "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" install -r app\build\outputs\apk\debug\app-debug.apk
```

If the phone shows twice in `adb devices` (Wi-Fi and USB), add `-s <serial>` to the command.
The release APK `campusfix-v1.0.0.apk` is attached to the GitHub Release.

### 4. Walk through the student flow

1. Register a student with an `@example.edu` email and a password of 8 or more characters.
2. Sign in and tap Report an Issue. Fill in the title, description, building, floor and room.
3. Submit. The ticket appears on Home and in My Tickets.
4. Open the ticket to see the status timeline and the AI suggestion.

## Checks run before release

- Backend: `.\mvnw.cmd verify` runs the JUnit tests, JaCoCo and the static analysis
  (details in `docs/test-plan.md` and `docs/coverage/`).
- Line coverage on core logic: 91.4% (target 70%).
- AI accuracy on 50 labelled reports: 50 of 50 (`docs/ai-accuracy.md`).