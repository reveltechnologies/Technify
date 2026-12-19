package com.reveltechnologies.technify.block;

import com.reveltechnologies.revel_lib.api.BlockPos;
import com.reveltechnologies.revel_lib.api.Direction;
import com.reveltechnologies.revel_lib.api.ResourceId;
import com.reveltechnologies.revel_lib.api.block.BlockStateSnapshot;
import com.reveltechnologies.revel_lib.api.blockentity.BlockEntityInstance;
import com.reveltechnologies.revel_lib.api.data.DataTag;
import com.reveltechnologies.revel_lib.api.inventory.ItemInventory;
import com.reveltechnologies.revel_lib.api.item.ItemStackData;
import com.reveltechnologies.revel_lib.api.render.PartTransform;
import com.reveltechnologies.revel_lib.api.render.RenderCommand;
import com.reveltechnologies.revel_lib.api.world.WorldAccess;
import com.reveltechnologies.technify.api.energy.EnergyStorage;
import com.reveltechnologies.technify.api.energy.ItemBattery;

import java.util.List;

/**
 * Block entity for {@link ChargerBlock}.
 * Buffers energy from a connected Technify system, charges rechargeable items placed in its
 * top cradle, and renders both the item and a live glowing battery % bar on the front face.
 */
public final class ChargerBlockEntity implements BlockEntityInstance, EnergyStorage, ItemInventory {
    public static final long CAPACITY = 5_000L;
    public static final long MAX_INSERT_PER_TICK = 250L;
    public static final long CHARGE_RATE_PER_TICK = 50L;

    private static final String TAG_ENERGY = "energy";
    private static final String TAG_FACING = "facing";
    private static final String TAG_CHARGING = "charging";
    private static final String TAG_LAST_RATE = "lastRate";

    private long energy;
    private Direction facing = Direction.NORTH;
    private ItemStackData storedItem = ItemStackData.EMPTY;
    private boolean activelyCharging;
    private long lastChargeRate;

    @Override
    public void tickServer(WorldAccess world, BlockPos pos) {
        BlockStateSnapshot state = world.getBlockState(pos);
        Direction currentFacing = state.get(ChargerBlock.FACING);
        if (currentFacing == Direction.UP || currentFacing == Direction.DOWN) {
            currentFacing = Direction.NORTH;
        }

        boolean dirty = false;
        boolean sync = (facing != currentFacing);
        this.facing = currentFacing;

        boolean hasPower = energy > 0L;
        boolean chargingNow = false;
        long rateNow = 0L;

        if (hasPower && !storedItem.isEmpty() && ItemBattery.isRechargeable(storedItem)) {
            long toTransfer = Math.min(energy, CHARGE_RATE_PER_TICK);
            ItemBattery.ChargeResult result = ItemBattery.charge(storedItem, toTransfer);
            if (result.accepted() > 0L) {
                storedItem = result.stack();
                energy -= result.accepted();
                rateNow = result.accepted();
                chargingNow = true;
                dirty = true;
                sync = true;
            }
        }

        if (this.activelyCharging != chargingNow || this.lastChargeRate != rateNow) {
            this.activelyCharging = chargingNow;
            this.lastChargeRate = rateNow;
            sync = true;
        }

        if (state.get(ChargerBlock.POWERED) != hasPower) {
            world.setBlockStateProperty(pos, ChargerBlock.POWERED, hasPower);
        }
        if (state.get(ChargerBlock.CHARGING) != chargingNow) {
            world.setBlockStateProperty(pos, ChargerBlock.CHARGING, chargingNow);
        }

        if (dirty || sync) {
            world.markDirty(pos);
        }
        if (sync) {
            world.syncBlockEntity(pos);
        }
    }

    public static void renderCharger(
            BlockEntityInstance entity,
            WorldAccess world,
            BlockPos pos,
            float partialTick,
            List<RenderCommand> out
    ) {
        if (!(entity instanceof ChargerBlockEntity charger)) {
            return;
        }

        ItemStackData item = charger.storedItem;
        if (item.isEmpty()) {
            return;
        }

        float yRot = switch (charger.facing) {
            case EAST -> -90.0f;
            case SOUTH -> 180.0f;
            case WEST -> 90.0f;
            default -> 0.0f;
        };

        // 1. Render the placed item inside the top charging prongs
        PartTransform itemTransform = PartTransform.builder()
                .translate(0.5, 1.15, 0.5)
                .pivot(0.5, 0.5, 0.5)
                .rotate(0.0f, yRot, 0.0f)
                .scale(0.55f)
                .build();
        out.add(RenderCommand.item(item.itemId(), itemTransform));

        // 2. Render live glowing battery % bar on the front of the bottom block
        float fill = ItemBattery.getFillRatio(item);
        if (fill > 0.0f) {
            int barColor = fill < 0.3f ? 0xFF4444 : (fill <= 0.8f ? 0x38C6FF : 0x44FF88);
            // Scale along X anchored at the bar's left edge (x = 3/16) in local model space
            double anchorX = 3.0 / 16.0;
            double barShift = anchorX * (1.0 - fill);
            PartTransform barTransform = PartTransform.builder()
                    .translate(barShift, 0.0, 0.0)
                    .pivot(0.5, 0.5, 0.5)
                    .rotate(0.0f, yRot, 0.0f)
                    .scale(fill, 1.0f, 1.0f)
                    .build();
            out.add(RenderCommand.glowingModel(ChargerBlock.CHARGE_BAR_MODEL, barTransform, barColor));
        }
    }

    public ItemStackData getStoredItem() {
        return storedItem;
    }

    public void setStoredItem(ItemStackData stack) {
        this.storedItem = stack != null ? stack : ItemStackData.EMPTY;
    }

    public boolean isActivelyCharging() {
        return activelyCharging;
    }

    public long getLastChargeRate() {
        return lastChargeRate;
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
        return activelyCharging ? lastChargeRate : 0L;
    }

    // --- ItemInventory (1 slot for the rechargeable item) ---

    @Override
    public int getSlotCount() {
        return 1;
    }

    @Override
    public ItemStackData getStack(int slot) {
        return slot == 0 ? storedItem : ItemStackData.EMPTY;
    }

    @Override
    public void setStack(int slot, ItemStackData stack) {
        if (slot == 0) {
            setStoredItem(stack);
        }
    }

    @Override
    public int getMaxStackSize(int slot) {
        return 1;
    }

    @Override
    public boolean canInsert(int slot, ResourceId itemId) {
        return slot == 0 && ItemBattery.getSpec(itemId).isPresent();
    }

    @Override
    public boolean canExtract(int slot) {
        return slot == 0;
    }

    // --- Persistence & Capabilities ---

    @Override
    public void save(DataTag tag) {
        tag.putLong(TAG_ENERGY, energy);
        tag.putString(TAG_FACING, facing.name());
        tag.putBoolean(TAG_CHARGING, activelyCharging);
        tag.putLong(TAG_LAST_RATE, lastChargeRate);
        storedItem.save(tag, "item");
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
        this.activelyCharging = tag.getBoolean(TAG_CHARGING, false);
        this.lastChargeRate = Math.max(0L, tag.getLong(TAG_LAST_RATE, 0L));
        this.storedItem = ItemStackData.load(tag, "item");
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
