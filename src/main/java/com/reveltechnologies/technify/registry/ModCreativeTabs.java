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
                .addEntry(ModItems.LASER_POINTER, 8)
                .addEntry(ModItems.HOLOGRAPHIC_LASER_POINTER, 9)
                .addEntry(ModBlocks.SOLAR_PANEL, 10)
                .addEntry(ModBlocks.LIGHTNING_COLLECTOR, 12)
                .addEntry(ModBlocks.ENERGY_COG, 14)
                .addEntry(ModBlocks.KINETIC_COG, 15)
                .addEntry(ModBlocks.ENERGY_SWITCH, 16)
                .addEntry(ModBlocks.ENERGY_ROUTER, 17)
                .addEntry(ModBlocks.HOLOGRAM_ARMOR_STAND, 18)
                .addEntry(ModBlocks.CHARGER, 19)
                .addEntry(ModBlocks.ELECTRIC_FURNACE, 20)
                .addEntry(ModBlocks.FUEL_GENERATOR, 21)
                .addEntry(ModBlocks.ENERGY_LAMP, 22)
                .addEntry(ModBlocks.HOLOGRAPHIC_GLASS, 23)
                .addEntry(ModBlocks.HOLOGRAPHIC_GLASS_PANE, 24);

        int pointerOrder = 26;
        for (LaserPointerItem.Variant variant : LaserPointerItem.Variant.values()) {
            if (variant == LaserPointerItem.Variant.CYAN || variant == LaserPointerItem.Variant.HOLOGRAPHIC) {
                continue;
            }
            tab.addEntry(variant.itemId(), pointerOrder++);
        }

        RegistryService.INSTANCE.registerCreativeTab(TECHNIFY, tab.build());
    }
}
