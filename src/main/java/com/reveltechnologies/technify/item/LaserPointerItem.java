package com.reveltechnologies.technify.item;

import com.reveltechnologies.revel_lib.api.InteractionResult;
import com.reveltechnologies.revel_lib.api.ItemSettings;
import com.reveltechnologies.revel_lib.api.ResourceId;
import com.reveltechnologies.revel_lib.api.data.DataTag;
import com.reveltechnologies.revel_lib.api.item.ItemBehavior;
import com.reveltechnologies.revel_lib.api.item.ItemModelSpec;
import com.reveltechnologies.revel_lib.api.item.ItemStackData;
import com.reveltechnologies.revel_lib.api.item.ItemTickContext;
import com.reveltechnologies.revel_lib.api.item.ItemUseContext;
import com.reveltechnologies.revel_lib.api.item.LaserBeamSpec;
import com.reveltechnologies.technify.TechnifyMod;
import com.reveltechnologies.technify.api.energy.ItemBattery;
import com.reveltechnologies.technify.registry.ModCreativeTabs;
import com.reveltechnologies.technify.registry.ModItems;

import java.util.Optional;

/**
 * Handheld rechargeable Laser Pointer for team pointing.
 * <ul>
 *     <li>Supports all 16 vanilla dye colors (default cyan {@code technify:laser_pointer}) plus
 *         the {@code technify:holographic_laser_pointer}, which projects a non-destructive ghost
 *         hologram of the block in the player's other hand for all nearby players to see.</li>
 *     <li>Right-click in either hand to toggle on/off (stored in item data tag {@value #TAG_ACTIVE}).</li>
 *     <li>While active and held, consumes {@value #ENERGY_PER_TICK} E/t and automatically turns off
 *         when switched away, dropped, put away, or depleted.</li>
 * </ul>
 */
public final class LaserPointerItem {
    public enum Variant {
        CYAN("laser_pointer", 0x38F2FF, false, ResourceId.minecraft("cyan_stained_glass_pane")),
        WHITE("white_laser_pointer", 0xF4F7FF, false, ResourceId.minecraft("white_stained_glass_pane")),
        ORANGE("orange_laser_pointer", 0xFF8C24, false, ResourceId.minecraft("orange_stained_glass_pane")),
        MAGENTA("magenta_laser_pointer", 0xE044E8, false, ResourceId.minecraft("magenta_stained_glass_pane")),
        LIGHT_BLUE("light_blue_laser_pointer", 0x5CC8FF, false, ResourceId.minecraft("light_blue_stained_glass_pane")),
        YELLOW("yellow_laser_pointer", 0xFFE838, false, ResourceId.minecraft("yellow_stained_glass_pane")),
        LIME("lime_laser_pointer", 0x6BFF38, false, ResourceId.minecraft("lime_stained_glass_pane")),
        PINK("pink_laser_pointer", 0xFF7EB8, false, ResourceId.minecraft("pink_stained_glass_pane")),
        GRAY("gray_laser_pointer", 0x7A8496, false, ResourceId.minecraft("gray_stained_glass_pane")),
        LIGHT_GRAY("light_gray_laser_pointer", 0xB8C2D2, false, ResourceId.minecraft("light_gray_stained_glass_pane")),
        PURPLE("purple_laser_pointer", 0x9B44FF, false, ResourceId.minecraft("purple_stained_glass_pane")),
        BLUE("blue_laser_pointer", 0x2E6BFF, false, ResourceId.minecraft("blue_stained_glass_pane")),
        BROWN("brown_laser_pointer", 0xA06438, false, ResourceId.minecraft("brown_stained_glass_pane")),
        GREEN("green_laser_pointer", 0x38B844, false, ResourceId.minecraft("green_stained_glass_pane")),
        RED("red_laser_pointer", 0xFF3434, false, ResourceId.minecraft("red_stained_glass_pane")),
        BLACK("black_laser_pointer", 0x384252, false, ResourceId.minecraft("black_stained_glass_pane")),
        HOLOGRAPHIC("holographic_laser_pointer", 0x54CCFF, true, ResourceId.of(TechnifyMod.MOD_ID, "holographic_glass_pane"));

        private final String itemPath;
        private final int beamColorRgb;
        private final boolean holographic;
        private final ResourceId paneIngredient;

        Variant(String itemPath, int beamColorRgb, boolean holographic, ResourceId paneIngredient) {
            this.itemPath = itemPath;
            this.beamColorRgb = beamColorRgb;
            this.holographic = holographic;
            this.paneIngredient = paneIngredient;
        }

        public String itemPath() {
            return itemPath;
        }

        public ResourceId itemId() {
            return ResourceId.of(TechnifyMod.MOD_ID, itemPath);
        }

        public ResourceId offTextureId() {
            return ResourceId.of(TechnifyMod.MOD_ID, "items/" + itemPath);
        }

        public ResourceId activeTextureId() {
            return ResourceId.of(TechnifyMod.MOD_ID, "items/" + itemPath + "_on");
        }

        public int beamColorRgb() {
            return beamColorRgb;
        }

        public boolean isHolographic() {
            return holographic;
        }

        public ResourceId paneIngredient() {
            return paneIngredient;
        }
    }

    public static final long CAPACITY = 12_000L;
    public static final long CHARGE_RATE = 100L;
    public static final long ENERGY_PER_TICK = 1L;
    public static final double MAX_DISTANCE = 64.0;
    public static final int BEAM_COLOR = Variant.CYAN.beamColorRgb();
    public static final String TAG_ACTIVE = "revel_lib_active";

    private static final ResourceId CLICK_SOUND = ResourceId.minecraft("ui.button.click");
    private static final ResourceId ERROR_SOUND = ResourceId.minecraft("block.note_block.bass");

    private LaserPointerItem() {
    }

    public static ItemSettings createSettings() {
        return createSettings(Variant.CYAN);
    }

    public static ItemSettings createSettings(Variant variant) {
        String tooltipKey = variant.isHolographic()
                ? "tooltip.technify.holographic_laser_pointer"
                : "tooltip.technify.laser_pointer";
        return ItemSettings.builder()
                .maxStackSize(1)
                .maxEnergy(CAPACITY)
                .model(ItemModelSpec.unifiedHandheld(variant.itemId())
                        .withActiveTexture(variant.activeTextureId())
                        .withDepletedTexture(variant.offTextureId()))
                .laserBeam(LaserBeamSpec.builder(TAG_ACTIVE)
                        .maxDistance(MAX_DISTANCE)
                        .colorRgb(variant.beamColorRgb())
                        .beamThickness(0.024f)
                        .flareSize(0.16f)
                        .stopAtEntities(true)
                        .visibleToAllPlayers(true)
                        .requirePositiveEnergy(true)
                        .projectOtherHandBlock(variant.isHolographic())
                        .build())
                .addTooltipKey(tooltipKey)
                .tooltipProvider(ItemBattery.TOOLTIP_PROVIDER)
                .addTag(ModItems.LASER_POINTERS_TAG)
                .behavior(new Behavior())
                .creativeTab(ModCreativeTabs.TECHNIFY)
                .build();
    }

    public static boolean isActive(ItemStackData stack) {
        return stack != null && !stack.isEmpty() && stack.data().getBoolean(TAG_ACTIVE, false);
    }

    public static ItemStackData setActive(ItemStackData stack, boolean active) {
        DataTag next = copyTag(stack.data());
        next.putBoolean(TAG_ACTIVE, active);
        return stack.withData(next);
    }

    private static DataTag copyTag(DataTag source) {
        DataTag copy = new DataTag();
        if (source != null) {
            source.asMap().forEach((k, v) -> {
                if (v instanceof Boolean b) copy.putBoolean(k, b);
                else if (v instanceof Integer i) copy.putInt(k, i);
                else if (v instanceof Long l) copy.putLong(k, l);
                else if (v instanceof Float f) copy.putFloat(k, f);
                else if (v instanceof Double d) copy.putDouble(k, d);
                else if (v instanceof String s) copy.putString(k, s);
                else if (v instanceof DataTag nested) copy.putTag(k, copyTag(nested));
            });
        }
        return copy;
    }

    private static final class Behavior implements ItemBehavior {
        @Override
        public InteractionResult onUse(ItemUseContext context) {
            ItemStackData held = context.heldItem();
            if (held.isEmpty()) {
                return InteractionResult.PASS;
            }
            boolean nextActive = !isActive(held);
            if (nextActive && ItemBattery.getEnergy(held) <= 0L) {
                if (!context.isClientSide() && context.world() != null && context.clickedPos() != null) {
                    context.world().playSound(context.clickedPos(), ERROR_SOUND, 0.45f, 0.6f);
                }
                return InteractionResult.SUCCESS;
            }
            if (!context.isClientSide()) {
                context.setHeldItem(setActive(held, nextActive));
                if (context.world() != null && context.clickedPos() != null) {
                    context.world().playSound(context.clickedPos(), CLICK_SOUND, 0.45f, nextActive ? 1.75f : 1.15f);
                }
            }
            return InteractionResult.SUCCESS;
        }

        @Override
        public void onInventoryTick(ItemTickContext context) {
            if (context.isClientSide()) {
                return;
            }
            ItemStackData stack = context.stack();
            if (!isActive(stack)) {
                return;
            }
            if (!context.isHeldInMainOrOffHand()) {
                context.setStack(setActive(stack, false));
                return;
            }
            Optional<ItemStackData> after = ItemBattery.consume(stack, ENERGY_PER_TICK);
            if (after.isEmpty()) {
                context.setStack(setActive(stack, false));
            } else {
                context.setStack(after.get());
            }
        }
    }
}
