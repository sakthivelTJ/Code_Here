# Code_Here (NQT MASTER) — AI-Powered Placement Examination Platform

**Live Application:** [https://codehere-production.up.railway.app/](https://codehere-production.up.railway.app/)

**Current Stage:** All 8 Phases Complete — Production-Ready Code_Here Platform (Auth, Question Bank, Quant Generators, Exam Engine, Monaco + OnlineCompiler/Judge0, Gemini/OpenAI Pattern-Guided AI + 10-Step Validator, Recharts Analytics + Adaptive/Weakness, Admin Governance + Docker)

> Practice exam formats in NQT MASTER are configurable preparation models inspired by TCS NQT hiring patterns and are not affiliated with or guaranteed to match official company hiring drives.

---

## 1. Phase 1 Architecture & Folder Structure

```
d:\AI NQT EXAM\
├── .env.example              # Environment variable template (copy to .env)
├── .gitignore
├── README.md
├── database\
│   └── init.sql              # Optional SQL script to create nqt_master database
├── backend\                  # Java 21 + Spring Boot 3.4.5 + Spring Security + Flyway
│   ├── mvnw.cmd              # Maven Wrapper (no global Maven install required)
│   ├── pom.xml
│   └── src\main\
│       ├── java\com\nqtmaster\
│       │   ├── config\       # SecurityConfig, CorsConfig, AppProperties, DataInitializer
│       │   ├── security\     # JwtService, JwtAuthenticationFilter, CustomUserDetailsService
│       │   ├── common\       # GlobalExceptionHandler, ApiErrorResponse, custom exceptions
│       │   └── module\
│       │       ├── health\   # GET /api/health (includes MySQL connectivity check)
│       │       ├── auth\     # POST /api/auth/register, /login, /refresh
│       │       └── user\     # User, UserProfile, Role entities & /api/users/me
│       └── resources\
│           ├── application.yml
│           └── db\migration\V1__init_auth_schema.sql
└── frontend\                 # React + TypeScript + Vite + Tailwind CSS
    ├── package.json
    └── src\
        ├── config\           # appConfig.ts
        ├── context\          # AuthContext.tsx
        ├── services\         # apiClient.ts (JWT + refresh interceptor), authService, healthService
        └── pages\            # LandingPage, LoginPage, RegisterPage, DashboardPage, ExamSelectionPage
```

---

## 2. Prerequisites

- **Java JDK 21+** (`java -version`)
- **Node.js 20+** and **npm** (`node -v`, `npm -v`)
- **MySQL Server 8.0** running locally on port `3306`
- **Git** (`git --version`)
- *(Maven is bundled via `backend\mvnw.cmd` — no separate Maven install needed.)*

---

## 3. Setup Instructions (Beginner Guide)

### Step 1: Configure Environment Variables
1. Copy `.env.example` to `.env` in the project root (`d:\AI NQT EXAM\.env`).
2. Open `.env` and set your local MySQL credentials:
   ```env
   DB_HOST=localhost
   DB_PORT=3306
   DB_NAME=nqt_master
   DB_USERNAME=root
   DB_PASSWORD=your_actual_mysql_password
   JWT_SECRET=replace-with-a-long-random-secret-at-least-32-characters
   ```
3. Leave `GEMINI_ENABLED=false` and `JUDGE0_ENABLED=false` for Phase 1.

### Step 2: Start Local MySQL & Create Database
Ensure MySQL 8.0 Windows service is running, then optionally run `database\init.sql` (or let Spring Boot auto-create `nqt_master` via `createDatabaseIfNotExist=true`):
```sql
CREATE DATABASE IF NOT EXISTS nqt_master
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;
```
Flyway automatically runs `V1__init_auth_schema.sql` on backend startup to create `roles`, `users`, and `user_profiles`.

### Optional Admin Access (For Phase 2 Question Bank Management)
To sign in as an Administrator (`/admin/questions`), either:
- Set `ADMIN_EMAIL` and `ADMIN_PASSWORD` in `.env` before starting the backend, **or**
- Promote an existing user in MySQL:
  ```sql
  UPDATE users
  SET role_id = (SELECT id FROM roles WHERE name = 'ROLE_ADMIN')
  WHERE email = 'your_email@example.com';
  ```

### Step 3: Start the Backend (Spring Boot)
Open a terminal in `d:\AI NQT EXAM\backend`:
```powershell
.\mvnw.cmd spring-boot:run
```
Backend runs at `http://localhost:8080`.

### Step 4: Start the Frontend (React + Vite)
Open a second terminal in `d:\AI NQT EXAM\frontend`:
```powershell
npm install
npm run dev
```
Frontend runs at `http://localhost:5173`.

---

## 4. Phase 1 REST API Endpoints

| Method | Endpoint | Auth | Description |
|--------|----------|------|-------------|
| `GET` | `/api/health` | Public | Service & MySQL connectivity status + integration readiness |
| `POST` | `/api/auth/register` | Public | Register new candidate (`ROLE_CANDIDATE`), returns JWT tokens |
| `POST` | `/api/auth/login` | Public | Authenticate user, returns access & refresh JWT tokens |
| `POST` | `/api/auth/refresh` | Public | Exchange valid refresh token for new JWT tokens |
| `GET` | `/api/users/me` | Bearer JWT | Get authenticated user profile |
| `PUT` | `/api/users/me` | Bearer JWT | Update authenticated user profile |
| `GET` | `/api/questions` | Bearer JWT | Filterable, paginated questions (answers hidden for candidates) |
| `GET` | `/api/questions/categories` | Bearer JWT | Syllabus categories across all 5 exam sections |
| `GET` | `/api/questions/stats` | Bearer JWT | Approved/pending/section/difficulty counts |
| `POST` | `/api/questions` | Admin JWT | Create a new verified question |
| `PUT` | `/api/questions/{id}` | Admin JWT | Update an existing question |
| `PATCH` | `/api/questions/{id}/status` | Admin JWT | Approve, reject, or archive a question |
| `DELETE` | `/api/questions/{id}` | Admin JWT | Delete a question |
| `POST` | `/api/questions/import/json` | Admin JWT | Bulk import JSON question array (deduplicated) |
| `POST` | `/api/questions/import/csv` | Admin JWT | Bulk import CSV question file (deduplicated) |
| `GET` | `/api/exams` | Bearer JWT | List configurable practice exam packs and sections |
| `POST` | `/api/exams/generate` | Bearer JWT | Generate randomized exam with difficulty filter, seed & shuffled options |
| `GET` | `/api/exams/{attemptId}/questions` | Bearer JWT | Fetch generated attempt questions (no answer keys exposed) |
| `GET` | `/api/exams/attempts` | Bearer JWT | List candidate's generated/past attempts |
| `POST` | `/api/exams/generators/preview` | Bearer JWT | Preview a deterministic seeded Quant question |
| `POST` | `/api/exams/{attemptId}/start` | Bearer JWT | Start or recover an active exam session with server timer |
| `POST` | `/api/exams/{attemptId}/responses` | Bearer JWT | Auto-save answer, mark-for-review, time spent (+ practice explanation) |
| `POST` | `/api/exams/{attemptId}/advance-section` | Bearer JWT | Advance to next section in section-locked Real Exams |
| `POST` | `/api/exams/{attemptId}/proctor-events` | Bearer JWT | Record tab-switch, focus-loss, fullscreen-exit, copy/paste events |
| `POST` | `/api/exams/{attemptId}/submit` | Bearer JWT | Server-side grading & final submission |
| `GET` | `/api/exams/{attemptId}/results` | Bearer JWT | Detailed score, breakdowns, proctor log, and solution review |
| `GET` | `/api/coding/status` | Bearer JWT | Check whether Judge0 sandbox is enabled and configured |
| `GET` | `/api/coding/problems` | Bearer JWT | List coding problems (sample test cases only; hidden cases masked) |
| `POST` | `/api/coding/run` | Bearer JWT | Execute code against public sample test cases via Judge0 |
| `POST` | `/api/coding/submit` | Bearer JWT | Evaluate against sample + hidden test cases with partial scoring & feedback |
| `GET` | `/api/coding/submissions/{id}` | Bearer JWT | Fetch submission verdict & masked test results |
| `GET` | `/api/ai/generation-status` | Bearer JWT | AI provider readiness, daily quota, pool threshold & recent logs |
| `GET` | `/api/ai/patterns` | Bearer JWT | TCS Question Pattern Analyzer syllabus insights |
| `POST` | `/api/ai/generate-questions` | Admin JWT | Trigger batch AI question generation + 10-step validation |
| `GET` | `/api/ai/validation-logs` | Admin JWT | Inspect validation pass/reject audit trail |
| `POST` | `/api/ai/explanations` | Bearer JWT | Fetch cached AI explanation (or fallback to verified bank explanation) |
| `GET` | `/api/analytics/dashboard` | Bearer JWT | Overall KPIs, attempt trends, strong/weak topics & recommendations |
| `GET` | `/api/analytics/weaknesses` | Bearer JWT | Weakness detection diagnostics & prioritized study roadmap |
| `GET` | `/api/analytics/recommendations` | Bearer JWT | Adaptive difficulty profiles per section & next mock guidance |
| `PUT` | `/api/analytics/adaptive` | Bearer JWT | Enable or pause adaptive difficulty calibration |
| `GET` | `/api/admin/dashboard` | Admin JWT | Platform KPIs, recent coding submissions & audit logs |
| `GET` | `/api/admin/users` | Admin JWT | List users & roles |
| `PATCH` | `/api/admin/users/{id}` | Admin JWT | Enable/disable user or change role |
| `POST` | `/api/admin/questions/approve` | Admin JWT | Batch approve questions |
| `POST` | `/api/admin/questions/reject` | Admin JWT | Batch reject questions |
| `PUT` | `/api/admin/exam-settings/{id}` | Admin JWT | Configure exam pack duration, marks, negative marking & locks |
| `GET` / `PUT` | `/api/admin/settings` | Admin JWT | Configure AI pool threshold, daily Gemini limit & background jobs |
| `GET` | `/api/admin/audit-logs` | Admin JWT | View admin & security audit trail |

---

## 6. Docker Full-Stack Deployment (Optional)

Once Docker Desktop is installed:
```powershell
docker compose up --build -d
```
Access the app at `http://localhost:5173` (proxied to Spring Boot + MySQL 8.0).
To also run self-hosted Judge0 CE:
```powershell
docker compose -f docker-compose.judge0.yml up -d
```

## 7. Railway Deployment
**Visit Live App:** [https://codehere-production.up.railway.app/](https://codehere-production.up.railway.app/)

See [docs/RAILWAY_DEPLOY.md](docs/RAILWAY_DEPLOY.md) for step-by-step instructions to deploy MySQL + Backend + Frontend on Railway.

---

## 5. Running Automated Backend Tests

```powershell
cd d:\AI NQT EXAM\backend
.\mvnw.cmd test
```
