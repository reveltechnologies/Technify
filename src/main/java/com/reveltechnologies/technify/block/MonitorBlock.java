package com.reveltechnologies.technify.block;

import com.reveltechnologies.revel_lib.api.Direction;
import com.reveltechnologies.revel_lib.api.block.BlockRenderLayer;
import com.reveltechnologies.revel_lib.api.block.BlockSettings;
import com.reveltechnologies.revel_lib.api.block.BlockShape;
import com.reveltechnologies.revel_lib.api.block.BlockSoundGroup;
import com.reveltechnologies.revel_lib.api.block.BlockStateProperty;
import com.reveltechnologies.revel_lib.api.block.MiningTier;
import com.reveltechnologies.revel_lib.api.block.MiningTool;
import com.reveltechnologies.revel_lib.api.resource.BlockbenchModelSpec;
import com.reveltechnologies.technify.registry.ModBlockEntities;
import com.reveltechnologies.technify.registry.ModBlocks;
import com.reveltechnologies.technify.registry.ModCreativeTabs;
import com.reveltechnologies.technify.registry.ModScreens;

/**
 * System Monitor block. Uses a single unified Blockbench asset ({@code assets/technify/revel/monitor.json}
 * and {@code monitor.png}); Revel Lib automatically generates its directional blockstate, item model,
 * and dual-version loot tables.
 */
public final class MonitorBlock {
    public static final BlockStateProperty<Direction> FACING = BlockStateProperty.horizontalFacing("facing");

    private static final BlockShape SHAPE = BlockShape.union(
            BlockShape.box(0, 0, 0, 16, 4, 16),
            BlockShape.box(0, 4, 0, 16, 16, 5),
            BlockShape.box(1, 4, 5, 15, 15, 15)
    );

    private MonitorBlock() {
    }

    public static BlockSettings createSettings() {
        return BlockSettings.builder()
                .strength(2.5f, 4.0f)
                .requiresCorrectToolForDrops()
                .miningTool(MiningTool.PICKAXE)
                .miningTier(MiningTier.STONE)
                .soundGroup(BlockSoundGroup.METAL)
                .renderLayer(BlockRenderLayer.CUTOUT)
                .noOcclusion()
                .shape(SHAPE)
                .mapColorRgb(0x303846)
                .blockbenchModel(BlockbenchModelSpec.forBlock(ModBlocks.MONITOR).build())
                .dropsSelf()
                .addStateProperty(FACING)
                .blockEntity(ModBlockEntities.MONITOR)
                .screen(ModScreens.MONITOR)
                .creativeTab(ModCreativeTabs.TECHNIFY)
                .build();
    }
}
