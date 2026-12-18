# MCLOUD Tooling + Production OS — Requirement Traceability Matrix (RTM) & Gap Analysis

## 1. Requirement Traceability Matrix

Every requirement from `MCLOUD Refresh v41 — Functional Requirements Document` is mapped to its backend module, database table(s), frontend route/view, and build phase.

### 1.1 Roles, Data & UI Cross-Cutting Requirements

| Req ID | Summary | Backend Module | Primary Tables | Frontend Area | Phase |
| :--- | :--- | :--- | :--- | :--- | :--- |
| FR-ROLE-01 | Authenticate before PUP/CRM access | `auth` | `users`, `user_sessions` | Auth Guard / Sign In | P1 |
| FR-ROLE-02 | Account-level isolation for customers | `auth`, all domain modules | `accounts`, `projects` | Customer PUP | P1 |
| FR-ROLE-03 | Internal staff role enforcement (Sales/PM/CRM) | `auth` | `users`, `roles` | Role Router | P1 |
| FR-ROLE-04 | Primary contact = Editor; Stakeholder = Editor/Approver | `dfm`, `auth` | `contacts`, `project_stakeholders` | Stakeholders | P1, P6 |
| FR-ROLE-05 | Editor comments/edits; Approver/Editor approves Final DFM | `dfm` | `dfm_comments`, `final_dfms` | DFM Lite / Final DFM | P6 |
| FR-ROLE-06 | SE overrides record user, time, field, old/new value | `requirements`, `audit` | `backend_overrides`, `audit_logs` | Handoff Mapping | P5 |
| FR-ROLE-07 | Persist assigned PM on project | `pm` | `pm_projects` | PM PUP | P7 |
| FR-DATA-01 | Server-side persistence for all entities | All | All tables | All | P1–P8 |
| FR-DATA-02 | Server-side sequence IDs (`PF`, `PFQ`, `RFQ`, `ORD`, etc.) | `common` | PostgreSQL sequences | All | P1 |
| FR-DATA-03 | Admin-maintained unified reference lists | `reference` | `reference_items`, `suppliers` | Admin / Dropdowns | P1 |
| FR-UI-01..10 | Role-filtered sidebar, status bar, color-coded origin, brand strip, editable layouts, in-page dialogs, XSS escaping, no dead links | `auth`, `users` | `user_panel_layouts` | AppShell, Sidebar, StatusBar | P1–P9 |

### 1.2 Website & Authentication (FR-WEB & FR-AUTH)

| Req ID | Summary | Backend Module | Primary Tables | Frontend Area | Phase |
| :--- | :--- | :--- | :--- | :--- | :--- |
| FR-WEB-01..06 | Public pages: Home, Services, Industries, Resources, Contact/Quote, Sign In, Register; pre-selected process | `website` | `reference_items` | `/`, `/services`, `/industries`, `/resources` | P2 |
| FR-WEB-07 | Real resource links / downloads | `website`, `document` | `resources` | `/resources` | P2 |
| FR-WEB-08 | Contact / Quote form creates CRM lead | `website`, `crm` | `crm_records`, `website_leads` | `/contact` | P2 |
| FR-WEB-09 | Newsletter subscription storage | `website` | `newsletter_subscriptions` | Footer | P2 |
| FR-WEB-10 | Org Chart page implemented or removed (Decision: build clean Org Chart or remove per PO) | `website` | — | `/org-chart` | P2 |
| FR-AUTH-01..09 | Remember process across login, real auth + lockout + reset, registration validation, company autocomplete (max 12), link to existing account, create CRM Account Registration lead, email verification, sign out clears state | `auth`, `crm` | `users`, `accounts`, `contacts`, `crm_records`, `email_verifications` | `/login`, `/register` | P1, P2 |

### 1.3 Customer PUP (FR-CPH, FR-CAD, FR-REQ, FR-ELIG, FR-IQ, FR-RFQ, FR-DFM, FR-STK, FR-FDFM, FR-CHK)

| Req ID | Summary | Backend Module | Primary Tables | Frontend Area | Phase |
| :--- | :--- | :--- | :--- | :--- | :--- |
| FR-CPH-01..06 | Program Basics, 8-process selector + inferred tooling asset, 3 quote paths, fit criteria, complexity rating | `project` | `projects` | `/customer/home` | P2 |
| FR-CAD-01..13 | Multi-file CAD/PDF upload, filename parsing, OpenCascade dims/thumbnail, drawing matching, OCR/LLM extraction, metadata cards, delete/replace/archive/restore, confirm intake | `cad`, `ai-service` | `cad_files`, `cad_archives`, `drawings`, `design_requirements`, `quote_lines` | `/customer/cad-upload`, `/customer/cad-confirm` | P3 |
| FR-REQ-01..07 | Shared defaults, per-design requirements, Custom follow-ups, Apply to Selected/All, source tracking, path routing | `requirements` | `design_requirements`, `handoff_audits` | `/customer/requirements` | P4 |
| FR-ELIG-01..03 | Deterministic additive risk scoring (rule 6.1), 8 checks Met/Review, route Instant / DFM Lite / Guided | `eligibility` | `eligibility_evaluations` | `/customer/eligibility` | P4 |
| FR-IQ-01..04 | Budgetary tooling range (rule 6.2), non-purchasable gate, Send for Final Engineering Review | `eligibility`, `dfm` | `projects`, `quotes`, `rfq_queue` | `/customer/instant-quote` | P4 |
| FR-RFQ-01..06 | Summary of RFQ, Send for RFQ (`Customer-Driven`), stay in Customer PUP, Customer Quotes/Projects list, empty state, CRM Handoff | `project`, `crm` | `rfqs`, `rfq_queue`, `crm_records` | `/customer/rfq-summary`, `/customer/projects`, `/customer/crm-handoff` | P4 |
| FR-DFM-01..03 | DFM Lite 9-topic interactive viewer, printable | `dfm` | `dfm_topics`, `projects` | `/customer/dfm-lite` | P6 |
| FR-STK-01..04 | Invite/remove stakeholders (email sent), comments shared across DFM Lite & Final DFM, Email All Stakeholders | `dfm`, `audit` | `project_stakeholders`, `dfm_comments`, `communication_logs` | `/customer/stakeholders` | P6 |
| FR-FDFM-01..06 | Final DFM PDF upload by SE, customer review, Editor edits, Approver/Editor acceptance, Purchasable gate | `dfm`, `quote` | `final_dfms`, `quotes` | `/customer/final-dfm` | P6 |
| FR-CHK-01..08 | Place Order, selectable approved lines (all stay visible), Bill/Ship To + Add Address, totals, PO upload or Card auth, Submit Order (`ORD-######`), lock quote, Order Receipt | `order`, `quote` | `orders`, `order_lines`, `addresses`, `quotes` | `/customer/place-order`, `/customer/order-receipt` | P6 |

### 1.4 Sales PUP (FR-SQ, FR-QB, FR-MAP, FR-ZON, FR-OP)

| Req ID | Summary | Backend Module | Primary Tables | Frontend Area | Phase |
| :--- | :--- | :--- | :--- | :--- | :--- |
| FR-SQ-01..07 | RFQ Intake Queue (row-specific routing), Mark Complete (updates CRM), Offline RFQ (`Sales-Driven`), Guided RFQ Workspace (separate SE tooling fields), Talk to an Engineer | `project`, `crm` | `rfq_queue`, `projects`, `crm_records` | `/sales/rfq-queue`, `/sales/offline-rfq`, `/sales/guided-workspace`, `/sales/talk-to-engineer` | P5 |
| FR-QB-01..17 | 9-panel Quote Builder, per-user layout, Quote Header, Quote Lines reorder/compare, Active Line, Tooling COGS/Margin, Production Qty Breaks, Family Mold Groups & allocation (rule 6.4), Comparison Mode (21 fields), Printed Output Summary, Preview/Print PDF, Finalize, Lock Revision enforcement, Backend Translation | `quote`, `document` | `quotes`, `quote_lines`, `quote_qty_breaks`, `family_mold_groups`, `user_panel_layouts` | `/sales/quote-builder` | P5 |
| FR-MAP-01..04 | Handoff Mapping per line, priority source tags, free-text SE overrides, timestamped override history | `requirements` | `handoff_audits`, `backend_overrides` | `/sales/handoff-mapping` | P5 |
| FR-ZON-01..06 | Zonos DDP per-line calculation, toggle, confidence grading, real/mock adapter, auto-recalc, Push to PM PUP | `quote` | `zonos_packages`, `zonos_line_items` | `/sales/zonos-ddp` | P5, P9 |
| FR-OP-01..07 | Sales Final DFM Review, Order Processing (Bill/Ship, PO upload + AI extraction + Accept Extracted Fields), Activate → push packages & create PM project, CRM Sync, Order Workspace | `order`, `pm`, `crm`, `ai-service` | `orders`, `pm_pricing_packages`, `pm_projects`, `crm_records` | `/sales/final-dfm`, `/sales/order-processing`, `/sales/crm-sync`, `/sales/order-workspace` | P6, P7 |

### 1.5 PM PUP, CRM, Reorder, Documents & NFRs

| Req ID | Summary | Backend Module | Primary Tables | Frontend Area | Phase |
| :--- | :--- | :--- | :--- | :--- | :--- |
| FR-PM-01..10 | PM Bill/Ship + Add Address, supplier selection, Ship To & method, release table (tooling COGS only), Upload Revision sync, start/ship dates/PM notes/assigned PM, WO/PS/Release PDFs, Start Reorder, read-only pushed packages | `pm`, `document`, `cad` | `pm_projects`, `pm_release_lines`, `suppliers`, `addresses` | `/pm/project-management` | P7 |
| FR-PM-11..16 | Shipping & Tracking, Quality, Issue Resolution (separate issue records), Communication Stack, Contacts (Primary + CCs), per-user panel layouts | `pm`, `audit` | `pm_shipments`, `pm_quality`, `pm_issues`, `communication_logs`, `project_stakeholders` | `/pm/shipping`, `/pm/quality`, `/pm/issues`, `/pm/communications`, `/pm/contacts` | P7 |
| FR-CRM-01..12 | Unified CRM DB, 220ms debounced search (100k scale), paged results, KPI tiles, List & Kanban (Sales + PM boards), Record Detail, Forecast Summary, Record/Customer/Company pages, real project loading, two-way sync | `crm` | `accounts`, `contacts`, `crm_records`, `crm_timeline_events` | `/crm`, `/crm/records/:id`, `/crm/customers/:id`, `/crm/companies/:id` | P8 |
| FR-RO-01..08 | Search real shipped lines, Reorder Cart (single-account guard, confirm replace), qty/price validation, included subtotal, Finalize Reorder (`Sales-Driven Reorder`, carry requested ship date) | `crm`, `quote` | `reorder_carts`, `reorder_cart_lines`, `quotes` | `/crm/reorder-cart` | P8 |
| FR-DOC-01..12 | 3-page Formal Quotation PDF, Supplier Work Order (COGS only), Packing Slip (ordered qty), Release Package, no stray text | `document` | `generated_documents` | Download / Print | P5, P7 |
| NFR-01..13 | RBAC, MFA/SSO, encrypted S3 + expiring URLs, ITAR/PCI boundaries, audit logs, <1s CRM search, concurrency, WCAG 2.1 AA, backups/retries, admin config, USD/mm+in/TZ | All | `audit_logs`, `reference_items` | All | P1–P9 |

---

## 2. Conflicting Requirements & Prototype Defects Resolved in Design

1. **Inconsistent Order Totals (10.2 #1, Rule 6.6)**:
   - *Resolution*: Configurable `order_total_mode` in `reference_settings` (defaulting to `TOOLING_PLUS_FIRST_BREAK` while awaiting PO sign-off; supports `TOOLING_ONLY` or `TOOLING_PLUS_ALL_SELECTED`). One shared `PricingCalculatorService` computes all totals across Quote Builder, Order Processing, Place Order, and Order Receipt.
2. **Finalize vs Approve Gate (10.2 #2)**:
   - *Resolution*: `Finalize Quote` locks commercial pricing and sets status to `AWAITING_DFM_ACCEPTANCE` if Final DFM is uploaded-but-unaccepted, or `PURCHASABLE` if accepted. `Submit Order` strictly requires `PURCHASABLE` + Final DFM accepted.
3. **Conflicting Reference Lists (10.2 #4, #5, #6, #7)**:
   - *Resolution*: Single canonical `reference_items` table for Processes (8 portal processes mapped to Website product groups), Materials (including TPE + Custom), Finishes (`SPI-A1`, `SPI-A2`, `SPI-A3`, `SPI-B1`, `SPI-B2`, `SPI-B3`, `SPI-C3`, `Custom` — so `SPI-A*` rules fire consistently), Shipping Methods, and Suppliers.
4. **PM Backend COGS Overwriting Production COGS (FR-PM-05)**:
   - *Resolution*: Separate `tooling_cogs` and `production_qty_breaks` columns; PM release COGS edits only `tooling_cogs` on the release line.
5. **PM Issue Resolution Overwriting Contact/Notes (FR-PM-13)**:
   - *Resolution*: Dedicated `pm_issues` table with `status`, `owner_user_id`, `title`, `notes`, `created_at`, `resolved_at`.
6. **Broken Prototype Features (10.1 #1–9)**:
   - All 9 missing actions (`Order Workspace`, `Add Address`, `Accept Extracted Fields`, `Submit Order` receipt/locking, `Move to PM`, `Org Chart`, `Contact/Newsletter`, `PM dates/notes/owner`, clean PDF templates) are implemented in full.

---

## 3. Open Product Owner Decisions (Tracked as Configurable Settings)

Because the FRD leaves 8 items open (Section 10.3), our backend isolates each behind an admin-configurable policy or explicit flag so we never hard-code an unapproved business rule:
1. **Order Value Formula**: Configurable (`TOOLING_PLUS_FIRST_BREAK` default).
2. **Eligibility Weights & Instant Estimate Constants**: Stored in `reference_items` / `pricing_rules` tables, editable by `ADMIN`.
3. **Approver Requirement**: Configurable `require_designated_approver_for_order` (default `false` — Editor or Approver can approve, matching FR-ROLE-05).
4. **CRM Ownership**: In-house PostgreSQL CRM is the system of record, with an outbound/inbound `CrmSyncAdapter` port for future external CRM sync.
5. **Customer Visibility of Sales Review & Email Notification**: Configurable `show_sales_review_status_to_customer` (default `true`) and `notify_sales_on_rfq_submit` (default `true`).
6. **Revision After `Rev Z`**: Implemented as Excel-style base-26 (`Rev Z` → `Rev AA`), with optional numeric revision support.
7. **Zonos DDP Customer Visibility**: Configurable `show_zonos_ddp_on_customer_quote` (default `true`).
8. **Reorder Flexibility**: Configurable `allow_reorder_spec_overrides` (default `true` for qty/ship date, locked for tooling/supplier unless `SALES_ENGINEER` or `PM` unlocks).
