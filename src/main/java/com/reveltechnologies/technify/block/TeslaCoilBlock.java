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
 * High-voltage Tesla Coil that expands its discharge area from 1x1 up to 5x5 depending on stored
 * energy thresholds. Zaps unobstructed entities with electric-blue lightning damage and triggers
 * chain-lightning reactions between touching entities.
 */
public final class TeslaCoilBlock {
    public static final BlockStateProperty<Integer> POWER = BlockStateProperty.integer("power", 0, 5, 0);

    private static final BlockShape SHAPE = BlockShape.union(
            BlockShape.box(2, 0, 2, 14, 5, 14),
            BlockShape.box(5, 5, 5, 11, 14, 11),
            BlockShape.box(2, 14, 2, 14, 16, 14)
    );

    private TeslaCoilBlock() {
    }

    public static BlockSettings createSettings() {
        ResourceId texOff = ResourceId.of(TechnifyMod.MOD_ID, "blocks/tesla_coil_off");
        ResourceId texOn = ResourceId.of(TechnifyMod.MOD_ID, "blocks/tesla_coil_on");

        return BlockSettings.builder()
                .strength(3.0f, 5.0f)
                .requiresCorrectToolForDrops()
                .miningTool(MiningTool.PICKAXE)
                .miningTier(MiningTier.IRON)
                .soundGroup(BlockSoundGroup.METAL)
                .renderLayer(BlockRenderLayer.CUTOUT)
                .noOcclusion()
                .waterloggable()
                .shape(SHAPE)
                .mapColorRgb(0x2C3442)
                .blockbenchModel(BlockbenchModelSpec.forBlock(ModBlocks.TESLA_COIL)
                        .texture(texOn)
                        .stateTexture("power", "0", texOff)
                        .stateTexture("power", "1", texOn)
                        .stateTexture("power", "2", texOn)
                        .stateTexture("power", "3", texOn)
                        .stateTexture("power", "4", texOn)
                        .stateTexture("power", "5", texOn)
                        .build())
                .dropsSelf()
                .addStateProperty(POWER)
                .lightLevelProvider(state -> state.get(POWER) * 3)
                .blockEntity(ModBlockEntities.TESLA_COIL)
                .creativeTab(ModCreativeTabs.TECHNIFY)
                .build();
    }
}
