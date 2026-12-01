# URL Shortener

![CI](https://github.com/De1niz/url-shortener/actions/workflows/ci.yml/badge.svg)
![Java 21](https://img.shields.io/badge/Java-21-orange)
![Spring Boot 3.4](https://img.shields.io/badge/Spring%20Boot-3.4-6DB33F)
![Redis](https://img.shields.io/badge/cache-Redis-DC382D)

A URL shortener in Spring Boot: it turns a long URL into a short code, redirects visitors, caches hot links in Redis, limits abuse with a token-bucket rate limiter, and records click statistics.

## Features

- **Short codes**: 7 random Base62 characters (about 3.5 trillion possibilities) from `SecureRandom`, so codes cannot be guessed by counting; collisions are retried. Custom aliases are supported, and words that clash with the API's own paths are reserved.
- **Fast redirects**: lookups go through Spring's cache abstraction, backed by **Redis** in Docker (in-memory when running locally), so popular links do not hit the database on every visit.
- **Expiring links**: an optional lifetime; expired links answer `410 Gone`.
- **Rate limiting**: a token bucket per client IP that I implemented myself: bursts of up to 20 new links, then 10 per minute. Over the limit, the API answers `429 Too Many Requests` with a `Retry-After` header.
- **Click statistics**: total clicks, clicks per day for the last 7 days, and the top referring sites.
- **Safe input**: only absolute `http`/`https` URLs are accepted, so `javascript:` and similar links are rejected.
- **API docs** with Swagger UI, errors in the RFC 9457 `application/problem+json` format.

## How a redirect works

```
GET /aB3dE6g
   │
   ▼
LinkService.resolve("aB3dE6g") ── cache hit ──▶ Redis
   │ cache miss
   ▼
PostgreSQL (links table) ──▶ result stored in Redis for 10 minutes
   │
   ▼
expired? ── yes ──▶ 410 Gone
   │ no
   ▼
save ClickEvent (time, day, referrer host) ──▶ 302 Found, Location: https://...
```

The expiry check happens after the cache, because a cached entry can outlive the moment its link expires.

## Tech stack

Java 21 · Spring Boot 3.4 (Web, Data JPA, Cache, Data Redis, Validation, Actuator) · Hibernate · H2 / PostgreSQL · Redis · springdoc-openapi · JUnit 5 · Mockito · AssertJ · Docker Compose · GitHub Actions

## Run it

**With Java 21 (no database or Redis needed):**

```bash
mvn spring-boot:run
```

**With Docker (app + PostgreSQL + Redis):**

```bash
docker compose up --build
```

Then open **http://localhost:8080/swagger-ui.html**, or the `requests.http` file in IntelliJ IDEA.

```bash
curl -s -X POST localhost:8080/api/links -H 'Content-Type: application/json' \
  -d '{"url":"https://github.com/De1niz","alias":"deniz"}'
# {"code":"deniz","shortUrl":"http://localhost:8080/deniz","targetUrl":"https://github.com/De1niz",...}

curl -i localhost:8080/deniz
# HTTP/1.1 302
# Location: https://github.com/De1niz

curl -s localhost:8080/api/links/deniz/stats
```

## API

| Method | Path | What it does |
|---|---|---|
| `POST` | `/api/links` | Shorten a URL. Body: `url`, optional `alias`, optional `expiresInDays` (1–365) |
| `GET` | `/{code}` | Redirect (302) to the original URL |
| `GET` | `/api/links/{code}/stats` | Total clicks, clicks per day (last 7 days), top 5 referrers |

## Tests

```bash
mvn test
```

- `TokenBucketTest`: bursts, refill, capacity and wait time, with a fake clock so the tests do not sleep.
- `LinkServiceTest`: random codes and retries on collision, taken and reserved aliases, expiry, with mocked repositories and a fixed clock.
- `UrlValidatorTest`, `CodeGeneratorTest`: input checks and code format.
- `LinkApiIntegrationTest`: shorten, follow, count clicks by day and referrer, 404, 409 and 400 over HTTP.
- `RateLimitIntegrationTest`: the 4th request in a burst gets 429 with `Retry-After`.

## Configuration

| Variable | Default | Meaning |
|---|---|---|
| `BASE_URL` | `http://localhost:8080` | The address short links start with |
| `SPRING_PROFILES_ACTIVE` | none (H2, in-memory cache) | `postgres`, `redis`, or both |
| `DB_URL`, `DB_USER`, `DB_PASSWORD` | `localhost:5432/shortener` | PostgreSQL connection |
| `REDIS_HOST`, `REDIS_PORT` | `localhost`, `6379` | Redis connection |
| `app.rate-limit.capacity` / `refill-per-minute` | 20 / 10 | Rate limit for creating links |

## What I would add next

- A shared rate limiter in Redis, so limits hold across several app instances
- Writing click events asynchronously (for example through a queue) to keep redirects fast under load
- User accounts, so people can list and delete their own links
- QR codes for short links

## License

MIT
