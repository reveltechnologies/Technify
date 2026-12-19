package com.reveltechnologies.technify.registry;

import com.reveltechnologies.revel_lib.api.ItemSettings;
import com.reveltechnologies.revel_lib.api.RegistryService;
import com.reveltechnologies.revel_lib.api.ResourceId;
import com.reveltechnologies.technify.TechnifyMod;

public final class ModItems {
    public static final ResourceId WRENCH = ResourceId.of(TechnifyMod.MOD_ID, "wrench");
    public static final ResourceId DIAGNOSTIC_SCANNER = ResourceId.of(TechnifyMod.MOD_ID, "diagnostic_scanner");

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
                        .handheldIcon(DIAGNOSTIC_SCANNER)
                        .addTooltipKey("tooltip.technify.diagnostic_scanner")
                        .creativeTab(ModCreativeTabs.TECHNIFY)
                        .build()
        );
    }
}
