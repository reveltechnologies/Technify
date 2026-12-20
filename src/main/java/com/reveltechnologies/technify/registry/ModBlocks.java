package com.reveltechnologies.technify.registry;

import com.reveltechnologies.revel_lib.api.RegistryService;
import com.reveltechnologies.revel_lib.api.ResourceId;
import com.reveltechnologies.technify.TechnifyMod;
import com.reveltechnologies.technify.block.ChargerBlock;
import com.reveltechnologies.technify.block.CollectorRodBlock;
import com.reveltechnologies.technify.block.ElectricFurnaceBlock;
import com.reveltechnologies.technify.block.EnergyCogBlock;
import com.reveltechnologies.technify.block.EnergyLampBlock;
import com.reveltechnologies.technify.block.EnergyRouterBlock;
import com.reveltechnologies.technify.block.EnergySwitchBlock;
import com.reveltechnologies.technify.block.FuelGeneratorBlock;
import com.reveltechnologies.technify.block.HologramArmorStandBlock;
import com.reveltechnologies.technify.block.HolographicGlassBlock;
import com.reveltechnologies.technify.block.HolographicGlassPaneBlock;
import com.reveltechnologies.technify.block.KineticCogBlock;
import com.reveltechnologies.technify.block.LapisWireBlock;
import com.reveltechnologies.technify.block.LightningCollectorBlock;
import com.reveltechnologies.technify.block.MonitorBlock;
import com.reveltechnologies.technify.block.SolarPanelBlock;

public final class ModBlocks {
    public static final ResourceId LAPIS_WIRE = ResourceId.of(TechnifyMod.MOD_ID, "lapis_wire");
    public static final ResourceId SOLAR_PANEL = ResourceId.of(TechnifyMod.MOD_ID, "solar_panel");
    public static final ResourceId LIGHTNING_COLLECTOR = ResourceId.of(TechnifyMod.MOD_ID, "lightning_collector");
    public static final ResourceId COLLECTOR_ROD = ResourceId.of(TechnifyMod.MOD_ID, "collector_rod");
    public static final ResourceId MONITOR = ResourceId.of(TechnifyMod.MOD_ID, "monitor");
    public static final ResourceId ENERGY_SWITCH = ResourceId.of(TechnifyMod.MOD_ID, "energy_switch");
    public static final ResourceId ENERGY_ROUTER = ResourceId.of(TechnifyMod.MOD_ID, "energy_router");
    public static final ResourceId ENERGY_COG = ResourceId.of(TechnifyMod.MOD_ID, "energy_cog");
    public static final ResourceId KINETIC_COG = ResourceId.of(TechnifyMod.MOD_ID, "kinetic_cog");
    public static final ResourceId HOLOGRAM_ARMOR_STAND = ResourceId.of(TechnifyMod.MOD_ID, "hologram_armor_stand");
    public static final ResourceId CHARGER = ResourceId.of(TechnifyMod.MOD_ID, "charger");
    public static final ResourceId ELECTRIC_FURNACE = ResourceId.of(TechnifyMod.MOD_ID, "electric_furnace");
    public static final ResourceId FUEL_GENERATOR = ResourceId.of(TechnifyMod.MOD_ID, "fuel_generator");
    public static final ResourceId ENERGY_LAMP = ResourceId.of(TechnifyMod.MOD_ID, "energy_lamp");
    public static final ResourceId HOLOGRAPHIC_GLASS = ResourceId.of(TechnifyMod.MOD_ID, "holographic_glass");
    public static final ResourceId HOLOGRAPHIC_GLASS_PANE = ResourceId.of(TechnifyMod.MOD_ID, "holographic_glass_pane");

    private ModBlocks() {
    }

    public static void register() {
        RegistryService.INSTANCE.registerBlock(LAPIS_WIRE, LapisWireBlock.createSettings());
        RegistryService.INSTANCE.registerBlock(SOLAR_PANEL, SolarPanelBlock.createSettings());
        RegistryService.INSTANCE.registerBlock(LIGHTNING_COLLECTOR, LightningCollectorBlock.createSettings());
        RegistryService.INSTANCE.registerBlock(COLLECTOR_ROD, CollectorRodBlock.createSettings());
        RegistryService.INSTANCE.registerBlock(MONITOR, MonitorBlock.createSettings());
        RegistryService.INSTANCE.registerBlock(ENERGY_SWITCH, EnergySwitchBlock.createSettings());
        RegistryService.INSTANCE.registerBlock(ENERGY_ROUTER, EnergyRouterBlock.createSettings());
        RegistryService.INSTANCE.registerBlock(ENERGY_COG, EnergyCogBlock.createSettings());
        RegistryService.INSTANCE.registerBlock(KINETIC_COG, KineticCogBlock.createSettings());
        RegistryService.INSTANCE.registerBlock(HOLOGRAM_ARMOR_STAND, HologramArmorStandBlock.createSettings());
        RegistryService.INSTANCE.registerBlock(CHARGER, ChargerBlock.createSettings());
        RegistryService.INSTANCE.registerBlock(ELECTRIC_FURNACE, ElectricFurnaceBlock.createSettings());
        RegistryService.INSTANCE.registerBlock(FUEL_GENERATOR, FuelGeneratorBlock.createSettings());
        RegistryService.INSTANCE.registerBlock(ENERGY_LAMP, EnergyLampBlock.createSettings());
        RegistryService.INSTANCE.registerBlock(HOLOGRAPHIC_GLASS, HolographicGlassBlock.createSettings());
        RegistryService.INSTANCE.registerBlock(HOLOGRAPHIC_GLASS_PANE, HolographicGlassPaneBlock.createSettings());
    }
}
