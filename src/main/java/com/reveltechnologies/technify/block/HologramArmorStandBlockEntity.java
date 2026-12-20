package com.reveltechnologies.technify.block;

import com.reveltechnologies.revel_lib.api.BlockPos;
import com.reveltechnologies.revel_lib.api.Direction;
import com.reveltechnologies.revel_lib.api.ResourceId;
import com.reveltechnologies.revel_lib.api.block.BlockStateSnapshot;
import com.reveltechnologies.revel_lib.api.blockentity.BlockEntityInstance;
import com.reveltechnologies.revel_lib.api.data.DataTag;
import com.reveltechnologies.revel_lib.api.item.EquipmentSlot;
import com.reveltechnologies.revel_lib.api.item.ItemStackData;
import com.reveltechnologies.revel_lib.api.render.PartTransform;
import com.reveltechnologies.revel_lib.api.render.RenderCommand;
import com.reveltechnologies.revel_lib.api.world.WorldAccess;
import com.reveltechnologies.technify.api.energy.EnergyStorage;
import com.reveltechnologies.technify.registry.ModBlocks;
import com.reveltechnologies.technify.registry.ModItems;

import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * Block entity for {@link HologramArmorStandBlock}. Consumes a small continuous energy flow
 * ({@value #ENERGY_PER_TICK} E/t) to project its animated translucent hologram and render stored
 * armor. Losing power hides the hologram and locks stored armor without dropping it.
 */
public final class HologramArmorStandBlockEntity implements BlockEntityInstance, EnergyStorage {
    public static final long CAPACITY = 1_000L;
    public static final long MAX_INSERT_PER_TICK = 100L;
    public static final long ENERGY_PER_TICK = 2L;

    private static final String TAG_ENERGY = "energy";
    private static final String TAG_FACING = "facing";
    private static final String TAG_ACTIVE = "active";

    private long energy;
    private Direction facing = Direction.NORTH;
    private boolean active;
    private final Map<EquipmentSlot, ItemStackData> armorSlots = new EnumMap<>(EquipmentSlot.class);

    public HologramArmorStandBlockEntity() {
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            armorSlots.put(slot, ItemStackData.EMPTY);
        }
    }

    @Override
    public void tickServer(WorldAccess world, BlockPos pos) {
        BlockStateSnapshot state = world.getBlockState(pos);
        Direction currentFacing = state.get(HologramArmorStandBlock.FACING);
        if (currentFacing == Direction.UP || currentFacing == Direction.DOWN) {
            currentFacing = Direction.NORTH;
        }

        boolean sync = (facing != currentFacing);
        this.facing = currentFacing;

        boolean nextActive;
        boolean dirty = false;
        if (energy >= ENERGY_PER_TICK) {
            energy -= ENERGY_PER_TICK;
            nextActive = true;
            dirty = true;
        } else {
            if (energy > 0L) {
                energy = 0L;
                dirty = true;
            }
            nextActive = false;
        }

        if (this.active != nextActive) {
            this.active = nextActive;
            sync = true;
        }

        if (state.get(HologramArmorStandBlock.POWERED) != nextActive) {
            world.setBlockStateProperty(pos, HologramArmorStandBlock.POWERED, nextActive);
        }

        if (dirty || sync) {
            world.markDirty(pos);
        }
        if (sync) {
            world.syncBlockEntity(pos);
        }
    }

    public static void renderHologram(
            BlockEntityInstance entity,
            WorldAccess world,
            BlockPos pos,
            float partialTick,
            List<RenderCommand> out
    ) {
        if (!(entity instanceof HologramArmorStandBlockEntity stand) || !stand.isHologramActive()) {
            return;
        }

        float yRot = switch (stand.facing) {
            case EAST -> -90.0f;
            case SOUTH -> 180.0f;
            case WEST -> 90.0f;
            default -> 0.0f;
        };

        double t = world.getGameTime() + partialTick;
        double bob = Math.sin(t * 0.08) * 0.015;
        float alpha = (float) (0.68 + 0.08 * Math.sin(t * 0.25));

        PartTransform holoTransform = PartTransform.builder()
                .translate(0.0, bob, 0.0)
                .pivot(0.5, 0.5, 0.5)
                .rotate(0.0f, yRot, 0.0f)
                .build();
        ResourceId blockId = world.getBlockId(pos);
        ResourceId holoModel;
        if (ModBlocks.HOLOGRAM_PLAYER_STAND.equals(blockId)) {
            holoModel = HologramArmorStandBlock.PLAYER_HOLOGRAM_MODEL;
        } else if (ModBlocks.HOLOGRAM_SLIM_STAND.equals(blockId)) {
            holoModel = HologramArmorStandBlock.SLIM_HOLOGRAM_MODEL;
        } else {
            holoModel = HologramArmorStandBlock.HOLOGRAM_MODEL;
        }
        out.add(RenderCommand.translucentGlowingModel(
                holoModel,
                holoTransform,
                0x77F2FF,
                alpha
        ));

        PartTransform armorTransform = PartTransform.builder()
                .translate(0.5, 0.25 + bob, 0.5)
                .pivot(0.5, 0.5, 0.5)
                .rotate(0.0f, yRot, 0.0f)
                .build();
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            ItemStackData stack = stand.getArmor(slot);
            if (!stack.isEmpty()) {
                out.add(RenderCommand.armorPiece(stack.itemId(), slot, armorTransform));
            }
        }
    }

    public static Optional<EquipmentSlot> resolveArmorSlot(WorldAccess world, ResourceId itemId) {
        if (itemId == null) {
            return Optional.empty();
        }
        Optional<EquipmentSlot> queried = world.getArmorSlot(itemId);
        if (queried.isPresent()) {
            return queried;
        }
        if (ModItems.VISOR.equals(itemId)) {
            return Optional.of(EquipmentSlot.HEAD);
        }
        String p = itemId.path().toLowerCase(Locale.ROOT);
        if (p.endsWith("_helmet") || p.endsWith("_cap") || p.endsWith("_visor")
                || p.endsWith("_hat") || p.endsWith("skull") || p.endsWith("head")) {
            return Optional.of(EquipmentSlot.HEAD);
        }
        if (p.endsWith("_chestplate") || p.endsWith("_tunic") || p.endsWith("elytra")) {
            return Optional.of(EquipmentSlot.CHEST);
        }
        if (p.endsWith("_leggings") || p.endsWith("_pants")) {
            return Optional.of(EquipmentSlot.LEGS);
        }
        if (p.endsWith("_boots") || p.endsWith("_shoes")) {
            return Optional.of(EquipmentSlot.FEET);
        }
        return Optional.empty();
    }

    public boolean isHologramActive() {
        return active;
    }

    public ItemStackData getArmor(EquipmentSlot slot) {
        return armorSlots.getOrDefault(slot, ItemStackData.EMPTY);
    }

    public void setArmor(EquipmentSlot slot, ItemStackData stack) {
        armorSlots.put(slot, stack != null ? stack : ItemStackData.EMPTY);
    }

    public int getEquippedCount() {
        int count = 0;
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            if (!getArmor(slot).isEmpty()) {
                count++;
            }
        }
        return count;
    }

    private static String slotTagKey(EquipmentSlot slot) {
        return "armor_" + slot.name().toLowerCase(Locale.ROOT);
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
        return active ? ENERGY_PER_TICK : 0L;
    }


    @Override
    public void save(DataTag tag) {
        tag.putLong(TAG_ENERGY, energy);
        tag.putString(TAG_FACING, facing.name());
        tag.putBoolean(TAG_ACTIVE, active);
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            getArmor(slot).save(tag, slotTagKey(slot));
        }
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
        this.active = tag.getBoolean(TAG_ACTIVE, false);
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            this.armorSlots.put(slot, ItemStackData.load(tag, slotTagKey(slot)));
        }
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T> T getCapability(ResourceId capabilityId, Direction side) {
        if (EnergyStorage.CAPABILITY_ID.equals(capabilityId)) {
            return (T) this;
        }
        return null;
    }
}
