package com.reveltechnologies.technify.block;

import com.reveltechnologies.revel_lib.api.BlockPos;
import com.reveltechnologies.revel_lib.api.Direction;
import com.reveltechnologies.revel_lib.api.ResourceId;
import com.reveltechnologies.revel_lib.api.block.BlockBehavior;
import com.reveltechnologies.revel_lib.api.block.BlockEventContext;
import com.reveltechnologies.revel_lib.api.block.BlockModelSpec;
import com.reveltechnologies.revel_lib.api.block.BlockRenderLayer;
import com.reveltechnologies.revel_lib.api.block.BlockSettings;
import com.reveltechnologies.revel_lib.api.block.BlockSoundGroup;
import com.reveltechnologies.revel_lib.api.block.BlockStateProperty;
import com.reveltechnologies.revel_lib.api.block.BlockStateSnapshot;
import com.reveltechnologies.revel_lib.api.block.MiningTier;
import com.reveltechnologies.revel_lib.api.block.MiningTool;
import com.reveltechnologies.technify.TechnifyMod;
import com.reveltechnologies.technify.registry.ModBlockEntities;
import com.reveltechnologies.technify.registry.ModBlocks;
import com.reveltechnologies.technify.registry.ModCreativeTabs;

import java.util.Map;

/**
 * High-voltage Lightning Collector block. Captures lightning strikes via a rod mounted on top,
 * stores a large burst of energy, displays charge level on both its side meter texture and
 * Diagnostic Scanner / Visor HUD, and slowly discharges energy into connected systems while
 * passively decaying regardless of usage.
 *
 * <p>On Minecraft versions that include {@code minecraft:lightning_rod}, the collector requires
 * a player-placed copper lightning rod on top (automatically retextured to {@link CollectorRodBlock}).
 * Breaking the collector restores the vanilla copper rod without breaking it. On older versions
 * where {@code minecraft:lightning_rod} does not exist, the collector automatically includes its
 * own built-in rod when placed and removes it when broken.</p>
 */
public final class LightningCollectorBlock {
    public static final ResourceId VANILLA_LIGHTNING_ROD = ResourceId.minecraft("lightning_rod");
    public static final BlockStateProperty<Integer> CHARGE = BlockStateProperty.integer("charge", 0, 4, 0);

    private LightningCollectorBlock() {
    }

    public static BlockSettings createSettings() {
        ResourceId top = ResourceId.of(TechnifyMod.MOD_ID, "blocks/lightning_collector_top");
        ResourceId bottom = ResourceId.of(TechnifyMod.MOD_ID, "blocks/lightning_collector_bottom");
        ResourceId side0 = ResourceId.of(TechnifyMod.MOD_ID, "blocks/lightning_collector_side_0");
        ResourceId side1 = ResourceId.of(TechnifyMod.MOD_ID, "blocks/lightning_collector_side_1");
        ResourceId side2 = ResourceId.of(TechnifyMod.MOD_ID, "blocks/lightning_collector_side_2");
        ResourceId side3 = ResourceId.of(TechnifyMod.MOD_ID, "blocks/lightning_collector_side_3");
        ResourceId side4 = ResourceId.of(TechnifyMod.MOD_ID, "blocks/lightning_collector_side_4");

        BlockModelSpec model = BlockModelSpec.cubeBottomTop(side0, bottom, top)
                .withStateTextures("charge", "0", Map.of("side", side0))
                .withStateTextures("charge", "1", Map.of("side", side1))
                .withStateTextures("charge", "2", Map.of("side", side2))
                .withStateTextures("charge", "3", Map.of("side", side3))
                .withStateTextures("charge", "4", Map.of("side", side4));

        return BlockSettings.builder()
                .strength(3.5f, 6.0f)
                .requiresCorrectToolForDrops()
                .miningTool(MiningTool.PICKAXE)
                .miningTier(MiningTier.STONE)
                .soundGroup(BlockSoundGroup.METAL)
                .renderLayer(BlockRenderLayer.SOLID)
                .mapColorRgb(0x2C323E)
                .model(model)
                .dropsSelf()
                .addStateProperty(CHARGE)
                .lightLevelProvider(LightningCollectorBlock::lightLevelForCharge)
                .blockEntity(ModBlockEntities.LIGHTNING_COLLECTOR)
                .behavior(new Behavior())
                .creativeTab(ModCreativeTabs.TECHNIFY)
                .build();
    }

    public static int lightLevelForCharge(BlockStateSnapshot state) {
        return switch (state.get(CHARGE)) {
            case 1 -> 4;
            case 2 -> 8;
            case 3 -> 11;
            case 4 -> 15;
            default -> 0;
        };
    }

    private static final class Behavior implements BlockBehavior {
        @Override
        public void onPlace(BlockEventContext context) {
            if (context.isClientSide()) {
                return;
            }
            if (!context.world().isBlockRegistered(VANILLA_LIGHTNING_ROD)) {
                BlockPos above = context.pos().relative(Direction.UP);
                if (context.world().isAir(above)) {
                    context.world().setBlock(above, ModBlocks.COLLECTOR_ROD);
                }
            }
        }

        @Override
        public void onBreak(BlockEventContext context) {
            if (context.isClientSide()) {
                return;
            }
            BlockPos above = context.pos().relative(Direction.UP);
            if (!ModBlocks.COLLECTOR_ROD.equals(context.world().getBlockId(above))) {
                return;
            }
            if (context.world().isBlockRegistered(VANILLA_LIGHTNING_ROD)) {
                // Restore the player's vanilla copper lightning rod without breaking it
                context.world().setBlock(above, VANILLA_LIGHTNING_ROD);
            } else {
                // Legacy version without vanilla lightning rod: remove the built-in rod too
                context.world().removeBlock(above);
            }
        }
    }
}
