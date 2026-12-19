# CampusFix backend

Spring Boot backend (Java 25, Maven).

## Run

From `backend/` (Windows PowerShell):

```
$env:JAVA_HOME = "<path to JDK 25>"
$env:ADMIN_PASSWORD = "<choose a password, 8+ characters>"
.\mvnw.cmd spring-boot:run
```

The API then answers on `http://localhost:8080`, for example `GET /api/health`.

## Configuration

Set these as environment variables. Never commit their values.

| Variable | Default | Purpose |
|---|---|---|
| `ADMIN_EMAIL` | `admin@example.edu` | Email of the admin account created at start-up |
| `ADMIN_PASSWORD` | not set | Password of that admin. If it is not set, no admin is created and a warning is logged |
| `JWT_SECRET` | none (a random value is generated at each start) | Key that signs login tokens, at least 32 bytes. Without it everyone must log in again after a restart, so set it for any real run |
| `FCM_CREDENTIALS_FILE` | not set | Path to the Firebase service-account JSON. Without it, push notifications are only logged |
| `CAMPUSFIX_DATA_DIR` | `data` | Folder for files the backend writes, such as analytics exports in `exports/` |

The admin is created only once: if an account with `ADMIN_EMAIL` already exists, start-up
leaves it alone. Admins then create staff accounts through `POST /api/admin/users`.

## Javadoc

Generate the API documentation from `backend/`:

```
.\mvnw.cmd javadoc:javadoc
```

Open `target/reports/apidocs/index.html`. Every public class and method of the backend has a
Javadoc comment. The generated HTML is not kept in git; a zipped copy is attached to each
GitHub Release.
