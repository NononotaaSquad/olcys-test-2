# Backend Architecture

## Technology Stack

- **Framework:** Spring Boot 4.x
- **Database:** MongoDB (Spring Data MongoDB)
- **Validation:** Jakarta Bean Validation (`spring-boot-starter-validation`, Hibernate Validator)
- **Language:** Kotlin
- **Java Version:** 25
- **Build Tool:** Gradle (Kotlin DSL)
- **Code Formatting:** Spotless with ktlint
- **Architecture:** Hexagonal (ports and adapters), feature-first (ADR-0005), enforced by ArchUnit
- **Testing:** Spock 2.5 (Groovy 5) on the JUnit Platform. Unit specs and `ArchitectureSpec` in `src/test` (`./gradlew test`); integration specs in a separate `integrationTest` Gradle test suite (`./gradlew integrationTest`) using `spock-spring`, `BaseSpec` and a Testcontainers MongoDB (Docker required)

## Architecture Decisions

Each decision is a separate ADR in `.agents/context/backend/decisions/`, named `NNNN-<slug>.md`:

- [ADR-0001: MongoDB Data Persistence](decisions/0001-mongodb-data-persistence.md) - Accepted
- [ADR-0002: Spring Data Repositories](decisions/0002-spring-data-repositories.md) - Accepted
- [ADR-0003: Package Structure](decisions/0003-package-structure.md) - Superseded by ADR-0005
- [ADR-0004: Exception Handling](decisions/0004-exception-handling.md) - Accepted
- [ADR-0005: Hexagonal Architecture, Feature-First](decisions/0005-hexagonal-architecture.md) - Accepted

## Project Structure

```
backend/
├── src/
│   ├── main/
│   │   ├── kotlin/squad/nononotaa/backend/
│   │   │   ├── BackendApplication.kt
│   │   │   ├── <feature>/                  # one per feature; test/ is the reference slice
│   │   │   │   ├── domain/                 # plain Kotlin: entities, value objects, rules
│   │   │   │   ├── application/
│   │   │   │   │   ├── port/inbound/       # <Verb><Noun>UseCase interfaces
│   │   │   │   │   ├── port/outbound/      # <Noun>Repository, <Noun>Provider interfaces
│   │   │   │   │   └── <Feature>Service.kt # @Service implementing the inbound ports
│   │   │   │   └── adapter/
│   │   │   │       ├── web/                # @ApiController, Requests.kt, Responses.kt
│   │   │   │       ├── persistence/        # <Noun>Document, <Noun>MongoRepository, <Noun>PersistenceAdapter
│   │   │   │       └── client/             # RestClient adapters for external APIs
│   │   │   └── shared/
│   │   │       ├── config/                 # WebConfig
│   │   │       ├── error/                  # BadRequest/NotFound/Conflict/ValidationException
│   │   │       ├── web/                    # ApiController, ErrorResponse, RestExceptionHandler
│   │   │       └── util/                   # logger()
│   │   └── resources/
│   │       ├── application.yaml
│   │       ├── application-local.yaml
│   │       ├── application-prod.yaml
│   │       ├── static/
│   │       └── templates/
│   ├── test/groovy/            # Spock unit specs (no Spring context, mocks) + ArchitectureSpec
│   └── integrationTest/groovy/ # Spock integration specs (extend BaseSpec)
├── build.gradle.kts
└── gradlew
```

## Key Components

### Hexagonal Slices
A request flows `@ApiController` -> inbound port (`<Verb><Noun>UseCase`) -> `<Feature>Service` -> domain + outbound ports -> persistence or client adapter. Controllers depend on inbound ports only; adapters implement outbound ports; the domain depends on nothing but `shared/error`. `ArchitectureSpec` (ArchUnit, `src/test/groovy`) enforces the rules of ADR-0005. Code examples for every part: the `kotlin-springboot` skill; a running slice: `test/`.

### MongoDB Persistence Adapters
In `<feature>/adapter/persistence/`: a `@Document` class (`<Noun>Document`) with `toDomain()`/`toDocument()` mapping, a Spring Data `<Noun>MongoRepository : MongoRepository<<Noun>Document, String>`, and a `@Component` `<Noun>PersistenceAdapter` implementing the outbound port (ADR-0002). Leave `id` null on insert and MongoDB generates it.

### Error Handling
Exceptions in `shared/error` are framework-free and thrown by the domain and application; `ErrorResponse` and `RestExceptionHandler` in `shared/web` turn them into responses (ADR-0004).
- **BadRequestException** - Custom exception for malformed requests (400)
- **NotFoundException** - Custom exception for 404 errors
- **ConflictException** - Custom exception for conflicts such as duplicates (409)
- **ValidationException** - Custom exception for validation failures (422)
- **ErrorResponse** - Consistent error response data class with HTTP status and message
- **RestExceptionHandler** - Global `@RestControllerAdvice` extending `ResponseEntityExceptionHandler` that converts custom and Spring MVC exceptions to HTTP error responses with the matching status

### Logger Extension
Extension function `T.logger()` in `shared/util/Extensions.kt` provides idiomatic Kotlin logger creation:
```kotlin
companion object {
    private val logger = logger()
}
```

### ApiController
Use `@ApiController` from `shared/web/ApiController.kt` on every REST controller instead of `@RestController` and `@RequestMapping`. It combines both and aliases `path` and `version` (default `"1"`).

Example:
```kotlin
@ApiController("/test")
class TestController(private val helloUseCase: HelloUseCase) {
    @GetMapping
    fun hello() = helloUseCase.hello().toResponse()
}
```
This serves `GET /api/1/test`. Give only the resource path: `shared/config/WebConfig.kt` prepends `/api/{version}` (`WebConfig.API_PATH_PREFIX`) to every `@ApiController` via `PathMatchConfigurer.addPathPrefix`, and `spring.mvc.apiversion.use.path-segment: 1` in `application.yaml` reads the version from that second path segment. Never write `/api/{version}` in `@ApiController` yourself. Call endpoints with the bare version number (`/api/1/...`), the form springdoc publishes in `/v3/api-docs` and the generated client uses.

To add a new version of an endpoint, set `version` explicitly, e.g. `@ApiController("/test", version = "2")`.

### Configuration
- Health: `spring-boot-starter-actuator` exposes only `/actuator/health` plus `/actuator/health/liveness` and `/readiness`; Docker Compose uses it as the backend healthcheck
- `application.yaml` - Base configuration with profile-based application naming, the required `MONGODB_URI` and path-segment API versioning
- Profile-specific configs: `local`, `prod` (`prod` sets the database name from `MONGODB_DATABASE`)
- CORS: `WebConfig` allows any origin on `/api/**` (public API, no cookies; covers both Cloud Run frontend URLs). Switch to an explicit origin list before adding cookie-based auth

## Development Guidelines

- Use primary constructors for dependency injection
- Prefer `val` over `var` for immutability
- Use `data class` for DTOs
- Use companion objects for loggers
- Run `./gradlew spotlessApply` before committing
- NO JPA, NO databases other than MongoDB
- New code goes into a feature slice (ADR-0005); keep `./gradlew test` (incl. `ArchitectureSpec`) green

## Running the Application

From the repo root:

```bash
docker compose up --build   # MongoDB + backend + frontend
```

To run the backend from the IDE or Gradle, start only MongoDB:

```bash
docker compose up -d mongodb
cd backend && SPRING_PROFILES_ACTIVE=local MONGODB_URI=mongodb://localhost:27017/db ./gradlew bootRun
```

`MONGODB_URI` is required (no default). From the IDE, set the same two environment variables on the run configuration.

Backend runs on `http://localhost:8080`
