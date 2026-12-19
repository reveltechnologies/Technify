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

import java.util.List;
import java.util.Optional;

/**
 * Block entity for {@link EnergySwitchBlock}.
 * Transmits energy strictly from Back ({@code facing.opposite()}) to Front ({@code facing})
 * unless redstone-powered from Left or Right, which locks transfer and splits both sides into
 * independent energy systems.
 */
public final class EnergySwitchBlockEntity implements BlockEntityInstance {
    public static final long CAPACITY = 1_000L;
    public static final long TRANSFER_RATE = 500L;

    private static final String TAG_ENERGY = "energy";
    private static final String TAG_FACING = "facing";
    private static final String TAG_LOCKED = "locked";
    private static final String TAG_LEFT = "leftPowered";
    private static final String TAG_RIGHT = "rightPowered";
    private static final String TAG_VISUAL = "visualLevel";

    private long energy;
    private Direction facing = Direction.NORTH;
    private boolean locked;
    private boolean leftPowered;
    private boolean rightPowered;
    private int visualLevel;

    private final EnergyStorage inputView = new DirectionalEnergyView(true, false);
    private final EnergyStorage outputView = new DirectionalEnergyView(false, true);

    @Override
    public void tickServer(WorldAccess world, BlockPos pos) {
        BlockStateSnapshot state = world.getBlockState(pos);
        Direction currentFacing = state.get(EnergySwitchBlock.FACING);
        if (currentFacing == Direction.UP || currentFacing == Direction.DOWN) {
            currentFacing = Direction.NORTH;
        }

        Direction leftDir = currentFacing.counterClockWise();
        Direction rightDir = currentFacing.clockWise();
        Direction backDir = currentFacing.opposite();
        Direction frontDir = currentFacing;

        boolean leftNow = world.getRedstoneSignal(pos, leftDir) > 0;
        boolean rightNow = world.getRedstoneSignal(pos, rightDir) > 0;
        boolean lockedNow = leftNow || rightNow;

        boolean dirty = false;
        boolean syncNeeded = (facing != currentFacing)
                || (leftPowered != leftNow)
                || (rightPowered != rightNow)
                || (locked != lockedNow);

        this.facing = currentFacing;
        this.leftPowered = leftNow;
        this.rightPowered = rightNow;
        this.locked = lockedNow;

        int nextVisual = 0;

        if (!lockedNow) {
            // 1. Pull energy from Back neighbor
            BlockPos backPos = pos.relative(backDir);
            Optional<EnergyStorage> backCap = world.getCapability(backPos, EnergyStorage.CAPABILITY_ID, frontDir);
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

            // 2. Push energy to Front neighbor
            if (energy > 0L) {
                BlockPos frontPos = pos.relative(frontDir);
                Optional<EnergyStorage> frontCap = world.getCapability(frontPos, EnergyStorage.CAPABILITY_ID, backDir);
                if (frontCap.isPresent()) {
                    EnergyStorage consumer = frontCap.get();
                    if (consumer.canInsert()) {
                        long pushed = consumer.insert(Math.min(energy, TRANSFER_RATE), false);
                        if (pushed > 0L) {
                            energy -= pushed;
                            dirty = true;
                        }
                    }
                }
            }

            nextVisual = Math.max(nextVisual, computeLocalVisualLevel());
        } else {
            nextVisual = 0;
        }

        if (visualLevel != nextVisual) {
            visualLevel = nextVisual;
            syncNeeded = true;
        }

        // Sync blockstate properties for tinting, lighting, and connections
        if (state.get(EnergySwitchBlock.LEFT_POWERED) != leftNow) {
            world.setBlockStateProperty(pos, EnergySwitchBlock.LEFT_POWERED, leftNow);
        }
        if (state.get(EnergySwitchBlock.RIGHT_POWERED) != rightNow) {
            world.setBlockStateProperty(pos, EnergySwitchBlock.RIGHT_POWERED, rightNow);
        }
        if (state.get(EnergySwitchBlock.LOCKED) != lockedNow) {
            world.setBlockStateProperty(pos, EnergySwitchBlock.LOCKED, lockedNow);
        }
        if (state.get(EnergySwitchBlock.ENERGY) != nextVisual) {
            world.setBlockStateProperty(pos, EnergySwitchBlock.ENERGY, nextVisual);
        }

        if (dirty || syncNeeded) {
            world.markDirty(pos);
        }
        if (syncNeeded) {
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
        return energy;
    }

    private int computeLocalVisualLevel() {
        if (energy <= 0L) {
            return 0;
        }
        int scaled = Math.round(((float) energy / (float) CAPACITY) * 15.0f);
        return Math.max(1, Math.min(15, scaled));
    }

    @Override
    public void save(DataTag tag) {
        tag.putLong(TAG_ENERGY, energy);
        tag.putString(TAG_FACING, facing.name());
        tag.putBoolean(TAG_LOCKED, locked);
        tag.putBoolean(TAG_LEFT, leftPowered);
        tag.putBoolean(TAG_RIGHT, rightPowered);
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
            if (!allowInsert || locked || maxAmount <= 0L) {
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
            if (!allowExtract || locked || maxAmount <= 0L) {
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
            return allowInsert && !locked;
        }

        @Override
        public boolean canExtract() {
            return allowExtract && !locked;
        }
    }
}
