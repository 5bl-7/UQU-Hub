# UQU-Hub Product Backlog and Sprints

The backlog follows the Phase 1 proposal: user stories **US1–US8**, features **F1–F8**, four sprints (weeks 9–15) kept on GitHub Projects, each ending with a short review and retrospective. Every story is broken into tasks with an owner (from the Phase 1 roles), acceptance criteria and the tests that verify it. Keep the same tasks as cards on the team board so the board screenshots match this file.

| Sprint | Weeks | Goal | Stories |
|---|---|---|---|
| 1 | 9–10 | Project setup, database schema, authentication and roles | US1 |
| 2 | 11–12 | Availability and booking workflow | US2, US3, US4 |
| 3 | 13–14 | Repository, ratings, session history, admin panel | US5, US6, US7, US8 |
| 4 | 15 | Final testing, bug fixes, report and demo preparation | All |

## Sprint 1 — Project setup, authentication and roles

**US1** — As a student, I want to register and log in, so that my requests and data are tied to my own account. *(F1, Must)*

| Task | Acceptance criteria | Owner | Status | Verified by |
|---|---|---|---|---|
| T1.1 Database schema and seed courses | 9 tables with foreign keys and `CHECK` constraints; the 30 department courses of the Al-Jumum CS study plan seeded | Mohammed Samman | Done | All integration tests |
| T1.2 Registration with university e-mail | Non-UQU and look-alike domains rejected; password 8–72 characters with a letter and a digit; stored as a BCrypt hash; nobody self-registers as admin | Musa Dahesh Khabrani | Done | `AuthIntegrationTest`, `EmailPolicyTest`, `InputValidationTest` |
| T1.3 Mentor approval gate | A new mentor is `PENDING` and cannot sign in until an admin approves | Musa Dahesh Khabrani | Done | `AuthIntegrationTest`, `AdminIntegrationTest` |
| T1.4 Secure sign-in and roles | 5 failed attempts lock the account for 15 minutes; same message for wrong password and unknown e-mail; session id rotated; CSRF token required; `@PreAuthorize` on every protected route | Musa Dahesh Khabrani | Done | `AuthIntegrationTest`, `AuthorizationIntegrationTest`, `LoginAttemptServiceTest` |
| T1.5 Bilingual interface shell | Every screen switches text and direction (Arabic RTL / English LTR); the choice is remembered | Diaa Musa Alharbi | Done | Manual check M7 |

## Sprint 2 — Availability and booking workflow

**US2** — As a Peer Mentor, I want to set my available time slots and courses, so that students only request times I can actually do. *(F2, Must)*

| Task | Acceptance criteria | Owner | Status | Verified by |
|---|---|---|---|---|
| T2.1 Mentor profile and courses | Bio, academic year, course list; unknown course ids rejected | Hisham Alghamdi | Done | `BookingWorkflowIntegrationTest` |
| T2.2 Availability slots | Add and remove future slots; past and overlapping slots refused; a booked slot cannot be removed | Hisham Alghamdi | Done | `BookingWorkflowIntegrationTest` |

**US3** — As a student, I want to view the availability schedules of Peer Mentors by course, so that I can easily book a direct academic support session. *(F3 Must, F8 Could)*

| Task | Acceptance criteria | Owner | Status | Verified by |
|---|---|---|---|---|
| T3.1 Mentor search | Filter by course and name; only approved, active mentors with their courses, average rating and completed sessions | Hisham Alghamdi | Done | `BookingWorkflowIntegrationTest`, `SystemEndToEndTest` |
| T3.2 Booking request | Only free future slots of that mentor; course must be one the mentor teaches; slot row locked so two students cannot book it; a student cannot hold two sessions at the same time | Hisham Alghamdi | Done | `BookingWorkflowIntegrationTest` |
| T3.3 Search and booking screens | Mentor cards, booking dialog offering only the mentor's courses and free slots | Diaa Musa Alharbi | Done | Manual check M3 |

**US4** — As a Peer Mentor, I want to accept or reject incoming session booking requests, so that I can effectively manage my volunteer time. *(F4, Must)*

| Task | Acceptance criteria | Owner | Status | Verified by |
|---|---|---|---|---|
| T4.1 Accept, reject, complete | The mentor sees the student's topic note; only pending requests can be decided; accepting records where the session happens (in person + place, or online + Discord/Teams/Zoom link) with an optional note, which the mentor can change later; rejecting frees the slot; only accepted sessions can be completed | Hisham Alghamdi | Done | `BookingWorkflowIntegrationTest` |
| T4.2 Student cancellation | Only the booking's own student cancels a pending or accepted booking; the slot is freed | Hisham Alghamdi | Done | `BookingWorkflowIntegrationTest` |
| T4.3 In-app notifications | Request, decision, completion and cancellation notify the other party; only the recipient sees them | Hisham Alghamdi | Done | `BookingWorkflowIntegrationTest` |

## Sprint 3 — Repository, ratings, history, admin panel

**US5** — As a student, I want to upload and download course resources, so that study materials are in one place. *(F5, Should)*

| Task | Acceptance criteria | Owner | Status | Verified by |
|---|---|---|---|---|
| T5.1 Upload with validation | Linked to a course and a type (Lecture, Lab, Summary, Practice questions, Other); at most 10 MB; PDF, DOCX, PPTX, TXT, PNG or JPG; content must match the extension; stored under a random name outside the web root; waits for admin approval. Uploading is reserved for approved mentors; students browse and download | Mohammed Samman | Done | `ResourceIntegrationTest`, `FileSignatureValidatorTest`, manual check M6 |
| T5.2 Browse, view and download | Only approved resources are listed, filtered by course and type; signed-in users can read PDF, image and text files in the browser before downloading | Mohammed Samman | Done | `ResourceIntegrationTest`, `SystemEndToEndTest` |

**US6** — As a student, I want to rate a completed session, so that good mentors are recognized. *(F6, Should)*

| Task | Acceptance criteria | Owner | Status | Verified by |
|---|---|---|---|---|
| T6.1 Session rating | Score 1–5 with optional comment; the mentor is notified; every signed-in user can read a mentor's reviews without student names; only the booking's own student; completed sessions only; once per session | Hisham Alghamdi | Done | `BookingWorkflowIntegrationTest`, `InputValidationTest` |

**US7** — As a Peer Mentor, I want to view my session history and ratings, so that my mentoring effort is documented. *(F6, Should)*

| Task | Acceptance criteria | Owner | Status | Verified by |
|---|---|---|---|---|
| T7.1 Session history | Date, course, student and status of each session, with the score and comment the student gave; average rating and completed sessions on the mentor card | Diaa Musa Alharbi | Done | `BookingWorkflowIntegrationTest`, manual check M3 |

**US8** — As an admin, I want to manage users and remove inappropriate resources, so that the platform stays trustworthy. *(F7, Should)*

| Task | Acceptance criteria | Owner | Status | Verified by |
|---|---|---|---|---|
| T8.1 Mentor approval and moderation | Pending mentors and resources listed; the admin can open a pending file before deciding; approve or remove, one at a time or all listed files at once (Approve all); an approved resource can be removed later; admin role only | Musa Dahesh Khabrani | Done | `AdminIntegrationTest`, `ResourceIntegrationTest` |
| T8.2 Account management | Create student and mentor accounts; suspend, reactivate and soft-delete; suspension ends the user's current session at once; pending mentors are activated only by approval; admin accounts protected | Musa Dahesh Khabrani | Done | `AdminIntegrationTest` |
| T8.3 Dashboard statistics | Number of users, bookings, mentors waiting for approval and resources waiting for moderation; an "All bookings" page lists every booking between students and mentors (read only, filter by status, search by name) | Musa Dahesh Khabrani | Done | `AdminIntegrationTest` |

## Sprint 4 — Testing, delivery and demo

| Task | Acceptance criteria | Owner | Status | Verified by |
|---|---|---|---|---|
| T9.1 Automated test suite | Unit, input-validation, integration and end-to-end system tests; `mvn test` runs without Docker or MySQL | Fahad Sultan Almalki | Done | `mvn test`: 91 tests |
| T9.2 Manual checks on Docker | Checks M1–M8 in `docs/TEST-PLAN.md` recorded | Fahad Sultan Almalki | In progress | `docs/TEST-PLAN.md` |
| T9.3 Docker deployment | `docker compose up --build` starts MySQL and the app; data survives restarts | Mohammed Samman | Done | Manual checks M1, M8 |
| T9.4 Report and documentation | Technical report, README, diagrams | Khalid Alsulami | Done | Final report |
| T9.5 Presentation and demo | Slides; rehearsed demo of the main workflow and one invalid case | All | To do | Phase 3 |

## Definition of done

- Acceptance criteria are implemented and reviewed.
- Server-side role and ownership checks are present.
- Invalid input and error cases are handled.
- Automated tests are added for business-critical behaviour.
- Changes are committed to the shared repository and reviewed by a teammate in a pull request.
- Screenshots or logs are collected from a real running build.
