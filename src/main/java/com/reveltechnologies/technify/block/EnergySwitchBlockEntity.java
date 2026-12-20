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

import java.util.List;
public final class EnergySwitchBlockEntity implements BlockEntityInstance {
    public static final long CAPACITY = 0L;
    public static final long TRANSFER_RATE = 500L;

    private static final String TAG_FACING = "facing";
    private static final String TAG_LOCKED = "locked";
    private static final String TAG_LEFT = "leftPowered";
    private static final String TAG_RIGHT = "rightPowered";
    private static final String TAG_VISUAL = "visualLevel";

    private Direction facing = Direction.NORTH;
    private boolean locked;
    private boolean leftPowered;
    private boolean rightPowered;
    private int visualLevel;

    private final EnergyStorage inputView = new DirectionalEnergyView();
    private final EnergyStorage outputView = new DirectionalEnergyView();

    @Override
    public void tickServer(WorldAccess world, BlockPos pos) {
        BlockStateSnapshot state = world.getBlockState(pos);
        Direction currentFacing = state.get(EnergySwitchBlock.FACING);
        if (currentFacing == Direction.UP || currentFacing == Direction.DOWN) {
            currentFacing = Direction.NORTH;
        }

        Direction leftDir = currentFacing.counterClockWise();
        Direction rightDir = currentFacing.clockWise();

        boolean leftNow = world.getRedstoneSignal(pos, leftDir) > 0;
        boolean rightNow = world.getRedstoneSignal(pos, rightDir) > 0;
        boolean lockedNow = leftNow || rightNow;

        boolean syncNeeded = (facing != currentFacing)
                || (leftPowered != leftNow)
                || (rightPowered != rightNow)
                || (locked != lockedNow);

        this.facing = currentFacing;
        this.leftPowered = leftNow;
        this.rightPowered = rightNow;
        this.locked = lockedNow;

        if (!lockedNow) {
            EnergyNetwork.tickNetworkIfLeader(world, pos);
        } else if (visualLevel != 0) {
            visualLevel = 0;
            syncNeeded = true;
        }

        if (state.get(EnergySwitchBlock.LEFT_POWERED) != leftNow) {
            world.setBlockStateProperty(pos, EnergySwitchBlock.LEFT_POWERED, leftNow);
        }
        if (state.get(EnergySwitchBlock.RIGHT_POWERED) != rightNow) {
            world.setBlockStateProperty(pos, EnergySwitchBlock.RIGHT_POWERED, rightNow);
        }
        if (state.get(EnergySwitchBlock.LOCKED) != lockedNow) {
            world.setBlockStateProperty(pos, EnergySwitchBlock.LOCKED, lockedNow);
        }
        if (state.get(EnergySwitchBlock.ENERGY) != visualLevel) {
            world.setBlockStateProperty(pos, EnergySwitchBlock.ENERGY, visualLevel);
        }

        if (syncNeeded) {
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
        if (!(entity instanceof EnergySwitchBlockEntity energySwitch)) {
            return;
        }

        float yRot = switch (energySwitch.facing) {
            case EAST -> -90.0f;
            case SOUTH -> 180.0f;
            case WEST -> 90.0f;
            default -> 0.0f;
        };

        PartTransform transform = PartTransform.builder()
                .pivot(0.5, 0.5, 0.5)
                .rotate(0.0f, yRot, 0.0f)
                .build();

        if (!energySwitch.locked && energySwitch.visualLevel > 0) {
            int blueGlow = LapisWireBlock.colorForEnergyLevel(energySwitch.visualLevel);
            out.add(RenderCommand.glowingModel(EnergySwitchBlock.TORCH_GLOW_MODEL, transform, blueGlow));
        }

        if (energySwitch.locked) {
            out.add(RenderCommand.model(EnergySwitchBlock.LOCK_BAR_MODEL, transform));
        }

        if (energySwitch.leftPowered) {
            out.add(RenderCommand.glowingModel(
                    EnergySwitchBlock.LEFT_TRIANGLE_GLOW_MODEL,
                    transform,
                    EnergySwitchBlock.TRIANGLE_BRIGHT_RED
            ));
        }

        if (energySwitch.rightPowered) {
            out.add(RenderCommand.glowingModel(
                    EnergySwitchBlock.RIGHT_TRIANGLE_GLOW_MODEL,
                    transform,
                    EnergySwitchBlock.TRIANGLE_BRIGHT_RED
            ));
        }
    }

    public Direction getFacing() {
        return facing;
    }

    public boolean isLocked() {
        return locked;
    }

    public boolean isLeftPowered() {
        return leftPowered;
    }

    public boolean isRightPowered() {
        return rightPowered;
    }

    public long getStoredEnergy() {
        return 0L;
    }

    public int getVisualLevel() {
        return visualLevel;
    }

    public void setVisualLevel(int level) {
        this.visualLevel = Math.max(0, Math.min(15, level));
    }

    @Override
    public void save(DataTag tag) {
        tag.putString(TAG_FACING, facing.name());
        tag.putBoolean(TAG_LOCKED, locked);
        tag.putBoolean(TAG_LEFT, leftPowered);
        tag.putBoolean(TAG_RIGHT, rightPowered);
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
        this.locked = tag.getBoolean(TAG_LOCKED, false);
        this.leftPowered = tag.getBoolean(TAG_LEFT, false);
        this.rightPowered = tag.getBoolean(TAG_RIGHT, false);
        this.visualLevel = Math.max(0, Math.min(15, tag.getInt(TAG_VISUAL, 0)));
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T> T getCapability(ResourceId capabilityId, Direction side) {
        if (!EnergyStorage.CAPABILITY_ID.equals(capabilityId) || locked || side == null) {
            return null;
        }
        if (side == facing.opposite()) {
            return (T) inputView;
        }
        if (side == facing) {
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
