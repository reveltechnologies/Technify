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
import com.reveltechnologies.technify.api.energy.EnergyStorage;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Block entity for {@link EnergyRouterBlock}. Always accepts energy from its Back side and
 * routes it exclusively to the enabled Front, Left, and/or Right output sides. Disabled sides
 * expose no energy capability and never mix adjacent energy systems.
 */
public final class EnergyRouterBlockEntity implements BlockEntityInstance {
    public static final long CAPACITY = 1_000L;
    public static final long TRANSFER_RATE = 500L;

    private static final String TAG_ENERGY = "energy";
    private static final String TAG_FACING = "facing";
    private static final String TAG_FRONT = "outFront";
    private static final String TAG_LEFT = "outLeft";
    private static final String TAG_RIGHT = "outRight";
    private static final String TAG_VISUAL = "visualLevel";

    private long energy;
    private Direction facing = Direction.NORTH;
    private boolean outFront = true;
    private boolean outLeft = false;
    private boolean outRight = false;
    private int visualLevel;

    private final EnergyStorage inputView = new DirectionalEnergyView(true, false);
    private final EnergyStorage outputView = new DirectionalEnergyView(false, true);

    @Override
    public void tickServer(WorldAccess world, BlockPos pos) {
        BlockStateSnapshot state = world.getBlockState(pos);
        Direction currentFacing = state.get(EnergyRouterBlock.FACING);
        if (currentFacing == Direction.UP || currentFacing == Direction.DOWN) {
            currentFacing = Direction.NORTH;
        }

        boolean dirty = false;
        boolean sync = (facing != currentFacing);
        this.facing = currentFacing;

        Direction backDir = currentFacing.opposite();
        int nextVisual = 0;

        // 1. Pull energy from fixed Back input side
        BlockPos backPos = pos.relative(backDir);
        Optional<EnergyStorage> backCap = world.getCapability(backPos, EnergyStorage.CAPABILITY_ID, currentFacing);
        if (backCap.isPresent()) {
            EnergyStorage provider = backCap.get();
            nextVisual = Math.max(nextVisual, provider.getVisualLevel());
            long freeSpace = CAPACITY - energy;
            if (freeSpace > 0L && provider.canExtract()) {
                long pulled = provider.extract(Math.min(freeSpace, TRANSFER_RATE), false);
                if (pulled > 0L) {
                    energy += pulled;
                    dirty = true;
                }
            }
        }

        // 2. Push energy ONLY to enabled output sides (if all disabled, acts as a dead end)
        List<Direction> enabledDirs = getEnabledOutputDirections();
        if (energy > 0L && !enabledDirs.isEmpty()) {
            long share = Math.max(1L, Math.min(energy, TRANSFER_RATE) / enabledDirs.size());
            for (Direction outDir : enabledDirs) {
                if (energy <= 0L) {
                    break;
                }
                BlockPos outPos = pos.relative(outDir);
                Optional<EnergyStorage> outCap = world.getCapability(outPos, EnergyStorage.CAPABILITY_ID, outDir.opposite());
                if (outCap.isPresent()) {
                    EnergyStorage consumer = outCap.get();
                    if (consumer.canInsert()) {
                        long toPush = Math.min(energy, share);
                        long accepted = consumer.insert(toPush, false);
                        if (accepted > 0L) {
                            energy -= accepted;
                            dirty = true;
                        }
                    }
                }
            }
        }

        nextVisual = Math.max(nextVisual, computeLocalVisualLevel());
        if (visualLevel != nextVisual) {
            visualLevel = nextVisual;
            sync = true;
        }

        if (state.get(EnergyRouterBlock.OUT_FRONT) != outFront) {
            world.setBlockStateProperty(pos, EnergyRouterBlock.OUT_FRONT, outFront);
        }
        if (state.get(EnergyRouterBlock.OUT_LEFT) != outLeft) {
            world.setBlockStateProperty(pos, EnergyRouterBlock.OUT_LEFT, outLeft);
        }
        if (state.get(EnergyRouterBlock.OUT_RIGHT) != outRight) {
            world.setBlockStateProperty(pos, EnergyRouterBlock.OUT_RIGHT, outRight);
        }
        if (state.get(EnergyRouterBlock.ENERGY) != nextVisual) {
            world.setBlockStateProperty(pos, EnergyRouterBlock.ENERGY, nextVisual);
        }

        if (dirty || sync) {
            world.markDirty(pos);
        }
        if (sync) {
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
        return energy;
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

    private int computeLocalVisualLevel() {
        if (energy <= 0L) {
            return 0;
        }
        float ratio = Math.min(1.0f, Math.max(0.0f, (float) energy / (float) CAPACITY));
        return Math.max(1, Math.min(15, Math.round(ratio * 15.0f)));
    }

    @Override
    public void save(DataTag tag) {
        tag.putLong(TAG_ENERGY, energy);
        tag.putString(TAG_FACING, facing.name());
        tag.putBoolean(TAG_FRONT, outFront);
        tag.putBoolean(TAG_LEFT, outLeft);
        tag.putBoolean(TAG_RIGHT, outRight);
        tag.putInt(TAG_VISUAL, visualLevel);
    }

    @Override
    public void load(DataTag tag) {
        this.energy = Math.max(0L, Math.min(CAPACITY, tag.getLong(TAG_ENERGY, 0L)));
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
        private final boolean allowInsert;
        private final boolean allowExtract;

        private DirectionalEnergyView(boolean allowInsert, boolean allowExtract) {
            this.allowInsert = allowInsert;
            this.allowExtract = allowExtract;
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
            if (!allowInsert || maxAmount <= 0L) {
                return 0L;
            }
            long accepted = Math.min(CAPACITY - energy, Math.min(maxAmount, TRANSFER_RATE));
            if (!simulate && accepted > 0L) {
                energy += accepted;
            }
            return accepted;
        }

        @Override
        public long extract(long maxAmount, boolean simulate) {
            if (!allowExtract || maxAmount <= 0L) {
                return 0L;
            }
            long extracted = Math.min(energy, Math.min(maxAmount, TRANSFER_RATE));
            if (!simulate && extracted > 0L) {
                energy -= extracted;
            }
            return extracted;
        }

        @Override
        public boolean canInsert() {
            return allowInsert;
        }

        @Override
        public boolean canExtract() {
            return allowExtract;
        }
    }
}
