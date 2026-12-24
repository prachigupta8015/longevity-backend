# Longevity backend

Spring Boot 4, Java 21, PostgreSQL 17.

## Run it

Docker must be running; the database starts by itself.

```bash
./mvnw spring-boot:run
```

Then open http://localhost:8080/v1/ping. This uses the `local` profile. In IntelliJ, set **Active profiles** to `local` in the run configuration.

## Test it

Needs Docker, but not your local database.

```bash
./mvnw test
```

## Production settings

| Variable | Meaning |
|---|---|
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | PostgreSQL connection |
| `FORWARD_HEADERS_STRATEGY` | `native` when behind a trusted load balancer |

## Rules

- Every endpoint starts with `/v1`.
- Every error is `{ "code": "...", "message": { "en": "...", "ar": "..." } }`. Throw an `ApiException` with an `ErrorCode`, and add its text to both messages files.
- Never edit a migration that has been merged; add a new one.
