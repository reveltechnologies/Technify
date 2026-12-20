package com.reveltechnologies.technify.block;

import com.reveltechnologies.revel_lib.api.BlockPos;
import com.reveltechnologies.revel_lib.api.Direction;
import com.reveltechnologies.revel_lib.api.ResourceId;
import com.reveltechnologies.revel_lib.api.blockentity.BlockEntityInstance;
import com.reveltechnologies.revel_lib.api.data.DataTag;
import com.reveltechnologies.revel_lib.api.world.WorldAccess;
import com.reveltechnologies.technify.api.energy.EnergyStorage;
public final class EnergyLampBlockEntity implements BlockEntityInstance, EnergyStorage {
    public static final long CAPACITY = 0L;
    public static final long MAX_INSERT_PER_TICK = 20L;
    public static final long ENERGY_PER_TICK = 1L;

    private static final String TAG_LIT = "lit";

    private long receivedThisTick;
    private boolean lit;

    @Override
    public void tickServer(WorldAccess world, BlockPos pos) {
        lit = receivedThisTick >= ENERGY_PER_TICK;
        receivedThisTick = 0L;

        if (world.getBlockState(pos).get(EnergyLampBlock.LIT) != lit) {
            world.setBlockStateProperty(pos, EnergyLampBlock.LIT, lit);
        }
    }

    public boolean isLit() {
        return lit;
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
        if (maxAmount <= 0L) {
            return 0L;
        }
        long needed = Math.max(0L, ENERGY_PER_TICK - receivedThisTick);
        long accepted = Math.min(needed, maxAmount);
        if (!simulate && accepted > 0L) {
            receivedThisTick += accepted;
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
        tag.putBoolean(TAG_LIT, lit);
    }

    @Override
    public void load(DataTag tag) {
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
