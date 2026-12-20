package com.reveltechnologies.technify.registry;

import com.reveltechnologies.revel_lib.api.RegistryService;
import com.reveltechnologies.revel_lib.api.ResourceId;
import com.reveltechnologies.revel_lib.api.resource.OreGenerationSpec;
import com.reveltechnologies.technify.TechnifyMod;

public final class ModWorldgen {
    private ModWorldgen() {
    }

    public static void register() {
        RegistryService.INSTANCE.registerOreGeneration(
                OreGenerationSpec.builder(
                        ResourceId.of(TechnifyMod.MOD_ID, "titanium_ore"),
                        ModBlocks.TITANIUM_ORE
                )
                        .deepslateOre(ModBlocks.DEEPSLATE_TITANIUM_ORE)
                        .veinSize(7)
                        .veinsPerChunk(8)
                        .heightRange(-48, 48)
                        .triangleDistribution(true)
                        .build()
        );
    }
}
