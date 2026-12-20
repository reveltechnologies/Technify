package com.reveltechnologies.technify.block;

import com.reveltechnologies.revel_lib.api.BlockPos;
import com.reveltechnologies.revel_lib.api.Direction;
import com.reveltechnologies.revel_lib.api.ResourceId;
import com.reveltechnologies.revel_lib.api.block.BlockStateSnapshot;
import com.reveltechnologies.revel_lib.api.blockentity.BlockEntityInstance;
import com.reveltechnologies.revel_lib.api.world.WorldAccess;
import com.reveltechnologies.technify.api.energy.EnergyNetwork;
import com.reveltechnologies.technify.api.energy.EnergyStorage;
public final class MonitorBlockEntity implements BlockEntityInstance, EnergyStorage {
    private int tickCounter;
    private boolean powered;
    private int lastComparatorSignal;

    @Override
    public void tickServer(WorldAccess world, BlockPos pos) {
        tickCounter++;
        if (tickCounter != 1 && tickCounter % 5 != 0) {
            return;
        }
        EnergyNetwork.SystemSnapshot snap = EnergyNetwork.inspectSystem(world, pos);
        boolean hasEnergy = snap.totalEnergy() > 0L || snap.generationPerTick() > 0L;
        if (world.getBlockState(pos).get(MonitorBlock.POWERED) != hasEnergy) {
            world.setBlockStateProperty(pos, MonitorBlock.POWERED, hasEnergy);
        }
        this.powered = hasEnergy;

        int signal = computeComparatorSignal(snap);
        if (signal != lastComparatorSignal) {
            this.lastComparatorSignal = signal;
            world.updateComparatorOutput(pos);
        }
    }

    public boolean isPowered() {
        return powered;
    }

    public int getLastComparatorSignal() {
        return lastComparatorSignal;
    }
    public static int computeComparatorSignal(EnergyNetwork.SystemSnapshot snap) {
        if ((snap.totalEnergy() <= 0L && snap.generationPerTick() <= 0L) || snap.usagePerTick() <= 0L) {
            return 0;
        }
        if (snap.generationPerTick() <= 0L) {
            return 15;
        }
        double ratio = Math.min(1.0, (double) snap.usagePerTick() / (double) snap.generationPerTick());
        return Math.max(1, Math.min(15, (int) Math.round(ratio * 15.0)));
    }

    public static int getComparatorSignal(WorldAccess world, BlockPos pos, BlockStateSnapshot state) {
        return computeComparatorSignal(EnergyNetwork.inspectSystem(world, pos));
    }

    public EnergyNetwork.SystemSnapshot inspect(WorldAccess world, BlockPos pos) {
        return EnergyNetwork.inspectSystem(world, pos);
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
    @SuppressWarnings("unchecked")
    public <T> T getCapability(ResourceId capabilityId, Direction side) {
        if (EnergyStorage.CAPABILITY_ID.equals(capabilityId)) {
            return (T) this;
        }
        return null;
    }
}
