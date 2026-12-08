-- ID-US-002: Identity-owned refresh sessions and bounded failed-login windows.
ALTER TABLE user_account DROP CONSTRAINT user_account_role_ck;
ALTER TABLE user_account ADD CONSTRAINT user_account_role_ck CHECK (role IN ('INVESTOR', 'ADMIN'));

CREATE TABLE refresh_session (
    session_id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES user_account (user_id),
    token_hash CHAR(64) NOT NULL UNIQUE,
    issued_at TIMESTAMPTZ NOT NULL,
    expires_at TIMESTAMPTZ NOT NULL,
    revoked_at TIMESTAMPTZ,
    CONSTRAINT refresh_session_expiry_ck CHECK (expires_at > issued_at)
);
CREATE INDEX refresh_session_user_expiry_idx ON refresh_session (user_id, expires_at);

CREATE TABLE failed_login_attempt (
    attempt_id UUID PRIMARY KEY,
    identifier_fingerprint CHAR(64) NOT NULL,
    client_source_fingerprint CHAR(64) NOT NULL,
    attempted_at TIMESTAMPTZ NOT NULL,
    expires_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT failed_login_attempt_expiry_ck CHECK (expires_at > attempted_at)
);
CREATE INDEX failed_login_attempt_window_idx ON failed_login_attempt (identifier_fingerprint, client_source_fingerprint, attempted_at);
COMMENT ON TABLE refresh_session IS 'Identity-owned hashed opaque browser refresh sessions; raw values are never persisted.';
COMMENT ON TABLE failed_login_attempt IS 'Bounded login-throttle evidence using protected fingerprints only.';
