package com.reveltechnologies.technify.block;

import com.reveltechnologies.revel_lib.api.BlockPos;
import com.reveltechnologies.revel_lib.api.Direction;
import com.reveltechnologies.revel_lib.api.ResourceId;
import com.reveltechnologies.revel_lib.api.block.BlockStateSnapshot;
import com.reveltechnologies.revel_lib.api.blockentity.BlockEntityInstance;
import com.reveltechnologies.revel_lib.api.compat.KineticOutput;
import com.reveltechnologies.revel_lib.api.data.DataTag;
import com.reveltechnologies.revel_lib.api.render.PartTransform;
import com.reveltechnologies.revel_lib.api.render.RenderCommand;
import com.reveltechnologies.revel_lib.api.world.WorldAccess;
import com.reveltechnologies.technify.api.energy.EnergyStorage;

import java.util.List;

/**
 * Block entity for {@link EnergyCogBlock}. Draws {@value #ENERGY_PER_TICK} E/t from a connected
 * Technify system to spin at {@value #BASE_RPM} RPM and expose {@value #STRESS_CAPACITY} SU via
 * {@link KineticOutput} for optional Create integration.
 */
public final class EnergyCogBlockEntity implements BlockEntityInstance, EnergyStorage, KineticOutput {
    public static final long CAPACITY = 4_000L;
    public static final long MAX_INSERT_PER_TICK = 200L;
    public static final long ENERGY_PER_TICK = 16L;
    public static final float BASE_RPM = 32.0f;
    public static final float STRESS_CAPACITY = 512.0f;

    private static final String TAG_ENERGY = "energy";
    private static final String TAG_ACTIVE = "active";
    private static final String TAG_REVERSED = "reversed";

    private long energy;
    private boolean active;
    private boolean reversed;
    private float prevAngle;
    private float angle;

    @Override
    public void tickServer(WorldAccess world, BlockPos pos) {
        BlockStateSnapshot state = world.getBlockState(pos);
        boolean dirty = false;
        boolean sync = false;
        boolean nextActive;

        if (energy >= ENERGY_PER_TICK) {
            energy -= ENERGY_PER_TICK;
            nextActive = true;
            dirty = true;
        } else {
            if (energy > 0L) {
                energy = 0L;
                dirty = true;
            }
            nextActive = false;
        }

        if (this.active != nextActive) {
            this.active = nextActive;
            sync = true;
        }

        if (state.get(EnergyCogBlock.POWERED) != nextActive) {
            world.setBlockStateProperty(pos, EnergyCogBlock.POWERED, nextActive);
        }

        if (dirty || sync) {
            world.markDirty(pos);
        }
        if (sync) {
            world.syncBlockEntity(pos);
        }
    }

    @Override
    public void tickClient(WorldAccess world, BlockPos pos) {
        this.prevAngle = this.angle;
        if (this.active) {
            float rpm = getGeneratedRpm();
            this.angle = (this.angle + (rpm * 6.0f / 20.0f)) % 360.0f;
            if (this.angle < 0.0f) {
                this.angle += 360.0f;
            }
        }
    }

    public static void renderCog(
            BlockEntityInstance entity,
            WorldAccess world,
            BlockPos pos,
            float partialTick,
            List<RenderCommand> out
    ) {
        boolean isActive = false;
        float interpAngle = 0.0f;

        if (entity instanceof EnergyCogBlockEntity cog) {
            isActive = cog.active;
            float delta = cog.angle - cog.prevAngle;
            if (delta > 180.0f) {
                delta -= 360.0f;
            } else if (delta < -180.0f) {
                delta += 360.0f;
            }
            interpAngle = cog.prevAngle + delta * partialTick;
        }

        ResourceId model = isActive ? EnergyCogBlock.COG_ON_MODEL : EnergyCogBlock.COG_OFF_MODEL;
        PartTransform transform = PartTransform.builder()
                .pivot(0.5, 0.5, 0.5)
                .rotate(0.0f, interpAngle, 0.0f)
                .build();
        out.add(RenderCommand.model(model, transform));
    }

    public boolean isActive() {
        return active;
    }

    public boolean isReversed() {
        return reversed;
    }

    public void toggleReversed() {
        this.reversed = !this.reversed;
    }

    // --- KineticOutput ---

    @Override
    public float getGeneratedRpm() {
        return active ? (reversed ? -BASE_RPM : BASE_RPM) : 0.0f;
    }

    @Override
    public float getStressCapacity() {
        return active ? STRESS_CAPACITY : 0.0f;
    }

    @Override
    public Direction getAxisDirection() {
        return Direction.UP;
    }

    @Override
    public boolean isCogwheel() {
        return true;
    }

    // --- EnergyStorage ---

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
        return active ? ENERGY_PER_TICK : 0L;
    }

    // --- Persistence & Capabilities ---

    @Override
    public void save(DataTag tag) {
        tag.putLong(TAG_ENERGY, energy);
        tag.putBoolean(TAG_ACTIVE, active);
        tag.putBoolean(TAG_REVERSED, reversed);
    }

    @Override
    public void load(DataTag tag) {
        this.energy = Math.max(0L, Math.min(CAPACITY, tag.getLong(TAG_ENERGY, 0L)));
        this.active = tag.getBoolean(TAG_ACTIVE, false);
        this.reversed = tag.getBoolean(TAG_REVERSED, false);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T> T getCapability(ResourceId capabilityId, Direction side) {
        if (EnergyStorage.CAPABILITY_ID.equals(capabilityId)) {
            return (T) this;
        }
        if (KineticOutput.CAPABILITY_ID.equals(capabilityId)) {
            return (T) this;
        }
        return null;
    }
}
