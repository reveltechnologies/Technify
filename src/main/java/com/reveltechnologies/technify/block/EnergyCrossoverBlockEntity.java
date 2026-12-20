package com.reveltechnologies.technify.block;

import com.reveltechnologies.revel_lib.api.BlockPos;
import com.reveltechnologies.revel_lib.api.Direction;
import com.reveltechnologies.revel_lib.api.ResourceId;
import com.reveltechnologies.revel_lib.api.block.BlockStateSnapshot;
import com.reveltechnologies.revel_lib.api.blockentity.BlockEntityInstance;
import com.reveltechnologies.revel_lib.api.data.DataTag;
import com.reveltechnologies.revel_lib.api.world.WorldAccess;
import com.reveltechnologies.technify.api.energy.EnergyStorage;

import java.util.Optional;

/**
 * Block entity for {@link EnergyCrossoverBlock}. Bridges Lapis Wire energy along the Front/Back
 * axis while forwarding Redstone signal across the Left/Right axis without feedback loops.
 */
public final class EnergyCrossoverBlockEntity implements BlockEntityInstance, EnergyStorage {
    public enum RedstoneFlow {
        NONE,
        LEFT_TO_RIGHT,
        RIGHT_TO_LEFT
    }

    public static final long CAPACITY = 2_000L;
    public static final long MAX_TRANSFER = 200L;

    private static final String TAG_ENERGY = "energy";
    private static final String TAG_FACING = "facing";
    private static final String TAG_REDSTONE_POWER = "redstonePower";
    private static final String TAG_FLOW = "flow";

    private long energy;
    private Direction facing = Direction.NORTH;
    private int redstonePower;
    private RedstoneFlow flow = RedstoneFlow.NONE;

    @Override
    public void tickServer(WorldAccess world, BlockPos pos) {
        BlockStateSnapshot state = world.getBlockState(pos);
        Direction currentFacing = state.get(EnergyCrossoverBlock.FACING);
        if (currentFacing == Direction.UP || currentFacing == Direction.DOWN) {
            currentFacing = Direction.NORTH;
        }
        boolean dirty = false;
        boolean sync = (this.facing != currentFacing);
        this.facing = currentFacing;

        Direction leftSide = facing.counterClockWise();
        Direction rightSide = facing.clockWise();

        int leftSignal = world.getRedstoneSignal(pos.relative(leftSide), leftSide.opposite());
        int rightSignal = world.getRedstoneSignal(pos.relative(rightSide), rightSide.opposite());

        RedstoneFlow nextFlow = flow;
        int nextPower = 0;

        switch (flow) {
            case LEFT_TO_RIGHT -> {
                if (leftSignal > 0) {
                    nextPower = leftSignal;
                } else if (rightSignal > 0) {
                    nextFlow = RedstoneFlow.RIGHT_TO_LEFT;
                    nextPower = rightSignal;
                } else {
                    nextFlow = RedstoneFlow.NONE;
                }
            }
            case RIGHT_TO_LEFT -> {
                if (rightSignal > 0) {
                    nextPower = rightSignal;
                } else if (leftSignal > 0) {
                    nextFlow = RedstoneFlow.LEFT_TO_RIGHT;
                    nextPower = leftSignal;
                } else {
                    nextFlow = RedstoneFlow.NONE;
                }
            }
            case NONE -> {
                if (leftSignal > 0) {
                    nextFlow = RedstoneFlow.LEFT_TO_RIGHT;
                    nextPower = leftSignal;
                } else if (rightSignal > 0) {
                    nextFlow = RedstoneFlow.RIGHT_TO_LEFT;
                    nextPower = rightSignal;
                }
            }
        }

        if (nextFlow != this.flow || nextPower != this.redstonePower) {
            this.flow = nextFlow;
            this.redstonePower = nextPower;
            dirty = true;
            sync = true;
        }

        if (energy > 0L) {
            Direction[] axis = {facing, facing.opposite()};
            for (Direction side : axis) {
                if (energy <= 0L) {
                    break;
                }
                Optional<EnergyStorage> neighborCap =
                        world.getCapability(pos.relative(side), EnergyStorage.CAPABILITY_ID, side.opposite());
                if (neighborCap.isPresent()) {
                    EnergyStorage other = neighborCap.get();
                    if (other.canInsert() && other.getEnergy() < this.energy) {
                        long diff = (this.energy - other.getEnergy()) / 2L;
                        long toSend = Math.min(Math.max(1L, diff), Math.min(energy, MAX_TRANSFER));
                        long accepted = other.insert(toSend, false);
                        if (accepted > 0L) {
                            energy -= accepted;
                            dirty = true;
                        }
                    }
                }
            }
        }

        int visualEnergy = energy <= 0L
                ? 0
                : Math.min(LapisWireBlock.MAX_VISUAL_LEVEL, Math.max(1, Math.round(((float) energy / (float) CAPACITY) * LapisWireBlock.MAX_VISUAL_LEVEL)));
        if (state.get(EnergyCrossoverBlock.ENERGY) != visualEnergy) {
            world.setBlockStateProperty(pos, EnergyCrossoverBlock.ENERGY, visualEnergy);
        }
        if (state.get(EnergyCrossoverBlock.REDSTONE_POWER) != this.redstonePower) {
            world.setBlockStateProperty(pos, EnergyCrossoverBlock.REDSTONE_POWER, this.redstonePower);
        }

        if (dirty) {
            world.markDirty(pos);
        }
        if (sync) {
            world.syncBlockEntity(pos);
        }
    }

    public int getRedstoneOutput(Direction side) {
        if (side == null || redstonePower <= 0) {
            return 0;
        }
        return switch (flow) {
            case LEFT_TO_RIGHT -> side == facing.clockWise() ? redstonePower : 0;
            case RIGHT_TO_LEFT -> side == facing.counterClockWise() ? redstonePower : 0;
            case NONE -> 0;
        };
    }

    public Direction getFacing() {
        return facing;
    }

    public int getRedstonePower() {
        return redstonePower;
    }

    public RedstoneFlow getFlow() {
        return flow;
    }

    public long getStoredEnergy() {
        return energy;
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
        long accepted = Math.min(CAPACITY - energy, Math.min(maxAmount, MAX_TRANSFER));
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
        long extracted = Math.min(energy, Math.min(maxAmount, MAX_TRANSFER));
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
        tag.putString(TAG_FACING, facing.name());
        tag.putInt(TAG_REDSTONE_POWER, redstonePower);
        tag.putString(TAG_FLOW, flow.name());
    }

    @Override
    public void load(DataTag tag) {
        this.energy = Math.max(0L, Math.min(CAPACITY, tag.getLong(TAG_ENERGY, 0L)));
        try {
            this.facing = Direction.valueOf(tag.getString(TAG_FACING, Direction.NORTH.name()));
        } catch (IllegalArgumentException ignored) {
            this.facing = Direction.NORTH;
        }
        this.redstonePower = Math.max(0, Math.min(15, tag.getInt(TAG_REDSTONE_POWER, 0)));
        try {
            this.flow = RedstoneFlow.valueOf(tag.getString(TAG_FLOW, RedstoneFlow.NONE.name()));
        } catch (IllegalArgumentException ignored) {
            this.flow = RedstoneFlow.NONE;
        }
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T> T getCapability(ResourceId capabilityId, Direction side) {
        if (EnergyStorage.CAPABILITY_ID.equals(capabilityId)) {
            if (side == null || side == facing || side == facing.opposite()) {
                return (T) this;
            }
        }
        return null;
    }
}
