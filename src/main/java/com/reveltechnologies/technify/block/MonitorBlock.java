package com.reveltechnologies.technify.block;

import com.reveltechnologies.revel_lib.api.Direction;
import com.reveltechnologies.revel_lib.api.ResourceId;
import com.reveltechnologies.revel_lib.api.block.BlockModelSpec;
import com.reveltechnologies.revel_lib.api.block.BlockRenderLayer;
import com.reveltechnologies.revel_lib.api.block.BlockSettings;
import com.reveltechnologies.revel_lib.api.block.BlockShape;
import com.reveltechnologies.revel_lib.api.block.BlockSoundGroup;
import com.reveltechnologies.revel_lib.api.block.BlockStateProperty;
import com.reveltechnologies.revel_lib.api.block.MiningTier;
import com.reveltechnologies.revel_lib.api.block.MiningTool;
import com.reveltechnologies.technify.TechnifyMod;
import com.reveltechnologies.technify.registry.ModBlockEntities;
import com.reveltechnologies.technify.registry.ModCreativeTabs;
import com.reveltechnologies.technify.registry.ModScreens;

/**
 * System Monitor block. Connects to any Technify energy system (or forms its own 1-node system
 * when placed alone) and opens a live telemetry screen when right-clicked.
 */
public final class MonitorBlock {
    public static final BlockStateProperty<Direction> FACING = BlockStateProperty.horizontalFacing("facing");
    public static final ResourceId MODEL = ResourceId.of(TechnifyMod.MOD_ID, "block/monitor");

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
                .model(BlockModelSpec.custom(MODEL))
                .addStateProperty(FACING)
                .blockEntity(ModBlockEntities.MONITOR)
                .screen(ModScreens.MONITOR)
                .creativeTab(ModCreativeTabs.TECHNIFY)
                .build();
    }
}
