package com.reveltechnologies.technify.block;

import com.reveltechnologies.revel_lib.api.BlockPos;
import com.reveltechnologies.revel_lib.api.Direction;
import com.reveltechnologies.revel_lib.api.ResourceId;
import com.reveltechnologies.revel_lib.api.blockentity.BlockEntityInstance;
import com.reveltechnologies.revel_lib.api.data.DataTag;
import com.reveltechnologies.revel_lib.api.inventory.ItemInventory;
import com.reveltechnologies.revel_lib.api.item.ItemStackData;
import com.reveltechnologies.revel_lib.api.world.WorldAccess;
import com.reveltechnologies.technify.api.energy.EnergyStorage;

import java.util.Locale;
import java.util.Optional;

/**
 * Block entity for {@link FuelGeneratorBlock}. Features a single fuel input slot, dynamically
 * burns solid/liquid furnace fuels to generate {@value #GENERATION_PER_TICK} E/t, emits flame
 * and smoke particles with furnace crackle audio while burning, and pushes energy to adjacent
 * Technify systems.
 */
public final class FuelGeneratorBlockEntity implements BlockEntityInstance, EnergyStorage, ItemInventory {
    public static final int SLOT_FUEL = 0;

    public static final long CAPACITY = 16_000L;
    public static final long MAX_EXTRACT_PER_TICK = 250L;
    public static final long GENERATION_PER_TICK = 35L;

    private static final String TAG_ENERGY = "energy";
    private static final String TAG_BURN_REMAINING = "burnRemaining";
    private static final String TAG_BURN_TOTAL = "burnTotal";

    private static final ResourceId FLAME_PARTICLE = ResourceId.minecraft("flame");
    private static final ResourceId SMOKE_PARTICLE = ResourceId.minecraft("smoke");
    private static final ResourceId CRACKLE_SOUND = ResourceId.minecraft("block.furnace.fire_crackle");
    private static final ResourceId LAVA_BUCKET = ResourceId.minecraft("lava_bucket");
    private static final ResourceId EMPTY_BUCKET = ResourceId.minecraft("bucket");

    private long energy;
    private int burnRemaining;
    private int burnTotal;
    private int effectTick;
    private ItemStackData fuelStack = ItemStackData.EMPTY;

    @Override
    public void tickServer(WorldAccess world, BlockPos pos) {
        boolean dirty = false;

        // Start burning a new fuel item if idle and buffer has room
        if (burnRemaining <= 0 && energy < CAPACITY && !fuelStack.isEmpty()) {
            int burnTime = resolveBurnTime(world, fuelStack.itemId());
            if (burnTime > 0) {
                this.burnRemaining = burnTime;
                this.burnTotal = burnTime;
                if (LAVA_BUCKET.equals(fuelStack.itemId())) {
                    fuelStack = ItemStackData.of(EMPTY_BUCKET, 1);
                } else {
                    fuelStack = fuelStack.count() > 1
                            ? fuelStack.withCount(fuelStack.count() - 1)
                            : ItemStackData.EMPTY;
                }
                dirty = true;
            }
        }

        boolean burning = burnRemaining > 0;
        if (burning) {
            burnRemaining--;
            long before = energy;
            energy = Math.min(CAPACITY, energy + GENERATION_PER_TICK);
            if (energy != before) {
                dirty = true;
            } else {
                dirty = true;
            }

            effectTick++;
            if (effectTick % 6 == 0) {
                Direction facing = world.getBlockState(pos).get(FuelGeneratorBlock.FACING);
                if (facing == Direction.UP || facing == Direction.DOWN) {
                    facing = Direction.NORTH;
                }
                double fx = pos.x() + 0.5 + facing.stepX() * 0.54;
                double fy = pos.y() + 0.35;
                double fz = pos.z() + 0.5 + facing.stepZ() * 0.54;
                world.spawnParticle(FLAME_PARTICLE, fx, fy, fz, 0.0, 0.02, 0.0);
                world.spawnParticle(SMOKE_PARTICLE, pos.x() + 0.5, pos.y() + 1.05, pos.z() + 0.5, 0.0, 0.04, 0.0);
            }
            if (effectTick % 28 == 0) {
                world.playSound(pos, CRACKLE_SOUND, 0.45f, 1.0f);
            }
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

        if (world.getBlockState(pos).get(FuelGeneratorBlock.BURNING) != burning) {
            world.setBlockStateProperty(pos, FuelGeneratorBlock.BURNING, burning);
        }

        if (dirty) {
            world.markDirty(pos);
        }
    }

    public static int resolveBurnTime(WorldAccess world, ResourceId itemId) {
        if (itemId == null) {
            return 0;
        }
        int platformTime = world.getFuelBurnTime(itemId);
        if (platformTime > 0) {
            return platformTime;
        }
        String p = itemId.path().toLowerCase(Locale.ROOT);
        return switch (p) {
            case "coal", "charcoal" -> 1600;
            case "coal_block" -> 16000;
            case "blaze_rod" -> 2400;
            case "lava_bucket" -> 20000;
            case "dried_kelp_block" -> 4000;
            case "stick" -> 100;
            case "bamboo" -> 50;
            default -> {
                if (p.endsWith("_planks") || p.endsWith("_log") || p.endsWith("_wood")) {
                    yield 300;
                }
                yield 0;
            }
        };
    }

    public boolean isBurning() {
        return burnRemaining > 0;
    }

    public int getBurnRemaining() {
        return burnRemaining;
    }

    public int getBurnTotal() {
        return burnTotal;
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
        if (!simulate) {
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
        return burnRemaining > 0 ? GENERATION_PER_TICK : 0L;
    }

    @Override
    public long getUsagePerTick(WorldAccess world, BlockPos pos) {
        return 0L;
    }

    // --- ItemInventory (1 fuel input slot) ---

    @Override
    public int getSlotCount() {
        return 1;
    }

    @Override
    public ItemStackData getStack(int slot) {
        return slot == SLOT_FUEL ? fuelStack : ItemStackData.EMPTY;
    }

    @Override
    public void setStack(int slot, ItemStackData stack) {
        if (slot == SLOT_FUEL) {
            this.fuelStack = stack != null ? stack : ItemStackData.EMPTY;
        }
    }

    @Override
    public int getMaxStackSize(int slot) {
        return 64;
    }

    @Override
    public boolean canInsert(int slot, ResourceId itemId) {
        return slot == SLOT_FUEL;
    }

    @Override
    public boolean canExtract(int slot) {
        return slot == SLOT_FUEL;
    }

    // --- Persistence & Capabilities ---

    @Override
    public void save(DataTag tag) {
        tag.putLong(TAG_ENERGY, energy);
        tag.putInt(TAG_BURN_REMAINING, burnRemaining);
        tag.putInt(TAG_BURN_TOTAL, burnTotal);
        fuelStack.save(tag, "fuel");
    }

    @Override
    public void load(DataTag tag) {
        this.energy = Math.max(0L, Math.min(CAPACITY, tag.getLong(TAG_ENERGY, 0L)));
        this.burnRemaining = Math.max(0, tag.getInt(TAG_BURN_REMAINING, 0));
        this.burnTotal = Math.max(0, tag.getInt(TAG_BURN_TOTAL, 0));
        this.fuelStack = ItemStackData.load(tag, "fuel");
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
