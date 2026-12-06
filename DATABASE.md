# PostgreSQL local

The backend uses PostgreSQL through Spring Data JPA. Local development activates the `dev` profile, which lets Hibernate update the schema without dropping existing rows. The default profile validates the schema instead.

## Start PostgreSQL with Docker Compose

1. Start Docker Desktop.
2. Copy `.env.example` to `.env` and replace `POSTGRES_PASSWORD` with a private local password. The root `.gitignore` excludes `.env`.
3. From the project root, create and start the database:


```powershell
Copy-Item .env.example .env
# Edit .env and set a private POSTGRES_PASSWORD before continuing.
docker compose up -d postgres
docker compose ps
```

Compose creates the `cinemamanager` database and the `cinema_user` role on first startup. Its named volume keeps database records when the container or backend stops. The password in `.env` must be non-empty. PostgreSQL only uses `POSTGRES_PASSWORD` when the data volume is initialized; changing it later does not change the existing database user's password.

The Compose host port defaults to `5433` to avoid colliding with a PostgreSQL server installed directly on Windows at `5432`. The container itself continues to listen on port `5432`.

The base application configuration imports `.env` and maps its `POSTGRES_*` values to the datasource settings. Explicit `DB_*` environment variables can override them. It also declares the PostgreSQL dialect, so Hibernate does not need to infer it from JDBC metadata. PostgreSQL must still be running and the URL, database name, username and password must be valid.

## Run the backend

From the project root, start Spring Boot with the development profile. Spring Boot now reads `.env` directly, so no manual password copy or environment-variable mapping is needed:

```powershell
# Ignore stale DB_* variables from earlier manual configuration; Spring will read .env.
Remove-Item Env:DB_URL, Env:DB_USERNAME, Env:DB_PASSWORD -ErrorAction SilentlyContinue
$env:SPRING_PROFILES_ACTIVE = "dev"
mvn spring-boot:run
```

The REST API listens on `http://localhost:8082`. Leave the password unset in project files and do not commit `.env`.

## Check records and persistence

In another PowerShell window:

```powershell
docker compose exec postgres psql -U cinema_user -d cinemamanager -c "\dt"
docker compose exec postgres psql -U cinema_user -d cinemamanager -c "SELECT id, title FROM movies;"
docker compose exec postgres psql -U cinema_user -d cinemamanager -c "SELECT id, name, number_of_rows, seats_per_row FROM rooms;"
docker compose exec postgres psql -U cinema_user -d cinemamanager -c "SELECT id, movie_id, room_id, starts_at, format FROM sessions;"
```

Stop the backend with Ctrl+C, start it again with the same profile and environment, then rerun the SELECT commands. The records remain in PostgreSQL. `spring.jpa.hibernate.ddl-auto=update` is set only in `application-dev.properties`; no profile uses `create` or `create-drop` for PostgreSQL.

## Test

```powershell
mvn test
```

The normal JPA and REST integration tests use an isolated in-memory H2 database. The PostgreSQL restart integration test uses Testcontainers when Docker is available; it is skipped when no Docker daemon is running.
