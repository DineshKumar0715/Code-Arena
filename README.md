# CodeArena — Coding Contest & Leaderboard Engine

CodeArena is a full-stack **Coding Contest & ICPC-Style Leaderboard Engine** built with **Java 21**, **Spring Boot**, **Spring Security (JWT)**, **Spring Data JPA**, **Flyway**, and **PostgreSQL 16**. It includes a REST API with OpenAPI/Swagger documentation and an interactive web dashboard served directly from the backend.

## Features

- **JWT Authentication & Role-Based Access Control**
  - User registration (`PARTICIPANT`), username/email login, and profile endpoint (`/api/auth/me`)
  - Stateless HMAC-SHA256 JWT tokens via `jjwt` `0.12.6` and BCrypt password hashing
  - `ADMIN`-protected contest creation, problem authoring, and registration inspection
- **Contest & Problem Management**
  - Dynamic contest status lifecycle (`UPCOMING`, `LIVE`, `ENDED`)
  - Configurable penalty minutes per wrong submission (default `20`)
  - Ordered contest problem sets (`EASY`, `MEDIUM`, `HARD`) with per-contest unique problem codes
  - Participant contest registration with end-time and duplicate-registration validation
- **Idempotent Code Submission & Judge Pipeline**
  - Supports `Idempotency-Key` header or request body key to guarantee safe retries
  - Enforces live contest window (`[startTime, endTime)`) and prior registration
  - Pluggable `JudgeService` interface (`SimulatedJudgeService` supporting `JAVA`, `PYTHON`, `CPP`, `C`, `JAVASCRIPT`, `GO`, `RUST`)
- **Real-Time ICPC + Points Leaderboard Engine**
  - Ranks participants by `totalScore DESC`, `solvedCount DESC`, `totalPenaltyMinutes ASC`, `lastAcceptedAt ASC`, `username ASC`
  - Adds `solveMinutes + (wrongAttemptsBeforeAccept * penaltyMinutes)` only for solved problems and ignores submissions after first `ACCEPTED`
- **Web Dashboard & Interactive API Docs**
  - Built-in web UI at `http://localhost:8080`
  - OpenAPI / Swagger UI at `http://localhost:8080/swagger-ui.html`

## Tech Stack

- **Language & Runtime**: Java 21, Spring Boot 4.2.0
- **Security**: Spring Security, JJWT 0.12.6
- **Persistence**: Spring Data JPA / Hibernate (`ddl-auto=validate`), Flyway, PostgreSQL 16 (H2 PostgreSQL mode for tests)
- **API Docs**: SpringDoc OpenAPI Starter WebMVC UI 2.8.5
- **Testing**: JUnit 5, Mockito, Spring Boot Test, MockMvc

## Project Structure

```text
Code-Arena/
├── .github/workflows/ci.yml                 # GitHub Actions CI pipeline
├── .gitignore
├── README.md
└── codearena-backend/
    ├── docker-compose.yml                   # Local PostgreSQL 16 container
    ├── pom.xml
    └── src/
        ├── main/
        │   ├── java/com/dinesh/codearena/
        │   │   ├── CodeArenaApplication.java
        │   │   ├── config/                  # JwtProperties, OpenApiConfig, AdminSeeder
        │   │   ├── controller/              # Auth, Contest, Problem, Submission, Leaderboard
        │   │   ├── dto/                     # Request/Response records
        │   │   ├── entity/                  # JPA entities & domain enums
        │   │   ├── exception/               # Custom exceptions & GlobalExceptionHandler
        │   │   ├── repository/              # Spring Data JPA repositories
        │   │   ├── security/                # JWT filter, service, SecurityConfig
        │   │   └── service/                 # Business logic, JudgeService, LeaderboardService
        │   └── resources/
        │       ├── application.yml
        │       ├── db/migration/V1__init_schema.sql
        │       └── static/index.html        # Interactive web dashboard
        └── test/
            ├── java/com/dinesh/codearena/   # Unit & end-to-end integration tests
            └── resources/application-test.yml
```

## Database Schema

Managed by Flyway (`V1__init_schema.sql`) with 5 normalized tables:

1. `users` — accounts, BCrypt password hashes, roles (`PARTICIPANT`, `ADMIN`)
2. `contests` — contest schedule (`CHECK (end_time > start_time)`), `penalty_minutes`, creator FK
3. `problems` — problem statement, difficulty, points, unique `(contest_id, code)`
4. `contest_registrations` — unique `(contest_id, user_id)`
5. `submissions` — unique `idempotency_key`, verdict, execution time, and composite indexes on `(contest_id, user_id, problem_id, submitted_at)` and `(contest_id, verdict)`

## Getting Started

### Option 1: Local Docker PostgreSQL

```bash
cd codearena-backend
docker compose up -d
./mvnw spring-boot:run
```

### Option 2: Cloud PostgreSQL (Neon) / Custom Environment

Set environment variables (or create a gitignored `src/main/resources/application-local.yml` and run with `--spring.profiles.active=local`):

```bash
export DB_URL="jdbc:postgresql://<host>/<db>?sslmode=require&channelBinding=require"
export DB_USERNAME="<username>"
export DB_PASSWORD="<password>"
export JWT_SECRET="<at-least-32-character-secret>"
```

Optional admin account bootstrap on startup:

```bash
export ADMIN_SEED_ENABLED=true
export ADMIN_USERNAME=admin
export ADMIN_EMAIL=admin@codearena.local
export ADMIN_PASSWORD="StrongPassword123!"
```

### Run Tests

```bash
cd codearena-backend
./mvnw test
```

## Key API Endpoints

| Method | Endpoint | Auth | Description |
| --- | --- | --- | --- |
| `POST` | `/api/auth/register` | Public | Register participant & receive JWT |
| `POST` | `/api/auth/login` | Public | Sign in with username or email |
| `GET` | `/api/auth/me` | Bearer | Get authenticated user profile |
| `GET` | `/api/contests` | Public | List contests with live status |
| `POST` | `/api/contests` | `ADMIN` | Create a contest |
| `POST` | `/api/contests/{contestId}/register` | Bearer | Register for a contest |
| `GET` | `/api/contests/{contestId}/problems` | Public | List contest problems |
| `POST` | `/api/contests/{contestId}/problems` | `ADMIN` | Add a problem to a contest |
| `POST` | `/api/contests/{contestId}/submissions` | Bearer | Submit code with `Idempotency-Key` |
| `GET` | `/api/contests/{contestId}/submissions` | Bearer | List your (or all, for `ADMIN`) submissions |
| `GET` | `/api/contests/{contestId}/leaderboard` | Public | Compute live ICPC leaderboard |

