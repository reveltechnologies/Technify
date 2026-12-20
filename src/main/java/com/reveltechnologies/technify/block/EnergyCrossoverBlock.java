package com.reveltechnologies.technify.block;

import com.reveltechnologies.revel_lib.api.Direction;
import com.reveltechnologies.revel_lib.api.block.BlockRenderLayer;
import com.reveltechnologies.revel_lib.api.block.BlockSettings;
import com.reveltechnologies.revel_lib.api.block.BlockShape;
import com.reveltechnologies.revel_lib.api.block.BlockSoundGroup;
import com.reveltechnologies.revel_lib.api.block.BlockStateProperty;
import com.reveltechnologies.revel_lib.api.block.BlockStateSnapshot;
import com.reveltechnologies.revel_lib.api.block.MiningTier;
import com.reveltechnologies.revel_lib.api.block.MiningTool;
import com.reveltechnologies.revel_lib.api.block.PushReaction;
import com.reveltechnologies.revel_lib.api.blockentity.BlockEntityInstance;
import com.reveltechnologies.revel_lib.api.resource.BlockbenchModelSpec;
import com.reveltechnologies.technify.registry.ModBlockEntities;
import com.reveltechnologies.technify.registry.ModBlocks;
import com.reveltechnologies.technify.registry.ModCreativeTabs;

import java.util.Optional;

/**
 * Repeater-style signal crossover allowing Lapis Wire energy (Front &lt;-&gt; Back) and Redstone
 * signals (Left &lt;-&gt; Right) to cross through each other independently without interfering.
 */
public final class EnergyCrossoverBlock {
    public static final BlockStateProperty<Direction> FACING = BlockStateProperty.horizontalFacing("facing");
    public static final BlockStateProperty<Integer> ENERGY = BlockStateProperty.integer("energy", 0, 15, 0);
    public static final BlockStateProperty<Integer> REDSTONE_POWER = BlockStateProperty.integer("redstone_power", 0, 15, 0);

    public static final int REDSTONE_OFF_COLOR = 0x5A0A0A;
    public static final int REDSTONE_ON_COLOR = 0xFF2424;

    private static final BlockShape SHAPE = BlockShape.box(0, 0, 0, 16, 2, 16);

    private EnergyCrossoverBlock() {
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
                .blockbenchModel(BlockbenchModelSpec.forBlock(ModBlocks.ENERGY_CROSSOVER).build())
                .dropsSelf()
                .addStateProperty(FACING)
                .addStateProperty(ENERGY)
                .addStateProperty(REDSTONE_POWER)
                .lightLevelProvider(EnergyCrossoverBlock::lightLevelForState)
                .tintProvider(EnergyCrossoverBlock::tintForState)
                .redstoneConnectSides(EnergyCrossoverBlock::canConnectRedstone)
                .redstoneOutput((world, pos, state, side) -> {
                    Optional<BlockEntityInstance> be = world.getBlockEntity(pos);
                    if (be.isPresent() && be.get() instanceof EnergyCrossoverBlockEntity crossover) {
                        return crossover.getRedstoneOutput(side);
                    }
                    return 0;
                })
                .blockEntity(ModBlockEntities.ENERGY_CROSSOVER)
                .creativeTab(ModCreativeTabs.TECHNIFY)
                .build();
    }

    public static boolean canConnectRedstone(BlockStateSnapshot state, Direction side) {
        Direction facing = state.get(FACING);
        return side == facing.clockWise() || side == facing.counterClockWise();
    }

    public static int lightLevelForState(BlockStateSnapshot state) {
        int lapisLight = LapisWireBlock.lightLevelForEnergy(state.get(ENERGY));
        int redstoneLight = state.get(REDSTONE_POWER) > 0 ? 7 : 0;
        return Math.max(lapisLight, redstoneLight);
    }

    public static int tintForState(BlockStateSnapshot state, int tintIndex) {
        return switch (tintIndex) {
            case 0 -> LapisWireBlock.colorForEnergyLevel(state.get(ENERGY));
            case 1 -> state.get(REDSTONE_POWER) > 0 ? REDSTONE_ON_COLOR : REDSTONE_OFF_COLOR;
            default -> 0xFFFFFF;
        };
    }
}
