# Longevity backend

Spring Boot 4, Java 21, PostgreSQL 17.

## Run it

Docker must be running; the database starts by itself.

```bash
./mvnw spring-boot:run
```

Then open http://localhost:8080/v1/ping. This uses the `local` profile. In IntelliJ, set **Active profiles** to `local` in the run configuration.

## Sign in locally

No SMS is sent: the code is printed in the app's log (`SMS to +9665...`).

| Endpoint | Body | Reply |
|---|---|---|
| `POST /v1/auth/otp/request` | `mobileNumber` | `expiresIn`, `resendIn` |
| `POST /v1/auth/otp/verify` | `mobileNumber`, `code` | `user` + `tokens`, or `registration.token` for a new number |
| `POST /v1/auth/register` | `registrationToken`, `name`, `dateOfBirth`, `gender`, `city` | `user` + `tokens` |
| `POST /v1/auth/refresh` | `refreshToken` | `user` + `tokens` |
| `POST /v1/auth/logout` | `refreshToken` | empty |
| `GET /v1/auth/me` | (access token in the header) | the user |

## Test it

Needs Docker, but not your local database.

```bash
./mvnw test
```

## Production settings

| Variable | Meaning |
|---|---|
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | PostgreSQL connection |
| `JWT_SECRET` | Signs access tokens. Random, at least 32 characters |
| `OTP_SECRET` | Scrambles stored SMS codes. Random, at least 32 characters, different from `JWT_SECRET` |
| `FORWARD_HEADERS_STRATEGY` | `native` when behind a trusted load balancer. Without it, all users seem to share one IP address and hit the SMS limit together |

Production also needs a class that implements `SmsSender` with a real SMS provider. The app won't start without one.

## Branches

`main` is only for releases. Each module gets its own branch from `development` (`feat/m1-otp-login`) and is merged back there.

## Rules

- Every endpoint needs an access token, unless it is listed in `SecurityConfig`.
- Every endpoint starts with `/v1`.
- Every error is `{ "code": "...", "message": { "en": "...", "ar": "..." } }`. Throw an `ApiException` with an `ErrorCode`, and add its text to both messages files.
- Never edit a migration that has been merged; add a new one.
