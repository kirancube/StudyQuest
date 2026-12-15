# StudyQuest

StudyQuest is a gamified academic planner built as a modular monolith with an Angular web client, a Spring Boot REST API, and PostgreSQL.

## Current capabilities

StudyQuest includes an authenticated RPG dashboard with personal quests and server-calculated XP, semester and subject management, a weekly planner, and subject-linked multiple-choice assessments with timed attempts, server-calculated scores, and recent score history. Question banks, expanded CAT/FAT analysis, boss battles, mobile support, and AI features remain planned phases rather than placeholders.

## Technology

- Web: Angular 22, TypeScript 6, SCSS, Tailwind CSS 4, RxJS, Angular Signals
- API: Java 25, Spring Boot 4.2, Spring Security, Spring Data JPA, Flyway
- Data: PostgreSQL 18
- Local services: Docker Compose

## Local setup

Requirements: Node.js 24, npm 11, JDK 25, Maven 3.9+, and Docker Compose.

1. Copy `.env.example` to `.env` and replace the local database password and JWT signing key with private values. Keep `.env` out of Git.
2. Start PostgreSQL with `docker compose up -d postgres`.
3. In the PowerShell window used for the API, set `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, and `STUDYQUEST_JWT_SECRET` from your `.env` values. Maven does not load `.env` files automatically. Then start the API from `backend` with `mvn spring-boot:run`.
4. Install and start the web client from `frontend` with `npm install` and `npm start`.
5. Open `http://localhost:4200` and create an account.

Run frontend checks from `frontend` with `npm test` and `npm run build`. Run API checks from `backend` with `mvn test` and `mvn package`.

See [docs/architecture.md](docs/architecture.md) for module boundaries, the initial data model, API conventions, and the delivery roadmap.
