package com.reveltechnologies.technify.block;

import com.reveltechnologies.revel_lib.api.BlockPos;
import com.reveltechnologies.revel_lib.api.Direction;
import com.reveltechnologies.revel_lib.api.ResourceId;
import com.reveltechnologies.revel_lib.api.block.BlockStateSnapshot;
import com.reveltechnologies.revel_lib.api.blockentity.BlockEntityInstance;
import com.reveltechnologies.revel_lib.api.compat.KineticInput;
import com.reveltechnologies.revel_lib.api.compat.KineticOutput;
import com.reveltechnologies.revel_lib.api.data.DataTag;
import com.reveltechnologies.revel_lib.api.render.PartTransform;
import com.reveltechnologies.revel_lib.api.render.RenderCommand;
import com.reveltechnologies.revel_lib.api.world.WorldAccess;
import com.reveltechnologies.technify.api.energy.EnergyStorage;

import java.util.List;
import java.util.Optional;

/**
 * Block entity for {@link KineticCogBlock}. Converts incoming rotational SU/RPM (via
 * {@link KineticInput} or adjacent {@link KineticOutput} blocks) into energy pushed into
 * connected Technify systems.
 */
public final class KineticCogBlockEntity implements BlockEntityInstance, EnergyStorage, KineticInput {
    public static final long CAPACITY = 4_000L;
    public static final long MAX_EXTRACT_PER_TICK = 200L;
    public static final float STRESS_IMPACT_PER_RPM = 16.0f;
    public static final float ENERGY_PER_RPM = 0.5f;
    public static final long MAX_GENERATION_PER_TICK = 128L;

    private static final String TAG_ENERGY = "energy";
    private static final String TAG_INPUT_RPM = "inputRpm";
    private static final String TAG_ACTIVE = "active";
    private static final String TAG_LAST_GENERATION = "lastGeneration";

    private long energy;
    private float inputRpm;
    private float externalRpm;
    private int externalTicksRemaining;
    private long lastGenerationPerTick;
    private boolean active;
    private float prevAngle;
    private float angle;

    @Override
    public void tickServer(WorldAccess world, BlockPos pos) {
        BlockStateSnapshot state = world.getBlockState(pos);
        boolean dirty = false;
        boolean sync = false;

        float effectiveRpm;
        if (externalTicksRemaining > 0) {
            externalTicksRemaining--;
            effectiveRpm = externalRpm;
        } else {
            effectiveRpm = pollAdjacentKineticRpm(world, pos);
        }

        float prevRpm = this.inputRpm;
        if (Math.abs(effectiveRpm - prevRpm) > 0.01f) {
            this.inputRpm = effectiveRpm;
            sync = true;
            dirty = true;
        }

        long generated = Math.abs(effectiveRpm) > 0.01f
                ? Math.min(MAX_GENERATION_PER_TICK, Math.max(1L, Math.round(Math.abs(effectiveRpm) * ENERGY_PER_RPM)))
                : 0L;

        if (generated > 0L) {
            long before = energy;
            energy = Math.min(CAPACITY, energy + generated);
            if (energy != before) {
                dirty = true;
            }
        }

        if (this.lastGenerationPerTick != generated) {
            this.lastGenerationPerTick = generated;
            dirty = true;
        }

        boolean nextActive = generated > 0L;
        if (this.active != nextActive) {
            this.active = nextActive;
            sync = true;
        }

        // Push energy out to adjacent EnergyStorage neighbors
        if (energy > 0L) {
            for (Direction side : Direction.values()) {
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

        if (state.get(KineticCogBlock.POWERED) != nextActive) {
            world.setBlockStateProperty(pos, KineticCogBlock.POWERED, nextActive);
        }

        if (dirty || sync) {
            world.markDirty(pos);
        }
        if (sync) {
            world.syncBlockEntity(pos);
        }
    }

    private static float pollAdjacentKineticRpm(WorldAccess world, BlockPos pos) {
        float bestRpm = 0.0f;
        for (Direction side : Direction.values()) {
            Optional<KineticOutput> cap =
                    world.getCapability(pos.relative(side), KineticOutput.CAPABILITY_ID, side.opposite());
            if (cap.isPresent()) {
                KineticOutput out = cap.get();
                if (out.getStressCapacity() > 0.0f && Math.abs(out.getGeneratedRpm()) > Math.abs(bestRpm)) {
                    bestRpm = out.getGeneratedRpm();
                }
            }
        }
        return bestRpm;
    }

    @Override
    public void tickClient(WorldAccess world, BlockPos pos) {
        this.prevAngle = this.angle;
        if (Math.abs(this.inputRpm) > 0.01f) {
            this.angle = (this.angle + (this.inputRpm * 6.0f / 20.0f)) % 360.0f;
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

        if (entity instanceof KineticCogBlockEntity cog) {
            isActive = cog.active;
            float delta = cog.angle - cog.prevAngle;
            if (delta > 180.0f) {
                delta -= 360.0f;
            } else if (delta < -180.0f) {
                delta += 360.0f;
            }
            interpAngle = cog.prevAngle + delta * partialTick;
        }

        ResourceId model = isActive ? KineticCogBlock.COG_ON_MODEL : KineticCogBlock.COG_OFF_MODEL;
        PartTransform transform = PartTransform.builder()
                .pivot(0.5, 0.5, 0.5)
                .rotate(0.0f, interpAngle, 0.0f)
                .build();
        out.add(RenderCommand.model(model, transform));
    }

    public boolean isActive() {
        return active;
    }

    // --- KineticInput ---

    @Override
    public float getStressImpact() {
        return STRESS_IMPACT_PER_RPM;
    }

    @Override
    public float getInputRpm() {
        return inputRpm;
    }

    @Override
    public void onKineticTick(float rpm, float availableStress) {
        if (availableStress > 0.0f && availableStress < Math.abs(rpm) * STRESS_IMPACT_PER_RPM) {
            this.externalRpm = 0.0f;
        } else {
            this.externalRpm = rpm;
        }
        this.externalTicksRemaining = 2;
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
        return lastGenerationPerTick;
    }

    // --- Persistence & Capabilities ---

    @Override
    public void save(DataTag tag) {
        tag.putLong(TAG_ENERGY, energy);
        tag.putFloat(TAG_INPUT_RPM, inputRpm);
        tag.putBoolean(TAG_ACTIVE, active);
        tag.putLong(TAG_LAST_GENERATION, lastGenerationPerTick);
    }

    @Override
    public void load(DataTag tag) {
        this.energy = Math.max(0L, Math.min(CAPACITY, tag.getLong(TAG_ENERGY, 0L)));
        this.inputRpm = tag.getFloat(TAG_INPUT_RPM, 0.0f);
        this.active = tag.getBoolean(TAG_ACTIVE, false);
        this.lastGenerationPerTick = Math.max(0L, tag.getLong(TAG_LAST_GENERATION, 0L));
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T> T getCapability(ResourceId capabilityId, Direction side) {
        if (EnergyStorage.CAPABILITY_ID.equals(capabilityId)) {
            return (T) this;
        }
        if (KineticInput.CAPABILITY_ID.equals(capabilityId)) {
            return (T) this;
        }
        return null;
    }
}
