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
| `PATCH /v1/auth/me` | `city`, `language` (both optional) | the user |

## Consent

| Endpoint | Body | Reply |
|---|---|---|
| `GET /v1/consents` | | every purpose with its text, `version`, `required` and `granted` |
| `PUT /v1/consents` | `decisions: [{ purpose, version, granted }]` | the same list |

After sign-up, the app shows this list and saves the answers. Withdrawing is the same call with `granted: false`. No `decidedAt` means the patient still has to be asked.

Without the right consent, an endpoint answers 403 `CONSENT_REQUIRED`. Saving health data needs `service`; adding a family member or saving their data also needs `familyData`. Reading and removing always work.

**The texts are placeholders.** Before launch, add the client's wording as version 2 in a new migration. Everyone is asked again after a new version.

## Members

A member is someone whose health we track. The account holder is the first one (`self`), created at sign-up, and can add up to 5 family members.

| Endpoint | Body | Reply |
|---|---|---|
| `GET /v1/members` | | list, account holder first |
| `POST /v1/members` | `name`, `dateOfBirth`, `gender`, `relationship` | the new member |
| `PUT /v1/members/{memberId}` | the same four fields | the member |
| `DELETE /v1/members/{memberId}` | | empty. Hides the member; their health data stays |
| `GET /v1/members/{memberId}/health-profile` | | the health profile, `{}` if not filled in |
| `PUT /v1/members/{memberId}/health-profile` | `heightCm`, `weightKg`, `bloodGroup` (optional, e.g. `AB-`) | the health profile |

`relationship`: `spouse`, `parent`, `child`, `sibling`, `grandparent`, `other`, or `self` when editing the account holder.

The app remembers which member is selected; the server doesn't. Health endpoints take the member in the path: `/v1/members/{memberId}/...`.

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
- Health data belongs to a `member_id`, never a user. Endpoints call `MemberService.require(userId, memberId)` first, so nobody reaches another account's data.
- Endpoints that save or calculate health data call `MemberService.requireForNewHealthData` instead, which also checks consent. Other purposes (AI, wearables...) add their own `ConsentService.require`.
- Never edit a migration that has been merged; add a new one.
