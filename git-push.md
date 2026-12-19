# How to Push MCLOUD OS to a New GitHub Repository

Your local Git repository is already initialized and committed on the `main` branch inside:
`C:\Users\Atharv\.gemini\antigravity\scratch\mcloud-os`

Follow these steps to push it to GitHub:

---

## Step 1 — Create a New Empty Repository on GitHub

1. Open **https://github.com/new** in your browser.
2. Enter a **Repository name**, for example: `mcloud-os`.
3. Choose **Private** or **Public**.
4. **Important:** Leave **"Add a README file"**, **"Add .gitignore"**, and **"Choose a license"** **unchecked** (must be completely empty).
5. Click **Create repository**.
6. Copy the HTTPS URL shown on the page, e.g.:
   `https://github.com/<your-username>/mcloud-os.git`

---

## Step 2 — Connect Remote & Push (`main` branch)

Open PowerShell and run:

```powershell
cd C:\Users\Atharv\.gemini\antigravity\scratch\mcloud-os
git remote add origin https://github.com/<your-username>/mcloud-os.git
git branch -M main
git push -u origin main
```

*(Replace `<your-username>` with your actual GitHub username.)*

---

## Step 3 — Authenticate (If Prompted)

- When `git push` runs on Windows, Git Credential Manager will open a **Sign in with your browser** popup. Click it and authorize GitHub.
- If it asks for a password in the terminal instead, **do not use your GitHub account password**—create a **Personal Access Token (classic)** at **GitHub → Settings → Developer settings → Personal access tokens → Tokens (classic)** with the `repo` scope and paste that token as the password.

---

## Step 4 — Verify on GitHub

Refresh your GitHub repository page in the browser. You should see `backend/`, `ai-service/`, `frontend/`, `docs/`, `docker-compose.yml`, `PROJECT_START.md`, `DEPLOY.md`, and `git-push.md`.

> **Security Note:** Your `.env` file (containing `GEMINI_API_KEY` and local secrets) is listed in `.gitignore`, so Git will **never** upload it to GitHub. When deploying to Render, paste `GEMINI_API_KEY` directly into Render's Environment Variables dashboard.

---

## Pushing Future Changes

Whenever you make new edits later, run:

```powershell
cd C:\Users\Atharv\.gemini\antigravity\scratch\mcloud-os
git add .
git commit -m "Describe your update"
git push
```
