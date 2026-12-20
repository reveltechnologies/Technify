package com.reveltechnologies.technify.block;

import com.reveltechnologies.revel_lib.api.BlockPos;
import com.reveltechnologies.revel_lib.api.Direction;
import com.reveltechnologies.revel_lib.api.ResourceId;
import com.reveltechnologies.revel_lib.api.block.BlockBehavior;
import com.reveltechnologies.revel_lib.api.block.BlockEventContext;
import com.reveltechnologies.revel_lib.api.block.BlockRenderLayer;
import com.reveltechnologies.revel_lib.api.block.BlockSettings;
import com.reveltechnologies.revel_lib.api.block.BlockShape;
import com.reveltechnologies.revel_lib.api.block.BlockSoundGroup;
import com.reveltechnologies.revel_lib.api.block.BlockStateProperty;
import com.reveltechnologies.revel_lib.api.block.MiningTier;
import com.reveltechnologies.revel_lib.api.block.MiningTool;
import com.reveltechnologies.revel_lib.api.block.VoxelBox;
import com.reveltechnologies.revel_lib.api.resource.BlockbenchModelSpec;
import com.reveltechnologies.technify.TechnifyMod;
import com.reveltechnologies.technify.registry.ModBlocks;

/**
 * Retextured Technify lightning rod mounted directly on top of a {@link LightningCollectorBlock}.
 * Drops {@code minecraft:lightning_rod} when broken directly, emits light while flashing after a
 * lightning strike, and forwards lightning strike events to the collector beneath it.
 */
public final class CollectorRodBlock {
    public static final BlockStateProperty<Boolean> POWERED = BlockStateProperty.bool("powered", false);

    private CollectorRodBlock() {
    }

    public static BlockSettings createSettings() {
        ResourceId texIdle = ResourceId.of(TechnifyMod.MOD_ID, "blocks/collector_rod");
        ResourceId texPowered = ResourceId.of(TechnifyMod.MOD_ID, "blocks/collector_rod_powered");

        return BlockSettings.builder()
                .strength(3.0f, 6.0f)
                .requiresCorrectToolForDrops()
                .miningTool(MiningTool.PICKAXE)
                .miningTier(MiningTier.STONE)
                .soundGroup(BlockSoundGroup.METAL)
                .renderLayer(BlockRenderLayer.CUTOUT)
                .waterloggable()
                .mapColorRgb(0x38C6FF)
                .registerBlockItem(false)
                .shape(BlockShape.of(new VoxelBox(6.0 / 16.0, 0.0, 6.0 / 16.0, 10.0 / 16.0, 1.0, 10.0 / 16.0)))
                .blockbenchModel(BlockbenchModelSpec.forBlock(ModBlocks.COLLECTOR_ROD)
                        .texture(texIdle)
                        .stateTexture("powered", "false", texIdle)
                        .stateTexture("powered", "true", texPowered)
                        .autoItemModel(false)
                        .build())
                .dropsItem(LightningCollectorBlock.VANILLA_LIGHTNING_ROD)
                .addStateProperty(POWERED)
                .attractsLightning(true)
                .lightLevelProvider(state -> state.get(POWERED) ? 15 : 0)
                .behavior(new Behavior())
                .build();
    }

    private static final class Behavior implements BlockBehavior {
        @Override
        public void onLightningStrike(BlockEventContext context) {
            if (context.isClientSide()) {
                return;
            }
            BlockPos below = context.pos().relative(Direction.DOWN);
            context.world().getBlockEntity(below).ifPresent(be -> {
                if (be instanceof LightningCollectorBlockEntity collector) {
                    collector.onLightningHit(context.world(), below);
                }
            });
        }
    }
}
