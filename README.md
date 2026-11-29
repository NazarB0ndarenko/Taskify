# Taskify

A project and task management web application. Users create projects, invite people or accept
applications, organise work on a task board and discuss tasks in comments. Moderators review user
reports and administrators manage moderators and accounts.

## Features

- **Accounts:** registration and sign-in with JWT, Google sign-in (OAuth2 authorization-code flow),
  email verification with one-time codes.
- **Projects:** public and private projects with a participant limit, sorting and paging, project
  roles (owner, manager, member), invitations by email and applications to join.
- **Tasks:** a board with To Do, In Progress, For Review and Done columns, priorities, deadlines,
  labels, assignees and comments.
- **Notifications:** in-app notifications for invitations, applications and task activity.
- **Reports and moderation:** users report other users with optional evidence files (stored in S3),
  moderators review reports and can ban accounts, administrators manage moderators and disable accounts.

## Tech stack

| Part | Technologies |
|---|---|
| Backend | Java 17, Spring Boot 3.4, Spring Security (JWT, OAuth2 client), Spring Data JPA, Flyway, MapStruct, Thymeleaf mail templates |
| Data | PostgreSQL 15, Redis 7 (verification codes), AWS S3 (report evidence) |
| Frontend | React 18 (Create React App), React Router 6, React Query, styled-components, react-hot-toast |

## Repository layout

```
backend/            Spring Boot REST API (base package lt.viko.bondarenko)
  src/main/resources/db/migration   Flyway migrations, including development seed data
  src/main/resources/templates      email templates
frontend/           React single-page application
docker-compose.yml  local PostgreSQL and Redis
```

The backend is layered as controller -> service -> repository -> entity. DTOs live in `dto/<domain>`
and are mapped with MapStruct mappers in the `mappper` package. Authorization is URL based and
configured in `config/security/SecurityConfig.java`; project-level roles are checked in the services.

## Getting started

### Prerequisites

- JDK 17 and Maven 3.9+
- Node.js 18+ and npm
- Docker (for PostgreSQL and Redis)

### 1. Start the infrastructure

```bash
docker compose up -d
```

### 2. Configure the backend

Database, Redis and JWT settings are in `backend/src/main/resources/application.properties`.
External services are configured through environment variables:

| Variable | Purpose |
|---|---|
| `GOOGLE_CLIENT_ID`, `GOOGLE_CLIENT_SECRET` | Google sign-in |
| `MAIL_USERNAME`, `MAIL_PASSWORD` | SMTP account for verification and invitation emails |
| `AWS_ACCESS_KEY`, `AWS_SECRET_KEY` | S3 bucket for report evidence |
| `AWS_REGION` | region of the evidence bucket (default `us-east-1`) |
| `EVIDENCE_UPLOADS_ENABLED` | set to `false` to stop all S3 uploads (reports without files keep working) |
| `FRONTEND_URL` | allowed CORS origin and redirect target after Google sign-in (default `http://localhost:3000`) |

S3 cost limits (2 MB per file, 100 MB in total, private bucket) and the AWS settings that go with them
are described in [infra/aws/S3_COST_CONTROLS.md](infra/aws/S3_COST_CONTROLS.md).

### 3. Run the backend

```bash
cd backend
mvn spring-boot:run
```

The API runs on `http://localhost:8080`. Flyway creates the schema and loads the seed data on the
first start. Interactive API documentation is available at `http://localhost:8080/swagger-ui.html`.

### 4. Run the frontend

`frontend/.env` holds `REACT_APP_API_URL` (API base URL including `/api/v1`) and
`REACT_APP_BACKEND_DOMAIN` (used for the Google sign-in redirect).

```bash
cd frontend
npm install
npm start
```

The app opens on `http://localhost:3000`, the only origin the backend accepts by default.

## Tests

```bash
cd backend
mvn test                                   # all tests
mvn test '-Dtest=!BackendApplicationTests' # without the full context test (needs PostgreSQL and Redis)

cd frontend
CI=true npm test -- --watchAll=false
npm run build
```

Backend tests are JUnit 5 and Mockito unit tests for the services, `@DataJpaTest` query tests on H2,
web-layer security tests and Flyway migration tests. Frontend tests run on Jest through react-scripts.

## Development seed data

The migration `V18__init_data.sql` fills a fresh database with test data: 22 users, 13 projects with
tasks in every status, comments, invitations, applications, notifications and reports. It is meant for
local development only.

All seeded accounts use the password `Password123!`, except the five original ones (`john.doe`,
`jane.smith`, `bob.johnson`, `alice.williams` and `admin`, all `@example.com`), which keep the
passwords they were created with.

| Account | Use it to check |
|---|---|
| `john.doe@example.com` | the main test user: owns two projects (one of them full), manages one, has pending invitations and applications |
| `newbie@example.com` | empty states: belongs to no project |
| `unverified@example.com` | the email verification page |
| `banned.user@example.com` | a disabled account that cannot sign in |
| `moderator2@example.com` | the moderation dashboard |

`alice.williams@example.com` (moderator) and `admin@example.com` (administrator) are seeded as well.
The seed changes only apply to a new database: Flyway does not rerun a migration that was already applied.
