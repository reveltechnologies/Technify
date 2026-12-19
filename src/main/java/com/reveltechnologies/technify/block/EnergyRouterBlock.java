package com.reveltechnologies.technify.block;

import com.reveltechnologies.revel_lib.api.Direction;
import com.reveltechnologies.revel_lib.api.InteractionResult;
import com.reveltechnologies.revel_lib.api.ResourceId;
import com.reveltechnologies.revel_lib.api.block.BlockBehavior;
import com.reveltechnologies.revel_lib.api.block.BlockRenderLayer;
import com.reveltechnologies.revel_lib.api.block.BlockSettings;
import com.reveltechnologies.revel_lib.api.block.BlockShape;
import com.reveltechnologies.revel_lib.api.block.BlockSoundGroup;
import com.reveltechnologies.revel_lib.api.block.BlockStateProperty;
import com.reveltechnologies.revel_lib.api.block.BlockUseContext;
import com.reveltechnologies.revel_lib.api.block.MiningTier;
import com.reveltechnologies.revel_lib.api.block.MiningTool;
import com.reveltechnologies.revel_lib.api.block.PushReaction;
import com.reveltechnologies.revel_lib.api.resource.BlockbenchModelSpec;
import com.reveltechnologies.technify.api.BlockVariants;
import com.reveltechnologies.technify.registry.ModBlockEntities;
import com.reveltechnologies.technify.registry.ModBlocks;
import com.reveltechnologies.technify.registry.ModCreativeTabs;

/**
 * Directional Energy Router block. Always accepts Lapis Wire input from its Back side
 * ({@code facing.opposite()}) and lets players toggle Front, Left, and Right output directions
 * through the Tech Pad top-down view UI.
 *
 * <p>By default Front is enabled and Left/Right are disabled. Disabled sides do not connect to
 * Lapis Wire and never mix energy with separate adjacent networks. If all three outputs are
 * disabled, the block acts as a dead end.</p>
 */
public final class EnergyRouterBlock {
    public static final BlockStateProperty<Direction> FACING = BlockStateProperty.horizontalFacing("facing");
    public static final BlockStateProperty<Integer> ENERGY = BlockStateProperty.integer("energy", 0, 15, 0);
    public static final BlockStateProperty<Boolean> OUT_FRONT = BlockStateProperty.bool("out_front", true);
    public static final BlockStateProperty<Boolean> OUT_LEFT = BlockStateProperty.bool("out_left", false);
    public static final BlockStateProperty<Boolean> OUT_RIGHT = BlockStateProperty.bool("out_right", false);

    public static final ResourceId HUB_MODEL = BlockbenchModelSpec.partModelId(ModBlocks.ENERGY_ROUTER, "hub");
    public static final ResourceId FRONT_ARM_MODEL = BlockbenchModelSpec.partModelId(ModBlocks.ENERGY_ROUTER, "front_arm");
    public static final ResourceId LEFT_ARM_MODEL = BlockbenchModelSpec.partModelId(ModBlocks.ENERGY_ROUTER, "left_arm");
    public static final ResourceId RIGHT_ARM_MODEL = BlockbenchModelSpec.partModelId(ModBlocks.ENERGY_ROUTER, "right_arm");

    private static final BlockShape SHAPE = BlockShape.box(0, 0, 0, 16, 2, 16);

    private EnergyRouterBlock() {
    }

    public static BlockSettings createSettings() {
        return BlockSettings.builder()
                .instabreak()
                .noOcclusion()
                .pushReaction(PushReaction.DESTROY)
                .miningTool(MiningTool.PICKAXE)
                .miningTier(MiningTier.NONE)
                .soundGroup(BlockSoundGroup.STONE)
                .renderLayer(BlockRenderLayer.CUTOUT)
                .shape(SHAPE)
                .mapColorRgb(0x1C1F28)
                .blockbenchModel(BlockbenchModelSpec.forBlock(ModBlocks.ENERGY_ROUTER)
                        .baseGroup("Base")
                        .partGroup("hub", "Hub")
                        .partGroup("front_arm", "FrontArm")
                        .partGroup("left_arm", "LeftArm")
                        .partGroup("right_arm", "RightArm")
                        .build())
                .dropsSelf()
                .addStateProperty(FACING)
                .addStateProperty(ENERGY)
                .addStateProperty(OUT_FRONT)
                .addStateProperty(OUT_LEFT)
                .addStateProperty(OUT_RIGHT)
                .lightLevelProvider(state -> LapisWireBlock.lightLevelForEnergy(state.get(ENERGY)))
                .blockEntity(ModBlockEntities.ENERGY_ROUTER)
                .behavior(new BlockBehavior() {
                    @Override
                    public InteractionResult onUse(BlockUseContext context) {
                        return BlockVariants.tryOpenTechPad(context);
                    }
                })
                .creativeTab(ModCreativeTabs.TECHNIFY)
                .build();
    }
}
