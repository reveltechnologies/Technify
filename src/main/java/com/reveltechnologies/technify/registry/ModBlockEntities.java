package com.reveltechnologies.technify.registry;

import com.reveltechnologies.revel_lib.api.RegistryService;
import com.reveltechnologies.revel_lib.api.ResourceId;
import com.reveltechnologies.revel_lib.api.blockentity.BlockEntityTypeSettings;
import com.reveltechnologies.technify.TechnifyMod;
import com.reveltechnologies.technify.block.LapisWireBlockEntity;
import com.reveltechnologies.technify.block.MonitorBlockEntity;
import com.reveltechnologies.technify.block.SolarPanelBlockEntity;

public final class ModBlockEntities {
    public static final ResourceId LAPIS_WIRE = ResourceId.of(TechnifyMod.MOD_ID, "lapis_wire");
    public static final ResourceId SOLAR_PANEL = ResourceId.of(TechnifyMod.MOD_ID, "solar_panel");
    public static final ResourceId MONITOR = ResourceId.of(TechnifyMod.MOD_ID, "monitor");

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
                MONITOR,
                BlockEntityTypeSettings.builder(MonitorBlockEntity::new)
                        .addBlock(ModBlocks.MONITOR)
                        .tickServer(false)
                        .tickClient(false)
                        .build()
        );
    }
}
