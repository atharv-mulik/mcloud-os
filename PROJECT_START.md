# MCLOUD Tooling + Production OS — Local Setup & Start Guide

This guide explains what to install on Windows and how to start all services locally.

---

## 1. Prerequisites (What to Install Locally)

Install the following tools before starting:

1. **Java Development Kit (JDK 21+)**
   - Verify: `java -version`
2. **Apache Maven (3.9+)**
   - Verify: `mvn -version`
3. **Node.js (v20+ / v22+) & npm**
   - Verify: `node -v` and `npm -v`
4. **Python (3.11+ / 3.12+)**
   - Verify: `python --version`
5. **Docker Desktop** (for PostgreSQL 16, Redis 7, and MinIO S3 object storage)
   - Verify: `docker --version` and `docker compose version`
   - Make sure Docker Desktop is **running** before starting the database containers.

---

## 2. Environment Configuration

Open PowerShell in the project root (`C:\Users\Atharv\.gemini\antigravity\scratch\mcloud-os`) and create your `.env` file:

```powershell
cd C:\Users\Atharv\.gemini\antigravity\scratch\mcloud-os
Copy-Item .env.example .env
```

*(Optional)* To use live **Google Gemini API** for drawing & PO extraction, open `.env` and set `GEMINI_API_KEY=<your-gemini-key>`. If left blank, the AI service automatically uses its deterministic mock extractor.

---

## 3. Start Infrastructure (PostgreSQL, Redis, MinIO)

In PowerShell from the project root:

```powershell
cd C:\Users\Atharv\.gemini\antigravity\scratch\mcloud-os
docker compose up -d
```

Verify containers are healthy:

```powershell
docker compose ps
```

- **PostgreSQL**: `localhost:5432` (db: `mcloud`, user: `mcloud`, password: `mcloud_dev_password`)
- **Redis**: `localhost:6379`
- **MinIO S3 API**: `http://localhost:9000` (Console: `http://localhost:9001`)

---

## 4. Start the Python AI & CAD Service (Port 8000)

Open a **new PowerShell terminal**:

```powershell
cd C:\Users\Atharv\.gemini\antigravity\scratch\mcloud-os\ai-service
python -m venv .venv
.\.venv\Scripts\Activate.ps1
pip install -r requirements.txt
uvicorn app.main:app --host 0.0.0.0 --port 8000 --reload
```

Check health: open `http://localhost:8000/health` in your browser.

---

## 5. Start the Spring Boot Backend (Port 8080)

Open a **new PowerShell terminal**:

```powershell
cd C:\Users\Atharv\.gemini\antigravity\scratch\mcloud-os\backend
mvn spring-boot:run
```

> **Note:** On corporate/proxy networks if Maven reports a PKIX SSL certificate error, run:
> `mvn "-Djavax.net.ssl.trustStoreType=WINDOWS-ROOT" spring-boot:run`

Flyway will automatically run `V1__init_schema.sql` and `V2__seed_reference_data.sql` on startup.
Check health: `http://localhost:8080/actuator/health`

---

## 6. Start the React Frontend (Port 5173)

Open a **new PowerShell terminal**:

```powershell
cd C:\Users\Atharv\.gemini\antigravity\scratch\mcloud-os\frontend
npm install
npm run dev
```

> **Note:** On corporate/proxy networks if `npm install` reports a leaf signature SSL error, run:
> `$env:NODE_OPTIONS="--use-system-ca"; npm install`

Open the application in your browser at:
**`http://localhost:5173`**

---

## 7. Running Tests

- **Backend Unit Tests**:
  ```powershell
  cd C:\Users\Atharv\.gemini\antigravity\scratch\mcloud-os\backend
  mvn test
  ```
- **Python AI Service Tests**:
  ```powershell
  cd C:\Users\Atharv\.gemini\antigravity\scratch\mcloud-os\ai-service
  .\.venv\Scripts\Activate.ps1
  pytest -q
  ```
- **Frontend Production Build Check**:
  ```powershell
  cd C:\Users\Atharv\.gemini\antigravity\scratch\mcloud-os\frontend
  npm run build
  ```
- **Playwright E2E Tests** (with backend, database, and frontend running):
  ```powershell
  cd C:\Users\Atharv\.gemini\antigravity\scratch\mcloud-os\frontend
  npx playwright install chromium
  npx playwright test
  ```