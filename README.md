# Learning Progress Tracker

A coordinator assigns training activities to candidates; candidates sign in, set their own password and keep their progress up to date. Cohort totals are always calculated from saved data.

Built as the PDI capstone project.

## Features

**Coordinator**
- Create and edit activities (title, topic, planned hours)
- Add candidates (name, unique email, cohort) and receive a one-time temporary password
- Reset a candidate's password (ends their active sessions)
- Assign activities (one assignment per learner and activity) and follow every learner's progress
- Cohort analytics: completion rate, status breakdown, per-learner progress, insights

**Candidate**
- Sign in, replace the temporary password, then open **My Training**
- Update each assignment: Not Started, In Progress or Completed
- Can only see and update their own training

## Tech stack

| Layer | Technology |
|---|---|
| Backend | Java, Spring Boot, Spring Data JPA (Hibernate), Spring Security (session login) |
| Database | MySQL (H2 in memory for automated tests) |
| Frontend | Angular (standalone components, signals), IBM Plex fonts |
| Build tools | Maven (wrapper included), npm |

## Project structure

```
LearningProgressTracker/
├── database/init.sql                 # optional database creation script
├── learning-tracker-backend/         # Spring Boot REST API (port 8080)
│   └── src/main/java/com/pdi/tracker/
│       ├── controllers/  services/  repositories/  models/  dto/
│       ├── security/     exception/  config/       util/
├── learning-tracker-frontend/        # Angular app (port 4200)
│   └── src/app/{core, shared, features}
└── README.md
```

## Prerequisites

- JDK 17 or newer
- MySQL 8 (running locally)
- Node.js LTS (22 or 24) and npm 10 or newer, plus the Angular CLI (`npm install -g @angular/cli`)
- Maven is optional: the project includes the Maven wrapper (`mvnw`)

## Configuration

### 1. Database
The application creates the `learning_tracker` database on first start. To create it yourself, run `database/init.sql` in MySQL. Tables are created automatically, and demo data is inserted on first run.

### 2. Backend settings
Secrets are **never committed**. Create `learning-tracker-backend/src/main/resources/application-local.properties` (it is git-ignored), using `application-local.properties.example` as a template:

```properties
spring.datasource.username=your_mysql_username
spring.datasource.password=your_mysql_password
app.coordinator.email=coordinator@example.com
app.coordinator.password=choose-a-strong-password-of-8-plus-characters
```

Alternatively set the environment variables `DB_USERNAME`, `DB_PASSWORD`, `COORDINATOR_EMAIL` and `COORDINATOR_PASSWORD`.

### 3. First coordinator
There is no public sign-up. On first start the application creates the coordinator account from `app.coordinator.email` and `app.coordinator.password`. The account is only created if it does not exist yet, so changing these values later does not change an existing coordinator's password.

## Run

**Backend** (terminal 1):
```powershell
cd learning-tracker-backend
.\mvnw.cmd spring-boot:run        # macOS/Linux: ./mvnw spring-boot:run
```

**Frontend** (terminal 2):
```powershell
cd learning-tracker-frontend
npm install
npm start
```

Open http://localhost:4200. The frontend dev server forwards `/api` to the backend through `proxy.conf.json`, so browser cookies and CSRF protection work without extra configuration.

Production build of the frontend: `npm run build`.

## Demo data
On first start, 8 activities, 6 learners and 18 assignments are created. Seeded learners have **locked accounts** (no committed credentials). To sign in as one, sign in as the coordinator, open **Learners**, use **Reset password**, and hand the one-time temporary password to the candidate.

## Tests

```powershell
cd learning-tracker-backend
.\mvnw.cmd test                   # macOS/Linux: ./mvnw test
```

Tests run against an in-memory H2 database, so MySQL and local settings are not needed. They cover required fields and hours validation, duplicate assignment and duplicate email prevention, invalid and expired credentials, first-login enforcement, logout and session expiry, coordinator-only actions, cross-candidate access denial, login rate limiting, and the full main workflow through the real security configuration.

## Demo walkthrough

1. Sign in as the coordinator and open the dashboard.
2. **Activities**: create or edit an activity.
3. **Learners**: add a candidate; note the one-time credentials. Add the same email again to see the duplicate rejection.
4. Open the candidate's page and assign an activity; try assigning it twice.
5. Sign out, then sign in as the candidate with the temporary password and set a new password.
6. Open **My Training** and change a status.
7. Sign in as the coordinator again: the dashboard and the learner page show the new progress.
8. As a candidate, open a coordinator URL (for example `/coordinator/learners`): you are redirected, and the API answers 403.
9. Coordinator **Reset password**: the candidate is signed out and must use the new temporary password.

## API (all under `/api/v1`)

| Method | Path | Access |
|---|---|---|
| POST | `/auth/login` | Public, rate-limited |
| POST | `/auth/change-password` | Signed-in user (204) |
| POST | `/auth/logout` | Signed-in user (204) |
| GET | `/activities` | Signed-in user |
| POST, PUT | `/activities`, `/activities/{id}` | Coordinator |
| GET, POST | `/learners` | Coordinator |
| POST | `/learners/{id}/reset-password` | Coordinator |
| GET | `/learners/{id}/assignments` | Coordinator |
| POST | `/assignments` | Coordinator |
| PATCH | `/assignments/{id}/status` | Owning candidate, or coordinator |
| GET | `/cohort-summary` | Coordinator |
| GET | `/me/assignments` | Candidate (after password setup) |

Errors return JSON `{ "status", "error", "message" }`: 400 validation, 401 unauthenticated or invalid credentials, 403 wrong role or someone else's data or unfinished password setup, 404 missing record, 409 duplicate, 429 too many login attempts.

## Security notes

- Passwords are stored as BCrypt hashes; hashes are never returned.
- Temporary passwords are random, shown once (`Cache-Control: no-store`) and expire after 24 hours.
- Until the first password change, a session can only change the password or sign out.
- Session cookie is HttpOnly and SameSite; sessions expire after 30 minutes of inactivity. CSRF protection uses the `XSRF-TOKEN` cookie and `X-XSRF-TOKEN` header (the login endpoint is exempt because no session exists yet).
- Login attempts are limited (5 failures per email and 20 per IP in 15 minutes).
- Roles and ownership are checked on the server for every request.
- **HTTPS is required outside localhost.** Terminate TLS in front of the app and set `server.servlet.session.cookie.secure=true`.

## Troubleshooting

| Problem | Fix |
|---|---|
| `Could not resolve placeholder 'DB_USERNAME'` | Create `application-local.properties` or set the environment variables |
| Postman POST returns 403 | Send the `X-XSRF-TOKEN` header with the value of the `XSRF-TOKEN` cookie |
| PowerShell blocks npm | `Set-ExecutionPolicy -Scope CurrentUser -ExecutionPolicy RemoteSigned` |
| npm `edgesOut` or `EBADENGINE` error | `npm install -g npm@11` |
| Seeded learner cannot sign in | Reset their password as coordinator |

## Assumptions and limitations

- Credentials are handed over manually; email delivery is out of scope.
- A coordinator may update any assignment's status; a candidate only their own.
- The login rate limiter is in memory and resets when the server restarts.
- `spring.jpa.hibernate.ddl-auto=update` is used for development convenience.