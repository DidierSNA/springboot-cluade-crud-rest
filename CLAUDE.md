# 3-spring-api

## Project overview

Customer CRUD REST API: Spring Boot 4.2.1, Java 21, Spring Data JPA, PostgreSQL 16.
Base package: `dev.didier.course.cloud.springboot._3springapi.app` (layers: `controllers`,
`services` + `services/impl`, `repositories`, `models`, `dto`, `mappers`, `exceptions`).
User-facing docs live in `README.md` (Spanish); keep it in sync when behavior changes.

## Local environment

- Docker runs on Colima (no Docker Desktop): `colima start --cpu 2 --memory 2`.
- PostgreSQL: `docker-compose up -d` (`compose.yaml`, container `spring-api-postgres`,
  database `spring_api`, port 5432, named volume `spring-api-pgdata`). Use the standalone
  `docker-compose` binary; the `docker compose` plugin is not installed.
- DB credentials come from `.env` (git-ignored), loaded via
  `spring.config.import=optional:file:.env[.properties]`. `.env.example` is the committed template.
  Never commit `.env`.
- Seed data: `src/main/resources/data.sql` runs on every start (`spring.sql.init.mode=always`,
  `spring.jpa.defer-datasource-initialization=true`). Keep inserts idempotent with
  `ON CONFLICT (email) DO NOTHING`, and set `created_at` (it is NOT NULL).
- `./mvnw test` needs PostgreSQL running (the context test connects to it).

## Conventions in this project

- Service classes: `@Transactional(readOnly = true)` on the class, `@Transactional` on write methods.
- `spring.jpa.open-in-view=false`: map entities to DTOs inside the service transaction.
- Errors return `ProblemDetail` from `GlobalExceptionHandler`: 404 `ResourceNotFoundException`,
  409 `DuplicateResourceException`, 400 validation with an `errors` map (field → message).
- User-facing messages (validation and exceptions) are written in Spanish.
- Exports live in `CustomerExportService` (CSV with `;`, UTF-8 BOM, formula-injection guard;
  PDF with OpenPDF). Keep OpenPDF on 3.0.x: 4.x is compiled for Java 25 and this project uses 21.
- DTOs exclude audit fields (`createdAt`, `updatedAt`); entities keep an explicit no-args constructor.

## Available skills

- `spring-boot-best-practices` (`.claude/skills/spring-boot-best-practices/`): scaffolds Spring Boot
  projects with Spring Initializr (Java 21, Maven Wrapper, properties, jar) and adds layered
  controller/service/repository/model code with DTO records and Mapper classes.

## Skill trigger rules

- Use `spring-boot-best-practices` when asked to create a basic Spring Boot API or a Spring Web
  monolith, or to create, add or modify an entity, DTO, mapper, repository, service or controller.
- Persistence (Spring Data JPA, Hibernate, PostgreSQL) and Thymeleaf are added only on request.
- Run locally with `./mvnw -DskipTests spring-boot:run`.

## Git commit rules

- Write commit messages always in Spanish: a concise, short description.
- Keep them brief; add more detail only when the change really needs it.
