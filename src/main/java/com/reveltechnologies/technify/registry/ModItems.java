package com.reveltechnologies.technify.registry;

import com.reveltechnologies.revel_lib.api.ItemSettings;
import com.reveltechnologies.revel_lib.api.RegistryService;
import com.reveltechnologies.revel_lib.api.ResourceId;
import com.reveltechnologies.revel_lib.api.item.ItemModelSpec;
import com.reveltechnologies.revel_lib.api.item.WearableSettings;
import com.reveltechnologies.technify.TechnifyMod;
import com.reveltechnologies.technify.api.energy.ItemBattery;

public final class ModItems {
    public static final ResourceId WRENCH = ResourceId.of(TechnifyMod.MOD_ID, "wrench");
    public static final ResourceId DIAGNOSTIC_SCANNER = ResourceId.of(TechnifyMod.MOD_ID, "diagnostic_scanner");
    public static final ResourceId VISOR = ResourceId.of(TechnifyMod.MOD_ID, "visor");
    public static final long DIAGNOSTIC_SCANNER_CAPACITY = 10_000L;
    public static final long DIAGNOSTIC_SCANNER_CHARGE_RATE = 100L;
    public static final long VISOR_CAPACITY = 20_000L;
    public static final long VISOR_CHARGE_RATE = 150L;

    private ModItems() {
    }

    public static void register() {
        RegistryService.INSTANCE.registerItem(
                WRENCH,
                ItemSettings.builder()
                        .maxStackSize(1)
                        .handheldIcon(WRENCH)
                        .creativeTab(ModCreativeTabs.TECHNIFY)
                        .build()
        );

        RegistryService.INSTANCE.registerItem(
                DIAGNOSTIC_SCANNER,
                ItemSettings.builder()
                        .maxStackSize(1)
                        .maxEnergy(DIAGNOSTIC_SCANNER_CAPACITY)
                        .model(ItemModelSpec.unifiedHandheld(DIAGNOSTIC_SCANNER)
                                .withDepletedTexture(ResourceId.of(TechnifyMod.MOD_ID, "revel/diagnostic_scanner_off")))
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
                        .wearable(WearableSettings.head(ResourceId.of(TechnifyMod.MOD_ID, "revel/visor_armor"))
                                .depletedTexture(ResourceId.of(TechnifyMod.MOD_ID, "revel/visor_armor_off"))
                                .defense(0)
                                .emissive(true)
                                .animated(8, 4)
                                .accessorySlot("head")
                                .build())
                        .model(ItemModelSpec.unifiedGenerated(VISOR)
                                .withDepletedTexture(ResourceId.of(TechnifyMod.MOD_ID, "revel/visor_off")))
                        .addTooltipKey("tooltip.technify.visor")
                        .creativeTab(ModCreativeTabs.TECHNIFY)
                        .build()
        );
        ItemBattery.register(VISOR, VISOR_CAPACITY, VISOR_CHARGE_RATE);
    }
}
