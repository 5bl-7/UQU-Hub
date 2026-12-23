# UQU-Hub — Phase 2 implementation

Bilingual (Arabic/English) academic peer-mentoring platform for Umm Al-Qura University Computer Science students.

## Implemented modules

- Responsive bilingual landing page and authenticated workspace.
- Student and mentor registration; university email validation; BCrypt password hashing; session login/logout.
- Server-side role authorization for `STUDENT`, `MENTOR`, and `ADMIN`.
- Course catalogue and mentor discovery by name/course.
- Mentor profile, course selection, and availability management. New slots are picked on a month calendar that shows each day's Umm Al-Qura (Hijri) date and moon phase, then on a 24-hour timeline coloured by that day's sunrise and sunset in Makkah.
- Student booking requests; mentor accept/reject/complete; student cancellation. When accepting, the mentor says where the session happens: in person (a place) or online (a Discord, Microsoft Teams or Zoom link only), with an optional note; the student sees it in their bookings with a join link. Slot updates are transactional and lock the slot row to prevent concurrent booking of the same slot.
- Approved academic resource listing and download; mentor-only upload with extension, MIME, 10 MB and file-signature (magic number) checks; admin moderation, one file at a time or all pending files at once (Approve all).
- Admin "All bookings" page: every booking between students and mentors, read only, with a status filter and a name search.
- Session ratings: the mentor is notified and sees the score and comment on the session, the student sees the rating they gave, and every signed-in user can read a mentor's reviews (without student names); in-app booking notifications, admin mentor approval, account activation/suspension, resource moderation, and summary statistics.
- Security hardening: CSRF protection (cookie + `X-XSRF-TOKEN` header), temporary lock after repeated failed sign-ins, session-id rotation on login, JSON `401`/`403` responses, password policy (8+ characters with a letter and a digit).
- Central API error handling (same JSON shape for every error, no stack traces) and a health endpoint.
- Fully bilingual workspace (Arabic/English, dates follow the chosen language), rating dialog and notifications panel.
- MySQL schema, Docker Compose deployment, and an automated test suite (unit, input-validation, integration and automated end-to-end system tests).

## Quick start (double-click, no commands)

1. Install and open **Docker Desktop**; wait until it shows *Engine running*.
2. Double-click **`start-windows.bat`** (Mac: `start-mac.command`). The first start takes 5–10 minutes; the browser then opens http://localhost:8080.
3. Sign in as admin with the values in `.env` (default `admin@uqu.edu.sa` / `ChangeThisAdminPassword123!`).

| File (Windows / Mac) | What it does |
|---|---|
| `start-windows.bat` / `start-mac.command` | Builds and starts the app and MySQL, opens the browser |
| `stop-windows.bat` / `stop-mac.command` | Stops everything (data is kept) |
| `reset-database-windows.bat` | Deletes all data and starts with an empty database (use before the demo) |
| `run-tests-windows.bat` / `run-tests-mac.command` | Runs `mvn test` inside Docker, so Java and Maven need not be installed |

## Run the complete stack (recommended)

Requirements: Docker Desktop / Docker Engine with Compose.

1. Copy `.env.example` to `.env`.
2. Change `DB_PASSWORD`, `DB_ROOT_PASSWORD`, and especially `ADMIN_PASSWORD` to unique strong values. Keep `.env` private.
3. Start the application and database:

   ```bash
   docker compose up --build -d
   ```

4. Open <http://localhost:8080>.
5. Admin account: the email and password configured by `ADMIN_EMAIL` and `ADMIN_PASSWORD`. The bootstrap creates this account only when the email does not already exist. If either value is empty or the password is shorter than 12 characters, no admin account is created.

Stop services:

```bash
docker compose down
```

To reset the development database and uploaded files (DELETES local data):

```bash
docker compose down -v
docker compose up --build -d
```

The schema seeds the 30 department courses of the Computer Science study plan of Al-Jumum University College (https://uqu.edu.sa/App/Degrees/740), with their official English and Arabic names. Existing databases are aligned at start-up: courses with older codes are moved to their study-plan course (their bookings and files stay linked) and missing courses are added.

## Run without Docker

Requirements: JDK 17+; Maven 3.9+; MySQL 8.0+.

1. Create the database/user and run `database/schema.sql`.
2. Set environment variables before launching:
   - `DB_URL=jdbc:mysql://localhost:3306/uqu_hub?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Riyadh`
   - `DB_USERNAME=uqu_user`
   - `DB_PASSWORD=<your database password>`
   - `ADMIN_EMAIL=admin@uqu.edu.sa`
   - `ADMIN_PASSWORD=<a unique password of at least 12 characters>`
3. Run `mvn spring-boot:run` from the project root.

## Main API routes

| Method | Route | Access | Purpose |
|---|---|---|---|
| POST | `/api/auth/register` | Public | Register student or mentor |
| POST | `/api/auth/login` | Public | Start session |
| POST | `/api/auth/logout` | Authenticated session | End session |
| GET | `/api/auth/me` | Authenticated | Current account |
| GET | `/api/courses` | Public | Course list |
| GET | `/api/mentors` | Public | Approved mentor search |
| GET/PUT | `/api/mentors/me` | Mentor | Read/update own profile |
| GET/POST | `/api/mentors/me/slots` | Mentor | Manage availability |
| GET | `/api/mentors/{id}/slots` | Authenticated | View available times |
| GET | `/api/mentors/{id}/reviews` | Authenticated | A mentor's ratings and comments (without student names) |
| GET/POST | `/api/bookings` | Authenticated / Student for POST | Booking history (students: own, mentors: addressed to them, admin: every booking, read only) / request |
| PATCH | `/api/bookings/{id}` | Mentor | Accept (with meeting details: in person + place, or online + Discord/Teams/Zoom link, optional note) or reject request |
| PATCH | `/api/bookings/{id}/meeting` | Mentor | Change the meeting details of an accepted session |
| PATCH | `/api/bookings/{id}/complete` | Mentor | Complete session |
| PATCH | `/api/bookings/{id}/cancel` | Student | Cancel own pending/accepted booking |
| GET | `/api/notifications` | Authenticated | Current user notifications |
| PATCH | `/api/notifications/{id}/read` | Authenticated | Mark notification read |
| GET | `/api/resources` | Public | Approved resources, filtered by `courseId` and `category` (type) |
| POST | `/api/resources` | Mentor | Upload for moderation (multipart) with a type: `LECTURE`, `LAB`, `SUMMARY`, `PRACTICE` or `OTHER` |
| GET | `/api/resources/{id}/view` | Authenticated | Read an approved PDF, image or text file in the browser (admins can also open pending files to review them) |
| GET | `/api/resources/{id}/download` | Authenticated | Download an approved file (admins can also download pending files) |
| POST | `/api/ratings` | Student | Rate own completed session |
| GET | `/api/admin/**` | Admin | Admin management endpoints |
| GET | `/api/health` | Public | Health check |

All state-changing requests (`POST`, `PUT`, `PATCH`, `DELETE`) must carry the CSRF token: the server sets the `XSRF-TOKEN` cookie and the front end echoes it in the `X-XSRF-TOKEN` header. Every error response has the form `{"error": "..."}` (validation errors add a `fieldErrors` object).

All timestamps are interpreted in the Asia/Riyadh timezone in the Docker deployment.

## Configuration

| Property / environment variable | Default | Meaning |
|---|---|---|
| `uquhub.allowed-email-domains` / `ALLOWED_EMAIL_DOMAINS` | `uqu.edu.sa,st.uqu.edu.sa` | E-mail domains accepted at registration (exact domain match) |
| `uquhub.login.max-failures` | `5` | Failed sign-ins before the account is locked |
| `uquhub.login.lock-minutes` | `15` | Lock duration |
| `uquhub.upload-dir` / `UPLOAD_DIR` | `./uploads` | Where uploaded files are stored (outside the web root) |
| `uquhub.max-file-size` | `10485760` | Maximum upload size in bytes |

## Database

The relational schema contains: `users`, `mentor_profiles`, `courses`, `mentor_courses`, `availability_slots`, `bookings`, `resources`, `ratings`, and `notifications`. Booking availability is protected by transactional row locking and state checks rather than a restrictive unique key on `(slot_id, booking_status)`.

## Tests and verification

```bash
mvn test
```

`mvn test` needs neither Docker nor MySQL: the integration tests start the whole application against an in-memory H2 database in MySQL-compatibility mode (profile `test`, schema in `src/test/resources/schema-h2.sql`).

| Test class | Type | What it covers |
|---|---|---|
| `EmailPolicyTest`, `LoginAttemptServiceTest`, `FileSignatureValidatorTest`, `HealthControllerTest` | Unit | E-mail domain rules, lock-out logic (with a controllable clock), magic-number file checks, health response |
| `InputValidationTest` | Input validation | Bean-validation rules of every request body (registration, login, booking, rating, mentor profile and slots, admin account creation) |
| `AuthIntegrationTest` | Integration | Registration rules, BCrypt storage, mentor approval gate, login/logout/session, lock-out after repeated failures, CSRF rejection, JSON error format |
| `AuthorizationIntegrationTest` | Integration | Role-based access control: every protected endpoint refuses the wrong role or an anonymous user |
| `BookingWorkflowIntegrationTest` | Functional (API workflow) | Complete flow (profile → slot → search → booking → accept → complete → rating) plus invalid cases: double booking, wrong course, past slot, overlapping slots, rating rules |
| `SystemEndToEndTest` | Automated system (end-to-end) | Starts the real server on a random port and drives it over real HTTP like a browser: the whole main workflow (register → approve → slot → booking → accept → complete → rate → upload → moderate → download → logout) and the main invalid cases |
| `ResourceIntegrationTest` | Integration | Upload validation (type, size, signature, course, title), moderation, download |
| `AdminIntegrationTest` | Integration | Mentor approval, suspend/reactivate, account creation and validation, soft delete, statistics |

Run only the system test: `mvn test -Dtest=SystemEndToEndTest`.

Surefire writes the results to `target/surefire-reports/` — attach that output (or a screenshot of the passing run) to the report as test evidence.

**Verification status:** the application has been built and run end to end with Docker Compose (`start-windows.bat`) on the team's machine. Run `mvn test` (or `run-tests-windows.bat`) after every change: all 91 tests must pass. Concurrent double-booking and the real MySQL schema are not covered by the H2 tests; they are checked manually as described in `docs/TEST-PLAN.md`.

## Project structure

```text
UQU-Hub/
├── database/schema.sql
├── docs/                 # design, test and process documentation
│   └── diagrams/          # ER and architecture diagrams (PNG/SVG + Graphviz source)
├── src/main/java/edu/uqu/hub/
│   ├── admin/             # admin operations
│   ├── api/               # auth, courses, ratings, error handling
│   ├── booking/           # booking workflow
│   ├── common/            # health endpoint
│   ├── mentor/            # mentor profile and availability
│   ├── notification/      # in-app notifications
│   ├── resource/          # file upload/download
│   └── security/          # sessions, password hashing, RBAC
├── src/main/resources/static/ # frontend
├── src/test/java/         # tests
├── Dockerfile
├── docker-compose.yml
└── pom.xml
```

## Known limitations / next hardening steps

- The default allowed e-mail domains are `uqu.edu.sa` and `st.uqu.edu.sa`. Confirm the university's real student/staff domains with the course supervisor and change `ALLOWED_EMAIL_DOMAINS` if needed.
- Uploaded files are checked by extension, declared MIME type, size and file signature, but are not scanned for malware; a production deployment should add scanning.
- Login lock-out state is kept in memory (one application instance). Several instances would need a shared store such as Redis.
- Integration tests use H2 in MySQL mode with a copy of the schema; the real MySQL schema (`database/schema.sql`) and row-lock behaviour still need the manual checks in `docs/TEST-PLAN.md`.
- Configure HTTPS and a production-grade secret/credential manager before any public deployment. Do not use the example `.env` values in production.
- In-app notifications cover booking events; email/push notifications are not integrated.
- Contribution evidence (commits, pull requests and reviews) lives in the team repository; see `CONTRIBUTING.md` for the workflow.

## Account and resource permissions
- Administrators can create Student and Mentor accounts, suspend/reactivate accounts, and soft-delete non-admin accounts. Soft deletion hides the account and blocks future sign-in while preserving historical bookings and records.
- Mentor account creation by an administrator starts in `PENDING` and must be approved before sign-in.
- Only authenticated Mentors can upload academic resources. Students can browse and download approved resources; the backend enforces the upload restriction regardless of the UI.
- Passwords must be 8–72 characters and contain at least one letter and one digit (same rule for self-registration and admin-created accounts).
## Booking life cycle

- A student's request starts as `PENDING`.
- The mentor accepts it (`ACCEPTED`, saying where the session happens) or rejects it (`REJECTED`), and a rejected request frees the slot again.
- After the session the mentor marks it `COMPLETED`; only then can the student rate it, once.
- The student can cancel a `PENDING` or `ACCEPTED` booking (`CANCELLED`), which also frees the slot.

## Team Members
| Khalid Abdulwakeel Al-Sulami | q1yer | Project Development |

