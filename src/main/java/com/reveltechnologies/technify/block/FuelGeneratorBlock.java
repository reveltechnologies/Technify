package com.reveltechnologies.technify.block;

import com.reveltechnologies.revel_lib.api.Direction;
import com.reveltechnologies.revel_lib.api.InteractionResult;
import com.reveltechnologies.revel_lib.api.ResourceId;
import com.reveltechnologies.revel_lib.api.block.BlockBehavior;
import com.reveltechnologies.revel_lib.api.block.BlockRenderLayer;
import com.reveltechnologies.revel_lib.api.block.BlockSettings;
import com.reveltechnologies.revel_lib.api.block.BlockSoundGroup;
import com.reveltechnologies.revel_lib.api.block.BlockStateProperty;
import com.reveltechnologies.revel_lib.api.block.BlockUseContext;
import com.reveltechnologies.revel_lib.api.block.MiningTier;
import com.reveltechnologies.revel_lib.api.block.MiningTool;
import com.reveltechnologies.revel_lib.api.resource.BlockbenchModelSpec;
import com.reveltechnologies.technify.TechnifyMod;
import com.reveltechnologies.technify.api.BlockVariants;
import com.reveltechnologies.technify.registry.ModBlockEntities;
import com.reveltechnologies.technify.registry.ModBlocks;
import com.reveltechnologies.technify.registry.ModCreativeTabs;
import com.reveltechnologies.technify.registry.ModScreens;

/**
 * Generator variant of the {@link ElectricFurnaceBlock}. Has a single fuel input slot and
 * dynamically burns furnace fuels to generate energy for connected Technify systems.
 * Right-click with a charged Tech Pad to switch back to the Electric Furnace variant.
 */
public final class FuelGeneratorBlock {
    public static final BlockStateProperty<Direction> FACING = BlockStateProperty.horizontalFacing("facing");
    public static final BlockStateProperty<Boolean> BURNING = BlockStateProperty.bool("burning", false);

    private FuelGeneratorBlock() {
    }

    public static BlockSettings createSettings() {
        return BlockSettings.builder()
                .strength(3.5f, 5.0f)
                .requiresCorrectToolForDrops()
                .miningTool(MiningTool.PICKAXE)
                .miningTier(MiningTier.STONE)
                .soundGroup(BlockSoundGroup.METAL)
                .renderLayer(BlockRenderLayer.SOLID)
                .mapColorRgb(0x2C323E)
                .blockbenchModel(BlockbenchModelSpec.forBlock(ModBlocks.FUEL_GENERATOR)
                        .texture(ResourceId.of(TechnifyMod.MOD_ID, "blocks/fuel_generator_idle"))
                        .stateTexture("burning", "false", ResourceId.of(TechnifyMod.MOD_ID, "blocks/fuel_generator_idle"))
                        .stateTexture("burning", "true", ResourceId.of(TechnifyMod.MOD_ID, "blocks/fuel_generator_burning"))
                        .build())
                .dropsSelf()
                .addStateProperty(FACING)
                .addStateProperty(BURNING)
                .lightLevelProvider(state -> state.get(BURNING) ? 14 : 2)
                .blockEntity(ModBlockEntities.FUEL_GENERATOR)
                .screen(ModScreens.FUEL_GENERATOR)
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
