# CampusFix API contract (draft v1)

Auth, tickets, admin and notifications.
Any change to this file goes through a pull request that both the Android and backend authors review.

## Conventions

- Base path: `/api`. JSON in and out, except where marked multipart.
- Every endpoint except register and login needs the header `Authorization: Bearer <jwt>`.
- Identity always comes from the token, never from the request body or URL.
- Dates are ISO-8601 UTC strings, for example `2026-12-08T09:30:00Z`.
- Enum values are written exactly as in the backend: roles `STUDENT`, `STAFF`, `ADMIN`;
  statuses `REPORTED`, `UNDER_REVIEW`, `ASSIGNED`, `IN_PROGRESS`, `RESOLVED`, `CLOSED`,
  `REOPENED`, `REJECTED`; priorities `LOW`, `MEDIUM`, `HIGH`, `CRITICAL`; categories
  `ELECTRICAL`, `PLUMBING`, `NETWORK_IT`, `HVAC`, `FURNITURE`, `CLEANING`, `SECURITY`, `OTHER`.
- Tickets have a numeric `id` and a display id `displayId` such as `CF-1024`. The URL uses `id`.
- No pagination in v1.

### Error body (every 4xx)

```json
{
  "status": 409,
  "error": "INVALID_STATUS_TRANSITION",
  "message": "Ticket cannot move from ASSIGNED to RESOLVED",
  "fieldErrors": { "title": "Title is required" }
}
```
`fieldErrors` appears only on 400 and maps a field name to its message.

| Code | Meaning |
|---|---|
| 400 | Validation failed |
| 401 | Missing or bad token, or bad credentials |
| 403 | Authenticated but not allowed (wrong role or not your ticket) |
| 404 | Not found |
| 409 | Invalid status transition |

## Auth

### POST `/api/auth/register` (public)
Creates a Student account only.

Request:
```json
{
  "fullName": "Ayesha Khan",
  "email": "ayesha@example.edu",
  "password": "Str0ngPass",
  "studentId": "242001",
  "program": "BSSE",
  "semester": 5
}
```
Responses: `201` with `{ "userId": 12, "email": "ayesha@example.edu", "role": "STUDENT" }`;
`400` for validation, including an email that is not a university `@example.edu` address;
`409` is not used here, an email that already exists returns `400` with `fieldErrors.email`.

### POST `/api/auth/login` (public)
Request: `{ "email": "ayesha@example.edu", "password": "Str0ngPass" }`

`200`:
```json
{
  "token": "<jwt>",
  "expiresInSeconds": 86400,
  "userId": 12,
  "fullName": "Ayesha Khan",
  "role": "STUDENT"
}
```
`401` for bad credentials (`error: BAD_CREDENTIALS`) and for a locked account
(`error: ACCOUNT_LOCKED`, after 5 failures, for 15 minutes). Logout is client-side: delete the token.

## Tickets

### GET `/api/tickets?status=` (any role)
Student gets own tickets, staff gets assigned tickets, admin gets all. `status` is optional.

`200`: array of
```json
{
  "id": 1024,
  "displayId": "CF-1024",
  "title": "Leaking tap in Block A",
  "status": "ASSIGNED",
  "category": "PLUMBING",
  "priority": "MEDIUM",
  "location": { "building": "Block A", "floor": "2", "room": "204" },
  "createdAt": "2026-12-08T09:30:00Z"
}
```

### POST `/api/tickets` (student, multipart/form-data)
Parts: `title`, `description`, `building`, `floor`, `room`, `category` (a hint), and an optional file part `image`.
The ticket is saved with status `REPORTED` and the call returns at once. AI analysis runs afterwards.

`201`: `{ "id": 1024, "displayId": "CF-1024", "status": "REPORTED" }`. `400` for validation.

### GET `/api/tickets/{id}` (reporter, assignee or admin)
`200`:
```json
{
  "id": 1024,
  "displayId": "CF-1024",
  "title": "Leaking tap in Block A",
  "description": "Water drips all day",
  "status": "ASSIGNED",
  "category": "PLUMBING",
  "priority": "MEDIUM",
  "location": { "building": "Block A", "floor": "2", "room": "204" },
  "createdAt": "2026-12-08T09:30:00Z",
  "resolvedAt": null,
  "rating": null,
  "resolutionNote": null,
  "rejectionReason": null,
  "reporter": { "id": 12, "fullName": "Ayesha Khan" },
  "assignee": { "id": 31, "fullName": "Bilal Ahmed" },
  "aiAnalysis": {
    "predictedCategory": "PLUMBING",
    "predictedPriority": "MEDIUM",
    "confidence": 0.86,
    "summary": "Leaking tap, needs plumber"
  },
  "attachments": [ { "id": 77, "fileType": "image/jpeg", "kind": "REPORT" } ],
  "timeline": [
    { "status": "REPORTED", "changedAt": "2026-12-08T09:30:00Z" },
    { "status": "ASSIGNED", "changedAt": "2026-12-08T09:30:05Z" }
  ],
  "comments": [
    {
      "id": 5,
      "text": "Plumber is on the way",
      "postedAt": "2026-12-08T10:00:00Z",
      "author": { "id": 31, "fullName": "Bilal Ahmed", "role": "STAFF" }
    }
  ]
}
```
`aiAnalysis` and `assignee` are `null` until they exist. `kind` is `REPORT` or `RESOLUTION`.
Images are fetched with `GET /api/attachments/{attachmentId}` and the same bearer header.

Photos must be JPEG or PNG and at most 5 MB. Otherwise `POST /api/tickets` answers `400` with `fieldErrors.image` and no ticket is created. `GET /api/attachments/{id}` answers `403` if the caller may not see the ticket and `404` if the photo does not exist.
Internal comments are never returned to the reporting student. `403` if the caller is not allowed, `404` if the ticket does not exist.

### POST `/api/tickets/{id}/comments` (reporter, assignee or admin)
Request: `{ "text": "Thanks, it is fixed" }`. `201` returns the comment object shown above. `400` if text is empty.

## Status changes
Each call below returns `200` with the full ticket detail object. A move the state machine does not allow returns `409`.

| Endpoint | Role | Request | Moves |
|---|---|---|---|
| POST `/api/tickets/{id}/start` | staff (must be the assignee) | none | `ASSIGNED` or `REOPENED` to `IN_PROGRESS` |
| POST `/api/tickets/{id}/resolve` | staff (must be the assignee) | multipart: `note` (required), optional `image` | `IN_PROGRESS` to `RESOLVED` |
| POST `/api/tickets/{id}/confirm` | student (the reporter) | `{ "rating": 4 }`, 1 to 5 | `RESOLVED` to `CLOSED` |
| POST `/api/tickets/{id}/reopen` | student (the reporter) | `{ "reason": "Still leaking" }` | `RESOLVED` to `REOPENED` |

`400` for a missing note, a rating outside 1 to 5, or an empty reason. `403` for the wrong role or not your ticket.
Reopen is only possible while the ticket is `RESOLVED`. A closed ticket stays closed.

## Admin (role ADMIN only)

### GET `/api/admin/review-queue`
`200`: array of ticket list rows (same shape as `GET /api/tickets`) in status `UNDER_REVIEW`.

### POST `/api/admin/tickets/{id}/assign`
Request: `{ "staffId": 31 }`. `200` with the full ticket detail, now `ASSIGNED`.
`400` (`fieldErrors.staffId`) if no staff id is given or the staff member is not available.
`404` if the ticket or the staff member does not exist. `409` if the ticket is not `UNDER_REVIEW`.

### POST `/api/admin/tickets/{id}/reject`
Request: `{ "reason": "Duplicate of CF-1001" }`. `200` with the full ticket detail, now `REJECTED`.
`400` (`fieldErrors.reason`) if the reason is blank. `409` if the ticket is not `UNDER_REVIEW`.

### GET `/api/admin/staff`
`200`: array of staff, available ones first:
```json
{ "id": 31, "fullName": "Bilal Ahmed", "email": "bilal@example.edu", "employeeId": "E-31",
  "department": "Plumbing", "available": true, "active": true }
```

### POST `/api/admin/users`
Creates a staff account. Request:
```json
{ "fullName": "Bilal Ahmed", "email": "bilal@example.edu", "password": "Str0ngPass",
  "employeeId": "E-31", "specialization": "Plumbing", "department": "Plumbing" }
```
`department` is one of `Electrical`, `Plumbing`, `IT`, `HVAC`, `Furniture`, `Cleaning`.
`201` with the staff object shown above. `400` for a missing field, a password under 8
characters, an email already in use, or an unknown department.

### PATCH `/api/admin/users/{id}/deactivate`
No body. `204`. The account can no longer log in; a staff member is also made unavailable.
`400` if admins try to deactivate themselves. `404` if the user does not exist.

### GET `/api/admin/analytics`
`200`:
```json
{
  "totalTickets": 42,
  "countsByStatus": { "REPORTED": 3, "UNDER_REVIEW": 2, "ASSIGNED": 5, "IN_PROGRESS": 4,
                      "RESOLVED": 6, "CLOSED": 20, "REOPENED": 1, "REJECTED": 1 },
  "countsByCategory": { "ELECTRICAL": 10, "PLUMBING": 12, "NETWORK_IT": 8, "HVAC": 2,
                        "FURNITURE": 4, "CLEANING": 3, "SECURITY": 1, "OTHER": 2 },
  "averageResolutionHoursByDepartment": { "Electrical": 5.5, "Plumbing": 3.0 }
}
```
Every status and category is listed, with `0` when there are none.

### GET `/api/admin/analytics/export`
`200` with `Content-Type: text/csv` and the file name `analytics.csv`. Columns `section,key,value`.

## Notifications (any role)

### GET `/api/notifications`
`200`: the caller's notifications, newest first:
```json
{ "id": 9, "ticketId": 1024, "title": "CF-1024 assigned", "message": "Leaking tap in Block A",
  "read": false, "sentAt": "2026-12-12T09:30:00Z" }
```
Who is notified: the student on `ASSIGNED`, `IN_PROGRESS`, `RESOLVED` and `REJECTED`; the
assigned staff member on `ASSIGNED`, `REOPENED` and `CLOSED`; every admin on `UNDER_REVIEW`.

### POST `/api/devices/token`
Request: `{ "token": "<Firebase device token>" }`. `204`. Send it after every login; a new token
replaces the old one. `400` if the token is blank.