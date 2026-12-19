package com.reveltechnologies.technify.block;

import com.reveltechnologies.revel_lib.api.BlockPos;
import com.reveltechnologies.revel_lib.api.Direction;
import com.reveltechnologies.revel_lib.api.ResourceId;
import com.reveltechnologies.revel_lib.api.blockentity.BlockEntityInstance;
import com.reveltechnologies.revel_lib.api.data.DataTag;
import com.reveltechnologies.revel_lib.api.inventory.ItemInventory;
import com.reveltechnologies.revel_lib.api.item.ItemStackData;
import com.reveltechnologies.revel_lib.api.world.SmeltingRecipeResult;
import com.reveltechnologies.revel_lib.api.world.WorldAccess;
import com.reveltechnologies.technify.api.energy.EnergyStorage;

import java.util.Optional;

/**
 * Block entity for {@link ElectricFurnaceBlock}.
 * Features 2 slots only (Input and Output — no fuel slot), smelts at ~1.43x vanilla speed
 * (140 ticks for standard 200-tick recipes), consumes {@value #ENERGY_PER_TICK} E/t while working,
 * and updates its visual/light state based on working and energy sufficiency.
 */
public final class ElectricFurnaceBlockEntity implements BlockEntityInstance, EnergyStorage, ItemInventory {
    public static final int SLOT_INPUT = 0;
    public static final int SLOT_OUTPUT = 1;

    public static final long CAPACITY = 4_000L;
    public static final long MAX_INSERT_PER_TICK = 200L;
    public static final long ENERGY_PER_TICK = 20L;
    public static final float SPEED_MULTIPLIER = 0.7f; // 140 ticks vs vanilla 200 ticks
    public static final int DEFAULT_COOK_TIME = 140;

    private static final String TAG_ENERGY = "energy";
    private static final String TAG_COOK_PROGRESS = "cookProgress";
    private static final String TAG_COOK_TOTAL = "cookTotal";
    private static final String TAG_STATUS = "status";
    private static final ResourceId SPARK_PARTICLE = ResourceId.minecraft("electric_spark");
    private static final ResourceId SMOKE_PARTICLE = ResourceId.minecraft("smoke");
    private static final ResourceId CRACKLE_SOUND = ResourceId.minecraft("block.furnace.fire_crackle");

    private long energy;
    private int cookProgress;
    private int cookTimeTotal = DEFAULT_COOK_TIME;
    private int effectTick;
    private ElectricFurnaceBlock.FurnaceStatus status = ElectricFurnaceBlock.FurnaceStatus.OFFLINE;

    private ItemStackData inputStack = ItemStackData.EMPTY;
    private ItemStackData outputStack = ItemStackData.EMPTY;

    @Override
    public void tickServer(WorldAccess world, BlockPos pos) {
        boolean dirty = false;
        ElectricFurnaceBlock.FurnaceStatus nextStatus;

        Optional<SmeltingRecipeResult> recipeOpt = !inputStack.isEmpty()
                ? world.findSmeltingRecipe(inputStack.itemId())
                : Optional.empty();

        if (recipeOpt.isPresent() && canAcceptOutput(recipeOpt.get())) {
            SmeltingRecipeResult recipe = recipeOpt.get();
            int targetTime = Math.max(20, Math.round(recipe.cookingTimeTicks() * SPEED_MULTIPLIER));
            if (cookTimeTotal != targetTime) {
                cookTimeTotal = targetTime;
            }

            if (energy >= ENERGY_PER_TICK) {
                energy -= ENERGY_PER_TICK;
                cookProgress++;
                nextStatus = ElectricFurnaceBlock.FurnaceStatus.WORKING;
                dirty = true;

                effectTick++;
                if (effectTick % 8 == 0) {
                    Direction facing = world.getBlockState(pos).get(ElectricFurnaceBlock.FACING);
                    if (facing == Direction.UP || facing == Direction.DOWN) {
                        facing = Direction.NORTH;
                    }
                    double fx = pos.x() + 0.5 + facing.stepX() * 0.54;
                    double fy = pos.y() + 0.45;
                    double fz = pos.z() + 0.5 + facing.stepZ() * 0.54;
                    world.spawnParticle(SPARK_PARTICLE, fx, fy, fz, 0.0, 0.02, 0.0);
                    world.spawnParticle(SMOKE_PARTICLE, pos.x() + 0.5, pos.y() + 1.05, pos.z() + 0.5, 0.0, 0.03, 0.0);
                }
                if (effectTick % 32 == 0) {
                    world.playSound(pos, CRACKLE_SOUND, 0.35f, 1.2f);
                }

                if (cookProgress >= cookTimeTotal) {
                    completeSmelt(recipe);
                    cookProgress = 0;
                }
            } else {
                // Item is ready to smelt, but not enough energy is coming in
                if (cookProgress > 0) {
                    cookProgress--;
                    dirty = true;
                }
                nextStatus = ElectricFurnaceBlock.FurnaceStatus.LOW_POWER;
            }
        } else {
            if (cookProgress != 0) {
                cookProgress = 0;
                dirty = true;
            }
            nextStatus = energy >= ENERGY_PER_TICK
                    ? ElectricFurnaceBlock.FurnaceStatus.STANDBY
                    : ElectricFurnaceBlock.FurnaceStatus.OFFLINE;
        }

        if (status != nextStatus) {
            status = nextStatus;
            world.setBlockStateProperty(pos, ElectricFurnaceBlock.STATUS, nextStatus);
            dirty = true;
        } else {
            ElectricFurnaceBlock.FurnaceStatus stateStatus = world.getBlockState(pos).get(ElectricFurnaceBlock.STATUS);
            if (stateStatus != nextStatus) {
                world.setBlockStateProperty(pos, ElectricFurnaceBlock.STATUS, nextStatus);
            }
        }

        if (dirty) {
            world.markDirty(pos);
        }
    }

    private boolean canAcceptOutput(SmeltingRecipeResult recipe) {
        if (outputStack.isEmpty()) {
            return recipe.outputCount() <= getMaxStackSize(SLOT_OUTPUT);
        }
        return outputStack.itemId().equals(recipe.outputItemId())
                && outputStack.count() + recipe.outputCount() <= getMaxStackSize(SLOT_OUTPUT);
    }

    private void completeSmelt(SmeltingRecipeResult recipe) {
        inputStack = inputStack.withCount(inputStack.count() - 1);
        if (outputStack.isEmpty()) {
            outputStack = ItemStackData.of(recipe.outputItemId(), recipe.outputCount());
        } else {
            outputStack = outputStack.withCount(outputStack.count() + recipe.outputCount());
        }
    }

    public int getCookProgress() {
        return cookProgress;
    }

    public int getCookTimeTotal() {
        return cookTimeTotal;
    }

    public ElectricFurnaceBlock.FurnaceStatus getStatus() {
        return status;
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
        return status == ElectricFurnaceBlock.FurnaceStatus.WORKING ? ENERGY_PER_TICK : 0L;
    }

    // --- ItemInventory (Input + Output only, no fuel slot) ---

    @Override
    public int getSlotCount() {
        return 2;
    }

    @Override
    public ItemStackData getStack(int slot) {
        return switch (slot) {
            case SLOT_INPUT -> inputStack;
            case SLOT_OUTPUT -> outputStack;
            default -> ItemStackData.EMPTY;
        };
    }

    @Override
    public void setStack(int slot, ItemStackData stack) {
        ItemStackData safe = stack != null ? stack : ItemStackData.EMPTY;
        switch (slot) {
            case SLOT_INPUT -> {
                if (!inputStack.itemId().equals(safe.itemId())) {
                    cookProgress = 0;
                }
                inputStack = safe;
            }
            case SLOT_OUTPUT -> outputStack = safe;
            default -> {
            }
        }
    }

    @Override
    public boolean canInsert(int slot, ResourceId itemId) {
        return slot == SLOT_INPUT;
    }

    @Override
    public boolean canExtract(int slot) {
        return slot == SLOT_OUTPUT;
    }

    // --- Persistence & Capabilities ---

    @Override
    public void save(DataTag tag) {
        tag.putLong(TAG_ENERGY, energy);
        tag.putInt(TAG_COOK_PROGRESS, cookProgress);
        tag.putInt(TAG_COOK_TOTAL, cookTimeTotal);
        tag.putString(TAG_STATUS, status.name());
        inputStack.save(tag, "input");
        outputStack.save(tag, "output");
    }

    @Override
    public void load(DataTag tag) {
        this.energy = Math.max(0L, Math.min(CAPACITY, tag.getLong(TAG_ENERGY, 0L)));
        this.cookProgress = Math.max(0, tag.getInt(TAG_COOK_PROGRESS, 0));
        this.cookTimeTotal = Math.max(20, tag.getInt(TAG_COOK_TOTAL, DEFAULT_COOK_TIME));
        String statusName = tag.getString(TAG_STATUS, ElectricFurnaceBlock.FurnaceStatus.OFFLINE.name());
        try {
            this.status = ElectricFurnaceBlock.FurnaceStatus.valueOf(statusName);
        } catch (IllegalArgumentException ignored) {
            this.status = ElectricFurnaceBlock.FurnaceStatus.OFFLINE;
        }
        this.inputStack = ItemStackData.load(tag, "input");
        this.outputStack = ItemStackData.load(tag, "output");
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T> T getCapability(ResourceId capabilityId, Direction side) {
        if (EnergyStorage.CAPABILITY_ID.equals(capabilityId)) {
            return (T) this;
        }
        if (ItemInventory.CAPABILITY_ID.equals(capabilityId)) {
            return (T) this;
        }
        return null;
    }
}
