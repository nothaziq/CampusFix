# CampusFix
[![Backend CI](https://github.com/nothaziq/CampusFix/actions/workflows/build.yml/badge.svg)](https://github.com/nothaziq/CampusFix/actions/workflows/build.yml)
[![Android CI](https://github.com/nothaziq/CampusFix/actions/workflows/android.yml/badge.svg)](https://github.com/nothaziq/CampusFix/actions/workflows/android.yml)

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

More sections (setup, run, build badge) are added as the project grows.
## Install the Android app (APK)

The release APK is attached to the GitHub Release as `campusfix-v1.0.0.apk`. It needs Android 8.0 (API 26) or newer.

1. Start the backend (see the backend run instructions above) and check that `http://<laptop-ip>:8080/api/health` answers with `UP` from the phone's browser.
2. Put the phone on the same Wi-Fi network as the laptop that runs the backend.
3. Copy `campusfix-v1.0.0.apk` to the phone and open it. If Android asks, allow installing apps from that source.
4. Tap **Install**, then **Open**, and sign in.

Sign-in accounts:

- Admin: `admin@example.edu` with the password set in `ADMIN_PASSWORD` when the backend was started.
- Staff: created by the admin on the **Users** screen.
- Student: registered on the app's **Register** screen with an `@example.edu` email.

The APK has the backend address built in. The Android emulator reaches the laptop at `10.0.2.2`. For a real phone, build with the laptop's address:

    .\gradlew.bat assembleRelease "-Pcampusfix.baseUrl=http://<laptop-ip>:8080/"

Never commit the signing key or its password.