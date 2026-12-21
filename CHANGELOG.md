# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [1.0.0.8] - 2026-12-21

### Added
- Added `minecraft:lapis_lazuli` to Technify's creative tab (`ModCreativeTabs`).
- **Hologram Stand Upper Block** (`technify:hologram_stand_top`, `HologramArmorStandBlock`, `HologramArmorStandBlockEntity`, `ModBlocks`, `DiagnosticScannerHud`): Invisible non-colliding upper companion block so all three hologram stand variants occupy a full 2-block height, prevent placing blocks into the upper half, forward right-click interaction (armor & Tech Pad) and breaking to the base stand, drop equipped armor on break, and display Diagnostic Scanner / Visor HUD info when looking at the upper half.

### Changed
- **Zero-Storage Energy Network** (`EnergyNetwork`, `LapisWireBlockEntity`, generators, machines, relays):
  - Only **Energy Cube** and **Lightning Collector** now store energy (`CAPACITY > 0`).
  - **Lapis Wires**, **Energy Switches**, **Energy Routers**, **Energy Crossovers**, all generators (**Solar Panel**, **Fuel Generator**, **Thermal Generator**, **Kinetic Cog**), and all consumers (**Electric Furnace**, **Charger**, **Energy Cog**, **Energy Lamp**, **Hologram Armor Stand**, **Tesla Coil**) now operate purely on live per-tick transfer with zero internal energy storage.
  - Removed leftover buffer/storage bars and `0 / 0 E` readouts from `DiagnosticScannerHud` and `MonitorScreen` for zero-storage machines and networks (retaining storage readouts only for **Energy Cube** and **Lightning Collector**).
- **Energy Cube Multiblock Connectivity** (`EnergyNetwork`, `EnergyCubeBlockEntity`):
  - Contacting Energy Cubes (top, bottom, and all 4 sides) now connect directly as a shared network, transfer energy to adjacent cubes/machines, equalize stored levels per tick, and sync energy updates to client HUDs.
- **Lapis Wire Connections** (`LapisWireBlock`):
  - Replaced the broad `technify` namespace check with an explicit allow-list so Lapis Wire only connects to actual energy-system blocks and `minecraft:lapis_block` (no longer attaches to titanium ores/blocks, holographic glass, or non-energy blocks).
- **System Monitor Live UI** (`MonitorBlockEntity`, `MonitorScreen`):
  - Synced live network telemetry (`generation`, `usage`, node/wire/device counts, online status) from the server every 5 ticks so the UI auto-updates without a manual Refresh button.
  - Redesigned `MonitorScreen` to a compact vanilla-style panel with live flow/node readouts and removed the Refresh button and `Stored:` readout.
- **HUD Refinements** (`DiagnosticScannerHud`):
  - **Lapis Wire**: shows only live `Flow: +/-X E/t` (removed `Stored` and `Connected`).
  - **Electric Furnace**: removed smelting progress bar from the HUD.
  - **Solar Panel**: shows `Sky: Blocked / Weather` only when blocked during daytime (hidden while generating).
  - **System Monitor**: removed `Stored` readout from the HUD.
  - **Energy Cube**: removed `Comparator: X / 15` readout from the HUD.
- **3D Worn Visor Model & Texture Fixes** (`visor_armor.png`, `visor_armor_off.png`, `energy_router.json`, `EnergyRouterBlock`, `charger.json`, `ChargerBlock`):
  - Populated unused `y = 16..27` UV swatches on `visor_armor.png` (all 8 frames) and `visor_armor_off.png` for Revel Lib's sleek solid 3D worn visor model while keeping the inventory icons untouched.
  - Added `"tintindex": 0` and block/item tint providers to **Energy Router** and **Charger** so untinted white faces no longer appear in inventory or when placed.
- **Electric Furnace** (`ElectricFurnaceBlockEntity`, `ElectricFurnaceScreen`, `DiagnosticScannerHud`):
  - Removed internal energy storage (`CAPACITY = 0 E`) so it requires an active connected energy system (`20 E/t` while smelting).
  - Added `writeSyncData` / `readSyncData` for real-time smelting progress syncing to the client screen.
  - Removed the energy bar, buffer readout, and smelting `%` hover tooltip; redesigned the UI to match vanilla Minecraft's furnace layout (showing a muted `No Power` / `Low Power` label only when unpowered).
- **Fuel Generator** (`FuelGeneratorScreen`):
  - Removed the dark-blue panel and status banner for a clean vanilla-style layout with the flame icon above the fuel slot and a recessed vertical energy bar.
- **Tool Battery Drain** (`ModItems`, `BlockVariants`):
  - Added active battery consumption for **Diagnostic Scanner** (`1 E/t` when held), **Visor** (`1 E/t` when worn), and **Tech Pad** (`25 E` per screen open).

### Fixed
- **Hologram Armor Stand Visuals** (`HologramArmorStandBlockEntity`, `hologram_armor_stand.json`):
  - Aligned armor rendering transform (`y = 0.375 + bob`, `scale = 0.8f`) with the `0.75x` hologram figure dimensions.
  - Redesigned `hologram_armor_stand.json` to match vanilla `ArmorStandModel` proportions at `0.75x` scale with open torso/leg gaps and shoulders capped at `y = 24` so they no longer poke above worn chestplates.
- **`runclient` Gradle Task** (`gradle/revel-runclient.gradle`):
  - Coerced `ProcessBuilder` command arguments from Groovy `GString` to `String` (fixing `ArrayStoreException`).
  - Placed the Windows launcher harness in an ASCII-safe directory when the project path contains non-ASCII characters (fixing NeoFormRuntime `InvalidPathException`).
  - Streamed child process output directly to the console and failed the task on non-zero exit codes.

## [1.0.0.7] - 2026-12-20

### Changed
- Updated dependency to **Revel Lib `1.0.1.0`**.
- Upgraded `titanium_ore` and `deepslate_titanium_ore` in `ModBlocks` to use `BlockSettings.Builder.dropsOre(...)` for automatic Silk Touch and Fortune loot tables.
- Replaced duplicated `copyTag(...)` helpers in `ItemBattery` and `LaserPointerItem` with `DataTag.copy()`.

## [1.0.0.6] - 2026-12-20

### Changed
- Updated dependency to **Revel Lib `1.0.0.8`** and migrated all Technify call sites to the generalized, mod-agnostic APIs:
  - `ItemBattery`, `ModItems`, and `LaserPointerItem` now use `ItemResourceSpec`, `HeldBeamSpec`, `ItemModelSpec.predicateTextures`, `WearableSettings.stateTextures`, and `ItemTooltipLine.progressBar` / `resourceReadout`.
  - `CollectorRodBlock` and `LightningCollectorBlockEntity` now use `BlockSettings.Builder.addPoiTag(WorldEvents.POI_LIGHTNING_ROD)`, `BlockBehavior.onWorldEvent(...)`, and `WorldAccess.triggerWorldEffect(...)`.
  - `TeslaCoilBlockEntity` now uses `DamageSpec` and `BeamEffectSpec`.
  - `DiagnosticScannerHud` now implements `HudOverlayProvider.evaluate(HudLookContext)` and uses `HudOverlaySpec` `triggerActive` / `triggerSound`.

## [1.0.0.5] - 2026-12-20

### Added
- **Energy Cube** (`technify:energy_cube`): Stationary `250,000 E` energy storage block (`EnergyCubeBlock`, `EnergyCubeBlockEntity`) with a 5-stage side meter (stage 4 animated via `.png.mcmeta`), dynamic light emission (`0..12`), analog comparator output (`0..15`), and Diagnostic Scanner / Visor HUD readout.
- **Thermal Generator** (`technify:thermal_generator`): Passive geothermal generator (`ThermalGeneratorBlock`, `ThermalGeneratorBlockEntity`) harvesting energy from adjacent `minecraft:lava` (`+12 E/t`) and `minecraft:magma_block` (`+6 E/t`, capped at `+48 E/t`) with animated glowing magma vents, smoke/flame particles, and Diagnostic Scanner / Visor HUD readout. Added as a 3rd Tech Pad variant alongside Electric Furnace and Fuel Generator.
- **JEI / REI / EMI Tech Pad Variant Display**: Registered `technify:tech_pad_variants` (every block variant pair in `BlockVariants.getAllGroups()`) and `technify:energy_router_pad_info` via `RecipeViewerInfoSpec` so players can discover all Tech Pad variant switches and Energy Router configuration directly in recipe viewers.
- **Segmented Energy Bar Tooltips**: Added a color-coded `[||||||||||||||||||||||||||||||] XX%` bar and `Energy: X / Y E` readout (`ItemBattery.TOOLTIP_PROVIDER` via Revel Lib `ItemTooltipProvider` / `ItemTooltipLine`) to every rechargeable Technify item.
- **Hologram Stand Player Variants**: Added Tech Pad-switchable Classic (`technify:hologram_player_stand`) and Slim (`technify:hologram_slim_stand`) humanoid player hologram variants sharing the animated holographic texture; switching variants via `TechPadScreen` preserves all stored armor, energy, and facing direction.
- **Energy Crossover** (`technify:energy_crossover`): Repeater-style signal bridge (`EnergyCrossoverBlock`, `EnergyCrossoverBlockEntity`) allowing Lapis Wire energy (Front ↔ Back) and Redstone signals (Left ↔ Right) to cross through each other independently without feedback loops. Includes `energy_crossover.json` / `energy_crossover.png`, `SDS / RPR / SDS` recipe (`2×`), and Diagnostic Scanner HUD readout.
- **Tesla Coil** (`technify:tesla_coil`): High-voltage discharge tower (`TeslaCoilBlock`, `TeslaCoilBlockEntity`) with custom `tesla_coil.json` (axis-aligned for 1.20.1/1.21.1 compatibility), detailed `64×64` `tesla_coil_off.png`, and 4-frame animated `64×256` `tesla_coil_on.png` + `.mcmeta`. Scales range from `1×1` to `5×5` based on stored energy thresholds (`200` / `2,000` / `10,000` / `35,000` / `75,000 E`, gentle damage `1.0` / `1.75` / `2.5` / `3.25` / `4.0 HP`), blocks arcs behind solid blocks, triggers chain-lightning reactions between touching (`1×1`) entities, flashes damaged entities electric blue (`#4CE4FF`), emits light (`0..15`), and integrates with Diagnostic Scanner HUD.

### Changed
- **Vanilla-Grounded Recipe Overhaul** (`ModRecipes`): Rebalanced component, tool, machine, and wearable recipes to naturally integrate vanilla Minecraft materials (`iron_ingot`, `stick`, `redstone`, `redstone_block`, `redstone_lamp`, `glowstone_dust`, `flint_and_steel`, `shears`, `amethyst_shard`, `ender_pearl`, `daylight_detector`, `comparator`, `repeater`, `lever`, `smooth_stone`, `smooth_stone_slab`, `obsidian`, `magma_block`, `spyglass`, `iron_helmet`, `stone_button`, etc.). Refined `electric_furnace` to use `minecraft:furnace` and `solar_panel` to use a single `daylight_detector`.
- **Direct Laser Pointer Recipes**: Made all 17 Laser Pointer variants (16 vanilla colors + holographic) and the plain `glass_pane` default cyan pointer directly craftable in addition to pane recoloring/resetting.
- **Bounded Revel Lib Dependency Range**: Automatically computes `revel_lib_max_version` (`x.y.z.a...` → `x.y.(z+1).a...`, zero-padding shorter versions) in `build.gradle` and enforces `[revel_lib_version, revel_lib_max_version)` across Forge, NeoForge, and Fabric metadata.
- **Walkthrough Holograms, Waterlogging & Connections**:
  - `HologramArmorStandBlock` now uses `collisionShape(BASE_SHAPE)` so the gunmetal pedestal stays solid while the hologram figure is walkthrough-able (and still clickable).
  - `HolographicGlassBlock` and `HolographicGlassPaneBlock` are now walkthrough-able (`noCollision()`), waterloggable, and prevent non-holographic neighbor blocks from attaching (`connectableByNeighbors(false)`).
  - Added `waterloggable()` to `HologramArmorStandBlock`, `CollectorRodBlock`, `EnergyCogBlock`, `KineticCogBlock`, `SolarPanelBlock`, and `ChargerBlock` (while leaving `LapisWire`, `EnergySwitch`, and `EnergyRouter` non-waterloggable like vanilla redstone).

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
- **Kinetic Cog** (`technify:kinetic_cog`): Tech Pad-switchable dynamo variant of the Energy Cog (`KineticCogBlock`, `KineticCogBlockEntity`, `BlockVariants`) with `kinetic_cog.json` and copper/amber-accented `kinetic_cog_off.png` / `kinetic_cog_on.png` textures. Receives rotational SU/RPM via Revel Lib's optional `KineticInput` capability (or adjacent `KineticOutput` blocks) and converts rotation into energy (`0.5 E/t` per RPM, e.g. `512 SU @ 32 RPM` → `+16 E/t`, capped at `128 E/t`) pushed into connected Technify systems.
- **Fabric Loader Metadata** (`fabric.mod.json`): Added Fabric mod metadata with Gradle resource expansion and automatic dual-loader Curios + Fabric Trinkets accessory tag compatibility via Revel Lib.
- **Holographic Glass & Pane** (`technify:holographic_glass`, `technify:holographic_glass_pane`): Translucent softly glowing (`light=4`) glass blocks and panes using Revel Lib's zero-JSON `cubeAll` and `paneModel` shortcuts with animated 8-frame cyan scanline and micro-grid textures (`holographic_glass.png`, `holographic_glass_pane_top.png` + `.mcmeta`).
- **Energy Router** (`technify:energy_router`): Single configurable directional energy router block (`EnergyRouterBlock`, `EnergyRouterBlockEntity`, `EnergyRouterScreen`) with `energy_router.json` and blackish repeater-style `energy_router.png`. Always accepts Lapis Wire input from its Back side; by default routes energy to Front (`OUT_FRONT=true`, `OUT_LEFT=false`, `OUT_RIGHT=false`). Right-clicking with a charged Tech Pad opens a top-down preview UI with green/red toggle buttons for Front, Left, and Right that update the live top-view diagram and only apply to the world upon clicking Confirm. Disabled sides disconnect from Lapis Wire and isolate adjacent networks completely (all red = dead end).
- **Crafting Components & Resources Library**: Added 16 in-theme component, resource, and tool items (`titanium_ingot`, `titanium_plate`, `machine_casing`, `lapis_dust`, `lapis_core`, `energy_cell`, `capacitor_bank`, `arc_welder`, `precision_cutter`, `circuit_board`, `display_screen`, `photovoltaic_cell`, `induction_coil`, `copper_wire_spool`, `hologram_emitter`, `laser_diode`) with idle `.png.mcmeta` animations across active/glowing items, rechargeable batteries with depleted `_off` textures and `craftEnergyCost(...)` (`energy_cell`: `8,000 E` / `500 E` craft cost, `capacitor_bank`: `40,000 E` / `2,000 E`, `arc_welder`: `10,000 E` / `250 E`, `precision_cutter`: `10,000 E` / `200 E`), interactive right-click world usages (`ComponentItemBehaviors`: charge/siphon machines with `energy_cell`/`capacitor_bank`, and consume `lapis_dust`/`lapis_core` for `+50 E`/`+100 E` bursts), and crafting-grid battery charging (`EnergyCellChargingRecipe`: combine an Energy Cell or Capacitor Bank with any rechargeable item to charge the non-battery item, or combine two batteries to charge the first one in the grid, leaving the drained donor battery behind).
- **Titanium Ore Worldgen & Storage Blocks**: Added `technify:titanium_ore`, `technify:deepslate_titanium_ore`, `technify:raw_titanium`, `technify:raw_titanium_block`, and `technify:titanium_block` (`ModWorldgen` using Revel Lib `OreGenerationSpec`: vein size `7`, `8` veins/chunk, triangle height `-48..48` in Overworld). Textures are derived directly from authentic vanilla Minecraft `stone`, `deepslate`, `iron_ore`, `deepslate_iron_ore`, `raw_iron`, `raw_iron_block`, `iron_ingot`, and `iron_block` assets recolored to a cool brushed-titanium ramp.
- **Full Survival Recipe Tree**: Populated `ModRecipes` with smelting/blasting recipes (`#technify:titanium_ores` / `#technify:raw_titanium` → `titanium_ingot`), compacting (`9× raw_titanium` ↔ `raw_titanium_block` and `9× titanium_ingot` ↔ `titanium_block`), and a tiered Tier 1 → Tier 2 → Tier 3 progression where `arc_welder` is used for `machine_casing` / `capacitor_bank` and `precision_cutter` is used for `photovoltaic_cell` / `laser_diode` / `hologram_emitter`, scaling costs by item power (e.g. starter `fuel_generator` / `charger` / `monitor` / `energy_lamp`, diamond `precision_cutter`, blast-furnace `electric_furnace`, `copper_block` `lightning_collector`, and `visor` upgrading `diagnostic_scanner`).
- **Cross-Mod Titanium Compatibility** (`ModTags`): Added unified `#technify:titanium_*` bridge tags including optional (`required: false`) `#c:*` (Fabric/NeoForge) and `#forge:*` (Forge) common tags for ingots, plates, raw titanium, ores, and storage blocks, and published Technify's Titanium into those common tags so other mods' Titanium works in Technify recipes and vice versa.
- **JEI / REI / EMI Charging Indicators**: Exposed dynamic crafting-grid battery charging examples (`EnergyCellChargingRecipe.getDisplayExamples()`) and Energy Charger / Portable Battery `RecipeViewerInfoSpec` entries with depleted (`0 E`) → charged (`100%`) stacks and clear indicator tooltips in `en_us.json`.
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