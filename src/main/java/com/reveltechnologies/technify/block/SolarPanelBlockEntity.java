package com.reveltechnologies.technify.block;

import com.reveltechnologies.revel_lib.api.BlockPos;
import com.reveltechnologies.revel_lib.api.Direction;
import com.reveltechnologies.revel_lib.api.ResourceId;
import com.reveltechnologies.revel_lib.api.blockentity.BlockEntityInstance;
import com.reveltechnologies.revel_lib.api.data.DataTag;
import com.reveltechnologies.revel_lib.api.render.PartTransform;
import com.reveltechnologies.revel_lib.api.render.RenderCommand;
import com.reveltechnologies.revel_lib.api.world.WorldAccess;
import com.reveltechnologies.technify.api.energy.EnergyStorage;

import java.util.List;
import java.util.Optional;

/**
 * Block entity for the Solar Panel. Generates energy during sunny daytime with sky access,
 * feeds adjacent energy networks/machines, and tracks the sun with a -12.5° to +12.5° tilt.
 */
public final class SolarPanelBlockEntity implements BlockEntityInstance, EnergyStorage {
    public static final long CAPACITY = 10_000L;
    public static final long MAX_GENERATION_PER_TICK = 40L;
    public static final long MIN_DAY_GENERATION_PER_TICK = 4L;
    public static final long MAX_EXTRACT_PER_TICK = 250L;
    public static final float MAX_TILT_DEGREES = 12.5f;

    private static final double PIVOT_Y = 3.75 / 16.0;
    private static final long DAY_LENGTH_TICKS = 24_000L;
    private static final long DAYTIME_END_TICKS = 12_000L;
    private static final String TAG_ENERGY = "energy";

    private static final Direction[] OUTPUT_SIDES = {
            Direction.DOWN, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST
    };

    private long energy;
    private float prevTiltDegrees;
    private float tiltDegrees;
    private boolean tiltInitialized;
    private boolean clientActive;

    @Override
    public void tickServer(WorldAccess world, BlockPos pos) {
        boolean dirty = false;
        boolean sunny = isSunny(world, pos);

        if (world.getBlockState(pos).get(SolarPanelBlock.ACTIVE) != sunny) {
            world.setBlockStateProperty(pos, SolarPanelBlock.ACTIVE, sunny);
        }

        if (sunny && energy < CAPACITY) {
            long generated = computeGenerationPerTick(world.getDayTime());
            if (generated > 0L) {
                long before = energy;
                energy = Math.min(CAPACITY, energy + generated);
                if (energy != before) {
                    dirty = true;
                }
            }
        }

        if (energy > 0L) {
            for (Direction side : OUTPUT_SIDES) {
                if (energy <= 0L) {
                    break;
                }
                BlockPos neighborPos = pos.relative(side);
                Optional<EnergyStorage> neighborCap =
                        world.getCapability(neighborPos, EnergyStorage.CAPABILITY_ID, side.opposite());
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

        if (dirty) {
            world.markDirty(pos);
        }
    }

    @Override
    public void tickClient(WorldAccess world, BlockPos pos) {
        boolean sunny = isSunny(world, pos);
        float target = sunny ? computeTiltDegrees(world.getDayTime()) : 0.0f;
        this.clientActive = sunny;
        if (!tiltInitialized) {
            prevTiltDegrees = target;
            tiltDegrees = target;
            tiltInitialized = true;
        } else {
            prevTiltDegrees = tiltDegrees;
            tiltDegrees += (target - tiltDegrees) * 0.2f;
            if (Math.abs(target - tiltDegrees) < 0.05f) {
                tiltDegrees = target;
            }
        }
    }

    public static void renderTopPanel(
            BlockEntityInstance entity,
            WorldAccess world,
            BlockPos pos,
            float partialTick,
            List<RenderCommand> out
    ) {
        boolean active = (entity instanceof SolarPanelBlockEntity panel && panel.tiltInitialized)
                ? panel.clientActive
                : isSunny(world, pos);

        float angle;
        if (entity instanceof SolarPanelBlockEntity panel && panel.tiltInitialized) {
            angle = panel.prevTiltDegrees + (panel.tiltDegrees - panel.prevTiltDegrees) * partialTick;
        } else {
            angle = active ? computeTiltDegrees(world.getDayTime()) : 0.0f;
        }

        ResourceId topModel = active ? SolarPanelBlock.TOP_ACTIVE_MODEL : SolarPanelBlock.TOP_CLOSED_MODEL;
        PartTransform transform = PartTransform.builder()
                .pivot(0.5, PIVOT_Y, 0.5)
                .rotate(angle, 0.0f, 0.0f)
                .build();
        out.add(RenderCommand.model(topModel, transform));
    }

    public static boolean isSunny(WorldAccess world, BlockPos pos) {
        return world.isDay()
                && !world.isRaining()
                && !world.isThundering()
                && world.canSeeSky(pos);
    }

    /**
     * Computes energy generated per tick based on the sun's height during daytime (0..12000 ticks),
     * peaking at noon (6000 ticks).
     */
    public static long computeGenerationPerTick(long dayTime) {
        long timeOfDay = Math.floorMod(dayTime, DAY_LENGTH_TICKS);
        if (timeOfDay >= DAYTIME_END_TICKS) {
            return 0L;
        }
        double sunProgress = (double) timeOfDay / (double) DAYTIME_END_TICKS;
        double sunHeight = Math.sin(Math.PI * sunProgress);
        long scaled = Math.round(MAX_GENERATION_PER_TICK * sunHeight);
        return Math.max(MIN_DAY_GENERATION_PER_TICK, Math.min(MAX_GENERATION_PER_TICK, scaled));
    }

    /**
     * Maps time of day to the panel's tilt angle in [-12.5, +12.5] degrees:
     * -12.5° at sunrise (0), 0° at noon (6000), +12.5° at sunset (12000),
     * and resets to 0° at night.
     */
    public static float computeTiltDegrees(long dayTime) {
        long timeOfDay = Math.floorMod(dayTime, DAY_LENGTH_TICKS);
        if (timeOfDay <= DAYTIME_END_TICKS) {
            float progress = (float) timeOfDay / (float) DAYTIME_END_TICKS;
            return -MAX_TILT_DEGREES + (2.0f * MAX_TILT_DEGREES * progress);
        }
        return 0.0f;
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
        if (maxAmount <= 0L) {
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
        return isSunny(world, pos) ? computeGenerationPerTick(world.getDayTime()) : 0L;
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
        if (EnergyStorage.CAPABILITY_ID.equals(capabilityId) && side != Direction.UP) {
            return (T) this;
        }
        return null;
    }
}
