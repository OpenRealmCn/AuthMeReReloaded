# AuthMeReReloaded

Fork of the AuthMeReloaded Bukkit authentication plugin (HaHaWTH). Package root is `fr.xephi.authme`. Public API for other plugins is `fr.xephi.authme.api.v3`; keep those method signatures compatible with original AuthMe extensions.

Upstream AuthMeReloaded is GPL-3.0. Modifications in this fork are AGPL-3.0. Do not change existing password-hash output.

## Build

Java 17 bytecode (`maven.compiler.release` 17), Maven 3.8.8+. CI compiles with JDK 21.

```bash
mvn -B clean package
```

Server owners and CI use `target/AuthMe-<version>-Universal.jar`. `package` also writes an unshaded jar and `AuthMe-<version>-Lite.jar`. There is no `src/test` tree; do not invent a test run. CI loads the Universal jar on Paper 1.8.8, 1.12.2, 1.18.2, 1.20.4, and 1.21.1 (`.github/workflows/maven.yml`).

Spigot is `provided` at 1.21.1. Most libraries are downloaded at runtime from the `libraries:` list in `plugin.yml` (Libby), not shaded. Shading only relocates UniversalScheduler, Libby, and Caffeine under `fr.xephi.authme.libs`.

## Version strings are duplicated

A version bump has to touch all of these; they are already out of sync with each other:

- `pom.xml`: `<version>` and `<project.buildNumber>`
- `src/main/resources/plugin.yml`: the literal `version:` line (other plugin.yml fields are Maven-filtered)
- `AuthMe.java`: `pluginVersion` and `pluginBuildNumber` fallbacks

`src/main/resources` is Maven-filtered. `src/main/resources/messages/` is not. Do not put `${...}` into message files.

## Where to change things

| Change | Where |
|---|---|
| Config key | `public static final Property` on a `SettingsHolder` in `settings/properties/`. A new holder class must be listed in `AuthMeSettingsRetriever.buildConfigurationData()`. `config.yml` is generated at runtime. |
| Player-facing text | `MessageKey` plus the same key in `messages/messages_en.yml`. Add the key to other locales only when a translation is supplied. `docs/translations.md` is generated; do not edit it. |
| Command | `CommandInitializer` via `CommandDescription.builder()`, an `ExecutableCommand` (player-only commands extend `PlayerCommand`), and a permission in `permission/`. A new top-level label also needs a `commands:` entry in `plugin.yml`. |
| Login, register, password, email, join, quit | Entry point is `process/Management`, which runs the matching `Asynchronous*` class through `BukkitService.runTaskOptionallyAsync`. |
| Password algorithm | `EncryptionMethod` implementation registered on `HashAlgorithm`. Leave deprecated algorithms in place. |
| Database | `DataSource` plus `MySQL`, `MariaDB`, `PostgreSqlDataSource`, `SQLite`, and `H2`. Schema changes go through `MySqlMigrater` / `SqLiteMigrater` and the column definitions in `datasource/columnshandler`. |

Services are constructed by `ch.jalu.injector` (`InjectorBuilder.addDefaultHandlers("fr.xephi.authme")`). Use `javax.inject.Inject` and a package-private constructor. `AuthMe.initialize()` registers Bukkit types and the `Settings` / `DataSource` providers.

## Server compatibility

`plugin.yml` sets `folia-supported: true` and `api-version: 1.13`, and startup refuses anything older than Spigot 1.8. New code must keep working on Folia and on the old versions CI still loads.

- Schedule with `BukkitService` or `AuthMe.getScheduler()` (UniversalScheduler). Use the entity or location overloads when the task touches a player or a block. Do not call `Bukkit.getScheduler()` from new code.
- An async process must not touch the Bukkit API. Return to the server thread with `BukkitService.scheduleSyncTaskFromOptionallyAsyncTask`.
- Events that do not exist on 1.8 stay in a versioned listener (`PlayerListener19`, `PlayerListener19Spigot`, `PlayerListenerHigherThan18`, `PlayerListener111`). `AuthMe.registerEventListeners` registers those only after `Utils.isClassLoaded` succeeds. Do not add 1.9+ event types to `PlayerListener`.

## Style

`.checkstyle.xml` is the style source (warnings, max line 120):

- No star imports. Braces on every `if` / `for` / `while`. One statement per line.
- Names: `lowerCamelCase` members and locals, packages `^[a-z]+(\.[a-z][a-z0-9]*)*$`.
- Utility classes get a private constructor. One top-level type per file.
- `TODO` comments need an issue number (`TODO #123:`). `FIXME` is not allowed.
