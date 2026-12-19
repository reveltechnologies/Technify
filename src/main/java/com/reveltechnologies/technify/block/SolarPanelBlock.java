package com.reveltechnologies.technify.block;

import com.reveltechnologies.revel_lib.api.ResourceId;
import com.reveltechnologies.revel_lib.api.block.BlockRenderLayer;
import com.reveltechnologies.revel_lib.api.block.BlockSettings;
import com.reveltechnologies.revel_lib.api.block.BlockShape;
import com.reveltechnologies.revel_lib.api.block.BlockSoundGroup;
import com.reveltechnologies.revel_lib.api.block.MiningTier;
import com.reveltechnologies.revel_lib.api.block.MiningTool;
import com.reveltechnologies.revel_lib.api.resource.BlockbenchModelSpec;
import com.reveltechnologies.technify.registry.ModBlockEntities;
import com.reveltechnologies.technify.registry.ModBlocks;
import com.reveltechnologies.technify.registry.ModCreativeTabs;

/**
 * Solar Panel generator block. Uses a single unified Blockbench asset ({@code assets/technify/revel/solar_panel.json}
 * and {@code solar_panel.png}); Revel Lib automatically splits {@code BottomStaticPart} and
 * {@code TopDynamicMax12,5Degree}, generates blockstate/item models, and synthesizes loot tables.
 */
public final class SolarPanelBlock {
    public static final ResourceId TOP_MODEL = BlockbenchModelSpec.partModelId(ModBlocks.SOLAR_PANEL, "top");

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
                .blockbenchModel(BlockbenchModelSpec.forBlock(ModBlocks.SOLAR_PANEL)
                        .baseGroup("BottomStaticPart")
                        .partGroup("top", "TopDynamicMax12,5Degree")
                        .build())
                .dropsSelf()
                .blockEntity(ModBlockEntities.SOLAR_PANEL)
                .creativeTab(ModCreativeTabs.TECHNIFY)
                .build();
    }
}
