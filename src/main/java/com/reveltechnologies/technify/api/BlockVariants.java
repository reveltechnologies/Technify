package com.reveltechnologies.technify.api;

import com.reveltechnologies.revel_lib.api.InteractionResult;
import com.reveltechnologies.revel_lib.api.ResourceId;
import com.reveltechnologies.revel_lib.api.block.BlockUseContext;
import com.reveltechnologies.revel_lib.api.item.ItemStackData;
import com.reveltechnologies.revel_lib.api.item.ItemUseContext;
import com.reveltechnologies.technify.api.energy.ItemBattery;
import com.reveltechnologies.technify.registry.ModBlocks;
import com.reveltechnologies.technify.registry.ModItems;
import com.reveltechnologies.technify.registry.ModScreens;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Registry of interchangeable Technify block variants selectable through the Tech Pad UI.
 */
public final class BlockVariants {
    private static final ResourceId ERROR_SOUND = ResourceId.minecraft("block.note_block.bass");
    private static final ResourceId OPEN_SOUND = ResourceId.minecraft("ui.button.click");

    private static final Map<ResourceId, List<ResourceId>> GROUPS = new ConcurrentHashMap<>();
    private static final Map<ResourceId, String> NAMES = new ConcurrentHashMap<>();
    private static final Map<ResourceId, String> DESCRIPTIONS = new ConcurrentHashMap<>();

    static {
        registerGroup(ModBlocks.ELECTRIC_FURNACE, ModBlocks.FUEL_GENERATOR, ModBlocks.THERMAL_GENERATOR);
        describe(ModBlocks.ELECTRIC_FURNACE, "Electric Furnace", "Consumes 20 E/t to smelt items");
        describe(ModBlocks.FUEL_GENERATOR, "Fuel Generator", "Burns fuel to generate +35 E/t");
        describe(ModBlocks.THERMAL_GENERATOR, "Thermal Generator", "Generates +6..48 E/t from lava/magma");

        registerGroup(ModBlocks.ENERGY_COG, ModBlocks.KINETIC_COG);
        describe(ModBlocks.ENERGY_COG, "Energy Cog", "Consumes 16 E/t for 512 SU @ 32 RPM");
        describe(ModBlocks.KINETIC_COG, "Kinetic Cog", "Converts SU rotation into E/t");

        registerGroup(ModBlocks.HOLOGRAM_ARMOR_STAND, ModBlocks.HOLOGRAM_PLAYER_STAND, ModBlocks.HOLOGRAM_SLIM_STAND);
        describe(ModBlocks.HOLOGRAM_ARMOR_STAND, "Hologram Armor Stand", "Classic armor stand hologram");
        describe(ModBlocks.HOLOGRAM_PLAYER_STAND, "Hologram Stand (Classic)", "Normal humanoid player hologram");
        describe(ModBlocks.HOLOGRAM_SLIM_STAND, "Hologram Stand (Slim)", "Slim humanoid player hologram");
    }

    private BlockVariants() {
    }

    public static void registerGroup(ResourceId... variants) {
        if (variants == null || variants.length < 2) {
            return;
        }
        List<ResourceId> group = List.copyOf(List.of(variants));
        for (ResourceId id : group) {
            GROUPS.put(id, group);
        }
    }

    public static void describe(ResourceId blockId, String displayName, String shortDescription) {
        NAMES.put(blockId, displayName);
        DESCRIPTIONS.put(blockId, shortDescription);
    }

    public static List<ResourceId> getVariantsFor(ResourceId blockId) {
        return blockId != null ? GROUPS.getOrDefault(blockId, List.of()) : List.of();
    }

    public static List<List<ResourceId>> getAllGroups() {
        return new ArrayList<>(new LinkedHashSet<>(GROUPS.values()));
    }

    public static boolean hasVariants(ResourceId blockId) {
        return getVariantsFor(blockId).size() > 1;
    }

    public static String displayNameFor(ResourceId blockId) {
        if (blockId == null) {
            return "Unknown";
        }
        return NAMES.getOrDefault(blockId, blockId.path());
    }

    public static String descriptionFor(ResourceId blockId) {
        if (blockId == null) {
            return "";
        }
        return DESCRIPTIONS.getOrDefault(blockId, "");
    }

    /**
     * Checks if the player right-clicked a variant-capable block while holding the Tech Pad,
     * and opens the Tech Pad variant switcher UI when charged. Returns {@link InteractionResult#CONSUME}
     * so the target block's default screen or right-click action does not execute.
     */
    public static InteractionResult tryOpenTechPad(BlockUseContext context) {
        if (context.heldItem().isEmpty() || !ModItems.TECH_PAD.equals(context.heldItem().itemId())) {
            return InteractionResult.PASS;
        }
        ResourceId screenId = screenForTechPadTarget(context.blockId());
        if (screenId == null) {
            return InteractionResult.PASS;
        }
        if (ItemBattery.getEnergy(context.heldItem()) <= 0L) {
            if (!context.isClientSide()) {
                context.world().playSound(context.pos(), ERROR_SOUND, 0.5f, 0.6f);
            }
            return InteractionResult.CONSUME;
        }
        if (!context.isClientSide()) {
            context.world().playSound(context.pos(), OPEN_SOUND, 0.5f, 1.4f);
            context.world().openScreen(screenId, context.pos());
        }
        return InteractionResult.CONSUME;
    }

    /**
     * Item-side right-click interceptor for {@code ModItems.TECH_PAD}. When targeting a block with
     * Tech Pad UI support, opens the appropriate Tech Pad screen (or plays the depleted error tone)
     * and returns {@link InteractionResult#CONSUME} so the target block's own UI/right-click action
     * never runs.
     */
    public static InteractionResult tryOpenTechPad(ItemUseContext context) {
        if (context.world() == null || context.clickedPos() == null) {
            return InteractionResult.PASS;
        }
        ResourceId targetBlockId = context.world().getBlockId(context.clickedPos());
        ResourceId screenId = screenForTechPadTarget(targetBlockId);
        if (screenId == null) {
            return InteractionResult.PASS;
        }
        ItemStackData held = context.heldItem();
        if (!held.isEmpty() && ItemBattery.getEnergy(held) <= 0L) {
            if (!context.isClientSide()) {
                context.world().playSound(context.clickedPos(), ERROR_SOUND, 0.5f, 0.6f);
            }
            return InteractionResult.CONSUME;
        }
        if (!context.isClientSide()) {
            context.world().playSound(context.clickedPos(), OPEN_SOUND, 0.5f, 1.4f);
            context.world().openScreen(screenId, context.clickedPos());
        }
        return InteractionResult.CONSUME;
    }

    private static ResourceId screenForTechPadTarget(ResourceId blockId) {
        if (ModBlocks.ENERGY_ROUTER.equals(blockId)) {
            return ModScreens.ENERGY_ROUTER_PAD;
        }
        if (hasVariants(blockId)) {
            return ModScreens.TECH_PAD;
        }
        return null;
    }
}
