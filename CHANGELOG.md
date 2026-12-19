# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [1.0.0.4] - 2026-12-19

### Added
- **Energy Switch** (`technify:energy_switch`): Blackish repeater-style directional energy switch and redstone circuit toggle (`EnergySwitchBlock`, `EnergySwitchBlockEntity`) with unified `assets/technify/blocks/energy_switch.json` and 32×32 `energy_switch.png` texture.
  - Connects Lapis Wire exclusively on its Back (input) and Front (output) sides (South/North when facing North) and Redstone on its Left/Right sides (West/East when facing North).
  - Transmits energy from Back to Front by default with dynamic dark-blue to glowing light-blue energy channel/torches and dynamic light emission (`0..15`).
  - Side indicator triangles stay dark red when unpowered and turn bright glowing red when powered by redstone on that side; powering either side locks transfer, engages the lock bar, and isolates the front and back Lapis networks into two separate energy systems.
- **Electric Furnace** (`technify:electric_furnace`): Modern technological furnace (`ElectricFurnaceBlock`, `ElectricFurnaceBlockEntity`, `ElectricFurnaceScreen`) consuming `20 E/t` from the connected energy system to smelt standard recipes ~1.43× faster than a vanilla furnace (140 ticks vs 200 ticks), with only Input and Output slots (no fuel slot).
  - Dynamically changes texture and emitted light level across 4 states: `offline` (light `0`), `low_power` (warning amber-red LED & dim coils, light `3`), `standby` (powered & ready cyan LED, light `4`), and `working` (glowing plasma-cyan/orange induction core, light `13`).
- **Energy Lamp** (`technify:energy_lamp`): Redstone-Lamp-inspired light block (`EnergyLampBlock`, `EnergyLampBlockEntity`) using Revel Lib's zero-JSON `BlockModelSpec.cubeAll(...).withStateTexture(...)` shortcut (no `energy_lamp.json` needed) with `energy_lamp_off.png` and animated `energy_lamp_on.png`/`.mcmeta` (seamless outward-flowing radial energy wave from center to sides); consumes `1 E/t` from a connected energy system to emit light level `15`.
- **Diagnostic Scanner** (`technify:diagnostic_scanner`): Compact angled handheld scanner (`ModItems`, `DiagnosticScannerHud`, `ModSounds`) usable in either hand with an animated sweeping cyan laser slit and tiny waveform screen (`diagnostic_scanner.png`/`.mcmeta`) and an unpowered off texture (`diagnostic_scanner_off.png`) when its battery is empty. Looking at any system block renders a minimal HUD overlay with energy levels, progress, status, and throughput, highlights connected cables and machines through walls with thin colored wireframes, plays a subtle hum (`scanner_hum`) while scanning complex machines, and emits a soft high-tech warning ping (`scanner_alert`) when locking onto a block in a warning/error state.
- **Energy Charger & Item Batteries** (`technify:charger`, `ItemBattery`): Extensible rechargeable item battery system (starting with the Diagnostic Scanner: `10,000 E` capacity, `100 E/t` max charge rate) and charging dock block (`ChargerBlock`, `ChargerBlockEntity`) with upgraded brushed-gunmetal `charger_off.png` / `charger_on.png` textures and unified `charger.json`. Right-click to dock or retrieve rechargeable items inside the top charging prongs; displays the live docked item model and a glowing front battery % bar (red → cyan → green), requires energy to operate, and updates `DiagnosticScannerHud` with battery % readout, empty-battery warning, and charger inspection.
- **Visor** (`technify:visor`): Wearable holographic wrap-around headwear visor (`WearableSettings.head(...)`, `0` defense, optional Curios `head` slot support via `accessorySlot("head")` using Revel Lib's auto-generated dual-version Curios tags — no manual tag JSON files required, `20,000 E` rechargeable battery via `ItemBattery` & Energy Charger) with animated blue→cyan→aqua item icon (`visor.png`/`.mcmeta`), depleted off texture (`visor_off.png`), and animated 8-frame translucent emissive Minecraft helmet armor layer (`visor_armor.png`/`.mcmeta`, `.animated(8, 4)`) with depleted state (`visor_armor_off.png`). Wearing it enables hands-free machine diagnostics and through-wall cable tracing in `DiagnosticScannerHud`.
- **Lightning Collector** (`technify:lightning_collector` & `technify:collector_rod`): High-voltage storm energy collector (`LightningCollectorBlock`, `CollectorRodBlock`, `LightningCollectorBlockEntity`) with progressive 5-stage charge meter side textures (`lightning_collector_side_0..4.png`, stage 4 animated electric arcs via `.mcmeta`), dynamic light emission (`0..15`), and a retextured lightning rod (`collector_rod.json` / `collector_rod.png` / `collector_rod_powered.png`).
  - On versions with `minecraft:lightning_rod`, requires a player-placed copper lightning rod on top (automatically retextured to `collector_rod` and restored to vanilla `lightning_rod` when the collector is broken; breaking the rod directly drops `minecraft:lightning_rod`).
  - On older versions without `minecraft:lightning_rod`, automatically spawns its built-in rod on placement and removes it when broken without dropping a rod.
  - Captures `+50,000 E` per lightning strike (up to `100,000 E` capacity), discharges slowly (`80 E/t` max) to connected systems, passively decays (`10 E/t`) even when unused, and reports live charge, output, decay, and rod/sky status in `DiagnosticScannerHud` (including when looking at the mounted rod).
- **Hologram Armor Stand** (`technify:hologram_armor_stand`): Block-based armor stand (`HologramArmorStandBlock`, `HologramArmorStandBlockEntity`) with a gunmetal emitter pedestal (`Base`) and an animated translucent glowing cyan hologram figure (`Hologram`) from `hologram_armor_stand.json` (`hologram_armor_stand_off.png` / 8-frame `hologram_armor_stand_on.png` + `.mcmeta`). Consumes `2 E/t` from a connected energy system; right-click to equip, swap, or remove armor. When power is lost, the pedestal remains while the hologram and all armor vanish without dropping and cannot be seen, taken, or replaced until power returns. Integrated into `DiagnosticScannerHud` with live status and hidden-armor warnings.
- **Laser Pointer** (`technify:laser_pointer` + 15 vanilla color variants + `technify:holographic_laser_pointer`): Rechargeable handheld team pointing tools (`LaserPointerItem`, `12,000 E` capacity, `100 E/t` max charge rate, consumes `1 E/t` while active). Right-click in either hand to toggle on/off with a crisp click sound and animated glowing tip texture. Includes shapeless crafting recipes (declared via Revel Lib `RecipeSpec` and `ItemSettings.Builder.addTag(...)` with zero duplicated 1.20.1/1.21.1 JSON files) combining any Laser Pointer (`#technify:laser_pointers`) with any stained glass pane (recolors the beam), plain `minecraft:glass_pane` (resets it back to the default cyan `technify:laser_pointer`), or `technify:holographic_glass_pane` to craft the **Holographic Laser Pointer**, which projects a non-destructive translucent ghost hologram of the block in the player's other hand for all nearby players to see without replacing or deleting colliding blocks.
- **Tech Pad** (`technify:tech_pad`): Sleek rounded gunmetal handheld tablet (`15,000 E` rechargeable battery via `ItemBattery` & Energy Charger, `120 E/t` max charge rate) with an idle-animated cyan dashboard screen (`tech_pad.png`/`.mcmeta`, 8 frames) and unpowered dark glass screen texture (`tech_pad_off.png`) when depleted. Right-clicking supported blocks opens the tablet-styled **Tech Pad Variant UI** (`TechPadScreen`, `textures/gui/tech_pad_ui.png`) with a scaled block icon preview, left/right variant arrows, and a Confirm button with particle & sound effects.
- **Fuel Generator** (`technify:fuel_generator`): Interchangeable generator variant of the Electric Furnace (`FuelGeneratorBlock`, `FuelGeneratorBlockEntity`, `FuelGeneratorScreen`, `BlockVariants`). Features a single fuel input slot that dynamically burns furnace fuels (coal, charcoal, lava buckets, wood, etc.) to generate `+35 E/t` (`16,000 E` buffer), animated idle and burning textures (`fuel_generator_idle.png` / `fuel_generator_burning.png` + `.mcmeta`), flame/smoke particles, furnace crackle sounds, and drops itself on break. Both variants appear in the creative tab and can be switched via the Tech Pad.
- **Energy Cog** (`technify:energy_cog`): Gunmetal and cyan Create-style cogwheel block (`EnergyCogBlock`, `EnergyCogBlockEntity`) with `energy_cog.json` (`Base` stator + rotating `Cog` group) and `energy_cog_off.png` / `energy_cog_on.png` textures. Consumes `16 E/t` to spin at `32 RPM` and output `512 SU` via Revel Lib's optional `KineticOutput` capability; sneak-right-click with an empty hand to reverse direction.
- **Fabric Loader Metadata** (`fabric.mod.json`): Added Fabric mod metadata with Gradle resource expansion and automatic dual-loader Curios + Fabric Trinkets accessory tag compatibility via Revel Lib.
- **Holographic Glass & Pane** (`technify:holographic_glass`, `technify:holographic_glass_pane`): Translucent softly glowing (`light=4`) glass blocks and panes using Revel Lib's zero-JSON `cubeAll` and `paneModel` shortcuts with animated 8-frame cyan scanline and micro-grid textures (`holographic_glass.png`, `holographic_glass_pane_top.png` + `.mcmeta`).
- **Energy Router** (`technify:energy_router`): Single configurable directional energy router block (`EnergyRouterBlock`, `EnergyRouterBlockEntity`, `EnergyRouterScreen`) with `energy_router.json` and blackish repeater-style `energy_router.png`. Always accepts Lapis Wire input from its Back side; by default routes energy to Front (`OUT_FRONT=true`, `OUT_LEFT=false`, `OUT_RIGHT=false`). Right-clicking with a charged Tech Pad opens a top-down preview UI with green/red toggle buttons for Front, Left, and Right that update the live top-view diagram and only apply to the world upon clicking Confirm. Disabled sides disconnect from Lapis Wire and isolate adjacent networks completely (all red = dead end).
- Added Energy Switch, Energy Router, Energy Cog, Hologram Armor Stand, Lightning Collector, Energy Charger, Electric Furnace, Energy Lamp, Diagnostic Scanner, Visor, and Tech Pad to the Technify creative tab (`ModCreativeTabs`) and `en_us.json`.

### Changed
- **System Monitor**: Upgraded the entire monitor casing texture from pure black to brushed dark gunmetal steel with beveled edges, cooling vents, and a rear power port, with an animated idle screen and pulsing side LEDs (`monitor_on.png` / `.mcmeta`, light `7`) when powered and a dark standby screen with a gently blinking red LED (`monitor_off.png` / `.mcmeta`, light `0`) when unpowered; removed the old unused `monitor.png`, added an `ONLINE` / `OFFLINE - NO ENERGY` status label to `MonitorScreen`, and added redstone comparator output (`0..15`) proportional to the percentage of system energy flow being used (`0` when there is no energy or no usage).
- **Solar Panel**: Upgraded `solar_panel.png` with deep-blue monocrystalline photovoltaic cells, silver busbars, glass reflection highlights, dark titanium frame, brushed gunmetal underside/base with corner bolts, and glowing lapis energy output ports; added `solar_panel_closed.png` and an `active` state so when not generating energy (night, rain, or blocked sky) the cells close under dark protective shutters, energy accents turn dark, and tilt smoothly resets to `0°`.
- Updated `EnergyNetwork` and `LapisWireBlock` for directional Back/Front switch bridging, redstone-locked system isolation, and connecting Lapis Wire to vanilla Lapis Lazuli Blocks (`minecraft:lapis_block`), which explode like TNT (`power 4.0`) if the connected system's total energy exceeds `100,000 E`.
- Updated `revel_lib_version` to `1.0.0.6` in `gradle.properties`.
- **Unified Asset Folders**: Migrated all block and item assets from `assets/technify/revel/` to vanilla-like `assets/technify/blocks/` and `assets/technify/items/`.
- **Texture Detail Pass**: Upgraded `lightning_collector_*`, `collector_rod*`, `energy_cog_*`, `energy_router`, `fuel_generator_*`, `hologram_armor_stand_*`, and `holographic_glass*` with organic brushed-metal grain, 3D bevels, corner rivets, ambient occlusion, louvered cooling vents, glass specular highlights, and layered glow gradients matching the earlier machine textures.

### Removed
- Removed the placeholder **Wrench** item (`technify:wrench`) from `ModItems`, `ModCreativeTabs`, `EnergyCogBlock`, and `en_us.json`.

## [1.0.0.3] - 2026-12-19

### Changed
- **Unified Single-Folder Assets**: Migrated `SolarPanelBlock`, `MonitorBlock`, `LapisWireBlock`, and `ModItems` to Revel Lib `1.0.0.5`'s `BlockbenchModelSpec`, `BlockModelSpec.surfaceWire()`, `ItemModelSpec.unifiedGenerated(...)`, and declarative `BlockLootSpec` drops (`dropsSelf()` / `dropsItem(...)`).
- Consolidated all block models and PNG textures into a single `assets/technify/revel/` folder (`solar_panel.json`, `solar_panel.png`, `monitor.json`, `monitor.png`) and removed all 23 duplicated/boilerplate blockstate, split model, item model, texture, and `1.20.1`/`1.21.1` loot-table files.
- Updated `revel_lib_version` to `1.0.0.5` in `gradle.properties`.

## [1.0.0.2] - 2026-12-19

### Added
- **System Monitor** (`technify:monitor`): System telemetry block (`MonitorBlock`, `MonitorBlockEntity`, `MonitorScreen`) using the `monitor.json` model and `monitor.png` texture; connects to Technify energy systems (or forms its own standalone 1-node system when placed individually) and opens a live UI showing energy, capacity, fill percentage, generation, usage, net flow, and node counts.
- **Technify Creative Tab** (`technify:main`): Custom creative mode tab (`ModCreativeTabs`) using the System Monitor as its icon and containing all Technify blocks and items (`monitor`, `solar_panel`, `wrench`).
- **System Telemetry** (`EnergyNetwork.inspectSystem`, `EnergyStorage.getGenerationPerTick`/`getUsagePerTick`): Unified graph traversal across wires, generators, consumers, and monitors.
- **Maven Publishing**: Configured `maven-publish` and `withSourcesJar()` in `build.gradle` (`com.reveltechnologies:technify`) for GitHub Packages.
- **Manual Release & Package Workflows**: Added `build-and-release.yml` (manual JAR build and release asset upload/replace) and `publish-package.yml` (manual GitHub Packages publish).

### Changed
- Updated GitHub Actions in `build.yml` and `codeql.yml` (`actions/checkout@v7`, `actions/setup-java@v6`, `gradle/actions/setup-gradle@v6`, `actions/upload-artifact@v7`).

### Fixed
- Updated `release-from-changelog.yml` version regex to support 4-part version numbers (e.g. `1.0.0.1`, `1.0.0.2`).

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