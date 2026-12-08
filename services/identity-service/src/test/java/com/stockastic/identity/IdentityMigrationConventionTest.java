package com.stockastic.identity;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;

class IdentityMigrationConventionTest {

    private static final Pattern VERSIONED_MIGRATION_NAME =
            Pattern.compile("V\\d+__[a-z0-9_]+\\.sql");
    private static final Set<String> NON_OWNED_SCHEMAS = Set.of(
            "public",
            "market_data",
            "trading",
            "portfolio",
            "notification_delivery");

    @Test
    void migrationsUseVersionedNamesAndOnlyReferenceTheIdentitySchema() throws IOException {
        List<Path> migrations;
        try (var paths = Files.list(migrationDirectory())) {
            migrations = paths.sorted().toList();
        }

        assertThat(migrations).isNotEmpty();
        assertThat(migrations)
                .allSatisfy(path -> assertThat(path.getFileName().toString())
                        .matches(VERSIONED_MIGRATION_NAME.pattern()));

        for (Path migration : migrations) {
            String sql = Files.readString(migration).toLowerCase(Locale.ROOT);
            for (String nonOwnedSchema : NON_OWNED_SCHEMAS) {
                assertThat(sql)
                        .as("migration %s must not reference schema %s", migration, nonOwnedSchema)
                        .doesNotContain(nonOwnedSchema + ".");
            }
            assertThat(sql).doesNotContain("set search_path");
        }

        String baselineSql = Files.readString(migrations.get(0)).toLowerCase(Locale.ROOT);
        assertThat(baselineSql).contains("comment on schema identity");

        Path registrationMigration = migrations.stream()
                .filter(path -> path.getFileName().toString().equals("V3__create_identity_registration.sql"))
                .findFirst()
                .orElseThrow();
        String registrationSql = Files.readString(registrationMigration).toLowerCase(Locale.ROOT);
        assertThat(registrationSql).contains("create table user_account", "create table user_credential",
                "create table registration_consent", "user_account_email_uq", "user_account_mobile_uq",
                "registration_consent_account_fk");
        assertThat(registrationSql).doesNotContain("drop table", "delete from");

        Path loginMigration = migrations.stream()
                .filter(path -> path.getFileName().toString().equals("V4__create_identity_login_sessions.sql"))
                .findFirst()
                .orElseThrow();
        String loginSql = Files.readString(loginMigration).toLowerCase(Locale.ROOT);
        assertThat(loginSql).contains("refresh_session", "failed_login_attempt", "token_hash",
                "identifier_fingerprint", "client_source_fingerprint", "revoked_at", "expires_at",
                "refresh_session_user_expiry_idx", "failed_login_attempt_window_idx",
                "token_hash char(64) not null unique", "refresh_session_expiry_ck",
                "failed_login_attempt_expiry_ck", "investor', 'admin'");
        assertThat(loginSql).doesNotContain("drop table", "delete from");

        Path rotationMigration = migrations.stream()
                .filter(path -> path.getFileName().toString().equals("V5__add_refresh_session_rotation.sql"))
                .findFirst()
                .orElseThrow();
        String rotationSql = Files.readString(rotationMigration).toLowerCase(Locale.ROOT);
        assertThat(rotationSql).contains(
                "family_id", "rotated_at", "rotated_from_session_id", "replaced_by_session_id",
                "update refresh_session", "set family_id = session_id", "set not null",
                "refresh_session_family_idx", "refresh_session_rotated_pair_ck", "reviewer");
        assertThat(rotationSql).doesNotContain("drop table", "delete from", "truncate table");
    }

    private Path migrationDirectory() {
        Path moduleDirectory = Path.of("src/main/resources/db/migration");
        if (Files.isDirectory(moduleDirectory)) {
            return moduleDirectory;
        }
        return Path.of("services/identity-service/src/main/resources/db/migration");
    }
}
