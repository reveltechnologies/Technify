package com.reveltechnologies.technify.block;

import com.reveltechnologies.revel_lib.api.BlockPos;
import com.reveltechnologies.revel_lib.api.Direction;
import com.reveltechnologies.revel_lib.api.ResourceId;
import com.reveltechnologies.revel_lib.api.block.BlockStateSnapshot;
import com.reveltechnologies.revel_lib.api.blockentity.BlockEntityInstance;
import com.reveltechnologies.revel_lib.api.data.DataTag;
import com.reveltechnologies.revel_lib.api.world.WorldAccess;
import com.reveltechnologies.technify.api.energy.EnergyNetwork;
import com.reveltechnologies.technify.api.energy.EnergyStorage;
public final class MonitorBlockEntity implements BlockEntityInstance, EnergyStorage {
    private int tickCounter;
    private boolean powered;
    private int lastComparatorSignal;
    private long generationPerTick;
    private long usagePerTick;
    private int totalNodes;
    private int wireCount;
    private int generatorCount;
    private int consumerCount;
    private int monitorCount;
    private int visualLevel;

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

        boolean changed = (this.powered != hasEnergy)
                || (this.generationPerTick != snap.generationPerTick())
                || (this.usagePerTick != snap.usagePerTick())
                || (this.totalNodes != snap.totalNodes())
                || (this.wireCount != snap.wireCount())
                || (this.generatorCount != snap.generatorCount())
                || (this.consumerCount != snap.consumerCount())
                || (this.monitorCount != snap.monitorCount())
                || (this.visualLevel != snap.visualLevel());

        this.powered = hasEnergy;
        this.generationPerTick = snap.generationPerTick();
        this.usagePerTick = snap.usagePerTick();
        this.totalNodes = snap.totalNodes();
        this.wireCount = snap.wireCount();
        this.generatorCount = snap.generatorCount();
        this.consumerCount = snap.consumerCount();
        this.monitorCount = snap.monitorCount();
        this.visualLevel = snap.visualLevel();

        int signal = computeComparatorSignal(snap);
        if (signal != lastComparatorSignal) {
            this.lastComparatorSignal = signal;
            world.updateComparatorOutput(pos);
        }
        if (changed) {
            world.markDirty(pos);
            world.syncBlockEntity(pos);
        }
    }

    public boolean isOnline() {
        return powered;
    }

    public EnergyNetwork.SystemSnapshot getSyncedSnapshot() {
        return new EnergyNetwork.SystemSnapshot(
                0L,
                0L,
                generationPerTick,
                usagePerTick,
                totalNodes,
                wireCount,
                generatorCount,
                consumerCount,
                monitorCount,
                visualLevel
        );
    }

    @Override
    public void save(DataTag tag) {
        tag.putBoolean("powered", powered);
        tag.putLong("generation", generationPerTick);
        tag.putLong("usage", usagePerTick);
        tag.putInt("nodes", totalNodes);
        tag.putInt("wires", wireCount);
        tag.putInt("generators", generatorCount);
        tag.putInt("consumers", consumerCount);
        tag.putInt("monitors", monitorCount);
        tag.putInt("visualLevel", visualLevel);
    }

    @Override
    public void load(DataTag tag) {
        this.powered = tag.getBoolean("powered", false);
        this.generationPerTick = tag.getLong("generation", 0L);
        this.usagePerTick = tag.getLong("usage", 0L);
        this.totalNodes = tag.getInt("nodes", 0);
        this.wireCount = tag.getInt("wires", 0);
        this.generatorCount = tag.getInt("generators", 0);
        this.consumerCount = tag.getInt("consumers", 0);
        this.monitorCount = tag.getInt("monitors", 0);
        this.visualLevel = tag.getInt("visualLevel", 0);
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
