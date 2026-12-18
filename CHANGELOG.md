# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [1.0.0] - 2026-12-18

### Added
- Multi-version mod template powered by Revel Lib `common-api` (`1.0.0.2`), building a single universal Java 17 JAR for Forge 1.20.1 and NeoForge 1.21.1.
- Gradle build configuration (`build.gradle`, `settings.gradle`, `gradle.properties`) and Gradle 8.8 wrapper.
- Core mod entrypoint `TechnifyMod` (`RevelLibMod` via `ServiceLoader`) and `ModItems` registry with an example `technify:wrench` item.
- Multi-loader metadata (`META-INF/mods.toml`, `META-INF/neoforge.mods.toml`, `pack.mcmeta`) and starter assets (`en_us.json`, `wrench.json`).
- GitHub Actions build workflow (`.github/workflows/build.yml`) and `update.json`.