package com.reveltechnologies.technify.block;

import com.reveltechnologies.revel_lib.api.BlockPos;
import com.reveltechnologies.revel_lib.api.Direction;
import com.reveltechnologies.revel_lib.api.ResourceId;
import com.reveltechnologies.revel_lib.api.blockentity.BlockEntityInstance;
import com.reveltechnologies.revel_lib.api.data.DataTag;
import com.reveltechnologies.revel_lib.api.world.WorldAccess;
import com.reveltechnologies.technify.api.energy.EnergyNetwork;
import com.reveltechnologies.technify.api.energy.EnergyStorage;
public final class LapisWireBlockEntity implements BlockEntityInstance, EnergyStorage {
    public static final long CAPACITY = 0L;
    public static final long TRANSFER_RATE = 250L;

    private int visualLevel;

    @Override
    public void tickServer(WorldAccess world, BlockPos pos) {
        EnergyNetwork.tickNetworkIfLeader(world, pos);
    }

    @Override
    public long getEnergy() {
        return 0L;
    }

    @Override
    public long getCapacity() {
        return 0L;
    }

    @Override
    public long insert(long maxAmount, boolean simulate) {
        return 0L;
    }

    @Override
    public long extract(long maxAmount, boolean simulate) {
        return 0L;
    }

    @Override
    public boolean canInsert() {
        return false;
    }

    @Override
    public boolean canExtract() {
        return false;
    }

    @Override
    public int getVisualLevel() {
        return visualLevel;
    }

    public boolean setVisualLevel(int level) {
        int clamped = Math.max(0, Math.min(LapisWireBlock.MAX_VISUAL_LEVEL, level));
        if (this.visualLevel != clamped) {
            this.visualLevel = clamped;
            return true;
        }
        return false;
    }

    @Override
    public void save(DataTag tag) {
    }

    @Override
    public void load(DataTag tag) {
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
