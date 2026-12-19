package com.reveltechnologies.technify.block;

import com.reveltechnologies.revel_lib.api.Direction;
import com.reveltechnologies.revel_lib.api.ResourceId;
import com.reveltechnologies.revel_lib.api.block.BlockRenderLayer;
import com.reveltechnologies.revel_lib.api.block.BlockSettings;
import com.reveltechnologies.revel_lib.api.block.BlockShape;
import com.reveltechnologies.revel_lib.api.block.BlockSoundGroup;
import com.reveltechnologies.revel_lib.api.block.BlockStateProperty;
import com.reveltechnologies.revel_lib.api.block.BlockStateSnapshot;
import com.reveltechnologies.revel_lib.api.block.MiningTier;
import com.reveltechnologies.revel_lib.api.block.MiningTool;
import com.reveltechnologies.revel_lib.api.block.PushReaction;
import com.reveltechnologies.revel_lib.api.resource.BlockbenchModelSpec;
import com.reveltechnologies.technify.registry.ModBlockEntities;
import com.reveltechnologies.technify.registry.ModBlocks;
import com.reveltechnologies.technify.registry.ModCreativeTabs;

/**
 * Redstone-controlled directional energy switch / circuit breaker.
 * <ul>
 *     <li>Connects Lapis Wire on its Back (input) and Front (output) sides (South/North when facing North).</li>
 *     <li>Connects Redstone on its Left and Right sides (West/East when facing North).</li>
 *     <li>By default transmits energy from Back to Front, glowing dark blue to light blue with system energy.</li>
 *     <li>When redstone-powered from either side, locks transfer, displays a lock bar, lights that side's
 *         red triangle bright red, and splits the front and back Lapis networks into separate systems.</li>
 * </ul>
 */
public final class EnergySwitchBlock {
    public static final BlockStateProperty<Direction> FACING = BlockStateProperty.horizontalFacing("facing");
    public static final BlockStateProperty<Integer> ENERGY = BlockStateProperty.integer("energy", 0, 15, 0);
    public static final BlockStateProperty<Boolean> LOCKED = BlockStateProperty.bool("locked", false);
    public static final BlockStateProperty<Boolean> LEFT_POWERED = BlockStateProperty.bool("left_powered", false);
    public static final BlockStateProperty<Boolean> RIGHT_POWERED = BlockStateProperty.bool("right_powered", false);

    public static final int TRIANGLE_DARK_RED = 0x5A0A0A;
    public static final int TRIANGLE_BRIGHT_RED = 0xFF2424;
    public static final int LOCKED_SLATE_BLUE = 0x18253E;

    public static final ResourceId TORCH_GLOW_MODEL = BlockbenchModelSpec.partModelId(ModBlocks.ENERGY_SWITCH, "torches");
    public static final ResourceId LEFT_TRIANGLE_GLOW_MODEL = BlockbenchModelSpec.partModelId(ModBlocks.ENERGY_SWITCH, "left_tri");
    public static final ResourceId RIGHT_TRIANGLE_GLOW_MODEL = BlockbenchModelSpec.partModelId(ModBlocks.ENERGY_SWITCH, "right_tri");
    public static final ResourceId LOCK_BAR_MODEL = BlockbenchModelSpec.partModelId(ModBlocks.ENERGY_SWITCH, "lock_bar");

    private static final BlockShape SHAPE = BlockShape.box(0, 0, 0, 16, 2, 16);

    private EnergySwitchBlock() {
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
                .blockbenchModel(BlockbenchModelSpec.forBlock(ModBlocks.ENERGY_SWITCH)
                        .baseGroup("Base")
                        .partGroup("torches", "TorchGlow")
                        .partGroup("left_tri", "LeftTriangleGlow")
                        .partGroup("right_tri", "RightTriangleGlow")
                        .partGroup("lock_bar", "LockBar")
                        .build())
                .dropsSelf()
                .addStateProperty(FACING)
                .addStateProperty(ENERGY)
                .addStateProperty(LOCKED)
                .addStateProperty(LEFT_POWERED)
                .addStateProperty(RIGHT_POWERED)
                .lightLevelProvider(EnergySwitchBlock::lightLevelForState)
                .tintProvider(EnergySwitchBlock::tintForState)
                .redstoneConnectSides(EnergySwitchBlock::canConnectRedstone)
                .blockEntity(ModBlockEntities.ENERGY_SWITCH)
                .creativeTab(ModCreativeTabs.TECHNIFY)
                .build();
    }

    public static boolean canConnectRedstone(BlockStateSnapshot state, Direction side) {
        Direction facing = state.get(FACING);
        return side == facing.clockWise() || side == facing.counterClockWise();
    }

    public static int lightLevelForState(BlockStateSnapshot state) {
        if (state.get(LOCKED)) {
            return 4;
        }
        return LapisWireBlock.lightLevelForEnergy(state.get(ENERGY));
    }

    public static int tintForState(BlockStateSnapshot state, int tintIndex) {
        return switch (tintIndex) {
            case 0 -> state.get(LOCKED)
                    ? LOCKED_SLATE_BLUE
                    : LapisWireBlock.colorForEnergyLevel(state.get(ENERGY));
            case 1 -> state.get(LEFT_POWERED) ? TRIANGLE_BRIGHT_RED : TRIANGLE_DARK_RED;
            case 2 -> state.get(RIGHT_POWERED) ? TRIANGLE_BRIGHT_RED : TRIANGLE_DARK_RED;
            default -> 0xFFFFFF;
        };
    }
}
