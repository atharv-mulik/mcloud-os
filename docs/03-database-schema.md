# MCLOUD Tooling + Production OS — PostgreSQL Database Schema

All tables use `UUID` primary keys (`gen_random_uuid()`), `TIMESTAMPTZ` audit timestamps, and PostgreSQL sequences for business identifiers (`PF`, `PFQ`, `RFQ`, `ORD`, `RC`, `RQ`).

```mermaid
erDiagram
    ACCOUNTS ||--o{ CONTACTS : has
    ACCOUNTS ||--o{ PROJECTS : owns
    ACCOUNTS ||--o{ CAD_FILES : stores
    ACCOUNTS ||--o{ DRAWINGS : stores
    ACCOUNTS ||--o{ CRM_RECORDS : tracks
    USERS ||--o| CONTACTS : links
    PROJECTS ||--o{ DESIGN_REQUIREMENTS : contains
    PROJECTS ||--o{ QUOTES : has
    PROJECTS ||--o{ PROJECT_STAKEHOLDERS : invites
    PROJECTS ||--o| FINAL_DFMS : has
    PROJECTS ||--o| PM_PROJECTS : hands_off_to
    QUOTES ||--o{ QUOTE_LINES : contains
    QUOTES ||--o{ FAMILY_MOLD_GROUPS : groups
    QUOTES ||--o| ZONOS_PACKAGES : estimates
    QUOTES ||--o{ ORDERS : receives
    ORDERS ||--o{ ORDER_LINES : includes
    PM_PROJECTS ||--o{ PM_RELEASE_LINES : releases
    PM_PROJECTS ||--o{ PM_ISSUES : tracks
    CRM_RECORDS ||--o{ REORDER_CARTS : starts
```

## 1. Sequences & Reference Tables

```sql
CREATE SEQUENCE seq_crm_pf_id START 101000;        -- PF101000
CREATE SEQUENCE seq_quote_pfq_id START 107907;     -- PFQ107907
CREATE SEQUENCE seq_project_pf_id START 107198;    -- PF-107198
CREATE SEQUENCE seq_rfq_id START 482913;           -- RFQ-482913
CREATE SEQUENCE seq_order_id START 310552;         -- ORD-310552

CREATE TABLE reference_items (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    category VARCHAR(64) NOT NULL, -- PROCESS, MATERIAL, COLOUR, FINISH, TOLERANCE, INSPECTION, TOOL_LIFE, LEAD_TIME, SHIPPING_METHOD, HS_RATE, ELIGIBILITY_RULE
    code VARCHAR(64) NOT NULL,
    label VARCHAR(160) NOT NULL,
    metadata JSONB NOT NULL DEFAULT '{}'::jsonb,
    sort_order INT NOT NULL DEFAULT 0,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    UNIQUE (category, code)
);

CREATE TABLE suppliers (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name VARCHAR(120) NOT NULL UNIQUE,
    default_terms VARCHAR(64) DEFAULT 'Net 60',
    is_default BOOLEAN NOT NULL DEFAULT FALSE,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
```

## 2. Accounts, Contacts, Users & Auth

```sql
CREATE TABLE accounts (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    company_name VARCHAR(200) NOT NULL,
    email_domain VARCHAR(160),
    industry VARCHAR(80),
    address TEXT,
    state VARCHAR(64),
    is_itar_controlled BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX idx_accounts_company_domain ON accounts (LOWER(company_name), LOWER(email_domain));

CREATE TABLE contacts (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    account_id UUID NOT NULL REFERENCES accounts(id),
    first_name VARCHAR(100) NOT NULL,
    last_name VARCHAR(100) NOT NULL,
    email VARCHAR(200) NOT NULL,
    phone VARCHAR(40),
    mobile VARCHAR(40),
    job_role VARCHAR(80),
    default_rights VARCHAR(20) NOT NULL DEFAULT 'EDITOR', -- EDITOR | APPROVER
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE users (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    contact_id UUID REFERENCES contacts(id),
    account_id UUID REFERENCES accounts(id), -- NULL for internal staff
    email VARCHAR(200) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    role VARCHAR(40) NOT NULL, -- CUSTOMER_EDITOR, CUSTOMER_APPROVER, SALES_ENGINEER, PROJECT_MANAGER, CRM_USER, ADMIN
    email_verified BOOLEAN NOT NULL DEFAULT FALSE,
    mfa_enabled BOOLEAN NOT NULL DEFAULT FALSE,
    sso_subject VARCHAR(200),
    failed_login_attempts INT NOT NULL DEFAULT 0,
    locked_until TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE email_verifications (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    token VARCHAR(128) NOT NULL UNIQUE,
    expires_at TIMESTAMPTZ NOT NULL,
    verified_at TIMESTAMPTZ
);

CREATE TABLE user_panel_layouts (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    screen_key VARCHAR(80) NOT NULL,
    layout_json JSONB NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (user_id, screen_key)
);
```

## 3. Projects, CAD, Drawings & Requirements

```sql
CREATE TABLE projects (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    project_code VARCHAR(32) NOT NULL UNIQUE, -- PF-######
    account_id UUID NOT NULL REFERENCES accounts(id),
    primary_contact_id UUID REFERENCES contacts(id),
    assigned_pm_user_id UUID REFERENCES users(id),
    rfq_origin VARCHAR(40) NOT NULL, -- CUSTOMER_DRIVEN, SALES_DRIVEN, SALES_DRIVEN_REORDER
    rfq_origin_source VARCHAR(120) NOT NULL,
    target_process VARCHAR(80),
    inferred_tooling_asset VARCHAR(64),
    quote_path VARCHAR(32) NOT NULL DEFAULT 'GUIDED', -- INSTANT, GUIDED, ENGINEERING
    engineering_help_requested BOOLEAN NOT NULL DEFAULT FALSE,
    complexity VARCHAR(32) NOT NULL DEFAULT 'MEDIUM',
    end_use_description TEXT,
    upload_notes TEXT,
    flow_stage VARCHAR(64) NOT NULL DEFAULT 'Portal Intake',
    purchasable_status VARCHAR(64) NOT NULL DEFAULT 'Non-purchasable',
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE cad_files (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    cad_code VARCHAR(24) NOT NULL, -- CAD#
    account_id UUID NOT NULL REFERENCES accounts(id),
    file_name VARCHAR(255) NOT NULL,
    s3_key VARCHAR(512) NOT NULL,
    thumbnail_s3_key VARCHAR(512),
    part_name VARCHAR(200),
    part_number VARCHAR(100),
    revision VARCHAR(16) NOT NULL DEFAULT 'Rev A',
    dims_mm VARCHAR(100),
    dims_in VARCHAR(100),
    geometry_metadata JSONB DEFAULT '{}'::jsonb,
    processing_status VARCHAR(32) NOT NULL DEFAULT 'PENDING', -- PENDING, COMPLETED, FAILED
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE cad_archives (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    cad_file_id UUID NOT NULL REFERENCES cad_files(id) ON DELETE CASCADE,
    prior_file_name VARCHAR(255) NOT NULL,
    prior_s3_key VARCHAR(512) NOT NULL,
    prior_part_name VARCHAR(200),
    prior_part_number VARCHAR(100),
    prior_revision VARCHAR(16) NOT NULL,
    archive_reason TEXT,
    replaced_by_user_id UUID REFERENCES users(id),
    superseded_by_file VARCHAR(255),
    superseded_by_revision VARCHAR(16),
    status VARCHAR(32) NOT NULL DEFAULT 'Superseded',
    archived_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE drawings (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    drawing_code VARCHAR(24) NOT NULL, -- DWG#
    account_id UUID NOT NULL REFERENCES accounts(id),
    matched_cad_file_id UUID REFERENCES cad_files(id) ON DELETE SET NULL,
    file_name VARCHAR(255) NOT NULL,
    s3_key VARCHAR(512) NOT NULL,
    extracted_material VARCHAR(120),
    extracted_finish VARCHAR(120),
    extracted_tolerance VARCHAR(120),
    extracted_inspection VARCHAR(120),
    extraction_confidence NUMERIC(4,3),
    extraction_evidence JSONB DEFAULT '{}'::jsonb,
    processing_status VARCHAR(32) NOT NULL DEFAULT 'PENDING',
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE design_requirements (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    project_id UUID NOT NULL REFERENCES projects(id) ON DELETE CASCADE,
    cad_file_id UUID NOT NULL REFERENCES cad_files(id),
    drawing_id UUID REFERENCES drawings(id),
    part_name VARCHAR(200),
    part_number VARCHAR(100),
    revision VARCHAR(16),
    material VARCHAR(100),
    material_grade VARCHAR(120),
    colour VARCHAR(80),
    pms_code VARCHAR(64),
    finish VARCHAR(80),
    custom_finish VARCHAR(160),
    texture VARCHAR(80),
    tolerance VARCHAR(80),
    critical_dimensions TEXT,
    inspection VARCHAR(100),
    custom_inspection VARCHAR(160),
    inspection_notes TEXT,
    tool_life VARCHAR(64),
    family_mold_allowed BOOLEAN DEFAULT FALSE,
    gating_restrictions TEXT,
    lead_time VARCHAR(64),
    qty_1 INT DEFAULT 1000,
    qty_2 INT DEFAULT 2500,
    qty_3 INT DEFAULT 10000,
    ai_summary TEXT,
    source_map JSONB NOT NULL DEFAULT '{}'::jsonb, -- field -> AI_EXTRACTED | CUSTOMER_CONFIRMED | CUSTOMER_MANUAL_EDIT | SE_UPDATED
    se_tooling_optimisation JSONB DEFAULT '{}'::jsonb, -- separate SE mold type, runner, gate, internal finish
    version BIGINT NOT NULL DEFAULT 0,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE backend_overrides (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    project_id UUID NOT NULL REFERENCES projects(id) ON DELETE CASCADE,
    design_requirement_id UUID REFERENCES design_requirements(id),
    field_name VARCHAR(80) NOT NULL,
    prior_value TEXT,
    new_value TEXT,
    actor_user_id UUID NOT NULL REFERENCES users(id),
    actor_name VARCHAR(160) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
```

## 4. Quotes, Family Molds, Zonos, DFM & Orders

```sql
CREATE TABLE quotes (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    quote_number VARCHAR(32) NOT NULL UNIQUE, -- PFQ###### or RQ-YYMMDD-###
    project_id UUID NOT NULL REFERENCES projects(id),
    revision INT NOT NULL DEFAULT 1,
    is_locked BOOLEAN NOT NULL DEFAULT FALSE,
    is_finalized BOOLEAN NOT NULL DEFAULT FALSE,
    quote_date DATE NOT NULL DEFAULT CURRENT_DATE,
    valid_till DATE,
    incoterms VARCHAR(40) DEFAULT 'DDP',
    payment_terms VARCHAR(100) DEFAULT '50/50 Tooling, Net 30 Parts',
    pricing_display_mode VARCHAR(64) DEFAULT 'Unit pricing + line totals',
    duties_taxes_shipping NUMERIC(14,2) NOT NULL DEFAULT 0,
    customer_notes TEXT,
    internal_notes TEXT,
    disclaimer TEXT,
    terms_conditions TEXT,
    preview_status VARCHAR(32) DEFAULT 'Not Previewed',
    print_status VARCHAR(32) DEFAULT 'Not Issued',
    issued_pdf_s3_key VARCHAR(512),
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE family_mold_groups (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    quote_id UUID NOT NULL REFERENCES quotes(id) ON DELETE CASCADE,
    group_code VARCHAR(24) NOT NULL, -- FG#
    name VARCHAR(120) NOT NULL,
    allocation_mode VARCHAR(32) NOT NULL DEFAULT 'EQUAL', -- EQUAL, ANNUAL_VOLUME, MOQ
    shared_tool_cost NUMERIC(14,2) NOT NULL DEFAULT 0,
    include_on_printed_quote BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE quote_lines (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    quote_id UUID NOT NULL REFERENCES quotes(id) ON DELETE CASCADE,
    design_requirement_id UUID REFERENCES design_requirements(id),
    family_group_id UUID REFERENCES family_mold_groups(id) ON DELETE SET NULL,
    sort_order INT NOT NULL DEFAULT 0,
    include_on_printed_quote BOOLEAN NOT NULL DEFAULT TRUE,
    design_name VARCHAR(200),
    part_number VARCHAR(100),
    revision VARCHAR(16),
    file_name VARCHAR(255),
    process VARCHAR(80),
    material VARCHAR(100),
    colour VARCHAR(80),
    finish VARCHAR(80),
    texture VARCHAR(80),
    tolerance VARCHAR(80),
    hs_code VARCHAR(32),
    tooling_strategy VARCHAR(64) DEFAULT 'Standalone tool',
    cavitation INT DEFAULT 1,
    tool_number VARCHAR(64),
    tool_steel VARCHAR(64) DEFAULT 'P20',
    lead_time VARCHAR(64),
    tooling_supplier_cogs NUMERIC(14,2) NOT NULL DEFAULT 0,
    tooling_margin_pct NUMERIC(5,1) NOT NULL DEFAULT 30.0,
    customer_tool_price NUMERIC(14,2) NOT NULL DEFAULT 0,
    nre_cost NUMERIC(14,2) NOT NULL DEFAULT 0,
    annual_volume INT DEFAULT 0,
    moq INT DEFAULT 0,
    batch_size INT DEFAULT 0,
    zonos_ddp_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    line_notes TEXT
);

CREATE TABLE quote_qty_breaks (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    quote_line_id UUID NOT NULL REFERENCES quote_lines(id) ON DELETE CASCADE,
    break_order INT NOT NULL,
    qty INT NOT NULL,
    supplier_cogs NUMERIC(14,4) NOT NULL DEFAULT 0,
    margin_pct NUMERIC(5,1) NOT NULL DEFAULT 34.0,
    unit_price NUMERIC(14,2) NOT NULL DEFAULT 0
);

CREATE TABLE zonos_packages (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    quote_id UUID NOT NULL UNIQUE REFERENCES quotes(id) ON DELETE CASCADE,
    provider VARCHAR(40) NOT NULL DEFAULT 'MOCK_ZONOS',
    mode VARCHAR(32) NOT NULL DEFAULT 'MOCK',
    confidence VARCHAR(20) NOT NULL DEFAULT 'LOW',
    total_adders NUMERIC(14,2) NOT NULL DEFAULT 0,
    line_breakdown JSONB NOT NULL DEFAULT '[]'::jsonb,
    calculated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    pushed_to_pm_at TIMESTAMPTZ
);

CREATE TABLE project_stakeholders (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    project_id UUID NOT NULL REFERENCES projects(id) ON DELETE CASCADE,
    name VARCHAR(160) NOT NULL,
    email VARCHAR(200) NOT NULL,
    role VARCHAR(80),
    rights VARCHAR(20) NOT NULL DEFAULT 'EDITOR', -- EDITOR | APPROVER
    is_primary_pm_contact BOOLEAN NOT NULL DEFAULT FALSE,
    is_cc_pm_contact BOOLEAN NOT NULL DEFAULT FALSE,
    invited_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE final_dfms (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    project_id UUID NOT NULL UNIQUE REFERENCES projects(id) ON DELETE CASCADE,
    supplier_name VARCHAR(120),
    file_name VARCHAR(255),
    s3_key VARCHAR(512),
    uploaded_by_user_id UUID REFERENCES users(id),
    uploaded_at TIMESTAMPTZ,
    accepted BOOLEAN NOT NULL DEFAULT FALSE,
    accepted_by_user_id UUID REFERENCES users(id),
    accepted_at TIMESTAMPTZ
);

CREATE TABLE dfm_comments (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    project_id UUID NOT NULL REFERENCES projects(id) ON DELETE CASCADE,
    author_user_id UUID NOT NULL REFERENCES users(id),
    author_name VARCHAR(160) NOT NULL,
    author_rights VARCHAR(20) NOT NULL,
    body TEXT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE addresses (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    account_id UUID NOT NULL REFERENCES accounts(id),
    address_type VARCHAR(20) NOT NULL, -- BILL_TO | SHIP_TO
    company VARCHAR(200) NOT NULL,
    contact_name VARCHAR(160),
    street TEXT NOT NULL,
    email VARCHAR(200),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE orders (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    receipt_number VARCHAR(32) NOT NULL UNIQUE, -- ORD-######
    project_id UUID NOT NULL REFERENCES projects(id),
    quote_id UUID NOT NULL REFERENCES quotes(id),
    payment_method VARCHAR(32) NOT NULL, -- PURCHASE_ORDER | CREDIT_CARD
    po_number VARCHAR(100),
    po_file_s3_key VARCHAR(512),
    po_extracted_fields JSONB,
    payment_auth_token VARCHAR(200),
    bill_to_json JSONB NOT NULL,
    ship_to_json JSONB NOT NULL,
    invoice_email VARCHAR(200),
    shipping_method VARCHAR(100),
    shipping_account VARCHAR(100),
    delivery_terms VARCHAR(40) DEFAULT 'DDP',
    tooling_total NUMERIC(14,2) NOT NULL DEFAULT 0,
    production_total NUMERIC(14,2) NOT NULL DEFAULT 0,
    grand_total NUMERIC(14,2) NOT NULL DEFAULT 0,
    order_status VARCHAR(40) NOT NULL DEFAULT 'Order Submitted',
    submitted_by_user_id UUID NOT NULL REFERENCES users(id),
    activated_at TIMESTAMPTZ,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE order_lines (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    order_id UUID NOT NULL REFERENCES orders(id) ON DELETE CASCADE,
    quote_line_id UUID NOT NULL REFERENCES quote_lines(id),
    part_number VARCHAR(100),
    tooling_price NUMERIC(14,2) NOT NULL DEFAULT 0,
    production_price NUMERIC(14,2) NOT NULL DEFAULT 0,
    ordered_qty INT NOT NULL DEFAULT 1
);
```

## 5. PM PUP, CRM, Reorder & Audit

```sql
CREATE TABLE pm_projects (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    project_id UUID NOT NULL UNIQUE REFERENCES projects(id),
    order_id UUID NOT NULL REFERENCES orders(id),
    supplier_id UUID REFERENCES suppliers(id),
    custom_supplier_name VARCHAR(120),
    ship_to_option VARCHAR(100),
    shipping_method VARCHAR(100),
    shipping_account VARCHAR(100),
    start_date DATE,
    ship_date DATE,
    pm_notes TEXT,
    shipment_status VARCHAR(40) DEFAULT 'Not shipped',
    carrier VARCHAR(40),
    tracking_number VARCHAR(120),
    delivery_terms VARCHAR(40) DEFAULT 'DDP',
    quality_status VARCHAR(40) DEFAULT 'Pending',
    inspection_plan TEXT,
    compliance_spec TEXT,
    tolerance_baseline TEXT,
    pricing_package_snapshot JSONB,
    zonos_package_snapshot JSONB,
    last_pushed_at TIMESTAMPTZ,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE pm_release_lines (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    pm_project_id UUID NOT NULL REFERENCES pm_projects(id) ON DELETE CASCADE,
    quote_line_id UUID NOT NULL REFERENCES quote_lines(id),
    tooling_cogs NUMERIC(14,2) NOT NULL DEFAULT 0,
    ordered_qty INT NOT NULL DEFAULT 1
);

CREATE TABLE pm_issues (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    pm_project_id UUID NOT NULL REFERENCES pm_projects(id) ON DELETE CASCADE,
    title VARCHAR(200) NOT NULL,
    status VARCHAR(32) NOT NULL DEFAULT 'OPEN', -- OPEN, IN_PROGRESS, RESOLVED, CLOSED
    owner_user_id UUID REFERENCES users(id),
    notes TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    resolved_at TIMESTAMPTZ
);

CREATE TABLE communication_logs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    project_id UUID NOT NULL REFERENCES projects(id) ON DELETE CASCADE,
    channel VARCHAR(40) NOT NULL DEFAULT 'EMAIL',
    subject VARCHAR(255) NOT NULL,
    audience TEXT NOT NULL,
    body TEXT,
    sent_by_user_id UUID REFERENCES users(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE crm_records (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    quote_id VARCHAR(32) NOT NULL UNIQUE, -- PF100000+
    project_id UUID REFERENCES projects(id),
    account_id UUID REFERENCES accounts(id),
    contact_id UUID REFERENCES contacts(id),
    record_type VARCHAR(64) NOT NULL, -- Account Registration, Opportunity, Project
    po_number VARCHAR(100),
    customer_name VARCHAR(200) NOT NULL,
    company VARCHAR(200) NOT NULL,
    email VARCHAR(200) NOT NULL,
    file_name VARCHAR(255),
    process VARCHAR(80),
    status VARCHAR(64) NOT NULL,
    stage VARCHAR(64) NOT NULL,
    route VARCHAR(20) NOT NULL, -- sales | pm
    revenue NUMERIC(14,2) NOT NULL DEFAULT 0,
    next_follow_up DATE,
    rfq_origin VARCHAR(40),
    rfq_origin_source VARCHAR(120),
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX idx_crm_search ON crm_records (route, stage, status, LOWER(company), LOWER(customer_name), LOWER(quote_id));

CREATE TABLE reorder_carts (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    cart_code VARCHAR(32) NOT NULL UNIQUE, -- RC-YYMMDD-###
    account_id UUID NOT NULL REFERENCES accounts(id),
    created_by_user_id UUID NOT NULL REFERENCES users(id),
    source_label VARCHAR(120),
    status VARCHAR(24) NOT NULL DEFAULT 'ACTIVE', -- ACTIVE | FINALIZED | CLEARED
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE reorder_cart_lines (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    reorder_cart_id UUID NOT NULL REFERENCES reorder_carts(id) ON DELETE CASCADE,
    source_order_line_id UUID REFERENCES order_lines(id),
    part_number VARCHAR(100),
    design_name VARCHAR(200),
    revision VARCHAR(16),
    tooling_id VARCHAR(64),
    previous_po VARCHAR(100),
    previous_quote_number VARCHAR(32),
    supplier_name VARCHAR(120),
    included BOOLEAN NOT NULL DEFAULT TRUE,
    qty INT NOT NULL CHECK (qty > 0),
    unit_price NUMERIC(14,2) NOT NULL CHECK (unit_price > 0),
    requested_ship_date DATE,
    notes TEXT
);

CREATE TABLE audit_logs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    entity_type VARCHAR(64) NOT NULL,
    entity_id UUID NOT NULL,
    action VARCHAR(64) NOT NULL,
    actor_user_id UUID REFERENCES users(id),
    actor_name VARCHAR(160),
    old_value JSONB,
    new_value JSONB,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX idx_audit_entity ON audit_logs (entity_type, entity_id, created_at DESC);
```
