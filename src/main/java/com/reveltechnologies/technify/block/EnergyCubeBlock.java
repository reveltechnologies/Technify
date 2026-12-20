package com.reveltechnologies.technify.block;

import com.reveltechnologies.revel_lib.api.ResourceId;
import com.reveltechnologies.revel_lib.api.block.BlockModelSpec;
import com.reveltechnologies.revel_lib.api.block.BlockRenderLayer;
import com.reveltechnologies.revel_lib.api.block.BlockSettings;
import com.reveltechnologies.revel_lib.api.block.BlockSoundGroup;
import com.reveltechnologies.revel_lib.api.block.BlockStateProperty;
import com.reveltechnologies.revel_lib.api.block.MiningTier;
import com.reveltechnologies.revel_lib.api.block.MiningTool;
import com.reveltechnologies.revel_lib.api.blockentity.BlockEntityInstance;
import com.reveltechnologies.technify.TechnifyMod;
import com.reveltechnologies.technify.registry.ModBlockEntities;
import com.reveltechnologies.technify.registry.ModCreativeTabs;

import java.util.Map;
import java.util.Optional;

/**
 * Stationary energy storage block holding up to {@value EnergyCubeBlockEntity#CAPACITY} E.
 * Features a 5-stage side meter (animated at full charge), dynamic light level, and analog
 * comparator output proportional to stored charge.
 */
public final class EnergyCubeBlock {
    public static final BlockStateProperty<Integer> LEVEL = BlockStateProperty.integer("level", 0, 4, 0);

    private EnergyCubeBlock() {
    }

    public static BlockSettings createSettings() {
        ResourceId top = ResourceId.of(TechnifyMod.MOD_ID, "blocks/energy_cube_top");
        ResourceId side0 = ResourceId.of(TechnifyMod.MOD_ID, "blocks/energy_cube_side_0");
        ResourceId side1 = ResourceId.of(TechnifyMod.MOD_ID, "blocks/energy_cube_side_1");
        ResourceId side2 = ResourceId.of(TechnifyMod.MOD_ID, "blocks/energy_cube_side_2");
        ResourceId side3 = ResourceId.of(TechnifyMod.MOD_ID, "blocks/energy_cube_side_3");
        ResourceId side4 = ResourceId.of(TechnifyMod.MOD_ID, "blocks/energy_cube_side_4");

        BlockModelSpec model = BlockModelSpec.cubeBottomTop(side0, top, top)
                .withStateTextures("level", "0", Map.of("side", side0))
                .withStateTextures("level", "1", Map.of("side", side1))
                .withStateTextures("level", "2", Map.of("side", side2))
                .withStateTextures("level", "3", Map.of("side", side3))
                .withStateTextures("level", "4", Map.of("side", side4));

        return BlockSettings.builder()
                .strength(3.5f, 6.0f)
                .requiresCorrectToolForDrops()
                .miningTool(MiningTool.PICKAXE)
                .miningTier(MiningTier.IRON)
                .soundGroup(BlockSoundGroup.METAL)
                .renderLayer(BlockRenderLayer.SOLID)
                .mapColorRgb(0x2C323E)
                .model(model)
                .dropsSelf()
                .addStateProperty(LEVEL)
                .lightLevelProvider(state -> state.get(LEVEL) * 3)
                .comparatorOutput((world, pos, state) -> {
                    Optional<BlockEntityInstance> be = world.getBlockEntity(pos);
                    if (be.isPresent() && be.get() instanceof EnergyCubeBlockEntity cube) {
                        return cube.getComparatorOutput();
                    }
                    return 0;
                })
                .blockEntity(ModBlockEntities.ENERGY_CUBE)
                .creativeTab(ModCreativeTabs.TECHNIFY)
                .build();
    }
}
