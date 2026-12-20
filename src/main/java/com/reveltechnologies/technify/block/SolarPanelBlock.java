package com.reveltechnologies.technify.block;

import com.reveltechnologies.revel_lib.api.ResourceId;
import com.reveltechnologies.revel_lib.api.block.BlockRenderLayer;
import com.reveltechnologies.revel_lib.api.block.BlockSettings;
import com.reveltechnologies.revel_lib.api.block.BlockShape;
import com.reveltechnologies.revel_lib.api.block.BlockSoundGroup;
import com.reveltechnologies.revel_lib.api.block.BlockStateProperty;
import com.reveltechnologies.revel_lib.api.block.MiningTier;
import com.reveltechnologies.revel_lib.api.block.MiningTool;
import com.reveltechnologies.revel_lib.api.resource.BlockbenchModelSpec;
import com.reveltechnologies.technify.TechnifyMod;
import com.reveltechnologies.technify.registry.ModBlockEntities;
import com.reveltechnologies.technify.registry.ModBlocks;
import com.reveltechnologies.technify.registry.ModCreativeTabs;

/**
 * Solar Panel generator block. Uses a single unified Blockbench asset ({@code assets/technify/blocks/solar_panel.json})
 * with open ({@code solar_panel.png}) and closed shutter ({@code solar_panel_closed.png}) state textures;
 * Revel Lib automatically splits {@code BottomStaticPart} and {@code TopDynamicMax12,5Degree},
 * generates blockstate/item models, and synthesizes loot tables.
 */
public final class SolarPanelBlock {
    public static final BlockStateProperty<Boolean> ACTIVE = BlockStateProperty.bool("active", false);

    public static final ResourceId TOP_ACTIVE_MODEL =
            BlockbenchModelSpec.partModelId(ModBlocks.SOLAR_PANEL, "top", "true");
    public static final ResourceId TOP_CLOSED_MODEL =
            BlockbenchModelSpec.partModelId(ModBlocks.SOLAR_PANEL, "top", "false");
    public static final ResourceId TOP_MODEL = TOP_ACTIVE_MODEL;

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
                .waterloggable()
                .shape(SHAPE)
                .mapColorRgb(0x2B4C7E)
                .blockbenchModel(BlockbenchModelSpec.forBlock(ModBlocks.SOLAR_PANEL)
                        .texture(ResourceId.of(TechnifyMod.MOD_ID, "blocks/solar_panel"))
                        .stateTexture("active", "false", ResourceId.of(TechnifyMod.MOD_ID, "blocks/solar_panel_closed"))
                        .stateTexture("active", "true", ResourceId.of(TechnifyMod.MOD_ID, "blocks/solar_panel"))
                        .baseGroup("BottomStaticPart")
                        .partGroup("top", "TopDynamicMax12,5Degree")
                        .build())
                .dropsSelf()
                .addStateProperty(ACTIVE)
                .blockEntity(ModBlockEntities.SOLAR_PANEL)
                .creativeTab(ModCreativeTabs.TECHNIFY)
                .build();
    }
}
