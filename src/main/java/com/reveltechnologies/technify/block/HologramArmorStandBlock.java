package com.reveltechnologies.technify.block;

import com.reveltechnologies.revel_lib.api.BlockPos;
import com.reveltechnologies.revel_lib.api.Direction;
import com.reveltechnologies.revel_lib.api.InteractionResult;
import com.reveltechnologies.revel_lib.api.ResourceId;
import com.reveltechnologies.revel_lib.api.Vec3;
import com.reveltechnologies.revel_lib.api.block.BlockBehavior;
import com.reveltechnologies.revel_lib.api.block.BlockEventContext;
import com.reveltechnologies.revel_lib.api.block.BlockRenderLayer;
import com.reveltechnologies.revel_lib.api.block.BlockSettings;
import com.reveltechnologies.revel_lib.api.block.BlockShape;
import com.reveltechnologies.revel_lib.api.block.BlockSoundGroup;
import com.reveltechnologies.revel_lib.api.block.BlockStateProperty;
import com.reveltechnologies.revel_lib.api.block.BlockUseContext;
import com.reveltechnologies.revel_lib.api.block.MiningTier;
import com.reveltechnologies.revel_lib.api.block.MiningTool;
import com.reveltechnologies.revel_lib.api.blockentity.BlockEntityInstance;
import com.reveltechnologies.revel_lib.api.item.EquipmentSlot;
import com.reveltechnologies.revel_lib.api.item.ItemStackData;
import com.reveltechnologies.revel_lib.api.resource.BlockbenchModelSpec;
import com.reveltechnologies.revel_lib.api.world.WorldAccess;
import com.reveltechnologies.technify.TechnifyMod;
import com.reveltechnologies.technify.api.BlockVariants;
import com.reveltechnologies.technify.registry.ModBlockEntities;
import com.reveltechnologies.technify.registry.ModBlocks;
import com.reveltechnologies.technify.registry.ModCreativeTabs;

import java.util.Optional;
public final class HologramArmorStandBlock {
    public static final BlockStateProperty<Direction> FACING = BlockStateProperty.horizontalFacing("facing");
    public static final BlockStateProperty<Boolean> POWERED = BlockStateProperty.bool("powered", false);

    public static final ResourceId HOLOGRAM_MODEL =
            BlockbenchModelSpec.partModelId(ModBlocks.HOLOGRAM_ARMOR_STAND, "hologram");
    public static final ResourceId PLAYER_HOLOGRAM_MODEL =
            BlockbenchModelSpec.partModelId(ModBlocks.HOLOGRAM_PLAYER_STAND, "hologram");
    public static final ResourceId SLIM_HOLOGRAM_MODEL =
            BlockbenchModelSpec.partModelId(ModBlocks.HOLOGRAM_SLIM_STAND, "hologram");

    private static final BlockShape BASE_SHAPE = BlockShape.box(1, 0, 1, 15, 4, 15);
    private static final BlockShape ACTIVE_SHAPE = BlockShape.union(
            BASE_SHAPE,
            BlockShape.box(3, 4, 5, 13, 16, 11)
    );
    private static final BlockShape TOP_SHAPE = BlockShape.box(3, 0, 5, 13, 14, 11);

    private static final EquipmentSlot[] REMOVE_ORDER = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };
    private static final EquipmentSlot[] REMOVE_ORDER_SNEAK = {
            EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD
    };

    private static final ResourceId EQUIP_SOUND = ResourceId.minecraft("item.armor.equip_generic");

    private HologramArmorStandBlock() {
    }

    public static boolean isHologramStand(ResourceId id) {
        return ModBlocks.HOLOGRAM_ARMOR_STAND.equals(id)
                || ModBlocks.HOLOGRAM_PLAYER_STAND.equals(id)
                || ModBlocks.HOLOGRAM_SLIM_STAND.equals(id);
    }

    public static BlockSettings createSettings() {
        return createSettings(ModBlocks.HOLOGRAM_ARMOR_STAND);
    }

    public static BlockSettings createSettings(ResourceId blockId) {
        return BlockSettings.builder()
                .strength(2.5f, 4.0f)
                .requiresCorrectToolForDrops()
                .miningTool(MiningTool.PICKAXE)
                .miningTier(MiningTier.STONE)
                .soundGroup(BlockSoundGroup.METAL)
                .renderLayer(BlockRenderLayer.TRANSLUCENT)
                .noOcclusion()
                .waterloggable()
                .connectableByNeighbors(false)
                .collisionShape(BASE_SHAPE)
                .shapeProvider(state -> state.get(POWERED) ? ACTIVE_SHAPE : BASE_SHAPE)
                .mapColorRgb(0x2D3442)
                .blockbenchModel(BlockbenchModelSpec.forBlock(blockId)
                        .texture(ResourceId.of(TechnifyMod.MOD_ID, "blocks/hologram_armor_stand_on"))
                        .stateTexture("powered", "false", ResourceId.of(TechnifyMod.MOD_ID, "blocks/hologram_armor_stand_off"))
                        .stateTexture("powered", "true", ResourceId.of(TechnifyMod.MOD_ID, "blocks/hologram_armor_stand_on"))
                        .baseGroup("Base")
                        .partGroup("hologram", "Hologram")
                        .build())
                .dropsSelf()
                .addStateProperty(FACING)
                .addStateProperty(POWERED)
                .lightLevelProvider(state -> state.get(POWERED) ? 9 : 0)
                .blockEntity(ModBlockEntities.HOLOGRAM_ARMOR_STAND)
                .behavior(new BlockBehavior() {
                    @Override
                    public InteractionResult onUse(BlockUseContext context) {
                        return handleUse(context);
                    }

                    @Override
                    public void onPlace(BlockEventContext context) {
                        if (context.isClientSide()) {
                            return;
                        }
                        WorldAccess world = context.world();
                        BlockPos pos = context.pos();
                        BlockPos above = pos.relative(Direction.UP);
                        if (world.isAir(above)) {
                            world.setBlock(above, ModBlocks.HOLOGRAM_STAND_TOP);
                        } else if (!ModBlocks.HOLOGRAM_STAND_TOP.equals(world.getBlockId(above))) {
                            world.removeBlock(pos);
                            world.dropItem(new Vec3(pos.x() + 0.5, pos.y() + 0.5, pos.z() + 0.5), ItemStackData.of(context.blockId(), 1));
                        }
                    }

                    @Override
                    public void onBreak(BlockEventContext context) {
                        if (context.isClientSide()) {
                            return;
                        }
                        WorldAccess world = context.world();
                        BlockPos pos = context.pos();
                        if (isHologramStand(world.getBlockId(pos))) {
                            return;
                        }
                        world.getBlockEntity(pos).ifPresent(be -> {
                            if (be instanceof HologramArmorStandBlockEntity stand) {
                                Vec3 dropPos = new Vec3(pos.x() + 0.5, pos.y() + 0.5, pos.z() + 0.5);
                                for (EquipmentSlot slot : EquipmentSlot.values()) {
                                    ItemStackData armor = stand.getArmor(slot);
                                    if (!armor.isEmpty()) {
                                        world.dropItem(dropPos, armor);
                                    }
                                }
                            }
                        });
                        BlockPos above = pos.relative(Direction.UP);
                        if (ModBlocks.HOLOGRAM_STAND_TOP.equals(world.getBlockId(above))) {
                            world.removeBlock(above);
                        }
                    }
                })
                .creativeTab(ModCreativeTabs.TECHNIFY)
                .build();
    }

    public static BlockSettings createTopSettings() {
        return BlockSettings.builder()
                .strength(2.5f, 4.0f)
                .requiresCorrectToolForDrops()
                .miningTool(MiningTool.PICKAXE)
                .miningTier(MiningTier.STONE)
                .soundGroup(BlockSoundGroup.METAL)
                .renderLayer(BlockRenderLayer.TRANSLUCENT)
                .noOcclusion()
                .noCollision()
                .waterloggable()
                .connectableByNeighbors(false)
                .registerBlockItem(false)
                .shape(TOP_SHAPE)
                .mapColorRgb(0x2D3442)
                .blockbenchModel(BlockbenchModelSpec.forBlock(ModBlocks.HOLOGRAM_STAND_TOP)
                        .texture(ResourceId.of(TechnifyMod.MOD_ID, "blocks/hologram_armor_stand_on"))
                        .autoItemModel(false)
                        .build())
                .behavior(new BlockBehavior() {
                    @Override
                    public InteractionResult onUse(BlockUseContext context) {
                        BlockPos below = context.pos().relative(Direction.DOWN);
                        ResourceId belowId = context.world().getBlockId(below);
                        if (!isHologramStand(belowId)) {
                            return InteractionResult.PASS;
                        }
                        BlockUseContext forwarded = new BlockUseContext(
                                context.world(),
                                belowId,
                                below,
                                context.hitFace(),
                                context.isClientSide(),
                                context.isSneaking(),
                                context.heldItem(),
                                context::setHeldItem
                        );
                        return handleUse(forwarded);
                    }

                    @Override
                    public void onBreak(BlockEventContext context) {
                        if (context.isClientSide()) {
                            return;
                        }
                        WorldAccess world = context.world();
                        BlockPos below = context.pos().relative(Direction.DOWN);
                        ResourceId belowId = world.getBlockId(below);
                        if (isHologramStand(belowId)) {
                            world.dropItem(new Vec3(below.x() + 0.5, below.y() + 0.5, below.z() + 0.5), ItemStackData.of(belowId, 1));
                            world.removeBlock(below);
                        }
                    }

                    @Override
                    public void onNeighborChanged(BlockEventContext context) {
                        if (context.isClientSide()) {
                            return;
                        }
                        BlockPos below = context.pos().relative(Direction.DOWN);
                        if (!isHologramStand(context.world().getBlockId(below))) {
                            context.world().removeBlock(context.pos());
                        }
                    }
                })
                .build();
    }

    private static InteractionResult handleUse(BlockUseContext context) {
        InteractionResult padResult = BlockVariants.tryOpenTechPad(context);
        if (padResult != InteractionResult.PASS) {
            return padResult;
        }
        Optional<BlockEntityInstance> beOpt = context.world().getBlockEntity(context.pos());
        if (beOpt.isEmpty() || !(beOpt.get() instanceof HologramArmorStandBlockEntity stand)) {
            return InteractionResult.PASS;
        }
        if (!stand.isHologramActive()) {
            return InteractionResult.PASS;
        }

        ItemStackData held = context.heldItem();
        if (!held.isEmpty()) {
            Optional<EquipmentSlot> slotOpt = HologramArmorStandBlockEntity.resolveArmorSlot(context.world(), held.itemId());
            if (slotOpt.isEmpty()) {
                return InteractionResult.PASS;
            }
            EquipmentSlot slot = slotOpt.get();
            ItemStackData prev = stand.getArmor(slot);
            if (!prev.isEmpty() && held.count() > 1) {
                return InteractionResult.PASS;
            }
            if (!context.isClientSide()) {
                stand.setArmor(slot, held.withCount(1));
                if (!prev.isEmpty()) {
                    context.setHeldItem(prev);
                } else {
                    context.setHeldItem(held.count() > 1 ? held.withCount(held.count() - 1) : ItemStackData.EMPTY);
                }
                context.world().markDirty(context.pos());
                context.world().syncBlockEntity(context.pos());
                context.world().playSound(context.pos(), EQUIP_SOUND, 0.7f, 1.15f);
            }
            return InteractionResult.SUCCESS;
        }

        EquipmentSlot[] order = context.isSneaking() ? REMOVE_ORDER_SNEAK : REMOVE_ORDER;
        for (EquipmentSlot slot : order) {
            ItemStackData existing = stand.getArmor(slot);
            if (!existing.isEmpty()) {
                if (!context.isClientSide()) {
                    stand.setArmor(slot, ItemStackData.EMPTY);
                    context.setHeldItem(existing);
                    context.world().markDirty(context.pos());
                    context.world().syncBlockEntity(context.pos());
                    context.world().playSound(context.pos(), EQUIP_SOUND, 0.7f, 0.9f);
                }
                return InteractionResult.SUCCESS;
            }
        }

        return InteractionResult.PASS;
    }
}
