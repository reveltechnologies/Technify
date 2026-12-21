package com.reveltechnologies.technify.block;

import com.reveltechnologies.revel_lib.api.Direction;
import com.reveltechnologies.revel_lib.api.ResourceId;
import com.reveltechnologies.revel_lib.api.block.BlockConnectionSpec;
import com.reveltechnologies.revel_lib.api.block.BlockRenderLayer;
import com.reveltechnologies.revel_lib.api.block.BlockSettings;
import com.reveltechnologies.revel_lib.api.block.BlockShape;
import com.reveltechnologies.revel_lib.api.block.BlockSoundGroup;
import com.reveltechnologies.revel_lib.api.block.BlockStateProperty;
import com.reveltechnologies.revel_lib.api.block.BlockStateSnapshot;
import com.reveltechnologies.revel_lib.api.block.PushReaction;
import com.reveltechnologies.technify.registry.ModBlockEntities;
import com.reveltechnologies.technify.registry.ModBlocks;

import java.util.Set;
public final class LapisWireBlock {
    public static final int MAX_VISUAL_LEVEL = 15;

    public static final BlockStateProperty<Integer> ENERGY =
            BlockStateProperty.integer("energy", 0, MAX_VISUAL_LEVEL, 0);

    public static final ResourceId LAPIS_LAZULI_ITEM = ResourceId.of("minecraft", "lapis_lazuli");
    public static final ResourceId LAPIS_BLOCK = ResourceId.minecraft("lapis_block");

    private static final Set<ResourceId> CONNECTABLE_BLOCKS = Set.of(
            ModBlocks.LAPIS_WIRE,
            LAPIS_BLOCK,
            ModBlocks.SOLAR_PANEL,
            ModBlocks.LIGHTNING_COLLECTOR,
            ModBlocks.MONITOR,
            ModBlocks.ENERGY_SWITCH,
            ModBlocks.ENERGY_ROUTER,
            ModBlocks.ENERGY_CROSSOVER,
            ModBlocks.ENERGY_COG,
            ModBlocks.KINETIC_COG,
            ModBlocks.HOLOGRAM_ARMOR_STAND,
            ModBlocks.HOLOGRAM_PLAYER_STAND,
            ModBlocks.HOLOGRAM_SLIM_STAND,
            ModBlocks.CHARGER,
            ModBlocks.ELECTRIC_FURNACE,
            ModBlocks.FUEL_GENERATOR,
            ModBlocks.THERMAL_GENERATOR,
            ModBlocks.ENERGY_CUBE,
            ModBlocks.ENERGY_LAMP,
            ModBlocks.TESLA_COIL
    );

    private static final int[] ENERGY_COLORS = buildColorPalette();

    private LapisWireBlock() {
    }

    public static BlockSettings createSettings() {
        return BlockSettings.builder()
                .instabreak()
                .noCollision()
                .noOcclusion()
                .pushReaction(PushReaction.DESTROY)
                .soundGroup(BlockSoundGroup.STONE)
                .renderLayer(BlockRenderLayer.CUTOUT)
                .shape(BlockShape.box(0, 0, 0, 16, 1, 16))
                .mapColorRgb(0x2455C8)
                .surfaceWireModel()
                .placedByItem(LAPIS_LAZULI_ITEM)
                .dropsItem(LAPIS_LAZULI_ITEM)
                .addStateProperty(ENERGY)
                .lightLevelProvider(state -> lightLevelForEnergy(state.get(ENERGY)))
                .tintProvider(state -> colorForEnergyLevel(state.get(ENERGY)))
                .connection(BlockConnectionSpec.builder(BlockConnectionSpec.Form.SURFACE_WIRE)
                        .thicknessPixels(4.0)
                        .climbBlocks(true)
                        .connectsTo(LapisWireBlock::canConnectToSide)
                        .build())
                .blockEntity(ModBlockEntities.LAPIS_WIRE)
                .build();
    }

    public static boolean canConnectTo(ResourceId neighborBlockId) {
        return neighborBlockId != null && CONNECTABLE_BLOCKS.contains(neighborBlockId);
    }

    public static boolean canConnectToSide(
            ResourceId neighborBlockId,
            BlockStateSnapshot neighborState,
            Direction sideOnNeighbor
    ) {
        if (ModBlocks.ENERGY_SWITCH.equals(neighborBlockId)) {
            Direction facing = neighborState.get(EnergySwitchBlock.FACING);
            return sideOnNeighbor == facing || sideOnNeighbor == facing.opposite();
        }
        if (ModBlocks.ENERGY_CROSSOVER.equals(neighborBlockId)) {
            Direction facing = neighborState.get(EnergyCrossoverBlock.FACING);
            return sideOnNeighbor == facing || sideOnNeighbor == facing.opposite();
        }
        if (ModBlocks.ENERGY_ROUTER.equals(neighborBlockId)) {
            Direction facing = neighborState.get(EnergyRouterBlock.FACING);
            if (sideOnNeighbor == facing.opposite()) {
                return true;
            }
            if (sideOnNeighbor == facing) {
                return neighborState.get(EnergyRouterBlock.OUT_FRONT);
            }
            if (sideOnNeighbor == facing.counterClockWise()) {
                return neighborState.get(EnergyRouterBlock.OUT_LEFT);
            }
            if (sideOnNeighbor == facing.clockWise()) {
                return neighborState.get(EnergyRouterBlock.OUT_RIGHT);
            }
            return false;
        }
        return canConnectTo(neighborBlockId);
    }
    public static int lightLevelForEnergy(int energyLevel) {
        return Math.max(0, Math.min(MAX_VISUAL_LEVEL, energyLevel));
    }
    public static int colorForEnergyLevel(int energyLevel) {
        int clamped = Math.max(0, Math.min(MAX_VISUAL_LEVEL, energyLevel));
        return ENERGY_COLORS[clamped];
    }

    private static int[] buildColorPalette() {
        int[] colors = new int[MAX_VISUAL_LEVEL + 1];
        colors[0] = 0x10205C;

        int startR = 0x1C, startG = 0x40, startB = 0xAF;
        int endR = 0x66, endG = 0xE0, endB = 0xFF;

        for (int level = 1; level <= MAX_VISUAL_LEVEL; level++) {
            float t = (float) (level - 1) / (float) (MAX_VISUAL_LEVEL - 1);
            int r = Math.round(startR + (endR - startR) * t);
            int g = Math.round(startG + (endG - startG) * t);
            int b = Math.round(startB + (endB - startB) * t);
            colors[level] = (r << 16) | (g << 8) | b;
        }
        return colors;
    }
}
