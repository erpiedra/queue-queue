# Queue Backend

Spring Boot API for creating public waitlists and collecting email signups.

This is an MVP service with a deliberately simple auth model: one private bearer token protects waitlist management endpoints, while signup creation is public.

## Stack

- Java 21
- Spring Boot 4
- Spring Web MVC
- Spring Security
- Spring Data JPA
- PostgreSQL
- Flyway
- Maven
- Testcontainers for integration tests
- Bruno collection for manual API testing

## What The API Does

The service manages two resources:

- `Waitlist`: a named list with a public id generated from the name.
- `WaitlistSignup`: an email address, optional tag, and join timestamp attached to a waitlist.

When a waitlist is created, the API generates a `public_id` from the name:

```text
My Product Launch -> my-product-launch
```

If that id already exists, the API appends a short random suffix:

```text
my-product-launch-a8f3k2
```

Deleting a waitlist also deletes its signups because the database foreign key uses `ON DELETE CASCADE`.

## API Auth

Protected endpoints require:

```http
Authorization: Bearer <QUEUE_API_TOKEN>
```

The MVP intentionally returns `404 Not Found` when the token is missing or wrong. This avoids revealing whether protected endpoints exist.

Public endpoint:

- `POST /api/waitlists/{publicId}/signups`

Protected endpoints:

- `POST /api/waitlists`
- `GET /api/waitlists`
- `GET /api/waitlists/{publicId}/signups`
- `GET /api/waitlists/{publicId}/signups/export.csv`
- `DELETE /api/waitlists/{publicId}`

## Configuration

Configuration lives in [src/main/resources/application.yml](/Users/pedro/Documents/QueueQueue/queue-backend/src/main/resources/application.yml).

Environment variables:

| Variable | Default | Purpose |
| --- | --- | --- |
| `SPRING_DATASOURCE_URL` | `jdbc:postgresql://localhost:5432/queue` | PostgreSQL JDBC URL |
| `SPRING_DATASOURCE_USERNAME` | `queue` | PostgreSQL user |
| `SPRING_DATASOURCE_PASSWORD` | `queue` | PostgreSQL password |
| `QUEUE_API_TOKEN` | `dev-token` | Bearer token for protected endpoints |
| `QUEUE_PAGINATION_MAX_PAGE_SIZE` | unset | Optional maximum page size for paginated endpoints |
| `QUEUE_SIGNUP_RATE_LIMIT_ENABLED` | `true` | Enables rate limiting for public signup creation |
| `QUEUE_SIGNUP_RATE_LIMIT_WINDOW` | `60s` | Sliding-window duration for signup rate limiting |
| `QUEUE_SIGNUP_RATE_LIMIT_MAX_REQUESTS` | `10` | Maximum signup requests per waitlist and client IP inside the window |

For local development, the defaults match [docker-compose.yml](/Users/pedro/Documents/QueueQueue/queue-backend/docker-compose.yml).

For production, always set `QUEUE_API_TOKEN` explicitly. Do not rely on the `dev-token` fallback.

## Local Development

Use SDKMAN for Java version management:

```bash
source "$HOME/.sdkman/bin/sdkman-init.sh"
sdk current java
```

The project expects Java 21. If needed:

```bash
sdk use java 21.0.11-jbr
```

Start PostgreSQL:

```bash
docker compose up -d
```

Run the API:

```bash
QUEUE_API_TOKEN=dev-token ./mvnw spring-boot:run
```

The API will be available at:

```text
http://localhost:8080
```

Stop local PostgreSQL:

```bash
docker compose down
```

Remove the local database volume as well:

```bash
docker compose down -v
```

## Database Migrations

Flyway migrations live in:

[src/main/resources/db/migration](/Users/pedro/Documents/QueueQueue/queue-backend/src/main/resources/db/migration)

The first migration creates:

- `waitlists`
- `waitlist_signups`
- unique signup constraint per waitlist/email
- index for signup lookup ordered by join time

JPA is configured with:

```yaml
spring:
  jpa:
    hibernate:
      ddl-auto: validate
```

That means Hibernate validates the schema but does not create or mutate tables. Schema changes should be made through Flyway migrations.

## API Operations

### Create Waitlist

```http
POST /api/waitlists
Authorization: Bearer dev-token
Content-Type: application/json
```

Request:

```json
{
  "name": "My Product Launch"
}
```

Response:

```json
{
  "id": "my-product-launch",
  "name": "My Product Launch",
  "createdAt": "2026-05-20T18:30:00Z",
  "updatedAt": "2026-05-20T18:30:00Z"
}
```

Curl:

```bash
curl -X POST http://localhost:8080/api/waitlists \
  -H 'Authorization: Bearer dev-token' \
  -H 'Content-Type: application/json' \
  -d '{"name":"My Product Launch"}'
```

### Get Waitlists

```http
GET /api/waitlists?page=0&size=20
Authorization: Bearer dev-token
```

`page` is zero-based. `size` is optional. If `QUEUE_PAGINATION_MAX_PAGE_SIZE` is set, omitted `size` uses that value and explicit `size` cannot exceed it. If `QUEUE_PAGINATION_MAX_PAGE_SIZE` is unset and `size` is omitted, all waitlists are returned. Waitlists are ordered newest first.

Curl:

```bash
curl 'http://localhost:8080/api/waitlists?page=0&size=20' \
  -H 'Authorization: Bearer dev-token'
```

### Create Signup

This endpoint is public.
It is rate limited per waitlist and client IP with an in-memory sliding window.

```http
POST /api/waitlists/{publicId}/signups
Content-Type: application/json
```

Request:

```json
{
  "email": "person@example.com",
  "tag": "landing-page"
}
```

`tag` is optional.

Curl:

```bash
curl -X POST http://localhost:8080/api/waitlists/my-product-launch/signups \
  -H 'Content-Type: application/json' \
  -d '{"email":"person@example.com","tag":"landing-page"}'
```

Smoke-test the limiter against a running local API:

```bash
QUEUE_SIGNUP_RATE_LIMIT_MAX_REQUESTS=3 QUEUE_API_TOKEN=dev-token ./mvnw spring-boot:run
./scripts/test-rate-limit.sh
```

### Get Signups

```http
GET /api/waitlists/{publicId}/signups?page=0&size=20
Authorization: Bearer dev-token
```

`page` is zero-based. `size` is optional. If `QUEUE_PAGINATION_MAX_PAGE_SIZE` is set, omitted `size` uses that value and explicit `size` cannot exceed it. If `QUEUE_PAGINATION_MAX_PAGE_SIZE` is unset and `size` is omitted, all signups are returned. Signups are ordered oldest first.

Curl:

```bash
curl 'http://localhost:8080/api/waitlists/my-product-launch/signups?page=0&size=20' \
  -H 'Authorization: Bearer dev-token'
```

Response:

```json
{
  "content": [
    {
      "email": "person@example.com",
      "tag": "landing-page",
      "joinedAt": "2026-05-20T18:35:00Z"
    }
  ],
  "page": 0,
  "size": 20,
  "totalElements": 1,
  "totalPages": 1,
  "first": true,
  "last": true
}
```

### Export Signups CSV

Use this protected endpoint to download the full signup list for a waitlist. The normal JSON endpoint remains the list endpoint for API reads; this CSV endpoint is intended for full-list exports that open cleanly in Excel or Google Sheets.

```http
GET /api/waitlists/{publicId}/signups/export.csv
Authorization: Bearer dev-token
```

Response headers:

```http
Content-Type: text/csv;charset=UTF-8
Content-Disposition: attachment; filename="{publicId}-signups.csv"
```

CSV columns:

```csv
email,tag,joinedAt
person@example.com,landing-page,2026-05-20T18:35:00Z
```

Curl:

```bash
curl http://localhost:8080/api/waitlists/my-product-launch/signups/export.csv \
  -H 'Authorization: Bearer dev-token' \
  -o my-product-launch-signups.csv
```

### Delete Waitlist

```http
DELETE /api/waitlists/{publicId}
Authorization: Bearer dev-token
```

Deletes the waitlist and all its signups.

Curl:

```bash
curl -X DELETE http://localhost:8080/api/waitlists/my-product-launch \
  -H 'Authorization: Bearer dev-token'
```

Successful response:

```text
204 No Content
```

## Bruno Collection

The Bruno collection is in:

[bruno/waitlist-api](/Users/pedro/Documents/QueueQueue/queue-backend/bruno/waitlist-api)

Open that folder in Bruno and select the `Local` environment.

Environment variables:

- `baseUrl`: defaults to `http://localhost:8080`
- `apiToken`: defaults to `dev-token`
- `publicId`: waitlist id used by signup and delete requests

Recommended manual flow:

1. Run `Create Waitlist`.
2. Copy the returned `id`.
3. Set the Bruno environment variable `publicId` to that id.
4. Run `Create Signup`.
5. Run `Get Signups`.
6. Run `Delete Waitlist` if you want to clean up.


## Automated Tests

Run tests:

```bash
./mvnw test
```

Tests use Testcontainers and require Docker to be running.

Current coverage includes:

- create waitlist
- public signup creation
- signup retrieval
- wrong/missing token returns `404`
- duplicate signup returns `409`
- public id collision handling
- waitlist deletion and signup cascade behavior

## Deployment Notes

### Required Runtime Configuration

Set these in the deployment environment:

```bash
SPRING_DATASOURCE_URL=jdbc:postgresql://<host>:5432/<db>
SPRING_DATASOURCE_USERNAME=<user>
SPRING_DATASOURCE_PASSWORD=<password>
QUEUE_API_TOKEN=<long-random-secret>
```

Use a long random `QUEUE_API_TOKEN`, store it in your platform's secret manager, and rotate it if it is ever exposed.

### Database

Use managed PostgreSQL if possible.

Before deploying:

- confirm the app can reach the database
- ensure the DB user can create/alter schema objects for Flyway migrations
- back up production data before adding destructive migrations

On startup, Flyway runs pending migrations automatically.

### CORS

The current CORS config allows any origin for `/api/**`:

```java
configuration.setAllowedOriginPatterns(List.of("*"));
```

That is convenient for local testing. Before production, restrict this to the actual frontend origin.

### Authentication Model

This MVP uses a single shared bearer token. That is fine for a single-user/internal admin surface, but it is not multi-user auth.

Consider moving to real user authentication before adding:

- multiple waitlist creators
- per-owner access control
- user-specific dashboards
- public admin routes

### Error Behavior

Missing or invalid tokens return `404`. This is intentional.

Common responses:

| Status | Meaning |
| --- | --- |
| `201` | waitlist/signup created |
| `204` | waitlist deleted |
| `400` | validation error |
| `404` | waitlist not found, or protected endpoint called without valid token |
| `409` | duplicate email signup for the same waitlist |
| `429` | public signup rate limit exceeded |

### Operational Considerations

- Email addresses are normalized to lowercase and trimmed.
- Duplicate emails are blocked per waitlist.
- `tag` is optional and useful for source tracking, such as `landing-page`, `twitter`, or `newsletter`.
- Waitlist deletion is permanent and cascades to signups.
- Public signup creation uses an in-memory sliding-window rate limit per waitlist and client IP.
- The in-memory limiter is intended for single-instance deployments. Use a shared store, such as Redis or PostgreSQL, before running multiple app instances.
- There is no email verification yet. Add verification if signup authenticity matters.
- There is no pagination yet. Add pagination before signups can grow large.
