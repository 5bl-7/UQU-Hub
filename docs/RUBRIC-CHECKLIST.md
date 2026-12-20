# CS3809 requirements and rubric checklist

Checked against the official file *Software Implementation Systems Semester Project — Project Description and Assessment Rubric* (20 marks).

Legend: ✅ done in this repository · 👥 must come from the team's real work · ▶️ must be run on the team's machine

> **Assessment rule from the course file:** "A system that does not run cannot receive full functional-system or live-demo marks." The system has been built and run end to end with Docker Compose on the team's machine, and `mvn test` must pass after the latest changes (91 tests).

Section numbers below refer to the final technical report.

## Core requirements

| # | Requirement (course file) | Status | Where |
|---|---|---|---|
| 1 | Java for core logic and back-end services; standard front-end technologies | ✅ | Spring Boot (Java 17); HTML/CSS/JavaScript |
| 2 | Relational database; clear, user-friendly interface | ✅ | MySQL 8.4 (`database/schema.sql`); bilingual Arabic/English interface |
| 3 | Problem, product vision, target users; requirements derived through persona → scenario → user stories → features | ✅ | Phase 1 proposal; summarised in report §1 |
| 4 | Justified architecture, ER diagram and schema, at least one RESTful API | ✅ | Report §2 (Figure 1, justification), §3 (Figure 2), §4; `docs/diagrams/`; README *Main API routes* |
| 5 | Agile backlog and iterations/sprints; shared Git repository with code-review evidence | ✅ backlog · 👥 evidence | `docs/SPRINT-BACKLOG.md` (Phase 1 stories US1–US8 broken into tasks with owners, 4 sprints), `CONTRIBUTING.md`, PR template · 👥 repository, commits by every member, reviewed pull requests, board screenshots |
| 6 | Authentication, role-based authorization, input validation, error handling, security, privacy controls | ✅ | Report §7, `docs/ROLE-PERMISSIONS.md` |
| 7 | Unit tests, integration tests, input-validation tests, at least one automated system/functional test | ✅ | 91 tests in 11 classes; the automated system test is `SystemEndToEndTest` (real HTTP server) |
| 8 | Setup and deployment instructions; table of each member's contribution | ✅ instructions · 👥 table | README, report §9 · 👥 report §5 |

## Phase 2 — system and report (12 marks)

| Criterion | Marks | Status | Still needed |
|---|---|---|---|
| Functional system and usability | 3 | ✅ runs with Docker | 👥 screenshots of the running system (report §8) |
| Architecture and design | 2 | ✅ | — |
| Agile and code management | 2 | ✅ backlog and workflow | 👥 shared repository, each member's commits, reviewed pull requests, board screenshots, task allocation (report §5) |
| Testing and reliability | 2 | ✅ 91 tests | 👥 screenshot of the test run; manual checks in `docs/TEST-PLAN.md` |
| Security and privacy | 1 | ✅ | — |
| Report and deployment | 2 | ✅ written | 👥 names, contribution table, screenshots, test results; export to PDF |

## Phase 3 — presentation (5 marks)

| Criterion | Marks | Preparation |
|---|---|---|
| Presentation delivery | 1 | 👥 slides (problem, users, architecture, demo, testing, lessons learned); every member presents a part |
| Live software demo | 2 | Main workflow + database interaction + one invalid case. Follow the same order as `SystemEndToEndTest`: register → admin approves mentor → mentor adds course and slot → student searches and books → mentor accepts and completes → student rates → mentor uploads → admin approves → student downloads. Invalid case: weak password, or an `.exe` renamed to `.pdf`. Show the rows in MySQL (e.g. `SELECT * FROM bookings;`). Use a fresh database (`reset-database-windows.bat`) and rehearse once |
| Code explanation and questions | 1 | 👥 every member explains the code of their own part, e.g. `BookingController.request` (transaction + row lock), `SecurityConfig` (CSRF, roles), `LoginAttemptService`, `FileSignatureValidator`, `SystemEndToEndTest` |
| Individual contribution | 1 | 👥 repository evidence: each member's own commits and pull requests |

## Submission (Blackboard only — e-mail is not accepted)

- [x] Proposal (Phase 1)
- [ ] Final technical report (PDF)
- [ ] Complete source code + repository link (do **not** commit `.env`)
- [ ] Database and setup files (`database/schema.sql`, `docker-compose.yml`, `.env.example`, README)
- [ ] Testing evidence (`mvn test` output, Surefire report, manual check table)
- [ ] Presentation slides
- [x] External libraries and AI assistance acknowledged — report §10 (👥 the team completes the AI paragraph)

Team size in the course file is 4–5 students.
