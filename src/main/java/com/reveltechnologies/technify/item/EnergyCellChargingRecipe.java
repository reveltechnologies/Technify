package com.reveltechnologies.technify.item;

import com.reveltechnologies.revel_lib.api.ResourceId;
import com.reveltechnologies.revel_lib.api.item.ItemStackData;
import com.reveltechnologies.revel_lib.api.resource.DynamicRecipeHandler;
import com.reveltechnologies.technify.TechnifyMod;
import com.reveltechnologies.technify.api.energy.ItemBattery;
import com.reveltechnologies.technify.registry.ModItems;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/**
 * Dynamic crafting-grid recipe allowing an {@link ModItems#ENERGY_CELL} (or
 * {@link ModItems#CAPACITOR_BANK}) to charge any rechargeable Technify item.
 *
 * <ul>
 *     <li>Battery + non-battery rechargeable item: always charges the non-battery item.</li>
 *     <li>Two batteries: charges the first battery in the crafting grid from the second.</li>
 *     <li>The drained donor battery remains in its crafting grid slot.</li>
 * </ul>
 */
public final class EnergyCellChargingRecipe implements DynamicRecipeHandler {
    private record Match(int targetSlot, ItemStackData target, int donorSlot, ItemStackData donor, long transfer) {
    }

    private static boolean isBatteryCell(ItemStackData stack) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        return ModItems.ENERGY_CELL.equals(stack.itemId())
                || ModItems.CAPACITOR_BANK.equals(stack.itemId());
    }

    private static Match resolve(List<ItemStackData> grid) {
        if (grid == null || grid.isEmpty()) {
            return null;
        }

        int slotA = -1;
        int slotB = -1;
        ItemStackData stackA = ItemStackData.EMPTY;
        ItemStackData stackB = ItemStackData.EMPTY;

        for (int i = 0; i < grid.size(); i++) {
            ItemStackData stack = grid.get(i);
            if (stack == null || stack.isEmpty()) {
                continue;
            }
            if (slotA == -1) {
                slotA = i;
                stackA = stack;
            } else if (slotB == -1) {
                slotB = i;
                stackB = stack;
            } else {
                // More than 2 items in grid
                return null;
            }
        }

        if (slotA == -1 || slotB == -1) {
            return null;
        }
        if (!ItemBattery.isRechargeable(stackA) || !ItemBattery.isRechargeable(stackB)) {
            return null;
        }

        boolean aIsBattery = isBatteryCell(stackA);
        boolean bIsBattery = isBatteryCell(stackB);
        if (!aIsBattery && !bIsBattery) {
            return null;
        }

        int targetSlot;
        ItemStackData target;
        int donorSlot;
        ItemStackData donor;

        if (aIsBattery && !bIsBattery) {
            targetSlot = slotB;
            target = stackB;
            donorSlot = slotA;
            donor = stackA;
        } else if (!aIsBattery && bIsBattery) {
            targetSlot = slotA;
            target = stackA;
            donorSlot = slotB;
            donor = stackB;
        } else {
            // Two batteries: charge the first one in the grid from the second
            targetSlot = slotA;
            target = stackA;
            donorSlot = slotB;
            donor = stackB;
        }

        long donorEnergy = ItemBattery.getEnergy(donor);
        long targetMissing = ItemBattery.getCapacity(target.itemId()) - ItemBattery.getEnergy(target);
        long transfer = Math.min(donorEnergy, targetMissing);
        if (transfer <= 0L) {
            return null;
        }

        return new Match(targetSlot, target, donorSlot, donor, transfer);
    }

    @Override
    public Optional<ItemStackData> assemble(List<ItemStackData> grid) {
        Match match = resolve(grid);
        if (match == null) {
            return Optional.empty();
        }
        return Optional.of(ItemBattery.chargeInstant(match.target(), match.transfer()).stack());
    }

    @Override
    public List<ItemStackData> getRemainingItems(List<ItemStackData> grid) {
        List<ItemStackData> remaining = new ArrayList<>(Collections.nCopies(grid.size(), ItemStackData.EMPTY));
        Match match = resolve(grid);
        if (match != null) {
            remaining.set(
                    match.donorSlot(),
                    ItemBattery.consume(match.donor(), match.transfer()).orElse(match.donor())
            );
        }
        return remaining;
    }

    @Override
    public List<DisplayExample> getDisplayExamples() {
        List<DisplayExample> examples = new ArrayList<>();
        ResourceId[] targets = {
                ModItems.DIAGNOSTIC_SCANNER,
                ModItems.VISOR,
                ModItems.TECH_PAD,
                ModItems.ARC_WELDER,
                ModItems.PRECISION_CUTTER,
                ModItems.LASER_POINTER,
                ModItems.HOLOGRAPHIC_LASER_POINTER
        };
        ItemStackData fullCell = ItemBattery.withEnergy(ModItems.ENERGY_CELL, ModItems.ENERGY_CELL_CAPACITY);
        ItemStackData fullBank = ItemBattery.withEnergy(ModItems.CAPACITOR_BANK, ModItems.CAPACITOR_BANK_CAPACITY);

        for (ResourceId target : targets) {
            ItemStackData emptyTarget = ItemBattery.withEnergy(target, 0L);
            ItemStackData fromCell = ItemBattery.chargeInstant(emptyTarget, ModItems.ENERGY_CELL_CAPACITY).stack();
            examples.add(new DisplayExample(
                    ResourceId.of(TechnifyMod.MOD_ID, "charge_" + target.path() + "_with_cell"),
                    List.of(emptyTarget, fullCell),
                    fromCell,
                    "jei.technify.charging.non_battery"
            ));
            ItemStackData fromBank = ItemBattery.chargeInstant(emptyTarget, ModItems.CAPACITOR_BANK_CAPACITY).stack();
            examples.add(new DisplayExample(
                    ResourceId.of(TechnifyMod.MOD_ID, "charge_" + target.path() + "_with_bank"),
                    List.of(emptyTarget, fullBank),
                    fromBank,
                    "jei.technify.charging.non_battery"
            ));
        }

        examples.add(new DisplayExample(
                ResourceId.of(TechnifyMod.MOD_ID, "charge_cell_with_cell"),
                List.of(ItemBattery.withEnergy(ModItems.ENERGY_CELL, 0L), fullCell),
                fullCell,
                "jei.technify.charging.two_batteries"
        ));
        examples.add(new DisplayExample(
                ResourceId.of(TechnifyMod.MOD_ID, "charge_bank_with_cell"),
                List.of(ItemBattery.withEnergy(ModItems.CAPACITOR_BANK, 0L), fullCell),
                ItemBattery.withEnergy(ModItems.CAPACITOR_BANK, ModItems.ENERGY_CELL_CAPACITY),
                "jei.technify.charging.two_batteries"
        ));
        return examples;
    }
}
