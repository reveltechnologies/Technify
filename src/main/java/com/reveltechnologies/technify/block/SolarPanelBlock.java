package com.reveltechnologies.technify.block;

import com.reveltechnologies.revel_lib.api.ResourceId;
import com.reveltechnologies.revel_lib.api.block.BlockModelSpec;
import com.reveltechnologies.revel_lib.api.block.BlockRenderLayer;
import com.reveltechnologies.revel_lib.api.block.BlockSettings;
import com.reveltechnologies.revel_lib.api.block.BlockShape;
import com.reveltechnologies.revel_lib.api.block.BlockSoundGroup;
import com.reveltechnologies.revel_lib.api.block.MiningTier;
import com.reveltechnologies.revel_lib.api.block.MiningTool;
import com.reveltechnologies.technify.TechnifyMod;
import com.reveltechnologies.technify.registry.ModBlockEntities;
import com.reveltechnologies.technify.registry.ModCreativeTabs;

/**
 * Solar Panel generator block. Renders the static base pedestal as its block model and
 * dynamically tilts the upper photovoltaic panel between -12.5 and +12.5 degrees across the day.
 */
public final class SolarPanelBlock {
    public static final ResourceId BASE_MODEL = ResourceId.of(TechnifyMod.MOD_ID, "block/solar_panel_base");
    public static final ResourceId TOP_MODEL = ResourceId.of(TechnifyMod.MOD_ID, "block/solar_panel_top");

    private static final BlockShape SHAPE = BlockShape.union(
            BlockShape.box(0, 0, 0, 16, 2, 16),
            BlockShape.box(6, 2, 6, 10, 4, 10),
            BlockShape.box(0, 3.75, 0, 16, 5.5, 16)
    );

    private SolarPanelBlock() {
    }

    public static BlockSettings createSettings() {
        return BlockSettings.builder()
                .strength(2.0f, 3.0f)
                .requiresCorrectToolForDrops()
                .miningTool(MiningTool.PICKAXE)
                .miningTier(MiningTier.STONE)
                .soundGroup(BlockSoundGroup.METAL)
                .renderLayer(BlockRenderLayer.CUTOUT)
                .noOcclusion()
                .shape(SHAPE)
                .mapColorRgb(0x2B4C7E)
                .model(BlockModelSpec.custom(BASE_MODEL))
                .blockEntity(ModBlockEntities.SOLAR_PANEL)
                .creativeTab(ModCreativeTabs.TECHNIFY)
                .build();
    }
}
