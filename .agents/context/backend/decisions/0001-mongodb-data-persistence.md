# ADR-0001: MongoDB Data Persistence

**Status:** Accepted

**Context:**
Application data must survive restarts while keeping a flexible schema that suits rapid hackathon development.

**Decision:**
Use MongoDB as the only database, accessed through Spring Data MongoDB. No JPA or SQL. The connection comes from `spring.mongodb.uri`, which reads the required `MONGODB_URI` environment variable (no default: the app fails to start without it). The root `docker-compose.yaml` runs MongoDB, the backend (profile `local`) and the frontend locally.

**Consequences:**
- **Positive:** Data persists across restarts, schema can evolve without migrations, minimal repository code
- **Negative:** The backend needs a running MongoDB instance; multi-document transactions require a replica set
- **Mitigation:** One `docker compose` command starts MongoDB locally; prefer single-document writes
