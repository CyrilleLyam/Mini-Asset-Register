# Mini Asset Register

A REST API where government institutions record state assets and request transfers and disposals, and a central department approves and reports on them.

Java 25, Spring Boot 4, PostgreSQL 17, Liquibase.

## Quick start

You need Docker with Compose.

```bash
cp .env.example .env
```

```bash
docker compose up --build
```

The first start builds the app, creates the schema and loads the demo data: 5 institutions, one user per role and 10,000 assets.

- Swagger UI: http://localhost:8080/swagger-ui.html
- Reset everything: `docker compose down -v`

The values in `.env.example` are public demo values. Replace all of them, including `JWT_SECRET` (`openssl rand -base64 32`), before using this anywhere but your own machine.

## Demo accounts

All use the password `demo-password-only`.

| Email | Role | Institution |
|---|---|---|
| `admin@example.com` | Admin | none |
| `approver@example.com` | Approver | none |
| `officer@example.com` | Institution officer | Ministry of Economy and Finance |
| `viewer@example.com` | Viewer (auditor) | none |

## Postman

Import `postman/mini-asset-register.postman_collection.json` and run the folders in order. For the upload request, either set Postman's working directory to the `postman` folder or pick `sample.pdf` by hand.

The demo script for a 3-minute walkthrough is in [docs/demo-script.md](docs/demo-script.md).

## What each role can do

| | Admin | Approver | Officer | Viewer |
|---|---|---|---|---|
| Manage users and institutions | yes | | | |
| Read assets, files and requests | all | all | own institution | all |
| Add, edit and delete assets and files | | | own institution | |
| Request a transfer or disposal | | | own institution | |
| Approve or reject requests | | yes | | |
| Dashboard and report export | all | | own institution | |
| Audit log | yes | | | yes |

## API

All paths start with `/api/v1`.

| Path | Purpose |
|---|---|
| `/auth/login`, `/auth/refresh`, `/auth/logout` | Sign in and out |
| `/users`, `/institutions` | Administration |
| `/asset-categories` | Land, building, vehicle, equipment |
| `/assets` | Register, search (`q`, `category_id`, `institution_id`, `status`), page, edit |
| `/assets/export` | Asset list as Excel |
| `/assets/{id}/files` | PDF and JPG attachments, up to 10 MB |
| `/asset-requests` | Submit, list, `/{id}/approve`, `/{id}/reject` |
| `/reports/dashboard`, `/reports/dashboard/export` | Totals by institution and category |
| `/audit-logs` | Who changed what, with old and new values |

Responses are `{ "error": false, "data": ..., "pagination": ... }`. Errors put an RFC 9457 problem in `data`. JSON uses snake_case.

## Design choices

- **Access is checked in the API.** Endpoints are guarded by role, and officers' queries are filtered by the institution in their token. Another institution's asset returns 404, so its existence isn't revealed.
- **Argon2id instead of bcrypt** for passwords. It is memory-hard, which makes offline guessing on GPUs much more expensive.
- **Encrypted access tokens** (JWE, 15 minutes), so claims can't be read by the client. Refresh tokens rotate on use, and replaying one revokes its whole family.
- **One pending request per asset** is enforced by a row lock and a partial unique index, so parallel submissions and approvals can't both succeed.
- **The audit log is written in the same transaction** as the change. If either fails, neither is saved.
- **Money is never converted.** Totals are listed separately for KHR and USD.
- **Files are stored on disk** under generated names, and their type is checked from their content, not their name.
- **Liquibase owns the schema**; Hibernate only validates it.

## Running without Docker

Start PostgreSQL on localhost, set `DB_PORT`, `DB_NAME`, `DB_USER`, `DB_PASSWORD`, `JWT_SECRET`, `BOOTSTRAP_ADMIN_EMAIL` and `BOOTSTRAP_ADMIN_PASSWORD`, then:

```bash
./mvnw spring-boot:run
```

To load the demo data, also set `SEED_PASSWORD` and add `-Dspring-boot.run.profiles=seed`.

## Tests

```bash
./mvnw test
```

The application context test needs the database variables above. The other tests run without a database.

## Known limits

- No web UI and no map.
- A disabled user's current access token keeps working for up to 15 minutes.
- Depreciation years are stored per category but not used in any calculation.
- The receiving institution of a transfer doesn't see the request, only the asset.
