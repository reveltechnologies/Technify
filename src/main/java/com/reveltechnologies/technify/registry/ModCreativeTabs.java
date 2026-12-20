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
                .addEntry(ModBlocks.CHARGER, 20)
                .addEntry(ModBlocks.ELECTRIC_FURNACE, 21)
                .addEntry(ModBlocks.FUEL_GENERATOR, 22)
                .addEntry(ModBlocks.THERMAL_GENERATOR, 23)
                .addEntry(ModBlocks.ENERGY_CUBE, 24)
                .addEntry(ModBlocks.ENERGY_LAMP, 25)
                .addEntry(ModBlocks.HOLOGRAPHIC_GLASS, 26)
                .addEntry(ModBlocks.HOLOGRAPHIC_GLASS_PANE, 27)
                .addEntry(ModBlocks.TITANIUM_ORE, 28)
                .addEntry(ModBlocks.DEEPSLATE_TITANIUM_ORE, 29)
                .addEntry(ModBlocks.RAW_TITANIUM_BLOCK, 30)
                .addEntry(ModBlocks.TITANIUM_BLOCK, 31)
                .addEntry(ModItems.RAW_TITANIUM, 32)
                .addEntry(ModItems.TITANIUM_INGOT, 33)
                .addEntry(ModItems.TITANIUM_PLATE, 34)
                .addEntry(ModItems.MACHINE_CASING, 35)
                .addEntry(ModItems.LAPIS_DUST, 36)
                .addEntry(ModItems.LAPIS_CORE, 37)
                .addEntry(ModItems.ENERGY_CELL, 38)
                .addEntry(ModItems.CAPACITOR_BANK, 39)
                .addEntry(ModItems.CIRCUIT_BOARD, 40)
                .addEntry(ModItems.DISPLAY_SCREEN, 41)
                .addEntry(ModItems.PHOTOVOLTAIC_CELL, 42)
                .addEntry(ModItems.INDUCTION_COIL, 43)
                .addEntry(ModItems.COPPER_WIRE_SPOOL, 44)
                .addEntry(ModItems.HOLOGRAM_EMITTER, 45)
                .addEntry(ModItems.LASER_DIODE, 46);

        int pointerOrder = 55;
        for (LaserPointerItem.Variant variant : LaserPointerItem.Variant.values()) {
            if (variant == LaserPointerItem.Variant.CYAN || variant == LaserPointerItem.Variant.HOLOGRAPHIC) {
                continue;
            }
            tab.addEntry(variant.itemId(), pointerOrder++);
        }

        RegistryService.INSTANCE.registerCreativeTab(TECHNIFY, tab.build());
    }
}
