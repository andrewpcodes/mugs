# mugs

Spring Boot API for managing mugs, packaged for Docker and Raspberry Pi deployment.

## What it does

A private, single-user API for tracking your own mug club memberships: your profile (`/api/me`), your mugs,
and the fills you log on them (pour size, drink name, style, price). Each mug reports how much its bigger pours
have saved and how much of the membership is left to pay off. Every endpoint needs a Supabase JWT and only
touches the caller's own data. The contract is `api-specification.yml`.

## Database

The API uses Postgres, hosted by Supabase in production. It connects as a plain database over JDBC; Supabase's
REST Data API is not used. Flyway creates the schema on startup from `src/main/resources/db/migration`, and the
migration enables row level security so the tables are not reachable through Supabase's Data API.

1. In the Supabase dashboard, open **Connect** and copy the **Session pooler** connection details. The session
   pooler works over IPv4, which most home networks (and a Raspberry Pi) need.
2. Copy `.env.example` to `.env` and fill in the URL, username (`postgres.<project-ref>`) and database password.

For local development, run a throwaway Postgres:

```bash
docker run -d --name mugs-db -p 5432:5432 -e POSTGRES_DB=mugs -e POSTGRES_PASSWORD=postgres postgres:16-alpine
SPRING_DATASOURCE_PASSWORD=postgres ./gradlew bootRun
```

Tests start their own Postgres with Testcontainers, so `./gradlew test` needs Docker running.

## Docker run

```bash
docker build -t mugs:latest .
docker run -d --name mugs -p 8080:8080 --env-file .env --restart unless-stopped mugs:latest
```

## Docker Compose

```bash
docker compose up -d --build
```

Compose reads the database settings from `.env`.

## GitHub Container Registry

This repository is configured to publish Docker images to GitHub Container Registry (GHCR) from GitHub Actions.

Published images use the name:

```text
ghcr.io/<your-github-organization-or-user>/mugs
```

Typical tags include:

- `latest` for the default branch
- the branch name for branch builds
- the Git commit SHA for traceability
- release tags like `v1.2.3`

To run the published image on a Raspberry Pi:

```bash
docker run -d \
  --name mugs \
  -p 8080:8080 \
  --env-file .env \
  --restart unless-stopped \
  ghcr.io/<your-github-organization-or-user>/mugs:latest
```

## Raspberry Pi notes

- Use a Raspberry Pi OS image with Docker installed.
- The Dockerfile uses multi-arch base images, so it can run on common Raspberry Pi ARM variants.
- If you build on another machine and want to target the Pi explicitly, use Docker Buildx:

```bash
docker buildx build --platform linux/arm64 -t ghcr.io/<your-github-organization-or-user>/mugs:latest --push .
```

- If you want to publish manually to GHCR, keep the image name in the `ghcr.io/<owner>/mugs` namespace.

## Configuration

Environment variables:

- `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD` — Postgres connection
- `DB_POOL_SIZE` — connection pool size, defaults to `5` (Supabase's session pooler allows few clients)
- `SPRING_SECURITY_OAUTH2_RESOURCESERVER_JWT_ISSUER_URI` — Supabase Auth issuer
- `APP_SECURITY_JWT_AUDIENCE` — expected JWT audience, defaults to `authenticated`
- `APP_MUGS_DEFAULT_STANDARD_POUR_OUNCES` — standard pour for a new mug that doesn't give one, defaults to `16`
- `SERVER_PORT` — HTTP port, defaults to `8080`

## API model generation

The API contract is defined in `api-specification.yml`. This file drives both generated Java models and Swagger UI documentation.

- The generated Java models are written to `build/generated/openapi/src/main/java/com/overmild/mugs/models`.
- `compileJava` runs `openApiGenerate` automatically, so a normal build always regenerates models from the spec.
- The same `api-specification.yml` is copied into app static resources at build time and served at `/api-specification.yml` for Swagger UI.

You can run generation directly with:

```bash
./gradlew openApiGenerate
```

