package com.reveltechnologies.technify.registry;

import com.reveltechnologies.revel_lib.api.InteractionResult;
import com.reveltechnologies.revel_lib.api.ItemSettings;
import com.reveltechnologies.revel_lib.api.RegistryService;
import com.reveltechnologies.revel_lib.api.ResourceId;
import com.reveltechnologies.revel_lib.api.item.ItemBehavior;
import com.reveltechnologies.revel_lib.api.item.ItemModelSpec;
import com.reveltechnologies.revel_lib.api.item.ItemUseContext;
import com.reveltechnologies.revel_lib.api.item.WearableSettings;
import com.reveltechnologies.technify.TechnifyMod;
import com.reveltechnologies.technify.api.BlockVariants;
import com.reveltechnologies.technify.api.energy.ItemBattery;
import com.reveltechnologies.technify.item.LaserPointerItem;

public final class ModItems {
    public static final ResourceId DIAGNOSTIC_SCANNER = ResourceId.of(TechnifyMod.MOD_ID, "diagnostic_scanner");
    public static final ResourceId VISOR = ResourceId.of(TechnifyMod.MOD_ID, "visor");
    public static final ResourceId TECH_PAD = ResourceId.of(TechnifyMod.MOD_ID, "tech_pad");
    public static final ResourceId LASER_POINTER = LaserPointerItem.Variant.CYAN.itemId();
    public static final ResourceId HOLOGRAPHIC_LASER_POINTER = LaserPointerItem.Variant.HOLOGRAPHIC.itemId();
    public static final ResourceId LASER_POINTERS_TAG = ResourceId.of(TechnifyMod.MOD_ID, "laser_pointers");
    public static final long DIAGNOSTIC_SCANNER_CAPACITY = 10_000L;
    public static final long DIAGNOSTIC_SCANNER_CHARGE_RATE = 100L;
    public static final long VISOR_CAPACITY = 20_000L;
    public static final long VISOR_CHARGE_RATE = 150L;
    public static final long TECH_PAD_CAPACITY = 15_000L;
    public static final long TECH_PAD_CHARGE_RATE = 120L;

    private ModItems() {
    }

    public static void register() {
        RegistryService.INSTANCE.registerItem(
                DIAGNOSTIC_SCANNER,
                ItemSettings.builder()
                        .maxStackSize(1)
                        .maxEnergy(DIAGNOSTIC_SCANNER_CAPACITY)
                        .model(ItemModelSpec.unifiedHandheld(DIAGNOSTIC_SCANNER)
                                .withDepletedTexture(ResourceId.of(TechnifyMod.MOD_ID, "items/diagnostic_scanner_off")))
                        .addTooltipKey("tooltip.technify.diagnostic_scanner")
                        .creativeTab(ModCreativeTabs.TECHNIFY)
                        .build()
        );
        ItemBattery.register(DIAGNOSTIC_SCANNER, DIAGNOSTIC_SCANNER_CAPACITY, DIAGNOSTIC_SCANNER_CHARGE_RATE);

        RegistryService.INSTANCE.registerItem(
                VISOR,
                ItemSettings.builder()
                        .maxStackSize(1)
                        .maxEnergy(VISOR_CAPACITY)
                        .wearable(WearableSettings.head(ResourceId.of(TechnifyMod.MOD_ID, "items/visor_armor"))
                                .depletedTexture(ResourceId.of(TechnifyMod.MOD_ID, "items/visor_armor_off"))
                                .defense(0)
                                .emissive(true)
                                .animated(8, 4)
                                .accessorySlot("head")
                                .build())
                        .model(ItemModelSpec.unifiedGenerated(VISOR)
                                .withDepletedTexture(ResourceId.of(TechnifyMod.MOD_ID, "items/visor_off")))
                        .addTooltipKey("tooltip.technify.visor")
                        .creativeTab(ModCreativeTabs.TECHNIFY)
                        .build()
        );
        ItemBattery.register(VISOR, VISOR_CAPACITY, VISOR_CHARGE_RATE);

        RegistryService.INSTANCE.registerItem(
                TECH_PAD,
                ItemSettings.builder()
                        .maxStackSize(1)
                        .maxEnergy(TECH_PAD_CAPACITY)
                        .model(ItemModelSpec.unifiedGenerated(TECH_PAD)
                                .withDepletedTexture(ResourceId.of(TechnifyMod.MOD_ID, "items/tech_pad_off")))
                        .addTooltipKey("tooltip.technify.tech_pad")
                        .behavior(new ItemBehavior() {
                            @Override
                            public InteractionResult onUseOnBlock(ItemUseContext context) {
                                return BlockVariants.tryOpenTechPad(context);
                            }
                        })
                        .creativeTab(ModCreativeTabs.TECHNIFY)
                        .build()
        );
        ItemBattery.register(TECH_PAD, TECH_PAD_CAPACITY, TECH_PAD_CHARGE_RATE);

        for (LaserPointerItem.Variant variant : LaserPointerItem.Variant.values()) {
            ResourceId id = variant.itemId();
            RegistryService.INSTANCE.registerItem(id, LaserPointerItem.createSettings(variant));
            ItemBattery.register(id, LaserPointerItem.CAPACITY, LaserPointerItem.CHARGE_RATE);
        }
    }
}
