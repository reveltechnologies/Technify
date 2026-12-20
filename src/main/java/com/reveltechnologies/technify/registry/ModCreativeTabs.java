package com.reveltechnologies.technify.registry;

import com.reveltechnologies.revel_lib.api.RegistryService;
import com.reveltechnologies.revel_lib.api.ResourceId;
import com.reveltechnologies.revel_lib.api.item.CreativeTabSettings;
import com.reveltechnologies.technify.TechnifyMod;
import com.reveltechnologies.technify.item.LaserPointerItem;

public final class ModCreativeTabs {
    public static final ResourceId TECHNIFY = ResourceId.of(TechnifyMod.MOD_ID, "main");

    private ModCreativeTabs() {
    }

    public static void register() {
        CreativeTabSettings.Builder tab = CreativeTabSettings.builder("itemGroup.technify.main", ModBlocks.MONITOR)
                .addEntry(ModBlocks.MONITOR, 0)
                .addEntry(ModItems.DIAGNOSTIC_SCANNER, 5)
                .addEntry(ModItems.VISOR, 6)
                .addEntry(ModItems.TECH_PAD, 7)
                .addEntry(ModItems.ARC_WELDER, 8)
                .addEntry(ModItems.PRECISION_CUTTER, 9)
                .addEntry(ModItems.LASER_POINTER, 10)
                .addEntry(ModItems.HOLOGRAPHIC_LASER_POINTER, 11)
                .addEntry(ModBlocks.SOLAR_PANEL, 12)
                .addEntry(ModBlocks.LIGHTNING_COLLECTOR, 14)
                .addEntry(ModBlocks.ENERGY_COG, 15)
                .addEntry(ModBlocks.KINETIC_COG, 16)
                .addEntry(ModBlocks.ENERGY_SWITCH, 17)
                .addEntry(ModBlocks.ENERGY_ROUTER, 18)
                .addEntry(ModBlocks.HOLOGRAM_ARMOR_STAND, 19)
                .addEntry(ModBlocks.HOLOGRAM_PLAYER_STAND, 20)
                .addEntry(ModBlocks.HOLOGRAM_SLIM_STAND, 21)
                .addEntry(ModBlocks.CHARGER, 22)
                .addEntry(ModBlocks.ELECTRIC_FURNACE, 23)
                .addEntry(ModBlocks.FUEL_GENERATOR, 24)
                .addEntry(ModBlocks.THERMAL_GENERATOR, 25)
                .addEntry(ModBlocks.ENERGY_CUBE, 26)
                .addEntry(ModBlocks.ENERGY_LAMP, 27)
                .addEntry(ModBlocks.HOLOGRAPHIC_GLASS, 28)
                .addEntry(ModBlocks.HOLOGRAPHIC_GLASS_PANE, 29)
                .addEntry(ModBlocks.TITANIUM_ORE, 30)
                .addEntry(ModBlocks.DEEPSLATE_TITANIUM_ORE, 31)
                .addEntry(ModBlocks.RAW_TITANIUM_BLOCK, 32)
                .addEntry(ModBlocks.TITANIUM_BLOCK, 33)
                .addEntry(ModItems.RAW_TITANIUM, 34)
                .addEntry(ModItems.TITANIUM_INGOT, 35)
                .addEntry(ModItems.TITANIUM_PLATE, 36)
                .addEntry(ModItems.MACHINE_CASING, 37)
                .addEntry(ModItems.LAPIS_DUST, 38)
                .addEntry(ModItems.LAPIS_CORE, 39)
                .addEntry(ModItems.ENERGY_CELL, 40)
                .addEntry(ModItems.CAPACITOR_BANK, 41)
                .addEntry(ModItems.CIRCUIT_BOARD, 42)
                .addEntry(ModItems.DISPLAY_SCREEN, 43)
                .addEntry(ModItems.PHOTOVOLTAIC_CELL, 44)
                .addEntry(ModItems.INDUCTION_COIL, 45)
                .addEntry(ModItems.COPPER_WIRE_SPOOL, 46)
                .addEntry(ModItems.HOLOGRAM_EMITTER, 47)
                .addEntry(ModItems.LASER_DIODE, 48);

        int pointerOrder = 60;
        for (LaserPointerItem.Variant variant : LaserPointerItem.Variant.values()) {
            if (variant == LaserPointerItem.Variant.CYAN || variant == LaserPointerItem.Variant.HOLOGRAPHIC) {
                continue;
            }
            tab.addEntry(variant.itemId(), pointerOrder++);
        }

        RegistryService.INSTANCE.registerCreativeTab(TECHNIFY, tab.build());
    }
}
