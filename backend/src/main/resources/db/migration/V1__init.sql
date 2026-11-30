-- One row per firm; the firm is the account (one login per firm, shared tablet)
CREATE TABLE firms (
                       id              BIGSERIAL PRIMARY KEY,
                       email           TEXT NOT NULL UNIQUE,           -- login
                       password_hash   TEXT NOT NULL,                  -- bcrypt hash, never the password
                       name            TEXT NOT NULL,                  -- from ANAF, editable
                       cui             TEXT NOT NULL,                  -- digits only, no RO prefix
                       reg_number      TEXT,                           -- trade registry number
                       address         TEXT,
                       iban            TEXT,
                       invoice_series  TEXT NOT NULL DEFAULT 'INV',    -- series printed before the number
                       logo_path       TEXT,
                       created_at      TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- Refresh tokens so the tablet stays logged in
CREATE TABLE refresh_tokens (
                                id          BIGSERIAL PRIMARY KEY,
                                firm_id     BIGINT NOT NULL REFERENCES firms(id) ON DELETE CASCADE,
                                token_hash  TEXT NOT NULL UNIQUE,               -- store a hash, not the token
                                expires_at  TIMESTAMPTZ NOT NULL,
                                revoked     BOOLEAN NOT NULL DEFAULT FALSE
);

-- One counter row per firm; incremented atomically when an invoice is created
CREATE TABLE invoice_counters (
                                  firm_id      BIGINT PRIMARY KEY REFERENCES firms(id) ON DELETE CASCADE,
                                  last_number  INTEGER NOT NULL DEFAULT 0
);

-- The invoices themselves
CREATE TABLE invoices (
                          id               BIGSERIAL PRIMARY KEY,
                          firm_id          BIGINT NOT NULL REFERENCES firms(id),
                          series           TEXT NOT NULL,                 -- copy of the series at issue time
                          number           INTEGER NOT NULL,              -- sequential per firm
                          status           TEXT NOT NULL DEFAULT 'ISSUED',-- ISSUED now; CANCELED if you add cancellation
                          idempotency_key  UUID NOT NULL,                 -- the app sends one per "Issue" tap
                          client_cui       TEXT NOT NULL,
                          client_data      JSONB NOT NULL,                -- snapshot of the ANAF response
                          receipt_data     JSONB NOT NULL,                -- confirmed receipt: items, VAT, totals, date
                          issued_by        TEXT,                          -- free text from the review screen
                          pdf_path         TEXT NOT NULL,
                          created_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
                          UNIQUE (firm_id, series, number),               -- safety net against duplicate numbers
                          UNIQUE (firm_id, idempotency_key)               -- a retried request cannot create a second invoice
);

CREATE INDEX idx_invoices_firm_created ON invoices (firm_id, created_at DESC);