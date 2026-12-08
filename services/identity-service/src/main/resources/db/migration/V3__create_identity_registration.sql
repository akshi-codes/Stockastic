-- ID-US-001: Identity-owned registration records. Roll back with a compatible
-- application plus an approved compensating migration or database restore.
CREATE TABLE user_account (
    user_id UUID PRIMARY KEY,
    email_normalized VARCHAR(320) NOT NULL,
    mobile_normalized VARCHAR(16) NOT NULL,
    full_name VARCHAR(120) NOT NULL,
    role VARCHAR(32) NOT NULL DEFAULT 'INVESTOR',
    account_status VARCHAR(32) NOT NULL DEFAULT 'ACTIVE',
    kyc_status VARCHAR(32) NOT NULL DEFAULT 'NOT_SUBMITTED',
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT user_account_email_uq UNIQUE (email_normalized),
    CONSTRAINT user_account_mobile_uq UNIQUE (mobile_normalized),
    CONSTRAINT user_account_role_ck CHECK (role IN ('INVESTOR')),
    CONSTRAINT user_account_status_ck CHECK (account_status IN ('ACTIVE', 'INACTIVE', 'BLOCKED', 'DELETED')),
    CONSTRAINT user_account_kyc_status_ck CHECK (kyc_status IN ('NOT_SUBMITTED', 'PENDING', 'APPROVED', 'REJECTED'))
);

CREATE TABLE user_credential (
    user_id UUID PRIMARY KEY,
    password_hash VARCHAR(255) NOT NULL,
    hash_algorithm VARCHAR(50) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT user_credential_account_fk FOREIGN KEY (user_id) REFERENCES user_account (user_id)
);

CREATE TABLE registration_consent (
    consent_id UUID PRIMARY KEY,
    user_id UUID NOT NULL,
    consent_type VARCHAR(64) NOT NULL,
    document_version VARCHAR(64) NOT NULL,
    accepted_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT registration_consent_account_fk FOREIGN KEY (user_id) REFERENCES user_account (user_id),
    CONSTRAINT registration_consent_type_ck CHECK (consent_type IN ('TERMS_OF_SERVICE', 'PRIVACY_NOTICE')),
    CONSTRAINT registration_consent_uq UNIQUE (user_id, consent_type, document_version)
);

CREATE INDEX registration_consent_user_idx ON registration_consent (user_id);
COMMENT ON TABLE user_account IS 'Identity-owned investor account and lifecycle state.';
COMMENT ON TABLE user_credential IS 'Identity-owned adaptive password hash; never exposed in API responses.';
COMMENT ON TABLE registration_consent IS 'Identity-owned consent evidence captured during registration.';
