package com.reveltechnologies.technify.registry;

import com.reveltechnologies.revel_lib.api.RegistryService;
import com.reveltechnologies.revel_lib.api.ResourceId;
import com.reveltechnologies.revel_lib.api.blockentity.BlockEntityTypeSettings;
import com.reveltechnologies.technify.TechnifyMod;
import com.reveltechnologies.technify.block.ChargerBlockEntity;
import com.reveltechnologies.technify.block.ElectricFurnaceBlockEntity;
import com.reveltechnologies.technify.block.EnergyCogBlockEntity;
import com.reveltechnologies.technify.block.EnergyCrossoverBlockEntity;
import com.reveltechnologies.technify.block.EnergyCubeBlockEntity;
import com.reveltechnologies.technify.block.EnergyLampBlockEntity;
import com.reveltechnologies.technify.block.EnergyRouterBlockEntity;
import com.reveltechnologies.technify.block.EnergySwitchBlockEntity;
import com.reveltechnologies.technify.block.FuelGeneratorBlockEntity;
import com.reveltechnologies.technify.block.HologramArmorStandBlockEntity;
import com.reveltechnologies.technify.block.KineticCogBlockEntity;
import com.reveltechnologies.technify.block.LapisWireBlockEntity;
import com.reveltechnologies.technify.block.LightningCollectorBlockEntity;
import com.reveltechnologies.technify.block.MonitorBlockEntity;
import com.reveltechnologies.technify.block.SolarPanelBlockEntity;
import com.reveltechnologies.technify.block.TeslaCoilBlockEntity;
import com.reveltechnologies.technify.block.ThermalGeneratorBlockEntity;

public final class ModBlockEntities {
    public static final ResourceId LAPIS_WIRE = ResourceId.of(TechnifyMod.MOD_ID, "lapis_wire");
    public static final ResourceId SOLAR_PANEL = ResourceId.of(TechnifyMod.MOD_ID, "solar_panel");
    public static final ResourceId LIGHTNING_COLLECTOR = ResourceId.of(TechnifyMod.MOD_ID, "lightning_collector");
    public static final ResourceId MONITOR = ResourceId.of(TechnifyMod.MOD_ID, "monitor");
    public static final ResourceId ENERGY_SWITCH = ResourceId.of(TechnifyMod.MOD_ID, "energy_switch");
    public static final ResourceId ENERGY_ROUTER = ResourceId.of(TechnifyMod.MOD_ID, "energy_router");
    public static final ResourceId ENERGY_CROSSOVER = ResourceId.of(TechnifyMod.MOD_ID, "energy_crossover");
    public static final ResourceId ENERGY_COG = ResourceId.of(TechnifyMod.MOD_ID, "energy_cog");
    public static final ResourceId KINETIC_COG = ResourceId.of(TechnifyMod.MOD_ID, "kinetic_cog");
    public static final ResourceId HOLOGRAM_ARMOR_STAND = ResourceId.of(TechnifyMod.MOD_ID, "hologram_armor_stand");
    public static final ResourceId CHARGER = ResourceId.of(TechnifyMod.MOD_ID, "charger");
    public static final ResourceId ELECTRIC_FURNACE = ResourceId.of(TechnifyMod.MOD_ID, "electric_furnace");
    public static final ResourceId FUEL_GENERATOR = ResourceId.of(TechnifyMod.MOD_ID, "fuel_generator");
    public static final ResourceId THERMAL_GENERATOR = ResourceId.of(TechnifyMod.MOD_ID, "thermal_generator");
    public static final ResourceId ENERGY_CUBE = ResourceId.of(TechnifyMod.MOD_ID, "energy_cube");
    public static final ResourceId ENERGY_LAMP = ResourceId.of(TechnifyMod.MOD_ID, "energy_lamp");
    public static final ResourceId TESLA_COIL = ResourceId.of(TechnifyMod.MOD_ID, "tesla_coil");

    private ModBlockEntities() {
    }

    public static void register() {
        RegistryService.INSTANCE.registerBlockEntity(
                LAPIS_WIRE,
                BlockEntityTypeSettings.builder(LapisWireBlockEntity::new)
                        .addBlock(ModBlocks.LAPIS_WIRE)
                        .tickServer(true)
                        .tickClient(false)
                        .build()
        );

        RegistryService.INSTANCE.registerBlockEntity(
                SOLAR_PANEL,
                BlockEntityTypeSettings.builder(SolarPanelBlockEntity::new)
                        .addBlock(ModBlocks.SOLAR_PANEL)
                        .tickServer(true)
                        .tickClient(true)
                        .renderer(SolarPanelBlockEntity::renderTopPanel)
                        .build()
        );

        RegistryService.INSTANCE.registerBlockEntity(
                LIGHTNING_COLLECTOR,
                BlockEntityTypeSettings.builder(LightningCollectorBlockEntity::new)
                        .addBlock(ModBlocks.LIGHTNING_COLLECTOR)
                        .tickServer(true)
                        .tickClient(false)
                        .build()
        );

        RegistryService.INSTANCE.registerBlockEntity(
                MONITOR,
                BlockEntityTypeSettings.builder(MonitorBlockEntity::new)
                        .addBlock(ModBlocks.MONITOR)
                        .tickServer(true)
                        .tickClient(false)
                        .build()
        );

        RegistryService.INSTANCE.registerBlockEntity(
                ENERGY_SWITCH,
                BlockEntityTypeSettings.builder(EnergySwitchBlockEntity::new)
                        .addBlock(ModBlocks.ENERGY_SWITCH)
                        .tickServer(true)
                        .tickClient(false)
                        .renderer(EnergySwitchBlockEntity::renderOverlay)
                        .build()
        );

        RegistryService.INSTANCE.registerBlockEntity(
                ENERGY_ROUTER,
                BlockEntityTypeSettings.builder(EnergyRouterBlockEntity::new)
                        .addBlock(ModBlocks.ENERGY_ROUTER)
                        .tickServer(true)
                        .tickClient(false)
                        .renderer(EnergyRouterBlockEntity::renderOverlay)
                        .build()
        );

        RegistryService.INSTANCE.registerBlockEntity(
                ENERGY_CROSSOVER,
                BlockEntityTypeSettings.builder(EnergyCrossoverBlockEntity::new)
                        .addBlock(ModBlocks.ENERGY_CROSSOVER)
                        .tickServer(true)
                        .tickClient(false)
                        .build()
        );

        RegistryService.INSTANCE.registerBlockEntity(
                ENERGY_COG,
                BlockEntityTypeSettings.builder(EnergyCogBlockEntity::new)
                        .addBlock(ModBlocks.ENERGY_COG)
                        .tickServer(true)
                        .tickClient(true)
                        .renderer(EnergyCogBlockEntity::renderCog)
                        .build()
        );

        RegistryService.INSTANCE.registerBlockEntity(
                KINETIC_COG,
                BlockEntityTypeSettings.builder(KineticCogBlockEntity::new)
                        .addBlock(ModBlocks.KINETIC_COG)
                        .tickServer(true)
                        .tickClient(true)
                        .renderer(KineticCogBlockEntity::renderCog)
                        .build()
        );

        RegistryService.INSTANCE.registerBlockEntity(
                HOLOGRAM_ARMOR_STAND,
                BlockEntityTypeSettings.builder(HologramArmorStandBlockEntity::new)
                        .addBlock(ModBlocks.HOLOGRAM_ARMOR_STAND)
                        .addBlock(ModBlocks.HOLOGRAM_PLAYER_STAND)
                        .addBlock(ModBlocks.HOLOGRAM_SLIM_STAND)
                        .tickServer(true)
                        .tickClient(false)
                        .renderer(HologramArmorStandBlockEntity::renderHologram)
                        .build()
        );

        RegistryService.INSTANCE.registerBlockEntity(
                CHARGER,
                BlockEntityTypeSettings.builder(ChargerBlockEntity::new)
                        .addBlock(ModBlocks.CHARGER)
                        .tickServer(true)
                        .tickClient(false)
                        .renderer(ChargerBlockEntity::renderCharger)
                        .build()
        );

        RegistryService.INSTANCE.registerBlockEntity(
                ELECTRIC_FURNACE,
                BlockEntityTypeSettings.builder(ElectricFurnaceBlockEntity::new)
                        .addBlock(ModBlocks.ELECTRIC_FURNACE)
                        .tickServer(true)
                        .tickClient(false)
                        .build()
        );

        RegistryService.INSTANCE.registerBlockEntity(
                FUEL_GENERATOR,
                BlockEntityTypeSettings.builder(FuelGeneratorBlockEntity::new)
                        .addBlock(ModBlocks.FUEL_GENERATOR)
                        .tickServer(true)
                        .tickClient(false)
                        .build()
        );

        RegistryService.INSTANCE.registerBlockEntity(
                THERMAL_GENERATOR,
                BlockEntityTypeSettings.builder(ThermalGeneratorBlockEntity::new)
                        .addBlock(ModBlocks.THERMAL_GENERATOR)
                        .tickServer(true)
                        .tickClient(false)
                        .build()
        );

        RegistryService.INSTANCE.registerBlockEntity(
                ENERGY_CUBE,
                BlockEntityTypeSettings.builder(EnergyCubeBlockEntity::new)
                        .addBlock(ModBlocks.ENERGY_CUBE)
                        .tickServer(true)
                        .tickClient(false)
                        .build()
        );

        RegistryService.INSTANCE.registerBlockEntity(
                ENERGY_LAMP,
                BlockEntityTypeSettings.builder(EnergyLampBlockEntity::new)
                        .addBlock(ModBlocks.ENERGY_LAMP)
                        .tickServer(true)
                        .tickClient(false)
                        .build()
        );

        RegistryService.INSTANCE.registerBlockEntity(
                TESLA_COIL,
                BlockEntityTypeSettings.builder(TeslaCoilBlockEntity::new)
                        .addBlock(ModBlocks.TESLA_COIL)
                        .tickServer(true)
                        .tickClient(false)
                        .build()
        );
    }
}
