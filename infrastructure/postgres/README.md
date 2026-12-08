# Local PostgreSQL platform

This platform runs one PostgreSQL instance and one database named `stockastic` for
the four in-scope domain services:

- `identity`
- `market_data`
- `trading`
- `portfolio`

Each service owns its schema, migrations, tables, and data access. A service must
not create objects in, read from, or write to another service's schema. Stage 1
provides the database runtime only; it intentionally creates no service schema or
domain table.

## Start PostgreSQL

1. Copy `.env.example` to `.env` and replace `POSTGRES_PASSWORD` with a local-only
   password.
2. Start the database:

   ```powershell
   docker compose up -d postgres
   ```

3. Check readiness:

   ```powershell
   docker compose ps postgres
   docker compose exec postgres pg_isready -U admin -d stockastic
   ```

PostgreSQL is exposed only on the loopback interface. Services running directly on
the host connect to:

```text
jdbc:postgresql://localhost:5432/stockastic
```

Services later added to this Compose project connect over the `backend` network to:

```text
jdbc:postgresql://postgres:5432/stockastic
```

## Service-owner handoff

Each service owner is responsible for:

1. Adding the service's schema creation and versioned Flyway migrations in its owned
   migration area.
2. Setting `OWNED_SCHEMA` to the assigned schema name.
3. Enabling the service's database profile and Flyway only after its migrations are
   present.
4. Adding an integration test that starts from a clean database and verifies the
   service cannot access another service's schema.
5. Keeping credentials external to source control. The shared local administrator is
   a bootstrap convenience only; production deployments require separately provisioned,
   least-privilege service and migration roles.

Do not add `notification_delivery` or another service to this Stage 1 database scope.

## Stop and reset

Stop PostgreSQL without deleting local data:

```powershell
docker compose down
```

The `postgres-data` named volume preserves database state. To intentionally recreate
the local database from scratch, stop the stack and explicitly remove that volume.
That operation is destructive and should not be part of normal startup or shutdown.
