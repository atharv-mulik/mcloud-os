# MCLOUD Tooling + Production OS — Complete Free-Tier Deployment Guide

This guide walks you step-by-step through deploying the **entire MCLOUD OS platform** (Frontend, Spring Boot Backend, Python AI Service, PostgreSQL, Redis, and S3 Object Storage) for **$0 / Free** using free-tier cloud services and an OpenAI (or free OpenAI-compatible) LLM API.

---

## 1. Free-of-Cost Cloud Stack Overview

| Component | Free Cloud Provider | Free Tier Allowance |
| :--- | :--- | :--- |
| **Git Repository** | **GitHub** (github.com) | Unlimited public/private repos |
| **PostgreSQL 16 Database** | **Neon** (neon.tech) | 0.5 GB storage, serverless Postgres, SSL included |
| **Redis Cache / Queue** | **Upstash** (upstash.com) | 500K commands/month, TLS included |
| **S3 Object Storage** | **Cloudflare R2** (dash.cloudflare.com) | 10 GB storage/month, 0 egress fees (S3-compatible) |
| **Python AI Service (`ai-service`)** | **Render** (render.com) | Free Web Service (Docker), 512 MB RAM |
| **Spring Boot Backend (`backend`)** | **Render** (render.com) or **Koyeb** (koyeb.com) | Free Web Service (Docker), 512 MB RAM |
| **React Frontend (`frontend`)** | **Vercel** (vercel.com) | Free Hobby tier, global CDN, auto HTTPS |
| **LLM API (Drawing Extraction)** | **OpenAI** (platform.openai.com) *or* **Groq / Gemini** (free OpenAI-compatible endpoint) | Free tier on Groq/Gemini; pay-as-you-go on OpenAI |

> **Important Note on OpenAI API:** OpenAI itself requires billing credits after initial trial, **OR** you can use a **100% free OpenAI-compatible API** (such as **Google Gemini** or **Groq**) by setting `OPENAI_BASE_URL` and `OPENAI_MODEL` in the AI Service environment variables—no code changes needed.

---

## 2. Step 1 — Push Code to a New GitHub Repository

1. Go to **https://github.com/new** and create a new repository named `mcloud-os` (do **not** initialize with README or `.gitignore`).
2. Copy your repository URL (e.g. `https://github.com/<your-username>/mcloud-os.git`).
3. In PowerShell inside `C:\Users\Atharv\.gemini\antigravity\scratch\mcloud-os`, run:

```powershell
git remote add origin https://github.com/<your-username>/mcloud-os.git
git branch -M main
git push -u origin main
```

---

## 3. Step 2 — Create Free PostgreSQL Database (Neon)

1. Sign up at **https://neon.tech** (free, no credit card required).
2. Click **Create Project** → Name: `mcloud-os` → Postgres version: **16**.
3. On the **Connection Details** panel, copy the connection parts:
   - Host: e.g. `ep-xxxx.us-east-2.aws.neon.tech`
   - Database: `neondb` (or `mcloud`)
   - User: `neondb_owner`
   - Password: `<your-neon-password>`
4. Build your JDBC URL for Spring Boot:
   ```text
   jdbc:postgresql://<NEON_HOST>:5432/<NEON_DB>?sslmode=require
   ```
   *(Flyway will automatically create all tables and seed reference data on first startup.)*

---

## 4. Step 3 — Create Free Redis (Upstash)

1. Sign up at **https://upstash.com** (free, no credit card required).
2. Click **Create Database** → Type: **Regional** → Free Tier.
3. Copy the **Redis URL** (starts with `rediss://default:<password>@<host>:<port>`).
4. You will pass this to Spring Boot as `SPRING_DATA_REDIS_URL`.

---

## 5. Step 4 — Create Free S3-Compatible Storage (Cloudflare R2)

1. Sign up at **https://dash.cloudflare.com** → Go to **R2 Object Storage**.
2. Click **Create Bucket** → Name: `mcloud-files`.
3. Under **Settings → CORS Policy**, allow your Vercel frontend URL (and `http://localhost:5173`) for `GET`, `PUT`, `POST`, `HEAD` so browser file uploads work directly.
4. Go to **R2 → Manage R2 API Tokens → Create API Token** (Admin Read & Write).
5. Save these 3 values:
   - **Endpoint**: `https://<YOUR_CLOUDFLARE_ACCOUNT_ID>.r2.cloudflarestorage.com`
   - **Access Key ID**
   - **Secret Access Key**

---

## 6. Step 5 — Deploy Python AI Service (`ai-service`) on Render (Free)

1. Sign up at **https://render.com** and connect your GitHub account.
2. Click **New + → Web Service** → Select your `mcloud-os` repo.
3. Configure:
   - **Name:** `mcloud-ai-service`
   - **Root Directory:** `ai-service`
   - **Runtime:** `Docker`
   - **Instance Type:** `Free`
4. Add **Environment Variables**:
   - `AI_SERVICE_SHARED_SECRET`: generate a strong random string (save it—Spring Boot needs the exact same value)
   - **Option A (OpenAI):**
     - `OPENAI_API_KEY`: `sk-...`
     - `OPENAI_MODEL`: `gpt-4o-mini`
   - **Option B (100% Free LLM via Groq or Gemini OpenAI-compatible API):**
     - `OPENAI_API_KEY`: `<your-groq-or-gemini-key>`
     - `OPENAI_BASE_URL`: `https://api.groq.com/openai/v1` (or `https://generativelanguage.googleapis.com/v1beta/openai/`)
     - `OPENAI_MODEL`: `llama-3.1-8b-instant` (or `gemini-2.0-flash`)
5. Click **Create Web Service**.
6. Once live, copy its URL (e.g. `https://mcloud-ai-service.onrender.com`) and verify `https://mcloud-ai-service.onrender.com/health` returns `{"status":"ok"}`.

---

## 7. Step 6 — Deploy Spring Boot Backend (`backend`) on Render (Free)

1. In Render, click **New + → Web Service** → Select your `mcloud-os` repo.
2. Configure:
   - **Name:** `mcloud-os-backend`
   - **Root Directory:** `backend`
   - **Runtime:** `Docker`
   - **Instance Type:** `Free`
3. Add **Environment Variables**:
   - `SERVER_PORT`: `8080`
   - `SPRING_DATASOURCE_URL`: `jdbc:postgresql://<NEON_HOST>:5432/<NEON_DB>?sslmode=require`
   - `SPRING_DATASOURCE_USERNAME`: `<NEON_USER>`
   - `SPRING_DATASOURCE_PASSWORD`: `<NEON_PASSWORD>`
   - `SPRING_DATA_REDIS_URL`: `<UPSTASH_REDISS_URL>`
   - `JWT_SECRET`: a random 64+ character secret string
   - `MINIO_ENDPOINT`: `https://<YOUR_CLOUDFLARE_ACCOUNT_ID>.r2.cloudflarestorage.com`
   - `MINIO_ROOT_USER`: `<R2_ACCESS_KEY_ID>`
   - `MINIO_ROOT_PASSWORD`: `<R2_SECRET_ACCESS_KEY>`
   - `MINIO_BUCKET`: `mcloud-files`
   - `S3_REGION`: `auto`
   - `AI_SERVICE_URL`: `https://mcloud-ai-service.onrender.com`
   - `AI_SERVICE_SHARED_SECRET`: `<same-secret-as-ai-service>`
   - `CORS_ALLOWED_ORIGINS`: `https://*.vercel.app,http://localhost:5173`
4. Click **Create Web Service**.
5. Wait for Maven build + Flyway migrations to finish, then verify:
   `https://mcloud-os-backend.onrender.com/actuator/health` → `{"status":"UP"}`.

> **Free-Tier Tip:** Render Free services spin down after 15 minutes of inactivity and take ~30–50 seconds to wake on the first request. You can keep them warm with a free **UptimeRobot** (uptimerobot.com) HTTP monitor pinging `/actuator/health` and `/health` every 5 minutes.

---

## 8. Step 7 — Deploy React Frontend (`frontend`) on Vercel (Free)

1. Sign up at **https://vercel.com** and connect your GitHub account.
2. Click **Add New → Project** → Import your `mcloud-os` repo.
3. Configure:
   - **Root Directory:** `frontend`
   - **Framework Preset:** `Vite`
   - **Build Command:** `npm run build`
   - **Output Directory:** `dist`
4. Add **Environment Variable**:
   - `VITE_API_BASE_URL`: `https://mcloud-os-backend.onrender.com` *(no trailing slash)*
5. Click **Deploy**.
6. Once deployed, copy your Vercel URL (e.g. `https://mcloud-os.vercel.app`) and optionally update `CORS_ALLOWED_ORIGINS` on Render to include your exact Vercel domain.

---

## 9. Step 8 — Post-Deployment Smoke Test

1. Open your Vercel URL (`https://mcloud-os.vercel.app`).
2. Click **Register Now**, create a customer account, and verify you land on **Customer PUP → Portal Home**.
3. Create a project, upload a `.step` CAD file and a `.pdf` drawing with spec notes, and verify **AI Extraction** populates Material, Finish, Tolerance, and Inspection.
4. Confirm requirements, submit an RFQ, and verify your database + S3 + AI pipeline are working end-to-end.
