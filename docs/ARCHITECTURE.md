# NQT MASTER — System Architecture & Full-Stack Blueprint

> **Disclaimer:** NQT MASTER provides configurable practice examinations modeled on common TCS NQT structures. Practice packs and AI-generated questions are for preparation only and are not official TCS examination content or guarantees of hiring outcomes.

---

## 1. High-Level System Architecture

```
+-------------------------------------------------------------------+
|                        FRONTEND (React + TS)                      |
|  Vite + Tailwind CSS + Framer Motion + Monaco Editor + Recharts   |
|  Axios Client (Bearer JWT + Auto-Refresh + Centralized Errors)    |
+---------------------------------+---------------------------------+
                                  | REST / JSON (HTTPS / CORS)
                                  v
+-------------------------------------------------------------------+
|                  BACKEND API (Java 21 + Spring Boot)              |
|  Spring Security (Stateless JWT) | GlobalExceptionHandler | DTOs  |
|                                                                   |
|  +---------------+  +------------------+  +--------------------+  |
|  | Auth & Users  |  | Question Bank &  |  | Exam Engine &      |  |
|  | (Phase 1)     |  | Pattern Analyzer |  | Server Timers      |  |
|  +---------------+  +------------------+  +--------------------+  |
|  +---------------+  +------------------+  +--------------------+  |
|  | Adaptive &    |  | Analytics &      |  | Admin & Quota      |  |
|  | Weakness Eng. |  | Explanations     |  | Governance         |  |
|  +---------------+  +------------------+  +--------------------+  |
+--------+-------------------------+-----------------------+--------+
         | JPA / Flyway            | Async / Modular       | Isolated HTTP
         v                         v                       v
+-----------------+      +-------------------+    +-----------------+
|   MySQL 8.0     |      | Google Gemini API |    |  Judge0 Sandbox |
|  (nqt_master)   |      | (Optional/Async)  |    | (Docker/Isolated|
|  ACID + Indexes |      | Pre-gen & Explains|    |  Java/Py/C++ )  |
+-----------------+      +-------------------+    +-----------------+
```

### Core Architectural Principles
1. **Offline-Resilient Hybrid Question Engine:** Live exams **never** call Gemini synchronously. Pre-generated & validated questions live in MySQL (`questions`), supplemented by deterministic generators and automatic fallback when Gemini is disabled/unavailable.
2. **Server-Authoritative Integrity:** Exam timers, option-shuffle answer mappings, grading, and hidden coding test cases stay strictly on the backend.
3. **Zero Host Code Execution:** User code is never compiled or executed inside the Spring Boot JVM; all code runs in an isolated Judge0 sandbox.
4. **Modular AI Provider Boundary:** Gemini sits behind an interface (`AiQuestionProvider` / `AiExplanationProvider`) so additional LLM providers can be added without refactoring domain services.

---

## 2. Database ER Diagram (Full Platform Target)

```mermaid
erDiagram
    roles ||--o{ users : "assigned_to"
    users ||--|| user_profiles : "has"
    users ||--o{ exam_attempts : "takes"
    users ||--o{ coding_submissions : "submits"
    users ||--o{ adaptive_learning_profiles : "tracks"
    users ||--o{ user_topic_progress : "masters"
    users ||--o{ user_question_history : "saw"

    question_categories ||--o{ questions : "categorizes"
    question_sources ||--o{ questions : "labels"
    questions ||--o{ question_options : "contains"
    questions ||--o{ question_validation_results : "validated_by"
    questions ||--o{ ai_explanations : "cached_for"
    questions ||--o{ question_exposure_history : "tracks_usage"
    questions ||--o| coding_problems : "extends"

    coding_problems ||--o{ coding_test_cases : "verified_by"
    coding_problems ||--o{ coding_submissions : "tested_against"
    coding_submissions ||--o{ coding_test_results : "produces"

    exams ||--o{ exam_sections : "contains"
    exam_sections ||--o{ exam_questions : "slots"
    exams ||--o{ exam_attempts : "instantiated_as"
    exam_attempts ||--o{ user_responses : "records"
    exam_attempts ||--o| performance_analytics : "summarized_in"
```

### Entity Groups by Phase
- **Phase 1 (Implemented Now in `V1__init_auth_schema.sql`):**
  - `roles`, `users`, `user_profiles`
- **Phase 2–3 (Question Bank & Exam Engine):**
  - `question_categories`, `question_sources`, `questions`, `question_options`, `exams`, `exam_sections`, `exam_questions`, `exam_attempts`, `user_responses`, `user_question_history`, `question_exposure_history`
- **Phase 6 (Coding):**
  - `coding_problems`, `coding_test_cases`, `coding_submissions`, `coding_test_results`
- **Phase 7–11 (AI, Validation, Adaptive, Analytics, Admin):**
  - `question_generation_logs`, `question_validation_results`, `ai_explanations`, `adaptive_learning_profiles`, `user_topic_progress`, `performance_analytics`, `system_settings`, `audit_logs`

---

## 3. REST API Contracts

### Phase 1 (Implemented)
- `GET  /api/health` — Returns service health, MySQL `SELECT 1` status, and integration readiness flags (no secrets).
- `POST /api/auth/register` — Creates `ROLE_CANDIDATE` user + `user_profiles` row; returns `{ accessToken, refreshToken, tokenType, expiresInSeconds, user }`.
- `POST /api/auth/login` — Authenticates credentials with BCrypt; returns JWT pair + `user`.
- `POST /api/auth/refresh` — Validates refresh token; rotates access/refresh tokens.
- `GET  /api/users/me` — Returns current authenticated user & profile (`Authorization: Bearer <token>`).
- `PUT  /api/users/me` — Updates `fullName`, `targetRole`, `college`, `graduationYear`, `preferredLanguage`.

### Upcoming Phases (2–12)
- **Exams:** `GET /api/exams`, `POST /api/exams/generate`, `POST /api/exams/{id}/start`, `GET /api/exams/{id}/questions`, `POST /api/exams/{id}/responses`, `POST /api/exams/{id}/submit`
- **Question Bank:** `GET /api/questions`, `POST /api/questions`, `PUT /api/questions/{id}`, `DELETE /api/questions/{id}`
- **AI:** `POST /api/ai/generate-questions`, `POST /api/ai/explanations`, `GET /api/ai/generation-status`
- **Coding:** `POST /api/coding/run`, `POST /api/coding/submit`, `GET /api/coding/submissions/{id}`
- **Analytics:** `GET /api/analytics/dashboard`, `GET /api/analytics/performance`, `GET /api/analytics/weaknesses`, `GET /api/analytics/recommendations`
- **Admin:** `GET /api/admin/dashboard`, `POST /api/admin/questions/approve`, `POST /api/admin/questions/reject`, `PUT /api/admin/exam-settings`

---

## 4. 12-Phase Development Roadmap

1. **Phase 1 (Current):** Project architecture, React + Vite + Tailwind, Spring Boot + Security + JWT, MySQL + Flyway `roles/users/user_profiles`, Candidate Dashboard, `/api/health`.
2. **Phase 2:** Verified Question Bank schema (`categories`, `sources`, `questions`, `question_options`), Admin CRUD & CSV/JSON import.
3. **Phase 3:** Seeded randomized exam builder, difficulty mix (20/40/30/10), exposure tracking, recent-attempt exclusion, option shuffling.
4. **Phase 4:** Foundation examination UI & server-authoritative timer, palette, auto-save, refresh recovery.
5. **Phase 5:** Advanced Aptitude engine & configurable exam modes (Quick Mock, Foundation, Full NQT, Topic Practice).
6. **Phase 6:** Monaco Editor + Judge0 Docker integration (Java 11/17/21, Python 3, C++), hidden test-case grading.
7. **Phase 7:** Modular Gemini AI question generator + TCS Question Pattern Analyzer.
8. **Phase 8:** 10-step AI question validation pipeline + background pool-threshold refill + fallback.
9. **Phase 9:** Adaptive difficulty engine & weakness detection rules.
10. **Phase 10:** Recharts analytics dashboard + cached AI explanation engine + coding feedback engine.
11. **Phase 11:** Full Admin dashboard (user management, approvals, exam timers/marks, AI quota & execution logs).
12. **Phase 12:** Rate limiting, audit logging, security/load testing, and Docker Compose production packaging.
