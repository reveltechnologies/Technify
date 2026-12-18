# Technify

A multi-version Minecraft technology mod built on [Revel Lib](https://github.com/reveltechnologies/Revel-Lib).

## Multi-Version Architecture

Technify compiles a single universal Java 17 JAR against `com.reveltechnologies.revel_lib:common-api` and runs across multiple Minecraft versions and mod loaders without loader-specific source branches:

- **Entrypoint**: `TechnifyMod` implements `com.reveltechnologies.revel_lib.api.RevelLibMod` and is discovered by Revel Lib via Java `ServiceLoader` (`META-INF/services/com.reveltechnologies.revel_lib.api.RevelLibMod`).
- **Forge 1.20.1**: Declared via `META-INF/mods.toml` (`modLoader="lowcodefml"`) requiring `revel_lib`.
- **NeoForge 1.21.1**: Declared via `META-INF/neoforge.mods.toml` (`modLoader="lowcodefml"`) requiring `revel_lib`.

## Building

Gradle resolves `com.reveltechnologies.revel_lib:common-api` from GitHub Packages. Provide your GitHub credentials either via environment variables (`GITHUB_ACTOR` and `GITHUB_TOKEN`) or in `~/.gradle/gradle.properties`:

```properties
gpr.user=YOUR_GITHUB_USERNAME
gpr.key=YOUR_GITHUB_PAT_WITH_READ_PACKAGES
```

Then run:

```bash
./gradlew build
```

The universal mod JAR is output to `build/libs/`.
