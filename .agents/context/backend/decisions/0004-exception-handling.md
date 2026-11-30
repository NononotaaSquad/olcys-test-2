# ADR-0004: Exception Handling

**Status:** Accepted

**Context:**
Need consistent error responses across REST API endpoints.

**Decision:**
The domain and application signal failures with framework-free exceptions from `shared/error`; the web side maps them in `@RestControllerAdvice` `RestExceptionHandler` (`shared/web`), globally:
- `BadRequestException` → 400 BAD_REQUEST
- `NotFoundException` → 404 NOT_FOUND
- `ConflictException` → 409 CONFLICT
- `ValidationException` → 422 UNPROCESSABLE_CONTENT
- `DuplicateKeyException` → 409 with a fixed Polish message (logged at WARN without the duplicated value)
- `@Valid` failures (body and method parameters) and missing/mistyped JSON fields → 400 "Popraw błędy w formularzu." with `errors: [{ field, message }]`; default constraint texts are Polish in `ValidationMessages.properties`, and `spring.web.locale: pl` (fixed) keeps any remaining Hibernate Validator defaults Polish
- Spring MVC errors (unknown route, wrong method, malformed body, invalid API version) → their standard status with a fixed Polish message, via `ResponseEntityExceptionHandler`
- `Exception` → 500 INTERNAL_SERVER_ERROR, logged server-side with a generic message to the client

**Consequences:**
- **Positive:** Consistent error responses, centralized error handling, clean controller code
- **Negative:** None significant
- **Location:** exceptions in `squad.nononotaa.backend.shared.error`, `RestExceptionHandler` and `ErrorResponse` in `squad.nononotaa.backend.shared.web`
