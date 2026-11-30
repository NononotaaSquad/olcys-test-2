---
name: kotlin-springboot
description: 'Spring Boot 4 + Kotlin conventions for this backend: hexagonal feature-first packages, ports, MongoDB and RestClient adapters, @ApiController, DTOs, errors, logging and Spock/ArchUnit tests. Use when writing or changing code under backend/.'
---

# Spring Boot with Kotlin in this backend

Idiomatic Kotlin on Spring Boot 4 as set up in `backend/`. The binding rules are in `.agents/rules/backend.md`, the decisions behind them in `.agents/context/backend/decisions/`. When this skill and the rules disagree, the rules win.

## Project Setup & Structure

- **Build:** Gradle Kotlin DSL (`build.gradle.kts`); dependency versions live in `gradle/libs.versions.toml` and are referenced as `libs.<name>`.
- **Stack:** blocking Web MVC (`spring-boot-starter-webmvc`), `spring-boot-starter-data-mongodb`, `-validation`, `-actuator`. No JPA, JDBC or other database starters, no WebFlux, no coroutines or `suspend` controllers.
- **Architecture:** hexagonal (ports and adapters), feature-first (ADR-0005). One package per feature under `squad.nononotaa.backend`, plus `shared/`; `test/` is the reference slice:
  ```
  order/
  ├── domain/                 Order.kt - plain Kotlin, business rules
  ├── application/
  │   ├── port/inbound/       CreateOrderUseCase.kt, GetOrderUseCase.kt
  │   ├── port/outbound/      OrderRepository.kt
  │   └── OrderService.kt     @Service implementing the inbound ports
  └── adapter/
      ├── web/                OrderController.kt, Requests.kt, Responses.kt
      ├── persistence/        OrderDocument.kt, OrderMongoRepository.kt, OrderPersistenceAdapter.kt
      └── client/             RestClient adapters for external APIs
  shared/                     config/, error/, web/, util/
  ```
  Dependencies point inward: adapters -> application ports -> domain. `ArchitectureSpec` fails the build otherwise.
- **Dependencies:** allowed when they save real work. Before writing non-trivial code, look for it in Spring Boot, Spring, the Kotlin standard library or an existing dependency, then for a vetted library (widely used, maintained, permissive license, no known vulnerabilities). Criteria and how to add one: `.agents/rules/backend.md`.

## Dependency Injection & Components

- **Primary Constructors:** inject dependencies through the primary constructor as `private val`; no field injection, no `lateinit` beans.
- **Immutability:** prefer `val` over `var` everywhere.
- **Stereotypes:** `@Service` for the feature service, `@ApiController` for controllers (never `@RestController` or `@RequestMapping` directly), `@Component` for persistence and client adapters. Spring Data interfaces need no annotation; domain classes have none at all.

## Configuration

- **Files:** `application.yaml` (`.yaml`, not `.yml`) plus the profiles `local` and `prod` (`application-local.yaml`, `application-prod.yaml`).
- **Type-Safe Properties:** group custom settings in a `@ConfigurationProperties` `data class` next to the adapter that uses it; add `@ConfigurationPropertiesScan` to `BackendApplication` with the first one.
- **Secrets:** environment variables only (e.g. the required `MONGODB_URI`); never a default value for a secret in `application.yaml`.

## Domain

- Plain Kotlin `data class`es and enums holding the business rules: invariants, calculations, state transitions, as methods or companion factories.
- No Spring, Jackson, Jakarta validation, MongoDB or logging. Signal a broken rule with an exception from `shared/error` and a Polish message.

```kotlin
data class Order(val id: String?, val customerName: String, val total: BigDecimal) {
    companion object {
        fun place(customerName: String, total: BigDecimal): Order {
            if (total <= BigDecimal.ZERO) throw ValidationException("Kwota zamówienia musi być większa od zera.")
            return Order(id = null, customerName = customerName, total = total)
        }
    }
}
```

## Application (Use Cases and Ports)

- **Inbound ports:** one interface per use case in `application/port/inbound/`, named `<Verb><Noun>UseCase`, taking and returning domain types or plain values.
- **Outbound ports:** one interface per outside need in `application/port/outbound/`, named after the need (`OrderRepository`, `ForecastProvider`), in domain types.
- **Service:** `<Feature>Service`, a stateless `@Service` implementing the feature's inbound ports: the use-case flow, calls to outbound ports, logging. Prefer single-document writes; multi-document transactions need a replica set.

```kotlin
interface CreateOrderUseCase {
    fun create(customerName: String, total: BigDecimal): Order
}

interface OrderRepository {
    fun save(order: Order): Order
    fun findById(id: String): Order?
}

@Service
class OrderService(private val orders: OrderRepository) : CreateOrderUseCase, GetOrderUseCase {
    override fun create(customerName: String, total: BigDecimal): Order {
        val order = orders.save(Order.place(customerName, total))
        logger.info("Created order id={}", order.id)
        return order
    }

    override fun get(id: String): Order =
        orders.findById(id) ?: run {
            logger.warn("Order not found id={}", id)
            throw NotFoundException("Nie znaleziono zamówienia.")
        }

    companion object {
        private val logger = logger()
    }
}
```

## Web Adapter (Controllers)

- **Routing:** `@ApiController("/orders")` serves `/api/1/orders`. Give only the resource path, never `/api/{version}`; a new version is `@ApiController("/orders", version = "2")`.
- **Ports only:** controllers inject inbound ports (`CreateOrderUseCase`), never the service class; they validate, map and delegate. Reference: `test/adapter/web/TestController.kt`.
- **DTOs:** `data class`es in `<feature>/adapter/web/Requests.kt` and `Responses.kt`, named `<Action><Resource>Request` / `<Resource>Response`, with the mapping next to them (`fun Order.toResponse() = OrderResponse(...)`). Never return domain objects or documents.
- **Validation:** Jakarta Bean Validation with the `@field:` target (`@field:NotBlank val name: String`) and `@Valid` on the controller parameter; custom messages in Polish. Business rules stay in the domain.
- **Errors:** `RestExceptionHandler` (`shared/web`) maps the `shared/error` exceptions; do not catch them in controllers or add another `@ControllerAdvice`.
- **Contract:** after changing a controller or DTO, run `./scripts/api-sync.sh` (the `api-contract` skill).

## Persistence Adapter (MongoDB)

```kotlin
@Document("orders")
data class OrderDocument(@Id val id: String? = null, @Indexed val customerName: String, val total: BigDecimal)

fun OrderDocument.toDomain() = Order(id, customerName, total)

fun Order.toDocument() = OrderDocument(id, customerName, total)

interface OrderMongoRepository : MongoRepository<OrderDocument, String>

@Component
class OrderPersistenceAdapter(private val mongo: OrderMongoRepository) : OrderRepository {
    override fun save(order: Order) = mongo.save(order.toDocument()).toDomain()

    override fun findById(id: String) = mongo.findByIdOrNull(id)?.toDomain()
}
```

- Leave `id` null on insert and MongoDB generates it; `@Indexed` works because auto-index creation is on.
- Derived query methods on the Spring Data interface; `MongoTemplate` only for queries a repository cannot express, inside the adapter.
- Optional fields are nullable types, required ones are not.

## Client Adapter (External APIs)

Call external HTTP APIs with `RestClient` from `spring-boot-starter-restclient` (add it with the first client). The client implements an outbound port and lives in `<feature>/adapter/client/`:

```kotlin
interface ForecastProvider {                      // application/port/outbound/
    fun forecast(city: String): Forecast
}

@ConfigurationProperties("clients.weather")
data class WeatherClientProperties(val baseUrl: String, val apiKey: String)

@Component
class WeatherClient(builder: RestClient.Builder, properties: WeatherClientProperties) : ForecastProvider {
    private val restClient = builder
        .baseUrl(properties.baseUrl)
        .defaultHeader("X-Api-Key", properties.apiKey)
        .build()

    override fun forecast(city: String): Forecast {
        logger.debug("GET weather /forecast city={}", city)
        val body = restClient.get().uri("/forecast?city={city}", city).retrieve().body<ForecastJson>()
        return Forecast(temperature = requireNotNull(body).temp)
    }

    companion object {
        private val logger = logger()
    }
}

private data class ForecastJson(val temp: Double)
```

```yaml
spring:
  http:
    clients:
      connect-timeout: 2s
      read-timeout: 5s
clients:
  weather:
    base-url: ${WEATHER_API_URL}
    api-key: ${WEATHER_API_KEY}
```

- The external JSON classes stay private to the client file; the port returns domain objects.
- Catch only the `RestClientResponseException` cases the feature expects and rethrow them as `shared/error` exceptions with a Polish message; let the rest reach `RestExceptionHandler`.

## Logging

- **Logger:** use the `logger()` extension from `shared/util/Extensions.kt` in a companion object, in services and adapters (the domain does not log):
  ```kotlin
  companion object {
      private val logger = logger()
  }
  ```
- **Messages:** parameterized (`logger.info("Created order id={}", id)`), in English, never secrets. Levels and what to log: `.agents/rules/backend.md`.

## Testing

Every feature needs both unit specs and integration specs (`.agents/rules/backend.md`).

- **Spock:** specifications in Groovy (`*Spec.groovy`); no Kotlin or JUnit tests. Use `given`/`when`/`then`/`expect` blocks and `where:` tables for data-driven cases.
- **Unit specs:** `src/test/groovy`, extend `spock.lang.Specification`, no Spring context. Test domain rules directly and services with their outbound ports mocked (`OrderRepository orders = Mock()`); reference: `test/application/GreetingServiceSpec.groovy`. Run with `./gradlew test`.
- **Architecture:** `ArchitectureSpec` (ArchUnit) checks the dependency rules in `./gradlew test`. Fix a violation in the code, never in the spec.
- **Integration specs:** `src/integrationTest/groovy`, extend `squad.nononotaa.backend.BaseSpec`. It starts the whole app on a random port against a shared MongoDB Testcontainer and exposes `RestTestClient client` for real HTTP calls (`client.get().uri('/api/1/...').exchange().expectStatus()...`). Inject beans, e.g. the Spring Data repository to check persisted documents, with `@Autowired` fields. Run with `./gradlew integrationTest` (Docker required).
- **No slices, no MockMvc:** do not use `@WebMvcTest`, `@DataMongoTest` or MockMvc; endpoints are tested only through `BaseSpec` over real HTTP.
- **External APIs:** never call the real service; in integration specs replace the outbound port with a Spock `@SpringBean` stub (`@SpringBean ForecastProvider forecastProvider = Stub()`) and cover its answers and failures.
- **Test-only controllers:** put them under `squad.nononotaa.testsupport` and `@Import` them where needed.
