package com.reveltechnologies.technify;

import com.reveltechnologies.revel_lib.api.RevelLibMod;
import com.reveltechnologies.technify.registry.ModBlockEntities;
import com.reveltechnologies.technify.registry.ModBlocks;
import com.reveltechnologies.technify.registry.ModCreativeTabs;
import com.reveltechnologies.technify.registry.ModItems;
import com.reveltechnologies.technify.registry.ModScreens;

public class TechnifyMod implements RevelLibMod {
    public static final String MOD_ID = "technify";

    @Override
    public void onInitialize() {
        ModItems.register();
        ModBlocks.register();
        ModBlockEntities.register();
        ModScreens.register();
        ModCreativeTabs.register();
    }
}
