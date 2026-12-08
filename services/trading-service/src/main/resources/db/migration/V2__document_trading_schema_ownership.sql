-- PLAT-005 documents the owner boundary without changing the V1 checksum.
COMMENT ON SCHEMA trading IS
    'Owned by trading-service; domain objects require approved Flyway migrations.';
