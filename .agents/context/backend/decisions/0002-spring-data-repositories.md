# ADR-0002: Spring Data Repositories

**Status:** Accepted (updated for ADR-0005)

**Context:**
Need a consistent pattern for repositories that provides CRUD operations and query capabilities, while the domain stays free of persistence types (ADR-0005).

**Decision:**
Persistence is an outbound adapter in `<feature>/adapter/persistence/`:
- `<Noun>Document`: a `@Document` data class for the collection, with `toDomain()` / `toDocument()` mapping functions next to it.
- `<Noun>MongoRepository`: an interface extending `MongoRepository<<Noun>Document, String>`, with derived query methods for lookups.
- `<Noun>PersistenceAdapter`: a `@Component` implementing the feature's outbound port (`<Noun>Repository` in `application/port/outbound/`) in domain types.

Domain classes carry no persistence annotations, and documents never leave the adapter. `spring.data.mongodb.auto-index-creation` is enabled so `@Indexed` takes effect.

**Consequences:**
- **Positive:** No query boilerplate, type-safe CRUD, derived queries, declarative indexes; the domain and use cases do not know about MongoDB
- **Negative:** One document class and mapping per entity; index creation runs on startup, which suits a hackathon but should be managed explicitly for large production collections
- **Errors:** A unique index violation raises `DuplicateKeyException`, which `RestExceptionHandler` maps to 409
