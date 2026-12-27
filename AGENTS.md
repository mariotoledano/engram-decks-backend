---
description: Technical rules and standards for the Engram Decks Backend API (Java 21, Spring Boot, MongoDB)
---

# Engram Decks Backend API

RESTful API backend for flashcard decks and learning.

## Stack

- **Language:** Java 21 (Eclipse Temurin)
- **Framework:** Spring Boot 4.1.2
- **Database:** MongoDB Community (Spring Data MongoDB)
- **Build tool:** Maven (`mvnw` / `mvnw.cmd`)
- **Base package:** `com.engramdecks.api`

## 1. Architecture & Package Hierarchy

Pattern: **Domain-Driven Layered Architecture**

- `com.engramdecks.api.config` → Spring, MongoDB, CORS, and OpenAPI configurations
- `com.engramdecks.api.controller` → REST endpoints and HTTP transport layer
- `com.engramdecks.api.dto` → Data Transfer Objects (`request/` and `response/`)
- `com.engramdecks.api.exception` → Global exception handling (`@RestControllerAdvice`)
- `com.engramdecks.api.mapper` → Explicit conversion between Entities and DTOs
- `com.engramdecks.api.model` → MongoDB documents (`@Document`)
- `com.engramdecks.api.repository` → Data access interfaces (`MongoRepository`)
- `com.engramdecks.api.service` → Business logic interfaces
- `com.engramdecks.api.service.impl` → Business logic implementations

### Isolation rules

- **NEVER** expose `model` objects directly in Controller HTTP responses.
- Controllers **MUST** only accept Request DTOs and return Response DTOs.
- Entity ↔ DTO mapping **MUST** occur within the Service layer using Mappers.
- **ALWAYS** use constructor injection (`@RequiredArgsConstructor`). **NEVER** use `@Autowired` on fields.

## 2. Java 21 & Spring Boot Coding Standards

- **Java features:** Use Java Records for immutable DTOs where appropriate, pattern matching and modern switch expressions to simplify logic, and Sequenced Collections where applicable.
- **Lombok usage:**
  - Models (`@Document`): `@Data`, `@Builder`, `@NoArgsConstructor`, `@AllArgsConstructor`.
  - Services & Controllers: `@RequiredArgsConstructor` for dependency injection.
  - Logging: `@Slf4j`. `System.out.println()` is **FORBIDDEN**.
- **REST conventions:**
  - Base URL path: `/api/v1/...`
  - HTTP verbs: `GET` (read), `POST` (create), `PUT` (full update), `PATCH` (partial update), `DELETE` (remove).
  - **ALWAYS** return `ResponseEntity<T>` with explicit HTTP status codes (`200`, `201`, `204`, `400`, `404`).
  - Validation: Apply `jakarta.validation` annotations (`@NotNull`, `@NotBlank`, `@Size`) on Request DTOs with `@Valid` in Controllers.

## 3. Error Handling

- Policy: centralized exception management.
- Domain exceptions must extend `RuntimeException` (e.g., `ResourceNotFoundException`).
- `GlobalExceptionHandler` intercepts exceptions via `@RestControllerAdvice` and `@ExceptionHandler`.
- Error responses must use a standardized `ErrorResponse` DTO with timestamp, HTTP status, clear message, and validation details.

## 4. Testing & Observability

- Testing stack: JUnit 5 + Mockito + Testcontainers (MongoDB).
- Integration tests must use Testcontainers for a real ephemeral MongoDB instance.
- Unit tests for services must isolate dependencies using `@Mock` and `@InjectMocks`.
- Maintain Spring Boot Actuator for health checks (`/actuator/health`).
- Document all controller endpoints using OpenAPI/Swagger annotations (`@Operation`, `@ApiResponse`).
