# MCLOUD Tooling + Production OS

Full-stack AI-powered enterprise platform for tooling and production manufacturing programs.

## Structure
- `backend/` — Java 21 + Spring Boot 3 modular monolith (REST API, Flyway, PostgreSQL, Redis, S3/MinIO)
- `ai-service/` — Python 3.11+ + FastAPI (OpenCascade CAD, PyMuPDF + PaddleOCR, configurable LLM)
- `frontend/` — React + TypeScript + Vite + Tailwind CSS + shadcn/ui + TanStack Query
- `docs/` — Architecture, Requirement Traceability Matrix, Database Schema, and Implementation Roadmap
- `docker-compose.yml` — PostgreSQL 16, Redis 7, MinIO (S3-compatible object storage)

## Quick Start (Infrastructure)
```powershell
copy .env.example .env
docker compose up -d postgres redis minio minio-init
```
