# Notes

## Running locally

```bash
docker compose up db -d

export JAVA_HOME="/opt/homebrew/opt/openjdk@21"
export DATABASE_HOST=localhost
export DATABASE_PORT=5434
export DATABASE_USERNAME=vapor_username
export DATABASE_PASSWORD=vapor_password
export DATABASE_NAME=vapor_database

./gradlew run
```

Migrations (Flyway) run automatically on startup — there's no separate `migrate` step.

## Gotchas hit while building this

- **JDK 25 (Android Studio's bundled JBR) can't run Gradle 8.13.** Its embedded Kotlin
  compiler fails to parse the JDK's own version string (`java.lang.IllegalArgumentException: 25.0.2`
  in `JavaVersion.parse`) — a real incompatibility, not a project bug. Fixed by installing
  OpenJDK 21 via Homebrew and pinning it for this project only, via `org.gradle.java.home`
  in `gradle.properties`. Doesn't touch Android Studio's own JDK/config.

- **`@Serializable` needs the compiler plugin, not just the runtime dependency.** Adding
  `io.ktor:ktor-serialization-kotlinx-json` alone isn't enough — without
  `kotlin("plugin.serialization")` in the `plugins {}` block of `build.gradle.kts`, the
  annotation is inert and you get a runtime `SerializationException: Serializer for class
  'X' is not found` the first time a request body is decoded.

- **Exposed's `deleteWhere` doesn't give you `eq` for free.** Unlike `.select().where { ... }`,
  where the lambda receiver is `SqlExpressionBuilder` (so `Column eq value` just works),
  `deleteWhere`'s lambda type is `Table.(ISqlExpressionBuilder) -> Op<Boolean>` — the table
  is the implicit receiver, and `ISqlExpressionBuilder` (which is what actually defines `eq`)
  arrives as an explicit parameter instead. See `AuthRoutes.kt`'s logout handler for the
  `eb.run { ... }` workaround that brings it into scope.
