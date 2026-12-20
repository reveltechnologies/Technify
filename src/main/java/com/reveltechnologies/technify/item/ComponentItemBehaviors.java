package com.reveltechnologies.technify.item;

import com.reveltechnologies.revel_lib.api.BlockPos;
import com.reveltechnologies.revel_lib.api.Direction;
import com.reveltechnologies.revel_lib.api.InteractionResult;
import com.reveltechnologies.revel_lib.api.ResourceId;
import com.reveltechnologies.revel_lib.api.item.ItemBehavior;
import com.reveltechnologies.revel_lib.api.item.ItemStackData;
import com.reveltechnologies.revel_lib.api.item.ItemUseContext;
import com.reveltechnologies.revel_lib.api.world.WorldAccess;
import com.reveltechnologies.technify.api.energy.EnergyStorage;
import com.reveltechnologies.technify.api.energy.ItemBattery;

import java.util.Optional;

/**
 * Interactive right-click world behaviors for Technify's rechargeable components, tools,
 * and energy resources.
 */
public final class ComponentItemBehaviors {
    private static final ResourceId SPARK_PARTICLE = ResourceId.minecraft("electric_spark");
    private static final ResourceId CHIME_SOUND = ResourceId.minecraft("block.amethyst_block.chime");
    private static final ResourceId HIT_SOUND = ResourceId.minecraft("block.amethyst_block.hit");
    private static final ResourceId ERROR_SOUND = ResourceId.minecraft("block.note_block.bass");

    private ComponentItemBehaviors() {
    }

    /**
     * Portable rechargeable battery: right-click an {@link EnergyStorage} block to push energy
     * into it; sneak-right-click to siphon energy from it into the battery.
     */
    public static ItemBehavior portableBattery(long transferPerClick) {
        return new ItemBehavior() {
            @Override
            public InteractionResult onUseOnBlock(ItemUseContext context) {
                WorldAccess world = context.world();
                BlockPos pos = context.clickedPos();
                if (world == null || pos == null) {
                    return InteractionResult.PASS;
                }
                Optional<EnergyStorage> cap = findEnergyStorage(world, pos, context.clickedFace());
                if (cap.isEmpty()) {
                    return InteractionResult.PASS;
                }
                EnergyStorage storage = cap.get();
                ItemStackData held = context.heldItem();
                if (held.isEmpty()) {
                    return InteractionResult.PASS;
                }

                if (context.isSneaking() && storage.canExtract()) {
                    long available = storage.extract(transferPerClick, true);
                    if (available <= 0L) {
                        if (!context.isClientSide()) {
                            world.playSound(pos, ERROR_SOUND, 0.4f, 0.7f);
                        }
                        return InteractionResult.CONSUME;
                    }
                    ItemBattery.ChargeResult charged = ItemBattery.charge(held, available);
                    if (charged.accepted() > 0L) {
                        if (!context.isClientSide()) {
                            storage.extract(charged.accepted(), false);
                            context.setHeldItem(charged.stack());
                            world.markDirty(pos);
                            world.playSound(pos, CHIME_SOUND, 0.45f, 0.9f);
                            spawnFaceParticles(world, pos, context.clickedFace(), SPARK_PARTICLE, 5);
                        }
                    }
                    return InteractionResult.CONSUME;
                }

                if (storage.canInsert()) {
                    long energy = ItemBattery.getEnergy(held);
                    if (energy <= 0L) {
                        if (!context.isClientSide()) {
                            world.playSound(pos, ERROR_SOUND, 0.4f, 0.6f);
                        }
                        return InteractionResult.CONSUME;
                    }
                    long toInsert = Math.min(energy, transferPerClick);
                    long accepted = storage.insert(toInsert, true);
                    if (accepted > 0L) {
                        Optional<ItemStackData> drained = ItemBattery.consume(held, accepted);
                        if (drained.isPresent() && !context.isClientSide()) {
                            storage.insert(accepted, false);
                            context.setHeldItem(drained.get());
                            world.markDirty(pos);
                            world.playSound(pos, CHIME_SOUND, 0.45f, 1.35f);
                            spawnFaceParticles(world, pos, context.clickedFace(), SPARK_PARTICLE, 6);
                        }
                    }
                    return InteractionResult.CONSUME;
                }

                return InteractionResult.PASS;
            }
        };
    }

    /**
     * Consumable energy resource: right-click an {@link EnergyStorage} block to inject a burst
     * of energy, consuming one item from the stack.
     */
    public static ItemBehavior consumableEnergyKick(long energyAmount) {
        return new ItemBehavior() {
            @Override
            public InteractionResult onUseOnBlock(ItemUseContext context) {
                WorldAccess world = context.world();
                BlockPos pos = context.clickedPos();
                if (world == null || pos == null) {
                    return InteractionResult.PASS;
                }
                Optional<EnergyStorage> cap = findEnergyStorage(world, pos, context.clickedFace());
                if (cap.isEmpty() || !cap.get().canInsert()) {
                    return InteractionResult.PASS;
                }
                EnergyStorage storage = cap.get();
                long accepted = storage.insert(energyAmount, true);
                if (accepted <= 0L) {
                    return InteractionResult.PASS;
                }
                if (!context.isClientSide()) {
                    storage.insert(accepted, false);
                    ItemStackData held = context.heldItem();
                    if (!held.isEmpty()) {
                        context.setHeldItem(held.count() > 1 ? held.withCount(held.count() - 1) : ItemStackData.EMPTY);
                    }
                    world.markDirty(pos);
                    world.playSound(pos, HIT_SOUND, 0.5f, 1.4f);
                    spawnFaceParticles(world, pos, context.clickedFace(), SPARK_PARTICLE, 6);
                }
                return InteractionResult.CONSUME;
            }
        };
    }

    private static Optional<EnergyStorage> findEnergyStorage(WorldAccess world, BlockPos pos, Direction face) {
        Direction side = face != null ? face : Direction.UP;
        Optional<EnergyStorage> cap = world.getCapability(pos, EnergyStorage.CAPABILITY_ID, side);
        if (cap.isPresent()) {
            return cap;
        }
        return world.getCapability(pos, EnergyStorage.CAPABILITY_ID, Direction.UP);
    }

    private static void spawnFaceParticles(
            WorldAccess world,
            BlockPos pos,
            Direction face,
            ResourceId particle,
            int count
    ) {
        Direction f = face != null ? face : Direction.UP;
        double cx = pos.x() + 0.5 + f.stepX() * 0.55;
        double cy = pos.y() + 0.5 + f.stepY() * 0.55;
        double cz = pos.z() + 0.5 + f.stepZ() * 0.55;
        for (int i = 0; i < count; i++) {
            double a = (Math.PI * 2.0 * i) / count;
            world.spawnParticle(particle, cx, cy, cz, Math.cos(a) * 0.04, 0.04, Math.sin(a) * 0.04);
        }
    }
}
