# LHT Bank – Backend

Backend of **LHT Bank**, an online banking web application built as a team project for the course
ITI0302 (Web Applications) at TalTech in 2025.

The idea of the project was a digital bank designed for the students and staff of Tallinn University of Technology.
Besides regular banking features such as transfers between users and transaction history, students can invest in
university startups, apply for student loans, buy insurance, chat with customer support and follow their finances on
a live dashboard.

> **Note:** LHT Bank is a fictional bank created for educational purposes only. It is not affiliated with any real bank
> or financial institution, and all names, domains and data used in the project are fictional.

Frontend: [webproj-2025-front](https://github.com/martborn/webproj-2025-front)

## Features

- User registration and login with JWT authentication (Spring Security, BCrypt password hashing)
- Money transfers between users, transaction history and summaries
- Startups – students can create startups and other users can invest in them
- Student loans – loan applications and offers
- Insurance policies
- Live dashboard updates via Server-Sent Events
- Customer support chat over WebSocket (STOMP)
- Database schema migrations and seed data with Liquibase
- REST API documentation with OpenAPI / Swagger UI

## Technologies

- Java 24, Spring Boot 3.5 (Web, Data JPA, Security, Validation, WebSocket, Actuator)
- PostgreSQL, Liquibase
- JJWT, MapStruct, springdoc-openapi
- JUnit, Spring Security Test, Testcontainers
- Gradle, Docker, Docker Compose

## Running locally

Prerequisites: Docker and Java 24.

1. Build the application:
   ```bash
   ./gradlew build -x test
   ```
2. Start the database and the backend:
   ```bash
   docker compose up -d
   ```
   The API is available at http://localhost:8080 and the Swagger UI at http://localhost:8080/swagger-ui.html.

The database connection is configured with the `DB_URL`, `DB_USERNAME` and `DB_PASSWORD` environment variables
(see `docker-compose.yml`). The credentials in `docker-compose.yml` are meant for local development only.

To run the whole application, start the [frontend](https://github.com/martborn/webproj-2025-front) as well.

## Authors

- Mart Born
- Märt Kurvet
- Pjotr Gortšakov
