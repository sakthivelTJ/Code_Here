# Deploying NQT MASTER on Railway

Follow these steps to deploy from your GitHub repo (`sakthivelTJ/Code_Here`):

## 1. Create a Railway Project & Add MySQL
1. In Railway, click **New Project** -> **Database** -> **Add MySQL**.
2. Wait for the MySQL service to become **Online**.

## 2. Deploy the Backend Service (`backend/`)
1. Click **+ New** -> **GitHub Repo** -> select `sakthivelTJ/Code_Here`.
2. Open **Settings** -> set **Root Directory** to `backend`.
   - Railway automatically uses `backend/railway.toml` + `backend/Dockerfile` and checks `/api/health`.
3. Open **Variables** and add:
   - `MYSQLHOST=${{MySQL.MYSQLHOST}}`
   - `MYSQLPORT=${{MySQL.MYSQLPORT}}`
   - `MYSQLDATABASE=${{MySQL.MYSQLDATABASE}}`
   - `MYSQLUSER=${{MySQL.MYSQLUSER}}`
   - `MYSQLPASSWORD=${{MySQL.MYSQLPASSWORD}}`
   - `JWT_SECRET=<generate a random 32+ char string>`
   - `CORS_ALLOWED_ORIGINS=https://<your-frontend-domain>.up.railway.app`
   - Optional Admin bootstrap:
     - `ADMIN_EMAIL=<your-admin-email>`
     - `ADMIN_PASSWORD=<strong-password>`
   - Optional Gemini AI:
     - `GEMINI_ENABLED=true`
     - `GEMINI_API_KEY=<your-gemini-key>`
   - Optional Judge0 (RapidAPI or external VPS, since self-hosted Judge0 needs privileged Docker):
     - `JUDGE0_ENABLED=true`
     - `JUDGE0_API_URL=https://judge0-ce.p.rapidapi.com`
     - `JUDGE0_API_KEY=<your-rapidapi-key>`
4. Under **Settings -> Networking**, click **Generate Domain** (e.g., `https://nqt-backend.up.railway.app`).
5. Under **Settings -> Deploy**, ensure **Serverless / App Sleeping** is **OFF** so timed exams stay active.

## 3. Deploy the Frontend Service (`frontend/`)
1. Click **+ New** -> **GitHub Repo** -> select `sakthivelTJ/Code_Here`.
2. Open **Settings** -> set **Root Directory** to `frontend`.
3. Open **Variables** and add:
   - `VITE_API_BASE_URL=https://<your-backend-domain>.up.railway.app/api`
   - `VITE_APP_NAME=NQT MASTER`
4. Under **Settings -> Networking**, click **Generate Domain** and copy that URL back into the backend's `CORS_ALLOWED_ORIGINS` variable.
