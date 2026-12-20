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
import com.reveltechnologies.revel_lib.api.block.BlockStateSnapshot;
import com.reveltechnologies.revel_lib.api.block.BlockUseContext;
import com.reveltechnologies.revel_lib.api.block.MiningTier;
import com.reveltechnologies.revel_lib.api.block.MiningTool;
import com.reveltechnologies.revel_lib.api.blockentity.BlockEntityInstance;
import com.reveltechnologies.revel_lib.api.item.ItemStackData;
import com.reveltechnologies.revel_lib.api.resource.BlockbenchModelSpec;
import com.reveltechnologies.technify.TechnifyMod;
import com.reveltechnologies.technify.api.energy.ItemBattery;
import com.reveltechnologies.technify.registry.ModBlockEntities;
import com.reveltechnologies.technify.registry.ModBlocks;
import com.reveltechnologies.technify.registry.ModCreativeTabs;

import java.util.Optional;

/**
 * Energy Charger dock for rechargeable Technify items (such as the Diagnostic Scanner).
 * Right-click to place a rechargeable item into the top cradle or retrieve it. Displays the
 * placed item inside the charging prongs and renders a live glowing battery % bar on the front.
 */
public final class ChargerBlock {
    public static final BlockStateProperty<Direction> FACING = BlockStateProperty.horizontalFacing("facing");
    public static final BlockStateProperty<Boolean> POWERED = BlockStateProperty.bool("powered", false);
    public static final BlockStateProperty<Boolean> CHARGING = BlockStateProperty.bool("charging", false);

    public static final ResourceId CHARGE_BAR_MODEL =
            BlockbenchModelSpec.partModelId(ModBlocks.CHARGER, "charge_bar");

    private static final BlockShape SHAPE = BlockShape.union(
            BlockShape.box(0, 0, 0, 16, 12, 16),
            BlockShape.box(5, 12, 6, 11, 21, 10)
    );

    private ChargerBlock() {
    }

    public static BlockSettings createSettings() {
        return BlockSettings.builder()
                .strength(2.5f, 4.0f)
                .requiresCorrectToolForDrops()
                .miningTool(MiningTool.PICKAXE)
                .miningTier(MiningTier.STONE)
                .soundGroup(BlockSoundGroup.METAL)
                .renderLayer(BlockRenderLayer.CUTOUT)
                .noOcclusion()
                .waterloggable()
                .shape(SHAPE)
                .mapColorRgb(0x2D3442)
                .blockbenchModel(BlockbenchModelSpec.forBlock(ModBlocks.CHARGER)
                        .texture(ResourceId.of(TechnifyMod.MOD_ID, "blocks/charger_on"))
                        .stateTexture("powered", "false", ResourceId.of(TechnifyMod.MOD_ID, "blocks/charger_off"))
                        .stateTexture("powered", "true", ResourceId.of(TechnifyMod.MOD_ID, "blocks/charger_on"))
                        .baseGroup("Base")
                        .partGroup("charge_bar", "ChargeBar")
                        .build())
                .dropsSelf()
                .addStateProperty(FACING)
                .addStateProperty(POWERED)
                .addStateProperty(CHARGING)
                .lightLevelProvider(ChargerBlock::lightLevelForState)
                .blockEntity(ModBlockEntities.CHARGER)
                .behavior(new BlockBehavior() {
                    @Override
                    public InteractionResult onUse(BlockUseContext context) {
                        return handleUse(context);
                    }
                })
                .creativeTab(ModCreativeTabs.TECHNIFY)
                .build();
    }

    public static int lightLevelForState(BlockStateSnapshot state) {
        if (!state.get(POWERED)) {
            return 0;
        }
        return state.get(CHARGING) ? 10 : 5;
    }

    private static InteractionResult handleUse(BlockUseContext context) {
        Optional<BlockEntityInstance> beOpt = context.world().getBlockEntity(context.pos());
        if (beOpt.isEmpty() || !(beOpt.get() instanceof ChargerBlockEntity charger)) {
            return InteractionResult.PASS;
        }

        ItemStackData held = context.heldItem();
        ItemStackData stored = charger.getStoredItem();

        if (stored.isEmpty()) {
            if (!ItemBattery.isRechargeable(held)) {
                return InteractionResult.PASS;
            }
            if (!context.isClientSide()) {
                charger.setStoredItem(held.withCount(1));
                context.setHeldItem(held.count() > 1 ? held.withCount(held.count() - 1) : ItemStackData.EMPTY);
                context.world().markDirty(context.pos());
                context.world().syncBlockEntity(context.pos());
            }
            return InteractionResult.SUCCESS;
        }

        // Charger currently holds an item: return to empty hand or swap with another rechargeable item
        if (held.isEmpty()) {
            if (!context.isClientSide()) {
                context.setHeldItem(stored);
                charger.setStoredItem(ItemStackData.EMPTY);
                context.world().markDirty(context.pos());
                context.world().syncBlockEntity(context.pos());
            }
            return InteractionResult.SUCCESS;
        }

        if (ItemBattery.isRechargeable(held) && held.count() == 1) {
            if (!context.isClientSide()) {
                charger.setStoredItem(held);
                context.setHeldItem(stored);
                context.world().markDirty(context.pos());
                context.world().syncBlockEntity(context.pos());
            }
            return InteractionResult.SUCCESS;
        }

        return InteractionResult.PASS;
    }
}
