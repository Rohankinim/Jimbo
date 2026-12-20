# JIMBO architecture

Phase 1 establishes the local-data spine. UI features are layered on top in later phases.

```
app/            Application + Activity + navigation shell
core/database/  Room entities, DAOs, database, migrations
data/local/     Entity <-> domain mappers
data/importer/  Versioned plan JSON DTOs, validation, preview, sample fixture
data/repository/ JimboRepository interface + DefaultJimboRepository
domain/model/   UI-independent domain types and enums
di/             AppContainer (manual DI, decision D-005)
feature/        Compose screens (Phase 0 shells, real content later)
worker/         Reserved for genuine scheduled work
```

## Data flow
- Composables render state and emit events (Phase 2+).
- ViewModels (Phase 2+) hold `UiState` and call use cases/repositories.
- `JimboRepository` is the only gateway to persistence. It exposes `Flow` for reads and `suspend` functions for writes.
- DAOs perform SQL; multi-table writes are `@Transaction`.
- Business rules (streaks, PRs, validation) belong in `domain/`, never in Composables.

## Build
Room schemas are exported to `app/schemas/` via KSP. Database version and migrations live in
`core/database/Migrations.kt`; destructive migration is never enabled.
