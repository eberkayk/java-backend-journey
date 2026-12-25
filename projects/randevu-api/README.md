# Randevu API

[![CI](https://github.com/eberkayk/java-backend-journey/actions/workflows/ci.yml/badge.svg)](https://github.com/eberkayk/java-backend-journey/actions/workflows/ci.yml)

A REST API for booking barber appointments. Customers pick a barber and a time, and the API makes sure the same slot is never booked twice.

## Live Demo

https://randevu-api-bdz6.onrender.com/swagger-ui/index.html

- Demo user: `ali` / `ali123` (can create appointments)
- To try protected endpoints: call `POST /auth/login`, copy the token, click **Authorize** and paste it.
- The app runs on a free plan and sleeps when idle, so the first request may take a minute or more.

## Features

- Prevents double booking: a second appointment for the same barber and time returns `409 Conflict`
- JWT login with two roles: `USER` can book, `ADMIN` can also manage barbers and delete appointments
- Paginated appointment list, sorted by start time
- Input validation and one consistent JSON error format (`400`, `404`, `409`)
- Database schema versioned with Flyway migrations

## Tech Stack

Java 25, Spring Boot 4, Spring Security (JWT), Spring Data JPA, PostgreSQL 18, Flyway, Docker, Testcontainers, GitHub Actions, Swagger UI

## Run Locally

Requires Docker. Set these environment variables first:

- `DB_PASSWORD`: any password for the local database
- `JWT_SECRET`: a random string of at least 32 characters

Then, in this folder:

```
docker compose up -d --build
```

Open http://localhost:8080/swagger-ui/index.html

## Endpoints

| Method | Path                                 | Access      |
| ------ | ------------------------------------ | ----------- |
| POST   | `/auth/login`                        | Public      |
| GET    | `/barbers`                           | Public      |
| POST   | `/barbers`                           | ADMIN       |
| GET    | `/barbers/{id}/services`             | Public      |
| PUT    | `/barbers/{id}/services/{serviceId}` | ADMIN       |
| GET    | `/barbers/{id}/appointments`         | Public      |
| GET    | `/appointments`                      | Public      |
| GET    | `/appointments/{id}`                 | Public      |
| POST   | `/appointments`                      | USER, ADMIN |
| DELETE | `/appointments/{id}`                 | ADMIN       |

## Tests

```
sh ./mvnw test
```

Requires JDK 25, a running Docker (repository tests start a real PostgreSQL with Testcontainers) and the `JWT_SECRET` variable. GitHub Actions runs all tests on every push, and a new version is deployed only if they pass.
