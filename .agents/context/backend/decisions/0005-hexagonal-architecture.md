# ADR-0005: Hexagonal Architecture, Feature-First

**Status:** Accepted (supersedes ADR-0003)

**Context:**
The layer packages of ADR-0003 (`controller/`, `service/`, `model/`, ...) spread one feature over many folders, so parallel work during the hackathon collides in the same packages, and nothing stops business logic from depending on Spring, MongoDB or web types.

**Decision:**
Ports and adapters (hexagonal architecture), packaged feature-first under `squad.nononotaa.backend`:

```
<feature>/
├── domain/                    plain Kotlin: entities, value objects, business rules
├── application/
│   ├── port/inbound/          one interface per use case: <Verb><Noun>UseCase
│   ├── port/outbound/         what the use cases need from outside: <Noun>Repository, <Noun>Provider
│   └── <Feature>Service.kt    @Service implementing the inbound ports, calling the outbound ports
└── adapter/
    ├── web/                   @ApiController, Requests.kt, Responses.kt, DTO <-> domain mapping
    ├── persistence/           <Noun>Document, <Noun>MongoRepository, <Noun>PersistenceAdapter
    └── client/                RestClient adapters implementing outbound ports
shared/
├── config/                    WebConfig
├── error/                     BadRequest/NotFound/Conflict/ValidationException (framework-free)
├── web/                       @ApiController, ErrorResponse, RestExceptionHandler
└── util/                      logger()
```

Dependencies point inward:
- `domain` depends only on itself and `shared/error`: no Spring, Jackson, Jakarta, MongoDB or SLF4J.
- `application` depends on the domain, its ports, `shared/error` and `shared/util`; `@Service` is its only Spring type. No adapters, web, persistence or JSON types.
- Adapters use the application only through its ports, never the service class, and never depend on each other.
- `shared/` depends on no feature. Features use each other only through inbound ports, without cycles.

Both port kinds are interfaces: controllers depend on inbound ports, adapters implement outbound ports. Domain classes carry no persistence annotations; the persistence adapter has its own `@Document` classes and maps them (ADR-0002). The port packages are `inbound`/`outbound` because `in` is a Kotlin keyword.

`ArchitectureSpec` (ArchUnit, part of `./gradlew test`) enforces these rules.

**Consequences:**
- **Positive:** One feature lives in one folder; domain and use cases are unit-tested without Spring or MongoDB; storage and external APIs can change behind their ports; the dependency rules fail the build instead of relying on review
- **Negative:** More files per feature (ports, service, document class and mapping); simple CRUD carries mapping boilerplate
- **Mitigation:** One inbound port per use case and one mapping pair per document, no further layers; `test/` is the reference slice
