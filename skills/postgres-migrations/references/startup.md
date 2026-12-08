# At start-up

Applies when wiring Flyway into service start-up. Flyway 13.12.2, Exposed 1.6.0, PostgreSQL 17; migrations own the schema, and a schema change is the table object plus the next migration file.

## At start-up

```kotlin
// In ResourceScope.dependencies(env: Env, dataSource: DataSource); see ktor-service-lifecycle.
val _ = Flyway.configure().dataSource(dataSource).load().migrate()
val database =
  install({ Database.connect(dataSource, databaseConfig = DatabaseConfig { defaultMaxAttempts = 1 }) }) { db, _ ->
    TransactionManager.closeAndUnregister(db)
  }
val persistence = Persistence(database)
```

Migrations run on the injected data source before `Database.connect` and before serving requests.
Production and tests use the same factory; tests supply the container-backed source.


