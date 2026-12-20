# UQU-Hub Test Plan

## 1. Automated tests (`mvn test`)

91 tests in 11 classes. The suite runs without Docker or MySQL: integration tests start the full application against an in-memory H2 database in MySQL-compatibility mode (profile `test`).

| Class | Level | Scenarios |
|---|---|---|
| `EmailPolicyTest` | Unit | Allowed domains, look-alike domains, malformed addresses, normalisation |
| `LoginAttemptServiceTest` | Unit | Lock after N failures, unlock after the lock period, reset on success, per-account isolation |
| `FileSignatureValidatorTest` | Unit | Valid PDF/DOCX/PPTX/PNG/JPG/TXT signatures, renamed executables, empty/null input, file-name sanitising |
| `HealthControllerTest` | Unit | Health response fields |
| `InputValidationTest` | Input validation | Constraints of every request body |
| `AuthIntegrationTest` | Integration | Registration (valid, bad domain, weak password, admin role, duplicate), BCrypt storage, mentor pending state, login/me/logout, wrong password, lock-out, missing CSRF token, malformed JSON |
| `AuthorizationIntegrationTest` | Integration | Student/mentor/admin/anonymous access matrix, public endpoints, login-protected endpoints |
| `BookingWorkflowIntegrationTest` | Functional (API workflow) | Full flow plus: the admin sees every booking but cannot decide one, ratings reach the mentor (notification, score and comment on the session) and are readable by every signed-in user without student names, rating twice gives a clear 409, meeting details when accepting (in person needs a place, online only https Discord/Teams/Zoom links, mentor can change them, students cannot), reject frees slot, cancel frees slot, only pending can be decided, wrong mentor, wrong course, unknown/past slot, suspended mentor, overlapping/past slots, booked slot cannot be removed, unknown course in profile, rating rules |
| `SystemEndToEndTest` | Automated system (end-to-end) | Starts the real server on a random port and uses it over real HTTP like a browser (cookies, CSRF header, JSON, multipart upload). Main workflow: register → admin approves mentor → profile + slot → search → booking → accept (refused without meeting details, then online with a Teams link) → complete → rating → upload → moderation → download → logout. Invalid cases: weak password, non-UQU e-mail, anonymous access, missing CSRF token, wrong role, executable disguised as PDF, past slot |
| `ResourceIntegrationTest` | Integration | Upload → pending → approve → view and download; Approve all publishes only the files the admin saw; types and course/type filters; remove; invalid type, signature, size, empty file, blank title, unknown course |
| `AdminIntegrationTest` | Integration | Approve mentor, suspend/reactivate, create accounts, validation, soft delete, admin protection, statistics |

Collect as evidence: the console summary (`Tests run: …, Failures: 0, Errors: 0`) and the HTML/XML files in `target/surefire-reports/`.

## 2. Manual checks to run on the team's machine

Run these against the Docker Compose deployment (real MySQL):

| # | Check | Expected result |
|---|---|---|
| M1 | `docker compose up --build -d`, then `GET /api/health` | `{"status":"UP","application":"UQU-Hub"}` |
| M2 | `GET /api/courses` | Seeded course list |
| M3 | Register a student, a mentor; sign in as admin and approve the mentor | Mentor can now sign in |
| M4 | Mentor: set profile and courses, add a future slot | Slot listed as AVAILABLE |
| M5 | Student: search, request the slot, then mentor accepts and completes, student rates | All state changes visible in both dashboards; rating shown in search |
| M6 | **Concurrent booking:** two students (two browsers or two `curl` sessions with their own cookie and CSRF header) send the same booking request at the same moment | Exactly one succeeds; the other gets "This slot is no longer available" |
| M7 | Upload a real PDF as mentor, approve as admin, download as student | File opens correctly |
| M8 | Rename an `.exe` to `.pdf` and upload it as mentor | Rejected: "File content does not match its extension" |
| M9 | Switch the language toggle on every screen | Text and direction (RTL/LTR) change consistently |
| M10 | Restart containers (`docker compose restart`) | Users, bookings and uploaded files are still there |

Record the result of each check (pass/fail, date, who ran it) and keep screenshots for the report.

## 3. Evidence checklist for the report and the demo

- [ ] `mvn test` summary and Surefire report
- [ ] `docker compose up --build` log showing a healthy start
- [ ] Screenshots: registration, mentor search, booking dialog, mentor requests, rating dialog, resource upload, admin dashboard (both languages)
- [ ] Manual check table (M1–M10) filled in
- [ ] Demo includes at least one invalid-input case (for example a weak password or a `.exe` upload) and shows the error message
