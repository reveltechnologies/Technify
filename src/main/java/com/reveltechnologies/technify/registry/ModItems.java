package com.reveltechnologies.technify.registry;

import com.reveltechnologies.revel_lib.api.ItemSettings;
import com.reveltechnologies.revel_lib.api.RegistryService;
import com.reveltechnologies.revel_lib.api.ResourceId;
import com.reveltechnologies.revel_lib.api.item.ItemModelSpec;
import com.reveltechnologies.technify.TechnifyMod;
import com.reveltechnologies.technify.api.energy.ItemBattery;

public final class ModItems {
    public static final ResourceId WRENCH = ResourceId.of(TechnifyMod.MOD_ID, "wrench");
    public static final ResourceId DIAGNOSTIC_SCANNER = ResourceId.of(TechnifyMod.MOD_ID, "diagnostic_scanner");
    public static final long DIAGNOSTIC_SCANNER_CAPACITY = 10_000L;
    public static final long DIAGNOSTIC_SCANNER_CHARGE_RATE = 100L;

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
    }
}
