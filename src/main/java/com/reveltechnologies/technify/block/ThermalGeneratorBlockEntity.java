package com.reveltechnologies.technify.block;

import com.reveltechnologies.revel_lib.api.BlockPos;
import com.reveltechnologies.revel_lib.api.Direction;
import com.reveltechnologies.revel_lib.api.ResourceId;
import com.reveltechnologies.revel_lib.api.blockentity.BlockEntityInstance;
import com.reveltechnologies.revel_lib.api.data.DataTag;
import com.reveltechnologies.revel_lib.api.world.WorldAccess;
import com.reveltechnologies.technify.api.energy.EnergyStorage;

import java.util.Optional;

/**
 * Block entity for {@link ThermalGeneratorBlock}. Passively harvests heat from adjacent
 * {@code minecraft:lava} ({@value #LAVA_GEN} E/t) and {@code minecraft:magma_block}
 * ({@value #MAGMA_GEN} E/t), capped at {@value #MAX_GEN} E/t.
 */
public final class ThermalGeneratorBlockEntity implements BlockEntityInstance, EnergyStorage {
    public static final long CAPACITY = 16_000L;
    public static final long MAX_EXTRACT_PER_TICK = 250L;
    public static final long LAVA_GEN = 12L;
    public static final long MAGMA_GEN = 6L;
    public static final long MAX_GEN = 48L;

    private static final ResourceId LAVA = ResourceId.minecraft("lava");
    private static final ResourceId MAGMA_BLOCK = ResourceId.minecraft("magma_block");
    private static final ResourceId SMOKE_PARTICLE = ResourceId.minecraft("smoke");
    private static final ResourceId FLAME_PARTICLE = ResourceId.minecraft("flame");

    private static final String TAG_ENERGY = "energy";
    private static final String TAG_LAST_GEN = "lastGen";
    private static final String TAG_HEAT_SOURCES = "heatSources";

    private long energy;
    private long lastGen;
    private int heatSources;
    private int effectTick;

    @Override
    public void tickServer(WorldAccess world, BlockPos pos) {
        boolean dirty = false;
        int sources = 0;
        long gen = 0L;

        for (Direction side : Direction.values()) {
            ResourceId neighborId = world.getBlockId(pos.relative(side));
            if (LAVA.equals(neighborId)) {
                sources++;
                gen += LAVA_GEN;
            } else if (MAGMA_BLOCK.equals(neighborId)) {
                sources++;
                gen += MAGMA_GEN;
            }
        }
        gen = Math.min(MAX_GEN, gen);

        if (this.heatSources != sources || this.lastGen != gen) {
            this.heatSources = sources;
            this.lastGen = gen;
            dirty = true;
        }

        boolean active = gen > 0L;
        if (active) {
            long before = energy;
            energy = Math.min(CAPACITY, energy + gen);
            if (energy != before) {
                dirty = true;
            }
            effectTick++;
            if (effectTick % 12 == 0) {
                world.spawnParticle(SMOKE_PARTICLE, pos.x() + 0.5, pos.y() + 1.05, pos.z() + 0.5, 0.0, 0.03, 0.0);
                if (effectTick % 24 == 0) {
                    world.spawnParticle(FLAME_PARTICLE, pos.x() + 0.5, pos.y() + 1.02, pos.z() + 0.5, 0.0, 0.02, 0.0);
                }
            }
        }

        if (energy > 0L) {
            for (Direction side : Direction.values()) {
                if (energy <= 0L) {
                    break;
                }
                Optional<EnergyStorage> neighborCap =
                        world.getCapability(pos.relative(side), EnergyStorage.CAPABILITY_ID, side.opposite());
                if (neighborCap.isPresent()) {
                    EnergyStorage receiver = neighborCap.get();
                    if (receiver.canInsert()) {
                        long toSend = Math.min(energy, MAX_EXTRACT_PER_TICK);
                        long accepted = receiver.insert(toSend, false);
                        if (accepted > 0L) {
                            energy -= accepted;
                            dirty = true;
                        }
                    }
                }
            }
        }

        if (world.getBlockState(pos).get(ThermalGeneratorBlock.ACTIVE) != active) {
            world.setBlockStateProperty(pos, ThermalGeneratorBlock.ACTIVE, active);
        }

        if (dirty) {
            world.markDirty(pos);
        }
    }

    public boolean isActive() {
        return lastGen > 0L;
    }

    public int getHeatSourceCount() {
        return heatSources;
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
        return 0L;
    }

    @Override
    public long extract(long maxAmount, boolean simulate) {
        if (maxAmount <= 0L || energy <= 0L) {
            return 0L;
        }
        long extracted = Math.min(energy, Math.min(maxAmount, MAX_EXTRACT_PER_TICK));
        if (!simulate && extracted > 0L) {
            energy -= extracted;
        }
        return extracted;
    }

    @Override
    public boolean canInsert() {
        return false;
    }

    @Override
    public boolean canExtract() {
        return true;
    }

    @Override
    public long getGenerationPerTick(WorldAccess world, BlockPos pos) {
        return lastGen;
    }

    @Override
    public void save(DataTag tag) {
        tag.putLong(TAG_ENERGY, energy);
        tag.putLong(TAG_LAST_GEN, lastGen);
        tag.putInt(TAG_HEAT_SOURCES, heatSources);
    }

    @Override
    public void load(DataTag tag) {
        this.energy = Math.max(0L, Math.min(CAPACITY, tag.getLong(TAG_ENERGY, 0L)));
        this.lastGen = Math.max(0L, tag.getLong(TAG_LAST_GEN, 0L));
        this.heatSources = Math.max(0, tag.getInt(TAG_HEAT_SOURCES, 0));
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
