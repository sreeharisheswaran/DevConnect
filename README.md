# DevConnect: Spring Boot Lab 01 (Group A)

Starter repository: `https://github.com/ayushsharmasst/DevConnect-2` (Group A).  
Do not submit the starter repository link — connect this local repository to your own GitHub repository before pushing and submitting.

## Setup
Requirements: JDK 17+ and PostgreSQL.

1. Create the development database and a separate test database (so integration tests never touch development data):

```sql
-- run in psql as a superuser
CREATE USER devconnect_a WITH PASSWORD 'choose-a-password';
CREATE DATABASE devconnecta OWNER devconnect_a;
CREATE DATABASE devconnecta_test OWNER devconnect_a;
```

2. Configure credentials via environment variables (never hardcode passwords or commit secrets):

```bash
export DB_PASSWORD='choose-a-password'      # PowerShell: $env:DB_PASSWORD='...'
./mvnw spring-boot:run                      # Windows: mvnw.cmd spring-boot:run
```

Optional overrides:
- App: `DB_URL` (default `jdbc:postgresql://localhost:5432/devconnecta`), `DB_USERNAME` (default `devconnect_a`), `DB_PASSWORD`
- Tests (`src/test/resources/application.properties`): `TEST_DB_URL` (default `jdbc:postgresql://localhost:5432/devconnecta_test`), `TEST_DB_USERNAME` (defaults to `DB_USERNAME` / `devconnect_a`), `TEST_DB_PASSWORD` (defaults to `DB_PASSWORD`)

Use a fresh database when running for the first time: Hibernate's `ddl-auto=update` does not repair columns or tables created by an older mapping.  
`src/main/resources/data.sql` seeds the default skills idempotently (`1` Java, `2` Spring Boot, `3` PostgreSQL, `4` React, `5` Docker).

## Endpoints (base `/api/v1`)
| Method | Developers | Projects | Success |
|---|---|---|---|
| POST | `/developers` | `/projects` | 201 |
| GET | `/developers` | `/projects` | 200 |
| GET | `/developers/{id}` | `/projects/{id}` | 200 |
| PUT | `/developers/{id}` | `/projects/{id}` | 200 |
| PATCH | `/developers/{id}` | `/projects/{id}` | 200 |
| GET | `/developers/search?skill=` | `/projects/search?skill=` | 200 |
| GET | | `/projects/developers/{developerId}` | 200 |

Health check endpoints: `GET /health`, `GET /api/v1/status`.

Error statuses:
- `400`: invalid input, blank required fields, invalid URL/email/phone, explicit `null` on a required PATCH field, or `null` inside `skillIds`.
- `404`: unknown developer, project, or skill ID.
- `409`: duplicate developer email or phone number.
- Lists and searches with no matches return `200 []`.

## Request DTO Fields
- **Developer (`CreateDeveloperRequestDTO` for POST, `UpdateDeveloperRequestDTO` for PUT):**
  - Required: `name` (2–100 chars), `email` (valid email, max 255), `phoneNumber` (E.164, 8–16 chars e.g. `+919876543210`), `bio` (max 2000), `yearsOfExperience` (`0` to `60`).
  - Optional: `githubUrl` (valid URL, max 255), `linkedInUrl` (valid URL, max 255), `skillIds` (list of existing skill IDs).
- **Project (`CreateProjectRequestDTO` for POST, `UpdateProjectRequestDTO` for PUT):**
  - Required: `title` (max 255), `description` (max 255), `ownerId` (POST only).
  - Optional: `githubUrl` (valid URL, max 255), `skillIds` (list of existing skill IDs).
- **PUT semantics (full update):** replaces all editable fields; omitted optional fields (`githubUrl`, `linkedInUrl`, `skillIds`) are cleared (`null` / empty).
- **PATCH semantics (`PatchDeveloperRequestDTO`, `PatchProjectRequestDTO`):**
  - Omitted fields remain unchanged.
  - Explicit `null` clears optional fields (`githubUrl`, `linkedInUrl`, `skillIds`) and returns `400` on required fields (`name`, `email`, `phoneNumber`, `bio`, `yearsOfExperience`, `title`, `description`).
- IDs and timestamps (`createdAt`, `updatedAt`) are server-controlled. Project `owner` cannot be changed (`ownerId` in project updates is ignored).

## Response DTO Fields
- **`DeveloperResponseDTO`:** `id`, `name`, `email`, `bio`, `yearsOfExperience`, `githubUrl`, `linkedinUrl`, `skills` (sorted skill names), `activeProjectCount` (owned projects count), `createdAt`, `updatedAt`. `phoneNumber` is excluded.
- **`ProjectResponseDTO`:** `id`, `title`, `description`, `githubUrl`, `techStack` (sorted skill names), `owner` (`DeveloperSummaryDTO` with `id` and `name`), `createdAt`. No recursive entity relationships are exposed.

## Business Rules
- Developer `email` and `phoneNumber` are unique (`409 Conflict` on duplicate create or conflicting update).
- Creating a project also inserts a `ProjectMember` row with role `OWNER`.
- `GET /api/v1/projects/developers/{developerId}` returns distinct projects the developer owns or is a member of (`404` if developer does not exist).
- Project titles do not have to be unique.

## Postman Collection
Included at `postman/DevConnect.postman_collection.json` (24 requests covering Developer & Project CRUD, PUT/PATCH omitted vs explicit `null`, required-field `null` validation, skill search, projects by developer, unknown IDs, and duplicates using dynamic `{{run}}`, `{{devId}}`, and `{{projectId}}` variables).

## Verification Status
Verified locally against PostgreSQL 19:
- [x] `mvnw.cmd -o clean compile` passed (29 main source files, JDK 17)
- [x] `mvnw.cmd -o test` passed (`34/34` tests across unit tests, `@WebMvcTest`, `DevConnectApplicationTests`, and `DevConnectPostgresIntegrationTest` against separate test database `devconnecta_test`)
- [x] Application started cleanly with `mvnw.cmd -o spring-boot:run` against `devconnecta` on port `8080`
- [x] All 24 request scenarios in `postman/DevConnect.postman_collection.json` verified via live HTTP calls against the running server (Collection Runner in Postman Desktop GUI optional if you want to run it visually; `newman` CLI was not installed)
- [x] Application stopped, restarted, and confirmed persisted developer and project records survived restart in PostgreSQL
