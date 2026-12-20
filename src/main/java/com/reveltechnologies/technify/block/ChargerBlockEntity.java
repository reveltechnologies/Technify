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
import com.reveltechnologies.technify.api.energy.EnergyNetwork;
import com.reveltechnologies.technify.api.energy.EnergyStorage;
import com.reveltechnologies.technify.api.energy.ItemBattery;

import java.util.List;
public final class ChargerBlockEntity implements BlockEntityInstance, EnergyStorage, ItemInventory {
    public static final long CAPACITY = 0L;
    public static final long MAX_INSERT_PER_TICK = 250L;
    public static final long CHARGE_RATE_PER_TICK = 50L;

    private static final String TAG_FACING = "facing";
    private static final String TAG_CHARGING = "charging";
    private static final String TAG_LAST_RATE = "lastRate";

    private long receivedThisTick;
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

        boolean hasPower = receivedThisTick > 0L || EnergyNetwork.hasLivePower(world, pos);
        boolean chargingNow = false;
        long rateNow = 0L;

        if (receivedThisTick > 0L && !storedItem.isEmpty() && ItemBattery.isRechargeable(storedItem)) {
            long toTransfer = Math.min(receivedThisTick, CHARGE_RATE_PER_TICK);
            ItemBattery.ChargeResult result = ItemBattery.charge(storedItem, toTransfer);
            if (result.accepted() > 0L) {
                storedItem = result.stack();
                rateNow = result.accepted();
                chargingNow = true;
                dirty = true;
                sync = true;
            }
        }
        receivedThisTick = 0L;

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

        PartTransform itemTransform = PartTransform.builder()
                .translate(0.5, 1.15, 0.5)
                .pivot(0.5, 0.5, 0.5)
                .rotate(0.0f, yRot, 0.0f)
                .scale(0.55f)
                .build();
        out.add(RenderCommand.item(item.itemId(), itemTransform));

        float fill = ItemBattery.getFillRatio(item);
        if (fill > 0.0f) {
            int barColor = fill < 0.3f ? 0xFF4444 : (fill <= 0.8f ? 0x38C6FF : 0x44FF88);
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
        if (maxAmount <= 0L || storedItem.isEmpty() || !ItemBattery.isRechargeable(storedItem)) {
            return 0L;
        }
        long missing = ItemBattery.getCapacity(storedItem.itemId()) - ItemBattery.getEnergy(storedItem);
        if (missing <= 0L) {
            return 0L;
        }
        long needed = Math.max(0L, Math.min(missing, CHARGE_RATE_PER_TICK) - receivedThisTick);
        long accepted = Math.min(needed, maxAmount);
        if (!simulate && accepted > 0L) {
            receivedThisTick += accepted;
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


    @Override
    public void save(DataTag tag) {
        tag.putString(TAG_FACING, facing.name());
        tag.putBoolean(TAG_CHARGING, activelyCharging);
        tag.putLong(TAG_LAST_RATE, lastChargeRate);
        storedItem.save(tag, "item");
    }

    @Override
    public void load(DataTag tag) {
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
