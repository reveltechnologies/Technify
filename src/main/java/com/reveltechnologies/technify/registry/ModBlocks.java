package com.reveltechnologies.technify.registry;

import com.reveltechnologies.revel_lib.api.RegistryService;
import com.reveltechnologies.revel_lib.api.ResourceId;
import com.reveltechnologies.technify.TechnifyMod;
import com.reveltechnologies.technify.block.LapisWireBlock;
import com.reveltechnologies.technify.block.SolarPanelBlock;

public final class ModBlocks {
    public static final ResourceId LAPIS_WIRE = ResourceId.of(TechnifyMod.MOD_ID, "lapis_wire");
    public static final ResourceId SOLAR_PANEL = ResourceId.of(TechnifyMod.MOD_ID, "solar_panel");

    private ModBlocks() {
    }

    public static void register() {
        RegistryService.INSTANCE.registerBlock(LAPIS_WIRE, LapisWireBlock.createSettings());
        RegistryService.INSTANCE.registerBlock(SOLAR_PANEL, SolarPanelBlock.createSettings());
    }
}
