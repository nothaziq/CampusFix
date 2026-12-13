# CampusFix 1.0.0 release notes

CampusFix is a campus issue reporting system: an Android app for students and staff, and a
Spring Boot backend that triages reports with Gemini, routes tickets to departments and
notifies users through FCM.

## What is in this release

- Student flow: register, sign in, report an issue with an optional photo, follow tickets,
  read the status timeline and the AI suggestion, comment, confirm and rate, or reopen.
- Admin: overview, assign a ticket to staff, and an analytics screen in the app. Staff start and resolve, admin reject, and the Reviews and Users tabs are available through the API only.
- Light and dark mode on every screen.

## Run instructions

Requirements: JDK 25, Android Studio, a phone with USB debugging, and `adb` on the PATH.

### 1. Start the backend

```powershell
cd backend
.\mvnw.cmd spring-boot:run
```

This uses the in-memory H2 database and the mock AI. All data, including accounts, is lost
when the backend stops, so register a new student after every restart. For persistent data
use the `mysql` profile (see the README, "Database setup").

### 2. Point the phone at the laptop

```powershell
adb reverse tcp:8080 tcp:8080
```

Create `%USERPROFILE%\.gradle\gradle.properties` with one line, then rebuild the app:

```
campusfix.baseUrl=http://localhost:8080/
```

### 3. Build and install the app

```powershell
cd android
.\gradlew.bat :app:assembleDebug
adb install -r app\build\outputs\apk\debug\app-debug.apk
```

### 4. Walk through the student flow

1. Register a student with an `@example.edu` email and a password of 8 or more characters.
2. Sign in and tap Report an Issue. Fill in the title, description, building, floor and room.
3. Submit. The ticket appears on Home and in My Tickets.
4. Open the ticket to see the status timeline and the AI suggestion.

## Known limitations

- Submitting a report takes 8 interactions on a phone, not 4 (six required fields).
- Admin and staff home screens have no logout button.
- The admin Reviews and Users tabs do nothing, and staff start and resolve and admin reject are API-only.

See `docs/defects.md` for the full list (D-06, D-08, D-12, D-14 to D-18 at the time of writing).