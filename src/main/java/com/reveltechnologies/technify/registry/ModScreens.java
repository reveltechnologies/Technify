package com.reveltechnologies.technify.registry;

import com.reveltechnologies.revel_lib.api.RegistryService;
import com.reveltechnologies.revel_lib.api.ResourceId;
import com.reveltechnologies.technify.TechnifyMod;
import com.reveltechnologies.technify.screen.ElectricFurnaceScreen;
import com.reveltechnologies.technify.screen.MonitorScreen;

public final class ModScreens {
    public static final ResourceId MONITOR = ResourceId.of(TechnifyMod.MOD_ID, "monitor");
    public static final ResourceId ELECTRIC_FURNACE = ResourceId.of(TechnifyMod.MOD_ID, "electric_furnace");

    private ModScreens() {
    }

    public static void register() {
        RegistryService.INSTANCE.registerScreen(MONITOR, new MonitorScreen());
        RegistryService.INSTANCE.registerScreen(ELECTRIC_FURNACE, new ElectricFurnaceScreen());
    }
}
