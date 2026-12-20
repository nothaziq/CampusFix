# CampusFix user guide

CampusFix lets students report campus problems (a broken light, a leaking tap, dead Wi-Fi),
and lets facilities staff fix them. One app serves three roles: Student, Staff and Admin.

## Before you start

1. The backend must be running on a laptop (see "Run instructions" in
   `docs/release-notes.md`), and the phone must reach it. Open
   `http://<laptop-ip>:8080/api/health` in the phone's browser: it should answer `UP`.
2. Install `campusfix-v1.0.0.apk` on the phone (Android 8.0 or newer).
3. Sign-in accounts:
    - **Student:** tap **Register account** on the login screen and use an `@example.edu` email.
    - **Admin:** `admin@example.edu` with the `ADMIN_PASSWORD` the backend was started with.
    - **Staff:** created by the admin (see below).

## Student

1. **Login**, then tap **Report an Issue** on Home.
2. Fill in the title, description, building, floor and room. Add a photo with **Take Photo**
   or **Choose from Gallery** if you want. Tap **Submit Report**. A half-written report is
   kept if you leave the screen.
3. The AI suggests a category and priority and the ticket is sent to the right department,
   or to an admin for review if the AI is not sure. You get a push notification.
4. **My Tickets** lists your reports. Filter by status, then tap one to see the status
   timeline, the AI suggestion, the staff member's note and photo, and the comments. Use the
   comment box to write to the staff member.
5. When the status is **Resolved**, tap **Confirm and rate** (1 to 5 stars) to close it, or
   **Reopen** and say what is still wrong. A resolved ticket closes by itself after 72 hours.
6. **Profile** shows your name and the **Log out** button.

## Staff

1. Login with the account the admin created. **Assigned Queue** lists your tickets.
2. Open a ticket and tap **Start Work**.
3. When the work is done, write the resolution note (required), add a photo if you like, and
   tap **Mark as Resolved**. The student is notified.

## Admin

The bottom bar has four tabs.

| Tab | What you do |
|---|---|
| **Overview** | See the ticket counts and the departments. The log out button is here. |
| **Review** | Open a ticket the AI could not route. Read the AI suggestion, then choose a staff member and tap **Assign Ticket**, or write a reason and tap **Reject Ticket**. |
| **Users** | **Add staff** (name, email, password, employee number, specialization, department) or **Deactivate** an account. |
| **Analytics** | Counts by status and category, and the average resolution time per department. |

## Ticket life cycle

Reported, then Under Review (only when the AI is unsure) or Assigned, then In Progress, then
Resolved, then Closed. A resolved ticket can be Reopened, which sends it back to staff. An
admin can Reject a ticket under review.

## If something goes wrong

| Problem | What to do |
|---|---|
| "Cannot reach the server" | Check the backend is running and the phone is on the same Wi-Fi. |
| Login stops working after a restart | The default database is in memory and forgets accounts when the backend stops. Register again. |
| "Account locked" | Five wrong passwords lock the account for 15 minutes. Wait, or ask the admin. |
| No push notification | Push needs Firebase set up. Without it the ticket still updates; open the app to see it. |