package com.reveltechnologies.technify;

import com.reveltechnologies.revel_lib.api.RevelLibMod;
import com.reveltechnologies.technify.hud.DiagnosticScannerHud;
import com.reveltechnologies.technify.registry.ModBlockEntities;
import com.reveltechnologies.technify.registry.ModBlocks;
import com.reveltechnologies.technify.registry.ModCreativeTabs;
import com.reveltechnologies.technify.registry.ModItems;
import com.reveltechnologies.technify.registry.ModRecipes;
import com.reveltechnologies.technify.registry.ModScreens;
import com.reveltechnologies.technify.registry.ModSounds;
import com.reveltechnologies.technify.registry.ModTags;
import com.reveltechnologies.technify.registry.ModWorldgen;

public class TechnifyMod implements RevelLibMod {
    public static final String MOD_ID = "technify";

    @Override
    public void onInitialize() {
        ModSounds.register();
        ModItems.register();
        ModBlocks.register();
        ModWorldgen.register();
        ModTags.register();
        ModRecipes.register();
        ModBlockEntities.register();
        ModScreens.register();
        ModCreativeTabs.register();
        DiagnosticScannerHud.register();
    }
}
