package com.reveltechnologies.technify.block;

import com.reveltechnologies.revel_lib.api.BlockPos;
import com.reveltechnologies.revel_lib.api.Direction;
import com.reveltechnologies.revel_lib.api.ResourceId;
import com.reveltechnologies.revel_lib.api.block.BlockStateSnapshot;
import com.reveltechnologies.revel_lib.api.blockentity.BlockEntityInstance;
import com.reveltechnologies.revel_lib.api.data.DataTag;
import com.reveltechnologies.revel_lib.api.render.PartTransform;
import com.reveltechnologies.revel_lib.api.render.RenderCommand;
import com.reveltechnologies.revel_lib.api.world.WorldAccess;
import com.reveltechnologies.technify.api.energy.EnergyNetwork;
import com.reveltechnologies.technify.api.energy.EnergyStorage;

import java.util.ArrayList;
import java.util.List;
public final class EnergyRouterBlockEntity implements BlockEntityInstance {
    public static final long CAPACITY = 0L;
    public static final long TRANSFER_RATE = 500L;

    private static final String TAG_FACING = "facing";
    private static final String TAG_FRONT = "outFront";
    private static final String TAG_LEFT = "outLeft";
    private static final String TAG_RIGHT = "outRight";
    private static final String TAG_VISUAL = "visualLevel";

    private Direction facing = Direction.NORTH;
    private boolean outFront = true;
    private boolean outLeft = false;
    private boolean outRight = false;
    private int visualLevel;

    private final EnergyStorage inputView = new DirectionalEnergyView();
    private final EnergyStorage outputView = new DirectionalEnergyView();

    @Override
    public void tickServer(WorldAccess world, BlockPos pos) {
        BlockStateSnapshot state = world.getBlockState(pos);
        Direction currentFacing = state.get(EnergyRouterBlock.FACING);
        if (currentFacing == Direction.UP || currentFacing == Direction.DOWN) {
            currentFacing = Direction.NORTH;
        }

        boolean sync = (facing != currentFacing);
        this.facing = currentFacing;

        EnergyNetwork.tickNetworkIfLeader(world, pos);

        if (state.get(EnergyRouterBlock.OUT_FRONT) != outFront) {
            world.setBlockStateProperty(pos, EnergyRouterBlock.OUT_FRONT, outFront);
        }
        if (state.get(EnergyRouterBlock.OUT_LEFT) != outLeft) {
            world.setBlockStateProperty(pos, EnergyRouterBlock.OUT_LEFT, outLeft);
        }
        if (state.get(EnergyRouterBlock.OUT_RIGHT) != outRight) {
            world.setBlockStateProperty(pos, EnergyRouterBlock.OUT_RIGHT, outRight);
        }
        if (state.get(EnergyRouterBlock.ENERGY) != visualLevel) {
            world.setBlockStateProperty(pos, EnergyRouterBlock.ENERGY, visualLevel);
        }

        if (sync) {
            world.markDirty(pos);
            world.syncBlockEntity(pos);
        }
    }

    public static void renderOverlay(
            BlockEntityInstance entity,
            WorldAccess world,
            BlockPos pos,
            float partialTick,
            List<RenderCommand> out
    ) {
        if (!(entity instanceof EnergyRouterBlockEntity router)) {
            return;
        }

        float yRot = switch (router.facing) {
            case EAST -> -90.0f;
            case SOUTH -> 180.0f;
            case WEST -> 90.0f;
            default -> 0.0f;
        };

        PartTransform transform = PartTransform.builder()
                .pivot(0.5, 0.5, 0.5)
                .rotate(0.0f, yRot, 0.0f)
                .build();

        int color = LapisWireBlock.colorForEnergyLevel(router.visualLevel);
        out.add(RenderCommand.glowingModel(EnergyRouterBlock.HUB_MODEL, transform, color));
        if (router.outFront) {
            out.add(RenderCommand.glowingModel(EnergyRouterBlock.FRONT_ARM_MODEL, transform, color));
        }
        if (router.outLeft) {
            out.add(RenderCommand.glowingModel(EnergyRouterBlock.LEFT_ARM_MODEL, transform, color));
        }
        if (router.outRight) {
            out.add(RenderCommand.glowingModel(EnergyRouterBlock.RIGHT_ARM_MODEL, transform, color));
        }
    }

    public void setRouting(WorldAccess world, BlockPos pos, boolean front, boolean left, boolean right) {
        this.outFront = front;
        this.outLeft = left;
        this.outRight = right;
        world.setBlockStateProperty(pos, EnergyRouterBlock.OUT_FRONT, front);
        world.setBlockStateProperty(pos, EnergyRouterBlock.OUT_LEFT, left);
        world.setBlockStateProperty(pos, EnergyRouterBlock.OUT_RIGHT, right);
        world.markDirty(pos);
        world.syncBlockEntity(pos);
    }

    private List<Direction> getEnabledOutputDirections() {
        List<Direction> dirs = new ArrayList<>(3);
        if (outFront) dirs.add(facing);
        if (outLeft) dirs.add(facing.counterClockWise());
        if (outRight) dirs.add(facing.clockWise());
        return dirs;
    }

    public boolean isBackSide(Direction side) {
        return side == facing.opposite();
    }

    public boolean isOutputSide(Direction side) {
        if (side == facing) return outFront;
        if (side == facing.counterClockWise()) return outLeft;
        if (side == facing.clockWise()) return outRight;
        return false;
    }

    public boolean isOpenOnSide(Direction side) {
        return isBackSide(side) || isOutputSide(side);
    }

    public Direction getFacing() {
        return facing;
    }

    public boolean isOutFront() {
        return outFront;
    }

    public boolean isOutLeft() {
        return outLeft;
    }

    public boolean isOutRight() {
        return outRight;
    }

    public long getStoredEnergy() {
        return 0L;
    }

    public int getVisualLevel() {
        return visualLevel;
    }

    public boolean isDeadEnd() {
        return !outFront && !outLeft && !outRight;
    }

    public String getOutputSummary() {
        if (isDeadEnd()) {
            return "DEAD END";
        }
        StringBuilder sb = new StringBuilder();
        if (outFront) sb.append("F");
        if (outLeft) {
            if (sb.length() > 0) sb.append("+");
            sb.append("L");
        }
        if (outRight) {
            if (sb.length() > 0) sb.append("+");
            sb.append("R");
        }
        return sb.toString();
    }

    public void setVisualLevel(int level) {
        this.visualLevel = Math.max(0, Math.min(15, level));
    }

    @Override
    public void save(DataTag tag) {
        tag.putString(TAG_FACING, facing.name());
        tag.putBoolean(TAG_FRONT, outFront);
        tag.putBoolean(TAG_LEFT, outLeft);
        tag.putBoolean(TAG_RIGHT, outRight);
        tag.putInt(TAG_VISUAL, visualLevel);
    }

    @Override
    public void load(DataTag tag) {
        String facingName = tag.getString(TAG_FACING, Direction.NORTH.name());
        try {
            this.facing = Direction.valueOf(facingName);
        } catch (IllegalArgumentException ignored) {
            this.facing = Direction.NORTH;
        }
        this.outFront = tag.getBoolean(TAG_FRONT, true);
        this.outLeft = tag.getBoolean(TAG_LEFT, false);
        this.outRight = tag.getBoolean(TAG_RIGHT, false);
        this.visualLevel = Math.max(0, Math.min(15, tag.getInt(TAG_VISUAL, 0)));
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T> T getCapability(ResourceId capabilityId, Direction side) {
        if (!EnergyStorage.CAPABILITY_ID.equals(capabilityId) || side == null) {
            return null;
        }
        if (isBackSide(side)) {
            return (T) inputView;
        }
        if (isOutputSide(side)) {
            return (T) outputView;
        }
        return null;
    }

    private final class DirectionalEnergyView implements EnergyStorage {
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
    }
}
