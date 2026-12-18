# MCLOUD Tooling + Production OS — System Architecture & API Contracts

## 1. High-Level Architecture

MCLOUD Tooling + Production OS is structured as a multi-service platform with a **Spring Boot modular monolith** core, a **Python FastAPI AI & CAD processing service**, a **React + TypeScript** SPA frontend, and shared infrastructure (**PostgreSQL**, **Redis**, **S3-compatible object storage / MinIO**).

```mermaid
flowchart LR
    UI["React + TS + Vite<br/>(Public Web, Customer PUP, Sales PUP, PM PUP, CRM)"]
    API["Spring Boot 3 (Java 21)<br/>Modular Monolith REST API"]
    AI["Python FastAPI Service<br/>(OpenCascade, PyMuPDF, PaddleOCR, LLM)"]
    PG[("PostgreSQL 16<br/>(Flyway Managed)")]
    RD[("Redis 7<br/>(Sessions, Jobs, Cache)")]
    S3[("S3 / MinIO<br/>(CAD, PDFs, POs, Docs)")]
    EXT["External Adapters<br/>(Zonos, Email, Payment, Carriers)"]

    UI -->|HTTPS / JSON + JWT| API
    API -->|JDBC / JPA| PG
    API -->|Redis Queue / Cache| RD
    API -->|Presigned URLs / S3 SDK| S3
    API -->|Internal HTTP + HMAC| AI
    AI -->|Read/Write Objects| S3
    API -->|Port Interfaces + Mock Adapters| EXT
```

### 1.1 Service Boundaries

1. **Frontend (`frontend/`)**:
   - React 18+, TypeScript, Vite, Tailwind CSS, shadcn/ui, React Router, TanStack Query, React Hook Form + Zod, Zustand (UI/layout state), Recharts (CRM forecast & pipeline charts).
   - Strict route guards by role (`CUSTOMER_EDITOR`, `CUSTOMER_APPROVER`, `SALES_ENGINEER`, `PM`, `CRM_USER`, `ADMIN`).
2. **Core Backend (`backend/`) — Java 21 + Spring Boot Modular Monolith**:
   - Single deployable Maven project organized into strict domain packages (modules) communicating via internal service interfaces and Spring application events:
     - `com.mcloud.auth`: Authentication, registration, JWT + refresh tokens, email verification, MFA/SSO hooks, RBAC, account isolation (`AccountScope`).
     - `com.mcloud.reference`: Admin-managed reference lists (processes, materials, finishes, tolerances, suppliers, HS duty rates, eligibility weights).
     - `com.mcloud.website`: Public lead capture, newsletter subscriptions, resource metadata.
     - `com.mcloud.project`: Projects, Customer PUP portal home, workflow stage state machine.
     - `com.mcloud.cad`: Master CAD & Drawing libraries, revision archive/restore, presigned S3 upload/download, async job dispatch to Python AI/CAD service.
     - `com.mcloud.requirements`: Per-design requirements, shared defaults, source tracking (`AI_EXTRACTED`, `CUSTOMER_CONFIRMED`, `CUSTOMER_MANUAL_EDIT`, `SE_UPDATED`), handoff audit, backend overrides.
     - `com.mcloud.eligibility`: Deterministic eligibility scoring engine (rule 6.1) and budgetary instant quote estimator (rule 6.2).
     - `com.mcloud.dfm`: DFM Lite topic viewer, Final DFM upload/linking, stakeholder invitations, comments, approvals.
     - `com.mcloud.quote`: Quote Builder, COGS/margin deterministic calculator (rule 6.3), family mold groups & allocation (rule 6.4), comparison mode, revision locking & optimistic concurrency (`@Version`), quote finalization, Zonos DDP integration.
     - `com.mcloud.order`: Checkout, PO/Card payment authorization, order submission, receipt generation (`ORD-######`), Sales Order Processing, PO extraction trigger, activation to PM.
     - `com.mcloud.pm`: Supplier release, Work Order & Packing Slip generation, shipping & tracking, quality, issue resolution, communication stack, contacts.
     - `com.mcloud.crm`: Accounts, contacts, opportunities, projects, 100k-capable indexed search, Kanban/forecast views, two-way sync, Reorder Cart & Reorder Quote generation.
     - `com.mcloud.document`: Immutable PDF generation (Formal Quotation 3-page PDF, Supplier WO, Packing Slip, Release Package) stored in S3.
     - `com.mcloud.audit`: Immutable audit log (`audit_logs`) and transactional notification outbox.
3. **AI & CAD Processing Service (`ai-service/`) — Python 3.11+ + FastAPI**:
   - **CAD Processor (OpenCascade / `OCP` / `cadquery`)**: Reads `.stp/.step/.igs/.iges` (and fallback metadata for `.sldprt/.sldasm`), computes exact bounding box (`mm` and `in`), volume, surface area, and renders PNG thumbnails to S3.
   - **OCR & Drawing Extractor (PyMuPDF + PaddleOCR)**: Extracts text blocks and title-block tables from `.pdf` drawings.
   - **LLM Structured Extractor (Configurable Provider: OpenAI / Mock)**: Converts raw drawing text, PO text, and RFQ notes into validated Pydantic JSON schemas with `confidence`, `evidence_snippet`, and `source_page`. Never mutates pricing, eligibility, or approvals.
   - **Background Worker (Redis / RQ or Celery)**: Handles heavy STEP/OCR jobs asynchronously and posts callbacks/updates to Spring Boot.

---

## 2. Security & Concurrency Architecture

- **Account-Level Isolation**: Every customer-facing query filters by `account_id` derived from the authenticated `SecurityContext`, never from client-supplied query params alone.
- **RBAC**:
  - `CUSTOMER_PRIMARY` / `CUSTOMER_EDITOR`: Customer PUP, edit customer fields, comment, invite stakeholders, submit order (subject to PO/DLM rules).
  - `CUSTOMER_APPROVER`: Final DFM approval only (cannot edit fields or comment).
  - `SALES_ENGINEER`: Sales PUP, CRM, overrides, Quote Builder, Zonos, Final DFM upload, Order Activation.
  - `PROJECT_MANAGER`: PM PUP, CRM, supplier release, WO/PS, shipping, quality, issues, comms, reorders.
  - `CRM_VIEWER` / `OPERATIONS` / `ACCOUNTING` / `MARKETING`: CRM read/pipeline access per role.
  - `ADMIN`: Reference data, supplier catalog, user/role management.
- **Concurrency & Locking**:
  - Optimistic locking (`version` column) on `quotes`, `quote_lines`, `design_requirements`, `orders`, and `crm_records` (`409 Conflict` on stale writes).
  - Quote revision lock (`is_locked = true`): enforced in backend service layer; any mutation to a locked quote returns `423 Locked` unless unlocked into a new revision (`revision + 1`).
- **File Security**:
  - Upload via short-lived S3 presigned `PUT` URLs with MIME/extension/size validation.
  - Download via short-lived S3 presigned `GET` URLs (e.g., 5-minute TTL), authorized per-request by account/role.

---

## 3. External Integration Ports & Mock Adapters

All external integrations sit behind Spring interfaces with a `@ConditionalOnProperty` toggle (`real` vs `mock` profile):
1. `ZonosDdpClient` → `MockZonosDdpAdapter` (implements rule 6.7 HS prefix table, clearly tagged `provider: "MOCK_ZONOS"`).
2. `PaymentGatewayClient` → `MockPaymentGatewayAdapter` (simulates PCI-tokenized card authorization without storing PAN/CVV).
3. `EmailNotificationClient` → `MockEmailAdapter` (persists rendered emails to `communication_logs` + `notification_outbox` for inspection).
4. `CarrierTrackingClient` → `MockCarrierTrackingAdapter` (returns deterministic tracking milestones for UPS/FedEx/DHL).
5. `LlmExtractionClient` (in Python `ai-service`) → `MockLlmAdapter` when `OPENAI_API_KEY` is absent, using regex + heuristic structured extraction with `mode: "mock"`.

---

## 4. Core REST API Contracts (`/api/v1`)

| Domain | Method & Path | Purpose | Auth / Role |
| :--- | :--- | :--- | :--- |
| **Auth** | `POST /api/v1/auth/register` | Register user + create/link Account + CRM lead | Public |
| | `POST /api/v1/auth/login` | Authenticate, return JWT + user profile | Public |
| | `POST /api/v1/auth/verify-email` | Verify email token | Public |
| | `POST /api/v1/auth/logout` | Invalidate refresh token / session | Authenticated |
| | `GET /api/v1/auth/companies/suggest?q=` | Suggest existing CRM companies (max 12) | Public |
| **Public Web** | `POST /api/v1/public/contact` | Contact / Quote inquiry → CRM lead | Public |
| | `POST /api/v1/public/newsletter` | Store newsletter subscription | Public |
| **Reference** | `GET /api/v1/reference/all` | Processes, materials, finishes, tolerances, suppliers | Authenticated |
| | `PUT /api/v1/admin/reference/{listType}` | Admin update of reference items | `ADMIN` |
| **Projects** | `GET /api/v1/projects` | List projects (account-scoped for customers) | Authenticated |
| | `POST /api/v1/projects` | Create project (Customer PUP or Offline RFQ) | Customer / Sales |
| | `GET /api/v1/projects/{id}` | Full project workspace aggregate | Scoped |
| | `PATCH /api/v1/projects/{id}/basics` | Update Portal Home basics, process, path, complexity | Scoped |
| **CAD & DWG** | `POST /api/v1/accounts/{accountId}/cad/presign` | Get presigned upload URL for CAD/PDF | Scoped |
| | `POST /api/v1/accounts/{accountId}/cad/confirm` | Register uploaded file, trigger Python CAD/OCR job | Scoped |
| | `POST /api/v1/accounts/{accountId}/cad/{cadId}/replace` | Replace with new revision + archive prior | Scoped |
| | `POST /api/v1/accounts/{accountId}/cad/{cadId}/restore/{archiveId}` | Restore archived revision | Scoped |
| | `POST /api/v1/projects/{id}/intake/confirm` | Confirm CAD/DWG selection → generate designs & lines | Scoped |
| **Requirements** | `GET /api/v1/projects/{id}/requirements` | Get all design requirements + handoff audit | Scoped |
| | `PUT /api/v1/projects/{id}/requirements/{designId}` | Update design requirement + track source | Scoped |
| | `POST /api/v1/projects/{id}/requirements/apply-shared` | Apply shared defaults to all/selected designs | Scoped |
| | `POST /api/v1/projects/{id}/eligibility/evaluate` | Run deterministic eligibility score & instant estimate | Scoped |
| **RFQ & DFM** | `POST /api/v1/projects/{id}/rfq/submit` | Submit RFQ → create Queue + CRM + Customer entry | Customer |
| | `POST /api/v1/projects/{id}/dfm/final/request` | Request Final Engineering Review | Customer |
| | `POST /api/v1/projects/{id}/dfm/final/upload` | Upload Final DFM PDF + supplier | `SALES_ENGINEER` |
| | `POST /api/v1/projects/{id}/dfm/final/accept` | Accept Final DFM | `CUSTOMER_EDITOR` / `APPROVER` |
| | `POST /api/v1/projects/{id}/stakeholders` | Invite stakeholder + send email | `CUSTOMER_EDITOR` |
| | `POST /api/v1/projects/{id}/dfm/comments` | Add DFM comment | `CUSTOMER_EDITOR` / Staff |
| **Sales & Quote** | `GET /api/v1/sales/rfq-queue` | List RFQ intake queue | `SALES_ENGINEER` |
| | `POST /api/v1/sales/rfq-queue/{rfqId}/complete` | Mark RFQ review complete | `SALES_ENGINEER` |
| | `GET /api/v1/quotes/{quoteId}` | Get Quote Builder full state | `SALES_ENGINEER` / Scoped |
| | `PUT /api/v1/quotes/{quoteId}/lines/{lineId}` | Update quote line + recalc COGS/margin | `SALES_ENGINEER` |
| | `POST /api/v1/quotes/{quoteId}/family-groups` | Create/update family mold group | `SALES_ENGINEER` |
| | `POST /api/v1/quotes/{quoteId}/zonos/calculate` | Calculate Zonos DDP package | `SALES_ENGINEER` |
| | `POST /api/v1/quotes/{quoteId}/finalize` | Finalize & lock quote revision | `SALES_ENGINEER` |
| | `POST /api/v1/quotes/{quoteId}/unlock` | Create next editable revision | `SALES_ENGINEER` |
| | `POST /api/v1/quotes/{quoteId}/print` | Generate immutable Formal Quotation PDF | `SALES_ENGINEER` |
| | `POST /api/v1/quotes/{quoteId}/overrides` | Record SE override in handoff audit | `SALES_ENGINEER` |
| **Orders** | `POST /api/v1/projects/{id}/orders` | Customer Place Order (`ORD-######`) | `CUSTOMER_EDITOR` / `APPROVER` |
| | `POST /api/v1/orders/{orderId}/po-extract` | Upload PO & trigger Python AI PO extraction | `SALES_ENGINEER` |
| | `POST /api/v1/orders/{orderId}/activate` | Activate order → push packages & create PM project | `SALES_ENGINEER` |
| **PM PUP** | `GET /api/v1/pm/projects/{projectId}` | Get PM workspace state | `PROJECT_MANAGER` |
| | `PUT /api/v1/pm/projects/{projectId}/release` | Update supplier, ship-to, dates, tooling COGS | `PROJECT_MANAGER` |
| | `POST /api/v1/pm/projects/{projectId}/documents/{type}` | Generate WO / PS / Release Package PDF | `PROJECT_MANAGER` |
| | `PUT /api/v1/pm/projects/{projectId}/shipping` | Update shipping & tracking | `PROJECT_MANAGER` |
| | `PUT /api/v1/pm/projects/{projectId}/quality` | Update quality status & inspection plan | `PROJECT_MANAGER` |
| | `POST /api/v1/pm/projects/{projectId}/issues` | Create/update issue record | `PROJECT_MANAGER` |
| | `POST /api/v1/pm/projects/{projectId}/communications/email-all` | Send & log email to stakeholders | `PROJECT_MANAGER` |
| **CRM & Reorder** | `GET /api/v1/crm/records` | Indexed search, filter, pagination, KPIs | Internal Staff |
| | `GET /api/v1/crm/records/{id}` | CRM record detail + linked packages | Internal Staff |
| | `GET /api/v1/crm/forecast` | Stage counts & revenue summary | Internal Staff |
| | `GET /api/v1/reorders/history` | Search previously shipped lines | Internal Staff |
| | `POST /api/v1/reorders/carts` | Create/update reorder cart | Internal Staff |
| | `POST /api/v1/reorders/carts/{cartId}/finalize` | Create `Sales-Driven Reorder` quote | Internal Staff |
| **UI Layout** | `GET/PUT /api/v1/users/me/layouts/{screenKey}` | Save/reset per-user panel layout | Authenticated |
