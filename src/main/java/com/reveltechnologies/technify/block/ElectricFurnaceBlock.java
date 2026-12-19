package com.reveltechnologies.technify.block;

import com.reveltechnologies.revel_lib.api.Direction;
import com.reveltechnologies.revel_lib.api.InteractionResult;
import com.reveltechnologies.revel_lib.api.ResourceId;
import com.reveltechnologies.revel_lib.api.block.BlockBehavior;
import com.reveltechnologies.revel_lib.api.block.BlockRenderLayer;
import com.reveltechnologies.revel_lib.api.block.BlockSettings;
import com.reveltechnologies.revel_lib.api.block.BlockSoundGroup;
import com.reveltechnologies.revel_lib.api.block.BlockStateProperty;
import com.reveltechnologies.revel_lib.api.block.BlockStateSnapshot;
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
 * Modern technological Electric Furnace. Consumes energy from a Technify system to smelt items
 * slightly faster than a vanilla furnace, with only an Input and Output slot (no fuel slot).
 * Changes texture and emitted light level based on working state and incoming energy sufficiency.
 */
public final class ElectricFurnaceBlock {
    public enum FurnaceStatus {
        OFFLINE,
        LOW_POWER,
        STANDBY,
        WORKING
    }

    public static final BlockStateProperty<Direction> FACING = BlockStateProperty.horizontalFacing("facing");
    public static final BlockStateProperty<FurnaceStatus> STATUS =
            BlockStateProperty.ofEnum("status", FurnaceStatus.class, FurnaceStatus.OFFLINE);

    private ElectricFurnaceBlock() {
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
                .blockbenchModel(BlockbenchModelSpec.forBlock(ModBlocks.ELECTRIC_FURNACE)
                        .texture(ResourceId.of(TechnifyMod.MOD_ID, "blocks/electric_furnace_standby"))
                        .stateTexture("status", "offline", ResourceId.of(TechnifyMod.MOD_ID, "blocks/electric_furnace_offline"))
                        .stateTexture("status", "low_power", ResourceId.of(TechnifyMod.MOD_ID, "blocks/electric_furnace_low_power"))
                        .stateTexture("status", "standby", ResourceId.of(TechnifyMod.MOD_ID, "blocks/electric_furnace_standby"))
                        .stateTexture("status", "working", ResourceId.of(TechnifyMod.MOD_ID, "blocks/electric_furnace_working"))
                        .build())
                .dropsSelf()
                .addStateProperty(FACING)
                .addStateProperty(STATUS)
                .lightLevelProvider(ElectricFurnaceBlock::lightLevelForState)
                .blockEntity(ModBlockEntities.ELECTRIC_FURNACE)
                .screen(ModScreens.ELECTRIC_FURNACE)
                .behavior(new BlockBehavior() {
                    @Override
                    public InteractionResult onUse(BlockUseContext context) {
                        return BlockVariants.tryOpenTechPad(context);
                    }
                })
                .creativeTab(ModCreativeTabs.TECHNIFY)
                .build();
    }

    public static int lightLevelForState(BlockStateSnapshot state) {
        return switch (state.get(STATUS)) {
            case OFFLINE -> 0;
            case LOW_POWER -> 3;
            case STANDBY -> 4;
            case WORKING -> 13;
        };
    }
}
