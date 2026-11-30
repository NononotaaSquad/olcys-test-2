# Backend Rules

Read at the start of every backend task, together with `.agents/rules/general.md`. Context and rationale: `.agents/context/backend/backend-architecture.md`.

## Architecture Constraints

- **HEXAGONAL, FEATURE-FIRST:** One package per feature, `squad.nononotaa.backend.<feature>`, with `domain/`, `application/` (`port/inbound/`, `port/outbound/`, `<Feature>Service`) and `adapter/` (`web/`, `persistence/`, `client/`); cross-cutting code in `shared/` (`config/`, `error/`, `web/`, `util/`). Never add top-level layer packages such as `controller/` or `service/`. Layout and rationale: ADR-0005; reference slice: `test/`.
- **DEPENDENCIES POINT INWARD:** The domain is plain Kotlin - no Spring, Jackson, Jakarta, MongoDB or logging - and may use only `shared/error`. The application uses only the domain, its ports, `shared/error` and `shared/util`, with `@Service` as its only Spring type. Adapters use the application only through its ports and never depend on each other. `shared/` never depends on a feature; features use each other only through inbound ports and without cycles. `ArchitectureSpec` enforces this in `./gradlew test`.
- **PORTS:** Every use case is an inbound port: one interface per operation in `application/port/inbound/`, named `<Verb><Noun>UseCase`, implemented by the feature's `@Service`. Controllers depend on these interfaces, never on the service class. Everything the application needs from outside (storage, external APIs) is an outbound port interface in `application/port/outbound/`, in domain types, implemented by an adapter.
- **BUSINESS LOGIC IN THE CORE:** Business rules live in the domain, use-case flow in the service. Controllers only validate, map DTOs and call an inbound port; persistence and client adapters only translate.
- **MONGODB ONLY:** MongoDB is the only database. Never add JPA, SQL, or other database dependencies.
- **PERSISTENCE ADAPTERS:** In `<feature>/adapter/persistence/`: a `@Document` data class `<Noun>Document` with `toDomain()`/`toDocument()` mapping next to it, a Spring Data interface `<Noun>MongoRepository` extending `MongoRepository<<Noun>Document, String>`, and a `@Component` `<Noun>PersistenceAdapter` implementing the outbound port. Documents never leave the adapter and domain classes never carry persistence annotations. Use `MongoTemplate` only for queries a repository cannot express, inside the adapter.
- **CONNECTION:** Configure MongoDB through the required `MONGODB_URI` environment variable; do not add a default value for it in `application.yaml`. Never hardcode credentials in a connection string.

## Code Quality

- **LOGGING:** Use `logger()` extension function from `shared/util/Extensions.kt` in companion objects (application and adapters; the domain does not log):
  ```kotlin
  companion object {
      private val logger = logger()
  }
  ```
- **LOG WHAT MATTERS:** Every backend class with behavior (controllers, services, handlers, config) must log enough to trace a request and debug a failure from logs alone:
  - `INFO` — state changes and business events: entity created/updated/deleted (with its ID), important actions finished, startup/config summary.
  - `DEBUG` — method entry with key parameters, repository/`MongoTemplate` query results (counts, IDs), branch decisions.
  - `WARN` — handled problems the client caused or recoverable issues: validation failures, not found, conflicts, retries, fallbacks.
  - `ERROR` — unexpected failures; always pass the exception (`logger.error("...", e)`) so the stack trace is kept.
  - Use parameterized messages (`logger.info("Created user id={}", id)`), never string concatenation.
  - Never log secrets, passwords, tokens, full request bodies with personal data, or connection strings.
  - Do not log the same exception twice: `RestExceptionHandler` already logs unexpected (5xx) errors, so don't catch-log-rethrow them in services. Log the `WARN` for a 4xx case where you throw the custom exception (the handler does not log those).
  - Do not log inside tight loops.
- **DTOs:** Put a feature's request DTOs in `<feature>/adapter/web/Requests.kt` and its response DTOs in `<feature>/adapter/web/Responses.kt` as Kotlin `data class`es, with the DTO <-> domain mapping functions next to them (e.g. `fun Order.toResponse()`); do not create one file per DTO. Name them `<Action><Resource>Request` and `<Resource>Response` (e.g. `CreateUserRequest`, `UserResponse`). Controllers accept and return DTOs only, never domain objects or `@Document` classes. Validate request DTOs with Jakarta Bean Validation annotations using the `@field:` target (e.g. `@field:NotBlank val name: String`) and `@Valid` on the controller parameter.
- **ERROR HANDLING:** Throw the custom exceptions from `shared/error` - `BadRequestException` (400), `NotFoundException` (404), `ConflictException` (409), `ValidationException` (422) - in the domain and application. `RestExceptionHandler` (`shared/web`) converts them to HTTP error responses; do not catch them in controllers or add another `@ControllerAdvice`.
- **ERROR MESSAGES IN POLISH:** The `message` of a custom exception becomes `ErrorResponse.message`, and the frontend shows it to the user unchanged for every 4xx. Write it for the end user:
  - Polish, a full sentence ending with a period, no technical details (no class names, IDs, field paths, stack traces).
  - Only this client-facing text is Polish. Code, identifiers, log messages and comments stay in English.
  - Do not put details into 5xx responses: `RestExceptionHandler` sends `status.reasonPhrase` there and the frontend shows its own text.
  ```kotlin
  throw NotFoundException("Nie znaleziono zgłoszenia o podanym identyfikatorze.") // good
  throw NotFoundException("Ticket $id not found")                               // bad: English, leaks the ID
  ```
- **VALIDATION MESSAGES IN POLISH:** A failed `@Valid` request becomes 400 with `message` "Popraw błędy w formularzu." and `errors: [{ field, message }]`, one per invalid field (`field` is a path like `items[0].name`, or null for a class-level constraint). Missing or mistyped JSON fields are reported the same way. Default constraint texts are Polish sentences in `src/main/resources/ValidationMessages.properties`; give a constraint its own `message = "..."` (Polish, full sentence) when the default does not fit, e.g. `@field:Size(max = 80, message = "Nazwa może mieć najwyżej 80 znaków.")`. Spring's own 4xx errors (unknown route, wrong method, malformed body) get fixed Polish texts in `RestExceptionHandler`.
- **API CONTRACT:** Controllers, DTOs and `ErrorResponse` are the contract the frontend is generated from. After changing any of them, follow the `api-contract` skill: run `./scripts/api-sync.sh` and commit `frontend/apps/web/lib/api/` in the same PR. `OpenApiContractSpec` fails CI otherwise.

## External Clients & Dependencies

- **REST CLIENTS:** Call external HTTP APIs with Spring's `RestClient` - no `RestTemplate`, `WebClient`, OkHttp or Feign. Add `spring-boot-starter-restclient` with the first client (the Web MVC starter does not include it); it auto-configures the `RestClient.Builder` with Jackson and the `spring.http.clients.*` settings.
- **ONE CLIENT PER SERVICE:** Put each external service behind an outbound port in `<feature>/application/port/outbound/` (e.g. `ForecastProvider`), implemented by one `@Component` in `<feature>/adapter/client/` (e.g. `WeatherClient`). It takes the injected `RestClient.Builder` and builds its `RestClient` once, in the constructor, with the base URL and auth from a `@ConfigurationProperties` data class. Base URLs and API keys come from environment variables: never hardcoded, never a default value for a key.
- **TIMEOUTS:** Set `spring.http.clients.connect-timeout` and `spring.http.clients.read-timeout` in `application.yaml` before the first client goes live.
- **EXTERNAL MODELS STAY INSIDE:** Deserialize the external JSON into data classes private to the client file and map them to domain objects there; never return them from the port, our API or store them as `@Document`s.
- **CLIENT ERRORS:** `RestClient` throws `RestClientResponseException` for 4xx/5xx answers and `ResourceAccessException` for timeouts and I/O errors. Translate the cases the feature expects (e.g. the external 404 into `NotFoundException` with a Polish message, logged at `WARN`); let everything else propagate to `RestExceptionHandler` (500, logged there). Log each outbound call at `DEBUG` (service, method, path, status), never the API key.
- **NO NETWORK IN TESTS:** Tests never call a real external service. In integration specs replace the outbound port with a Spock `@SpringBean` stub and cover both its answers and its failures.
- **LOOK FOR A LIBRARY FIRST:** Extra dependencies are allowed when they save real work. Before implementing anything non-trivial (parsing or generating CSV, Excel or PDF; date, money or geo calculations; an external API that has an official Java SDK; retries, caching, scheduling), check in this order: Spring Boot, Spring or the Kotlin standard library; a dependency already in `gradle/libs.versions.toml`; a well-established library. Write it yourself only when none fits, and do not add a library for what a few lines of Kotlin do.
- **ONLY VETTED LIBRARIES:** A new library must be widely used and actively maintained (a release within the last year), have a permissive license (Apache-2.0, MIT, BSD), have no known vulnerabilities in the chosen version (check its GitHub security advisories or osv.dev), and support Java 25, Kotlin and Spring Boot 4. Prefer a Spring Boot starter or a version Spring Boot manages. Add it to `gradle/libs.versions.toml` (no version when Spring Boot manages it), reference it as `libs.<name>`, and name it with the reason in the PR description.

## Workflow

- **TEST-ONLY CONTROLLERS:** Put controllers used only by specs under `squad.nononotaa.testsupport` (outside the component-scanned base package) and `@Import` them where needed; inside the base package they would leak into every test context and fail `OpenApiContractSpec`.
- **UNIT + INTEGRATION FOR EVERY FEATURE:** A backend feature or behavior change needs both kinds of specs:
  - Unit specs for the domain rules and every service, plus any other class with logic: each branch, each custom exception thrown, edge cases; outbound ports mocked with `Mock()`/`Stub()`.
  - Integration specs for every endpoint it adds or changes: the success status and body, the state persisted in MongoDB, and every 4xx the endpoint can return (400 with `errors` per field, 404, 409, 422) with its Polish message.
- **TEST:** Write all tests as Spock specifications in Groovy (named `*Spec.groovy`); do not add Kotlin/JUnit tests. Unit specs go in `src/test/groovy`: extend `Specification`, no Spring context, mock collaborators with `Mock()`/`Stub()`. Integration specs go in `src/integrationTest/groovy` and extend `BaseSpec` (full app on a random port, MongoDB from a shared Testcontainers `mongo:8` container wired via `MONGODB_URI`, injected `RestTestClient client`; requires Docker); call endpoints over real HTTP through `client`, not MockMvc; run them with `./gradlew integrationTest` (also part of `./gradlew check`). Groovy is formatted by Spotless (greclipse, 4 spaces). Ensure existing tests pass.
- **ARCHITECTURE SPEC:** `ArchitectureSpec` (ArchUnit) must stay green. When it fails, fix the dependency; never relax, skip or delete a rule to make a change pass. Changing the rules needs a new ADR.
- **FORMAT:** Run `./gradlew spotlessApply` before committing.

## Prohibited Actions

- Adding JPA starters or non-MongoDB database dependencies
- Business logic in controllers, DTOs or adapters; Spring, MongoDB or JSON types in the domain
- Weakening or skipping `ArchitectureSpec` to make a change pass
- Shipping a backend feature with only unit specs or only integration specs
- Calling a real external service from tests
- Adding an unmaintained, little-used or vulnerable library, or hand-writing what a vetted library already does well
