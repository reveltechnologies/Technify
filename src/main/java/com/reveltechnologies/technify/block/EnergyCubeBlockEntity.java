package com.reveltechnologies.technify.block;

import com.reveltechnologies.revel_lib.api.BlockPos;
import com.reveltechnologies.revel_lib.api.Direction;
import com.reveltechnologies.revel_lib.api.ResourceId;
import com.reveltechnologies.revel_lib.api.blockentity.BlockEntityInstance;
import com.reveltechnologies.revel_lib.api.data.DataTag;
import com.reveltechnologies.revel_lib.api.world.WorldAccess;
import com.reveltechnologies.technify.api.energy.EnergyNetwork;
import com.reveltechnologies.technify.api.energy.EnergyStorage;
public final class EnergyCubeBlockEntity implements BlockEntityInstance, EnergyStorage {
    public static final long CAPACITY = 250_000L;
    public static final long MAX_TRANSFER_PER_TICK = 500L;

    private static final String TAG_ENERGY = "energy";

    private long energy;
    private int lastLevel = -1;
    private int lastComparator = -1;
    private long lastSyncedEnergy = -1L;

    @Override
    public void tickServer(WorldAccess world, BlockPos pos) {
        EnergyNetwork.tickNetworkIfLeader(world, pos);
        int level = computeLevel(energy);
        int comp = getComparatorOutput();
        if (level != lastLevel) {
            lastLevel = level;
            if (world.getBlockState(pos).get(EnergyCubeBlock.LEVEL) != level) {
                world.setBlockStateProperty(pos, EnergyCubeBlock.LEVEL, level);
            }
        }
        if (comp != lastComparator) {
            lastComparator = comp;
            world.updateComparatorOutput(pos);
        }
        if (energy != lastSyncedEnergy) {
            lastSyncedEnergy = energy;
            world.markDirty(pos);
            world.syncBlockEntity(pos);
        }
    }

    public int getComparatorOutput() {
        if (energy <= 0L) {
            return 0;
        }
        return Math.min(15, Math.max(1, (int) Math.round((energy * 15.0) / CAPACITY)));
    }

    private static int computeLevel(long stored) {
        if (stored <= 0L) return 0;
        double ratio = (double) stored / (double) CAPACITY;
        if (ratio <= 0.25) return 1;
        if (ratio <= 0.50) return 2;
        if (ratio <= 0.75) return 3;
        return 4;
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
        long accepted = Math.min(CAPACITY - energy, Math.min(maxAmount, MAX_TRANSFER_PER_TICK));
        if (!simulate && accepted > 0L) {
            energy += accepted;
        }
        return accepted;
    }

    @Override
    public long extract(long maxAmount, boolean simulate) {
        if (maxAmount <= 0L || energy <= 0L) {
            return 0L;
        }
        long extracted = Math.min(energy, Math.min(maxAmount, MAX_TRANSFER_PER_TICK));
        if (!simulate && extracted > 0L) {
            energy -= extracted;
        }
        return extracted;
    }

    @Override
    public boolean canInsert() {
        return true;
    }

    @Override
    public boolean canExtract() {
        return true;
    }

    @Override
    public void save(DataTag tag) {
        tag.putLong(TAG_ENERGY, energy);
    }

    @Override
    public void load(DataTag tag) {
        this.energy = Math.max(0L, Math.min(CAPACITY, tag.getLong(TAG_ENERGY, 0L)));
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
