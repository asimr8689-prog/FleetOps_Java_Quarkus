-- FleetOps initial schema
-- Multi-tenant (organization-scoped) fleet operations database.

CREATE TABLE organizations (
    id              BIGSERIAL PRIMARY KEY,
    name            VARCHAR(150) NOT NULL UNIQUE,
    slug            VARCHAR(150) NOT NULL UNIQUE,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE users (
    id              BIGSERIAL PRIMARY KEY,
    organization_id BIGINT NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    email           VARCHAR(255) NOT NULL,
    password_hash   VARCHAR(255) NOT NULL,
    full_name       VARCHAR(150) NOT NULL,
    role            VARCHAR(30)  NOT NULL CHECK (role IN ('ADMINISTRATOR','FLEET_MANAGER','DISPATCHER','VIEWER')),
    active          BOOLEAN NOT NULL DEFAULT TRUE,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (organization_id, email)
);
CREATE INDEX idx_users_org ON users(organization_id);

CREATE TABLE refresh_tokens (
    id              BIGSERIAL PRIMARY KEY,
    user_id         BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    token_hash      VARCHAR(255) NOT NULL UNIQUE,
    expires_at      TIMESTAMPTZ NOT NULL,
    revoked         BOOLEAN NOT NULL DEFAULT FALSE,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_refresh_tokens_user ON refresh_tokens(user_id);

CREATE TABLE vehicles (
    id                  BIGSERIAL PRIMARY KEY,
    organization_id     BIGINT NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    vin                 VARCHAR(32) NOT NULL,
    license_plate       VARCHAR(20) NOT NULL,
    make                VARCHAR(60) NOT NULL,
    model               VARCHAR(60) NOT NULL,
    year                INT NOT NULL,
    vehicle_type        VARCHAR(30) NOT NULL,
    status              VARCHAR(20) NOT NULL DEFAULT 'AVAILABLE' CHECK (status IN ('AVAILABLE','ASSIGNED','IN_MAINTENANCE','INACTIVE')),
    odometer_km         NUMERIC(10,1) NOT NULL DEFAULT 0,
    insurance_expiry    DATE,
    registration_expiry DATE,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (organization_id, vin),
    UNIQUE (organization_id, license_plate)
);
CREATE INDEX idx_vehicles_org ON vehicles(organization_id);
CREATE INDEX idx_vehicles_status ON vehicles(organization_id, status);

CREATE TABLE vehicle_documents (
    id              BIGSERIAL PRIMARY KEY,
    vehicle_id      BIGINT NOT NULL REFERENCES vehicles(id) ON DELETE CASCADE,
    document_type   VARCHAR(40) NOT NULL,
    reference_no    VARCHAR(80),
    issued_at       DATE,
    expires_at      DATE NOT NULL,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_vehicle_documents_vehicle ON vehicle_documents(vehicle_id);
CREATE INDEX idx_vehicle_documents_expiry ON vehicle_documents(expires_at);

CREATE TABLE drivers (
    id                      BIGSERIAL PRIMARY KEY,
    organization_id         BIGINT NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    full_name               VARCHAR(150) NOT NULL,
    phone                   VARCHAR(30) NOT NULL,
    email                   VARCHAR(255),
    license_number          VARCHAR(60) NOT NULL,
    license_expiry          DATE NOT NULL,
    availability            VARCHAR(20) NOT NULL DEFAULT 'AVAILABLE' CHECK (availability IN ('AVAILABLE','ON_TRIP','OFF_DUTY','SUSPENDED')),
    current_vehicle_id      BIGINT REFERENCES vehicles(id) ON DELETE SET NULL,
    created_at              TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at              TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (organization_id, license_number)
);
CREATE INDEX idx_drivers_org ON drivers(organization_id);

CREATE TABLE trips (
    id                  BIGSERIAL PRIMARY KEY,
    organization_id     BIGINT NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    vehicle_id          BIGINT NOT NULL REFERENCES vehicles(id),
    driver_id           BIGINT NOT NULL REFERENCES drivers(id),
    origin              VARCHAR(200) NOT NULL,
    destination         VARCHAR(200) NOT NULL,
    planned_distance_km NUMERIC(10,2) NOT NULL,
    actual_distance_km  NUMERIC(10,2),
    status              VARCHAR(20) NOT NULL DEFAULT 'SCHEDULED' CHECK (status IN ('SCHEDULED','ACTIVE','COMPLETED','CANCELLED')),
    scheduled_start     TIMESTAMPTZ NOT NULL,
    scheduled_end       TIMESTAMPTZ NOT NULL,
    actual_start        TIMESTAMPTZ,
    actual_end          TIMESTAMPTZ,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    CHECK (scheduled_end > scheduled_start)
);
CREATE INDEX idx_trips_org ON trips(organization_id);
CREATE INDEX idx_trips_vehicle_window ON trips(vehicle_id, scheduled_start, scheduled_end);
CREATE INDEX idx_trips_driver_window ON trips(driver_id, scheduled_start, scheduled_end);
CREATE INDEX idx_trips_status ON trips(organization_id, status);

CREATE TABLE maintenance_records (
    id                  BIGSERIAL PRIMARY KEY,
    organization_id     BIGINT NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    vehicle_id          BIGINT NOT NULL REFERENCES vehicles(id) ON DELETE CASCADE,
    maintenance_type    VARCHAR(40) NOT NULL,
    description         VARCHAR(500),
    status              VARCHAR(20) NOT NULL DEFAULT 'SCHEDULED' CHECK (status IN ('SCHEDULED','IN_PROGRESS','COMPLETED','CANCELLED')),
    scheduled_date      DATE NOT NULL,
    completed_date      DATE,
    odometer_at_service NUMERIC(10,1),
    cost                NUMERIC(12,2),
    next_due_odometer   NUMERIC(10,1),
    next_due_date       DATE,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_maintenance_org ON maintenance_records(organization_id);
CREATE INDEX idx_maintenance_vehicle ON maintenance_records(vehicle_id);
CREATE INDEX idx_maintenance_upcoming ON maintenance_records(next_due_date);

CREATE TABLE fuel_entries (
    id                  BIGSERIAL PRIMARY KEY,
    organization_id     BIGINT NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    vehicle_id          BIGINT NOT NULL REFERENCES vehicles(id) ON DELETE CASCADE,
    driver_id           BIGINT REFERENCES drivers(id) ON DELETE SET NULL,
    purchased_at        TIMESTAMPTZ NOT NULL,
    quantity_liters     NUMERIC(8,2) NOT NULL CHECK (quantity_liters > 0),
    cost                NUMERIC(10,2) NOT NULL CHECK (cost >= 0),
    odometer_km         NUMERIC(10,1) NOT NULL,
    station_name        VARCHAR(150),
    created_at          TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_fuel_org ON fuel_entries(organization_id);
CREATE INDEX idx_fuel_vehicle_time ON fuel_entries(vehicle_id, purchased_at);

CREATE TABLE expense_entries (
    id                  BIGSERIAL PRIMARY KEY,
    organization_id     BIGINT NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    vehicle_id          BIGINT NOT NULL REFERENCES vehicles(id) ON DELETE CASCADE,
    expense_type        VARCHAR(30) NOT NULL CHECK (expense_type IN ('TOLL','PARKING','FINE','WASH','OTHER')),
    amount              NUMERIC(10,2) NOT NULL CHECK (amount >= 0),
    incurred_at         TIMESTAMPTZ NOT NULL,
    note                VARCHAR(300),
    created_at          TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_expense_org ON expense_entries(organization_id);
CREATE INDEX idx_expense_vehicle ON expense_entries(vehicle_id);

CREATE TABLE audit_logs (
    id              BIGSERIAL PRIMARY KEY,
    organization_id BIGINT NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    user_id         BIGINT REFERENCES users(id) ON DELETE SET NULL,
    action          VARCHAR(80) NOT NULL,
    entity_type     VARCHAR(60) NOT NULL,
    entity_id       BIGINT,
    details         TEXT,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_audit_org_time ON audit_logs(organization_id, created_at);

CREATE TABLE processed_events (
    id              BIGSERIAL PRIMARY KEY,
    event_id        VARCHAR(64) NOT NULL UNIQUE,
    event_type      VARCHAR(80) NOT NULL,
    processed_at    TIMESTAMPTZ NOT NULL DEFAULT now()
);
