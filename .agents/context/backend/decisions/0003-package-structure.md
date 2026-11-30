# ADR-0003: Package Structure

**Status:** Superseded by ADR-0005 (hexagonal, feature-first)

**Context:**
Need clear organization for Kotlin code following Spring Boot best practices.

**Decision:**
Organize by layer under `squad.nononotaa.backend`:
- `client/` - Clients for external HTTP APIs (`RestClient`), one per service
- `config/` - Configuration classes
- `controller/` - REST controllers
- `dto/` - Data transfer objects: all request DTOs in `dto/Requests.kt`, all response DTOs in `dto/Responses.kt`
- `exception/` - Custom exceptions and error handling
- `model/` - Domain models
- `repository/` - Repository implementations
- `service/` - Business logic services
- `util/` - Utility classes

**Consequences:**
- **Positive:** Clear separation of concerns, follows Spring Boot conventions, easy to navigate
- **Negative:** None significant
