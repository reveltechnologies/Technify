package com.reveltechnologies.technify.registry;

import com.reveltechnologies.revel_lib.api.ItemSettings;
import com.reveltechnologies.revel_lib.api.RegistryService;
import com.reveltechnologies.technify.TechnifyMod;

public final class ModItems {
    private ModItems() {
    }

    public static void register() {
        RegistryService.INSTANCE.registerItem(
                TechnifyMod.MOD_ID,
                "wrench",
                new ItemSettings(1, false)
        );
    }
}
