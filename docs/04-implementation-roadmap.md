# MCLOUD Tooling + Production OS — Phased Implementation Roadmap

This roadmap follows the exact 9-phase sequence required by the project specification. Each phase delivers working, tested vertical slices (DB migration + Spring Boot API + Python AI/CAD where applicable + React UI + automated tests).

## Phase 1: Architecture, Database, Authentication & RBAC
- Initialize multi-service repository (`backend/`, `ai-service/`, `frontend/`, `docker-compose.yml` with PostgreSQL 16, Redis 7, MinIO S3).
- Configure Spring Boot 3 (Java 21), Flyway migrations (`V1__init_schema.sql`), Spring Security JWT + BCrypt, account-level isolation, RBAC, email verification tokens, lockout, and staff MFA/SSO hooks.
- Seed admin-configurable `reference_items` and `suppliers`.
- Build React + Vite + Tailwind + shadcn/ui shell: role-filtered Sidebar, StatusBar, BrandStrip, Login & Register pages with company autocomplete (`max 12`).
- **Tests**: JUnit 5 + Testcontainers PostgreSQL auth/RBAC/isolation tests.

## Phase 2: Public Website & Customer PUP Portal Home
- Build MCLOUD Public Website: Home, Services (pre-selecting process), Industries, Resource Center (real downloads), Contact/Quote (creates CRM lead), Newsletter, Org Chart.
- Build Customer PUP Portal Home: Program Basics, 8-process selector + inferred tooling asset, 3 quote paths, fit criteria, complexity rating.
- **Tests**: Integration tests for lead capture, newsletter, and project creation; Playwright public-to-login flow.

## Phase 3: CAD Processing, OCR & LLM Integration
- Build Python FastAPI `ai-service`: OpenCascade STEP/IGES bounding-box (`mm` & `in`) and PNG thumbnail renderer; PyMuPDF + PaddleOCR drawing extractor; Configurable LLM (OpenAI / Mock fallback) structured JSON extractor with confidence & evidence.
- Build Spring Boot S3 presigned upload/download, Master CAD & Drawing libraries, filename parser (rule 6.10), drawing matcher (rule 6.11), revision replace/archive/restore, and CAD Intake Confirmation.
- **Tests**: Python pytest for STEP/OCR/LLM schema validation; Spring Boot CAD library & revision lifecycle tests.

## Phase 4: Eligibility, Requirements & RFQ
- Build Requirements by Design: shared defaults, per-design editing, Custom follow-up fields, Apply to Selected/All, source tracking (`AI_EXTRACTED`, `CUSTOMER_CONFIRMED`, `CUSTOMER_MANUAL_EDIT`).
- Build deterministic Eligibility Engine (rule 6.1) and Budgetary Instant Quote (rule 6.2) with Final Engineering Review request.
- Build Summary of RFQ, Send for RFQ (`Customer-Driven`), Customer Quotes/Projects list, and CRM Handoff.
- **Tests**: Deterministic unit tests for all 20 eligibility conditions and instant quote ranges.

## Phase 5: Sales PUP & Quote Builder
- Build Sales PUP: RFQ Intake Queue (row-level routing + Mark Complete), Offline RFQ (`Sales-Driven`), Guided RFQ Workspace (separate SE fields), Talk to an Engineer.
- Build Quote Builder: 9-panel layout with per-user drag/resize persistence, Quote Header, Quote Lines, Active Line, Tooling Specifics, Production Qty Breaks (rule 6.3), Family Mold Groups & allocation (rule 6.4), Comparison Mode (21 fields), Printed Output Summary, Finalize & Revision Locking (`423 Locked`), Quote Handoff Mapping + SE overrides.
- Build Formal Quotation 3-page PDF generator (`PREVIEW ONLY · NOT ISSUED` vs immutable issued PDF).
- **Tests**: Pricing/margin/family allocation unit tests, optimistic locking & revision lock API tests.

## Phase 6: Final DFM & Customer Checkout
- Build DFM Lite (9-topic interactive viewer, printable), Stakeholder Management (Editor/Approver invites, shared comments, Email All), and Final DFM Review (SE upload + Customer acceptance gate).
- Build Place Order & Order Receipt (`ORD-######`): selectable approved lines, Bill/Ship To + Add Address, PO upload or PCI-tokenized Card auth, `Submit Order` gate, quote revision lock.
- **Tests**: End-to-end DFM acceptance gate and order submission tests.

## Phase 7: PM PUP & Supplier Release
- Build Sales Order Processing (PO extraction + Accept Extracted Fields + Activate → push packages & create PM project).
- Build PM PUP: Project Management (supplier selection, Ship To, Shipping Method, release table with tooling-only COGS, Upload Revision sync, start/ship dates, PM notes, assigned PM), Supplier Work Order (COGS only), Packing Slip (ordered qty), and combined Release Package PDFs.
- Build PM Shipping & Tracking, Quality, Issue Resolution (`pm_issues`), Communication Stack, Contacts (Primary + CCs), and per-user panel layouts.
- **Tests**: PDF content verification (no customer prices on WO, no stray text), PM release & issue CRUD tests.

## Phase 8: CRM & Reorder
- Build CRM module: 100k-record-capable indexed search (220ms debounce), paged list, KPI tiles, Sales & PM Kanban boards, Forecast Summary, Record/Customer/Company pages, real project loading, two-way sync.
- Build Reorder flow: search real shipped lines, Reorder Cart (single-account guard, validation), Finalize Reorder (`Sales-Driven Reorder`, carry requested ship date).
- **Tests**: CRM search performance & Reorder Cart validation tests.

## Phase 9: External Integrations, Security & E2E Verification
- Wire/verify Zonos DDP (real/mock adapter + auto-recalc + PM push), Carrier Tracking, Email, and Payment adapters.
- Security audit: expiring S3 URLs, ITAR/PCI boundary checks, XSS escaping, audit log completeness.
- Full Playwright E2E test covering the complete acceptance journey:
  `Registration → Project → CAD Upload → AI Extraction → Requirements → RFQ → Sales Review → Quote → Final DFM → Acceptance → Order → Activation → PM Project → Supplier Release → Shipment → CRM Closure → Reorder`.
