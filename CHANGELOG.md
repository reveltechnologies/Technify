# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [1.0.0.1] - 2026-12-19

### Added
- **Energy System** (`com.reveltechnologies.technify.api.energy`): `EnergyStorage` sided capability (`technify:energy`) and `EnergyNetwork` for discovering connected wires (including 1-block vertical climbs), transferring energy between adjacent providers/consumers, and equalizing energy across the network.
- **Lapis Wire** (`technify:lapis_wire`): Redstone-style surface wire placed with `minecraft:lapis_lazuli` (`LapisWireBlock`, `LapisWireBlockEntity`), featuring dynamic blue tinting (dark lapis blue to glowing light blue) and dynamic light emission (`0..15`) based on network energy.
- **Solar Panel** (`technify:solar_panel`): Energy generator block (`SolarPanelBlock`, `SolarPanelBlockEntity`) that generates energy into adjacent networks during sunny daytime with sky access and dynamically tilts its upper panel between `-12.5°` and `+12.5°` based on time of day.
- **Assets & Loot Tables**: Multipart blockstate and grayscale-inherited `lapis_wire_*` models, split `solar_panel_base`/`solar_panel_top` models + `solar_panel.png` texture, `en_us.json` translations, and `1.20.1`/`1.21.1` loot tables.

### Changed
- Updated `revel_lib_version` to `1.0.0.4` in `gradle.properties`.

## [1.0.0] - 2026-12-18

### Added
- Multi-version mod template powered by Revel Lib `common-api` (`1.0.0.2`), building a single universal Java 17 JAR for Forge 1.20.1 and NeoForge 1.21.1.
- Gradle build configuration (`build.gradle`, `settings.gradle`, `gradle.properties`) and Gradle 8.8 wrapper.
- Core mod entrypoint `TechnifyMod` (`RevelLibMod` via `ServiceLoader`) and `ModItems` registry with an example `technify:wrench` item.
- Multi-loader metadata (`META-INF/mods.toml`, `META-INF/neoforge.mods.toml`, `pack.mcmeta`) and starter assets (`en_us.json`, `wrench.json`).
- GitHub Actions build workflow (`.github/workflows/build.yml`) and `update.json`.