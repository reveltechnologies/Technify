package com.reveltechnologies.technify.block;

import com.reveltechnologies.revel_lib.api.BlockPos;
import com.reveltechnologies.revel_lib.api.Direction;
import com.reveltechnologies.revel_lib.api.ResourceId;
import com.reveltechnologies.revel_lib.api.blockentity.BlockEntityInstance;
import com.reveltechnologies.revel_lib.api.data.DataTag;
import com.reveltechnologies.revel_lib.api.world.WorldAccess;
import com.reveltechnologies.technify.api.energy.EnergyStorage;

/**
 * Block entity for {@link EnergyLampBlock}. Stores a small local energy buffer and consumes
 * {@value #ENERGY_PER_TICK} E/t while lit.
 */
public final class EnergyLampBlockEntity implements BlockEntityInstance, EnergyStorage {
    public static final long CAPACITY = 200L;
    public static final long MAX_INSERT_PER_TICK = 20L;
    public static final long ENERGY_PER_TICK = 1L;

    private static final String TAG_ENERGY = "energy";
    private static final String TAG_LIT = "lit";

    private long energy;
    private boolean lit;

    @Override
    public void tickServer(WorldAccess world, BlockPos pos) {
        if (energy >= ENERGY_PER_TICK) {
            energy -= ENERGY_PER_TICK;
            lit = true;
            world.markDirty(pos);
        } else {
            lit = false;
        }

        if (world.getBlockState(pos).get(EnergyLampBlock.LIT) != lit) {
            world.setBlockStateProperty(pos, EnergyLampBlock.LIT, lit);
        }
    }

    public boolean isLit() {
        return lit;
    }

    @Override
    public long getEnergy() {
        return energy;
    }

    @Override
    public long getCapacity() {
        return CAPACITY;
    }

    @Override
    public long insert(long maxAmount, boolean simulate) {
        if (maxAmount <= 0L) {
            return 0L;
        }
        long accepted = Math.min(CAPACITY - energy, Math.min(maxAmount, MAX_INSERT_PER_TICK));
        if (!simulate && accepted > 0L) {
            energy += accepted;
        }
        return accepted;
    }

    @Override
    public long extract(long maxAmount, boolean simulate) {
        return 0L;
    }

    @Override
    public boolean canInsert() {
        return true;
    }

    @Override
    public boolean canExtract() {
        return false;
    }

    @Override
    public long getUsagePerTick(WorldAccess world, BlockPos pos) {
        return lit ? ENERGY_PER_TICK : 0L;
    }

    @Override
    public void save(DataTag tag) {
        tag.putLong(TAG_ENERGY, energy);
        tag.putBoolean(TAG_LIT, lit);
    }

    @Override
    public void load(DataTag tag) {
        this.energy = Math.max(0L, Math.min(CAPACITY, tag.getLong(TAG_ENERGY, 0L)));
        this.lit = tag.getBoolean(TAG_LIT, false);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T> T getCapability(ResourceId capabilityId, Direction side) {
        if (EnergyStorage.CAPABILITY_ID.equals(capabilityId)) {
            return (T) this;
        }
        return null;
    }
}
