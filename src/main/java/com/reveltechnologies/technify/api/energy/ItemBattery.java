package com.reveltechnologies.technify.api.energy;

import com.reveltechnologies.revel_lib.api.ResourceId;
import com.reveltechnologies.revel_lib.api.data.DataTag;
import com.reveltechnologies.revel_lib.api.item.ItemStackData;
import com.reveltechnologies.revel_lib.api.item.ItemTooltipLine;
import com.reveltechnologies.revel_lib.api.item.ItemTooltipProvider;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Extensible registry and helper for rechargeable Technify items that store battery energy
 * inside their {@link ItemStackData#data()} tag.
 */
public final class ItemBattery {
    public static final String TAG_ENERGY = "technify_energy";
    public static final int TOOLTIP_BAR_WIDTH = 30;

    /**
     * Reusable dynamic tooltip provider displaying a color-coded
     * {@code [||||||||||||||||||||||||||||||] XX%} bar and exact energy readout for any
     * rechargeable Technify item.
     */
    public static final ItemTooltipProvider TOOLTIP_PROVIDER = stack -> {
        if (!isRechargeable(stack)) {
            return List.of();
        }
        long stored = getEnergy(stack);
        long capacity = getCapacity(stack.itemId());
        return List.of(
                ItemTooltipLine.energyBar(stored, capacity, TOOLTIP_BAR_WIDTH),
                ItemTooltipLine.energyReadout(stored, capacity)
        );
    };

    public record BatterySpec(long capacity, long maxChargeRate) {
        public BatterySpec {
            if (capacity <= 0L) {
                throw new IllegalArgumentException("capacity must be > 0");
            }
            if (maxChargeRate <= 0L) {
                throw new IllegalArgumentException("maxChargeRate must be > 0");
            }
        }
    }

    public record ChargeResult(ItemStackData stack, long accepted) {
    }

    private static final Map<ResourceId, BatterySpec> SPECS = new ConcurrentHashMap<>();

    private ItemBattery() {
    }

    public static void register(ResourceId itemId, long capacity, long maxChargeRate) {
        Objects.requireNonNull(itemId, "itemId");
        SPECS.put(itemId, new BatterySpec(capacity, maxChargeRate));
    }

    public static Optional<BatterySpec> getSpec(ResourceId itemId) {
        return itemId != null ? Optional.ofNullable(SPECS.get(itemId)) : Optional.empty();
    }

    public static Set<ResourceId> getRegisteredIds() {
        return Collections.unmodifiableSet(SPECS.keySet());
    }

    public static ItemStackData withEnergy(ResourceId itemId, long energy) {
        BatterySpec spec = SPECS.get(itemId);
        if (spec == null) {
            return ItemStackData.of(itemId, 1);
        }
        long clamped = Math.max(0L, Math.min(spec.capacity(), energy));
        DataTag tag = new DataTag();
        tag.putLong(TAG_ENERGY, clamped);
        return ItemStackData.of(itemId, 1).withData(tag);
    }

    public static boolean isRechargeable(ItemStackData stack) {
        return stack != null && !stack.isEmpty() && SPECS.containsKey(stack.itemId());
    }

    public static long getCapacity(ResourceId itemId) {
        BatterySpec spec = SPECS.get(itemId);
        return spec != null ? spec.capacity() : 0L;
    }

    public static long getEnergy(ItemStackData stack) {
        if (!isRechargeable(stack)) {
            return 0L;
        }
        BatterySpec spec = SPECS.get(stack.itemId());
        long raw = stack.data().getLong(TAG_ENERGY, spec.capacity());
        return Math.max(0L, Math.min(spec.capacity(), raw));
    }

    public static float getFillRatio(ItemStackData stack) {
        if (!isRechargeable(stack)) {
            return 0.0f;
        }
        long cap = getCapacity(stack.itemId());
        if (cap <= 0L) {
            return 0.0f;
        }
        return Math.min(1.0f, Math.max(0.0f, (float) getEnergy(stack) / (float) cap));
    }

    public static int getFillPercent(ItemStackData stack) {
        return Math.round(getFillRatio(stack) * 100.0f);
    }

    public static ChargeResult charge(ItemStackData stack, long maxAmount) {
        if (!isRechargeable(stack) || maxAmount <= 0L) {
            return new ChargeResult(stack, 0L);
        }
        BatterySpec spec = SPECS.get(stack.itemId());
        long current = getEnergy(stack);
        long accepted = Math.min(spec.capacity() - current, Math.min(maxAmount, spec.maxChargeRate()));
        if (accepted <= 0L) {
            return new ChargeResult(stack, 0L);
        }
        DataTag next = copyTag(stack.data());
        next.putLong(TAG_ENERGY, current + accepted);
        return new ChargeResult(stack.withData(next), accepted);
    }

    /**
     * Charges a rechargeable item without the per-tick rate cap (used for instant crafting-grid
     * battery transfers).
     */
    public static ChargeResult chargeInstant(ItemStackData stack, long maxAmount) {
        if (!isRechargeable(stack) || maxAmount <= 0L) {
            return new ChargeResult(stack, 0L);
        }
        BatterySpec spec = SPECS.get(stack.itemId());
        long current = getEnergy(stack);
        long accepted = Math.min(spec.capacity() - current, maxAmount);
        if (accepted <= 0L) {
            return new ChargeResult(stack, 0L);
        }
        DataTag next = copyTag(stack.data());
        next.putLong(TAG_ENERGY, current + accepted);
        return new ChargeResult(stack.withData(next), accepted);
    }

    public static Optional<ItemStackData> consume(ItemStackData stack, long amount) {
        if (!isRechargeable(stack) || amount <= 0L) {
            return Optional.empty();
        }
        long current = getEnergy(stack);
        if (current < amount) {
            return Optional.empty();
        }
        DataTag next = copyTag(stack.data());
        next.putLong(TAG_ENERGY, current - amount);
        return Optional.of(stack.withData(next));
    }

    private static DataTag copyTag(DataTag source) {
        DataTag copy = new DataTag();
        if (source == null || source.isEmpty()) {
            return copy;
        }
        for (String key : source.keys()) {
            Object val = source.asMap().get(key);
            if (val instanceof Integer i) copy.putInt(key, i);
            else if (val instanceof Long l) copy.putLong(key, l);
            else if (val instanceof Float f) copy.putFloat(key, f);
            else if (val instanceof Double d) copy.putDouble(key, d);
            else if (val instanceof Boolean b) copy.putBoolean(key, b);
            else if (val instanceof String s) copy.putString(key, s);
            else if (val instanceof DataTag t) copy.putTag(key, copyTag(t));
        }
        return copy;
    }
}
