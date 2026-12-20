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

public final class EnergyCrossoverBlockEntity implements BlockEntityInstance, EnergyStorage {
    public enum RedstoneFlow {
        NONE,
        LEFT_TO_RIGHT,
        RIGHT_TO_LEFT
    }

    public static final long CAPACITY = 0L;
    public static final long MAX_TRANSFER = 200L;

    private static final String TAG_FACING = "facing";
    private static final String TAG_REDSTONE_POWER = "redstonePower";
    private static final String TAG_FLOW = "flow";

    private int visualLevel;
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

        EnergyNetwork.tickNetworkIfLeader(world, pos);

        if (state.get(EnergyCrossoverBlock.ENERGY) != visualLevel) {
            world.setBlockStateProperty(pos, EnergyCrossoverBlock.ENERGY, visualLevel);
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
        return 0L;
    }

    @Override
    public int getVisualLevel() {
        return visualLevel;
    }

    public void setVisualLevel(int level) {
        this.visualLevel = Math.max(0, Math.min(LapisWireBlock.MAX_VISUAL_LEVEL, level));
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
    public void save(DataTag tag) {
        tag.putString(TAG_FACING, facing.name());
        tag.putInt(TAG_REDSTONE_POWER, redstonePower);
        tag.putString(TAG_FLOW, flow.name());
    }

    @Override
    public void load(DataTag tag) {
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
