-- ID-US-003: strict refresh rotation lineage and supported current-user roles.
ALTER TABLE user_account DROP CONSTRAINT user_account_role_ck;
ALTER TABLE user_account
    ADD CONSTRAINT user_account_role_ck CHECK (role IN ('INVESTOR', 'ADMIN', 'REVIEWER'));

ALTER TABLE refresh_session ADD COLUMN family_id UUID;
ALTER TABLE refresh_session ADD COLUMN rotated_at TIMESTAMPTZ;
ALTER TABLE refresh_session ADD COLUMN rotated_from_session_id UUID;
ALTER TABLE refresh_session ADD COLUMN replaced_by_session_id UUID;

UPDATE refresh_session SET family_id = session_id WHERE family_id IS NULL;

ALTER TABLE refresh_session ALTER COLUMN family_id SET NOT NULL;
ALTER TABLE refresh_session
    ADD CONSTRAINT refresh_session_family_fk
        FOREIGN KEY (family_id) REFERENCES refresh_session (session_id),
    ADD CONSTRAINT refresh_session_rotated_from_fk
        FOREIGN KEY (rotated_from_session_id) REFERENCES refresh_session (session_id),
    ADD CONSTRAINT refresh_session_replaced_by_fk
        FOREIGN KEY (replaced_by_session_id) REFERENCES refresh_session (session_id),
    ADD CONSTRAINT refresh_session_rotated_from_uq UNIQUE (rotated_from_session_id),
    ADD CONSTRAINT refresh_session_replaced_by_uq UNIQUE (replaced_by_session_id),
    ADD CONSTRAINT refresh_session_rotated_pair_ck CHECK (
        (rotated_at IS NULL AND replaced_by_session_id IS NULL)
        OR (rotated_at IS NOT NULL AND replaced_by_session_id IS NOT NULL)
    ),
    ADD CONSTRAINT refresh_session_no_self_predecessor_ck CHECK (
        rotated_from_session_id IS NULL OR rotated_from_session_id <> session_id
    ),
    ADD CONSTRAINT refresh_session_no_self_successor_ck CHECK (
        replaced_by_session_id IS NULL OR replaced_by_session_id <> session_id
    );

CREATE INDEX refresh_session_family_idx ON refresh_session (family_id);
CREATE INDEX refresh_session_rotated_from_idx ON refresh_session (rotated_from_session_id);
CREATE INDEX refresh_session_replaced_by_idx ON refresh_session (replaced_by_session_id);

COMMENT ON COLUMN refresh_session.family_id IS 'Stable root session id retained across strict refresh rotation.';
COMMENT ON COLUMN refresh_session.rotated_at IS 'Time this one-time credential was consumed successfully.';
