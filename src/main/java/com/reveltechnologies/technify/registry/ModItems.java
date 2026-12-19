package com.reveltechnologies.technify.registry;

import com.reveltechnologies.revel_lib.api.ItemSettings;
import com.reveltechnologies.revel_lib.api.RegistryService;
import com.reveltechnologies.revel_lib.api.ResourceId;
import com.reveltechnologies.revel_lib.api.item.ItemModelSpec;
import com.reveltechnologies.technify.TechnifyMod;

public final class ModItems {
    public static final ResourceId WRENCH = ResourceId.of(TechnifyMod.MOD_ID, "wrench");

    private ModItems() {
    }

    public static void register() {
        RegistryService.INSTANCE.registerItem(
                WRENCH,
                ItemSettings.builder()
                        .maxStackSize(1)
                        .model(ItemModelSpec.unifiedGenerated(WRENCH))
                        .creativeTab(ModCreativeTabs.TECHNIFY)
                        .build()
        );
    }
}
