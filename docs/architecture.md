# StudyQuest architecture

## Application shape

Start as a modular monolith. Keep one deployable Spring Boot API and group code by product module. Each module owns its HTTP endpoints, use cases, domain rules, and persistence. Modules must not reach into another module's repositories. Add a module interface or an application event when one module needs another.

```text
frontend/
  src/app/core/             # session, HTTP, route guards
  src/app/features/         # dashboard, quests, academics, productivity, assessments
  src/app/shared/           # reusable presentation components
backend/
  src/main/java/com/studyquest/
    auth/                   # registration, login, identity
    gamification/           # quests, XP, progression
    academics/              # years, semesters, subjects, syllabus, materials
    productivity/           # timetable, calendar events, study tasks
    assessments/            # subject quizzes, timed attempts, server scoring
    shared/                 # API errors and cross-cutting configuration
  src/main/resources/db/migration/
infra/
  compose.yaml              # local PostgreSQL
docs/
```

The mobile Ionic application will be introduced in a later phase. Share API contracts and design tokens where useful; keep desktop and mobile presentation independent.

## Initial modules and data

| Module | First tables or aggregates | Notes |
| --- | --- | --- |
| Identity | `users` | Passwords are stored only as BCrypt hashes. API records are scoped to the authenticated user. |
| Gamification | `quests`, `xp_ledger` | Completing a quest writes its state and its XP ledger entry in one transaction. A unique ledger entry per quest prevents repeat awards. |
| Academics | `academic_years`, `semesters`, `subjects`, `semester_subjects`, `syllabus_topics`, `materials` | Account-scoped records; subjects can be reused across semesters, and materials are HTTP(S) links. |
| Productivity | `timetable_entries`, `calendar_events`, `study_tasks` | Account-scoped recurring classes, dated events, tasks, and in-app reminders. |
| Assessments | `assessments`, `assessment_questions`, `assessment_options`, `exam_attempts`, `exam_answers` | The answer key stays server-side; the API enforces attempt deadlines and calculates scores. |
| AI | `ai_documents`, `ai_chunks` | Add after file storage and retrieval requirements are implemented; use pgvector only when the retrieval slice begins. |

PostgreSQL is the source of truth. Redis, object storage, notifications, and vector search are deferred until a feature needs them. Flyway owns schema changes; JPA schema generation is disabled outside tests.

## Dashboard API contract

- `POST /api/v1/auth/register` and `POST /api/v1/auth/login` issue a short-lived signed access token.
- `GET /api/v1/dashboard` returns the signed-in user's display name, level, XP progress, and quest summary.
- `POST /api/v1/quests` creates a quest for the signed-in user.
- `POST /api/v1/quests/{id}/complete` completes an active quest and awards XP on the server exactly once.
- `GET` and `POST /api/v1/academic-years` list and create academic years.
- `GET` and `POST /api/v1/academic-years/{yearId}/semesters` list and create non-overlapping semesters within a year.
- `GET` and `POST /api/v1/semesters/{semesterId}/subjects` list and add reusable subjects to a semester.
- `GET /api/v1/semester-subjects/{linkId}` returns a subject's syllabus and materials; related endpoints add or complete syllabus topics and add material links.
- `GET` and `POST /api/v1/timetable-entries` list and add recurring classes for a date range.
- `GET` and `POST /api/v1/calendar-events` list and add exams, deadlines, project milestones, study sessions, and reminders.
- `GET` and `POST /api/v1/tasks`, plus `PUT /api/v1/tasks/{id}`, manage account-scoped study tasks and completion.
- `GET` and `POST /api/v1/assessments` list and create subject-linked multiple-choice assessments.
- `GET /api/v1/assessments/{id}` returns assessment questions without the answer key.
- `POST /api/v1/assessments/{id}/attempts` starts a timed attempt; `POST /api/v1/exam-attempts/{id}/submit` validates answers and calculates the result on the server.
- `GET /api/v1/exam-attempts` returns up to 20 recent completed results for the signed-in account, including timed-out runs.

Productivity reminders are displayed in the app. OS push notifications, calendar imports, and external calendar synchronization are future work.

The browser sends the access token on API requests. It is held for the current browser session; a production refresh-token flow and stricter cookie deployment settings are future security work. Never commit real secrets; local keys belong in the ignored `.env` file.

## Visual design direction

Use a deep navy foundation, muted slate surfaces, and selective violet and cyan accents. Make the level HUD and current objective the primary visual anchors. Use an original crest motif and CSS effects rather than copyrighted game assets. Keep controls keyboard accessible, text contrast readable, and small screens focused on the current quest and progression.

## Delivery roadmap

1. Repository foundation and local development setup.
2. Authenticated dashboard vertical slice: account, quest creation/completion, and server-owned XP.
3. Semester, subject, syllabus, and materials management (implemented).
4. Timetable, calendar, in-app reminders, and productivity workflows (implemented; external integrations remain future work).
5. Subject-linked multiple-choice quizzes, timed server scoring, and recent score history (implemented). Question banks, deeper CAT/FAT analysis, and boss battles remain next in this phase.
6. PDF learning assistant, retrieval, and generated practice content.
7. Ionic Android app, offline study materials, and synchronization.
8. CI, security scans, AWS/Terraform deployment, and observability.

## Git workflow

`main` holds stable releases, `develop` integrates completed work, and each feature or fix uses a focused branch. Use Conventional Commit subjects with a clear scope and action, such as `feat(dashboard): add quest tracking and XP progression`. Pushes and pull requests require explicit authorization.
