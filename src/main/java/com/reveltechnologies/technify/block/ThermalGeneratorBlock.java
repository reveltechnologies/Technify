package com.reveltechnologies.technify.block;

import com.reveltechnologies.revel_lib.api.Direction;
import com.reveltechnologies.revel_lib.api.InteractionResult;
import com.reveltechnologies.revel_lib.api.ResourceId;
import com.reveltechnologies.revel_lib.api.block.BlockBehavior;
import com.reveltechnologies.revel_lib.api.block.BlockModelSpec;
import com.reveltechnologies.revel_lib.api.block.BlockRenderLayer;
import com.reveltechnologies.revel_lib.api.block.BlockSettings;
import com.reveltechnologies.revel_lib.api.block.BlockSoundGroup;
import com.reveltechnologies.revel_lib.api.block.BlockStateProperty;
import com.reveltechnologies.revel_lib.api.block.BlockUseContext;
import com.reveltechnologies.revel_lib.api.block.MiningTier;
import com.reveltechnologies.revel_lib.api.block.MiningTool;
import com.reveltechnologies.technify.TechnifyMod;
import com.reveltechnologies.technify.api.BlockVariants;
import com.reveltechnologies.technify.registry.ModBlockEntities;
import com.reveltechnologies.technify.registry.ModCreativeTabs;

import java.util.Map;

/**
 * Passive geothermal generator (Tech Pad variant of {@link ElectricFurnaceBlock} and
 * {@link FuelGeneratorBlock}). Generates energy from adjacent lava and magma blocks.
 */
public final class ThermalGeneratorBlock {
    public static final BlockStateProperty<Direction> FACING = BlockStateProperty.horizontalFacing("facing");
    public static final BlockStateProperty<Boolean> ACTIVE = BlockStateProperty.bool("active", false);

    private ThermalGeneratorBlock() {
    }

    public static BlockSettings createSettings() {
        ResourceId top = ResourceId.of(TechnifyMod.MOD_ID, "blocks/thermal_generator_top");
        ResourceId side = ResourceId.of(TechnifyMod.MOD_ID, "blocks/thermal_generator_side");
        ResourceId frontOff = ResourceId.of(TechnifyMod.MOD_ID, "blocks/thermal_generator_off");
        ResourceId frontOn = ResourceId.of(TechnifyMod.MOD_ID, "blocks/thermal_generator_on");

        BlockModelSpec model = BlockModelSpec.orientable(side, frontOff, top)
                .withStateTextures("active", "false", Map.of("front", frontOff))
                .withStateTextures("active", "true", Map.of("front", frontOn));

        return BlockSettings.builder()
                .strength(3.5f, 5.0f)
                .requiresCorrectToolForDrops()
                .miningTool(MiningTool.PICKAXE)
                .miningTier(MiningTier.IRON)
                .soundGroup(BlockSoundGroup.METAL)
                .renderLayer(BlockRenderLayer.SOLID)
                .mapColorRgb(0x2C323E)
                .model(model)
                .dropsSelf()
                .addStateProperty(FACING)
                .addStateProperty(ACTIVE)
                .lightLevelProvider(state -> state.get(ACTIVE) ? 11 : 0)
                .blockEntity(ModBlockEntities.THERMAL_GENERATOR)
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
