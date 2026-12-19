package com.reveltechnologies.technify.api.energy;

import com.reveltechnologies.revel_lib.api.BlockPos;
import com.reveltechnologies.revel_lib.api.ResourceId;
import com.reveltechnologies.revel_lib.api.world.WorldAccess;
import com.reveltechnologies.technify.TechnifyMod;

/**
 * Sided capability interface for blocks and machines that store, produce, or consume Technify energy.
 */
public interface EnergyStorage {
    ResourceId CAPABILITY_ID = ResourceId.of(TechnifyMod.MOD_ID, "energy");

    long getEnergy();

    long getCapacity();

    long insert(long maxAmount, boolean simulate);

    long extract(long maxAmount, boolean simulate);

    boolean canInsert();

    boolean canExtract();

    /**
     * Current energy generation rate in energy/tick for live system telemetry.
     */
    default long getGenerationPerTick(WorldAccess world, BlockPos pos) {
        return 0L;
    }

    /**
     * Current energy consumption rate in energy/tick for live system telemetry.
     */
    default long getUsagePerTick(WorldAccess world, BlockPos pos) {
        return 0L;
    }

    default float getFillRatio() {
        long capacity = getCapacity();
        if (capacity <= 0L) {
            return 0.0f;
        }
        return Math.min(1.0f, Math.max(0.0f, (float) getEnergy() / (float) capacity));
    }

    /**
     * Maps the current stored energy to a 0..15 visual/light level (0 = empty, 1..15 = powered).
     */
    default int getVisualLevel() {
        long energy = getEnergy();
        if (energy <= 0L) {
            return 0;
        }
        long capacity = getCapacity();
        if (capacity <= 0L) {
            return 0;
        }
        int scaled = Math.round(getFillRatio() * 15.0f);
        return Math.max(1, Math.min(15, scaled));
    }
}
