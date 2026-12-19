package com.reveltechnologies.technify.block;

import com.reveltechnologies.revel_lib.api.ResourceId;
import com.reveltechnologies.revel_lib.api.block.BlockModelSpec;
import com.reveltechnologies.revel_lib.api.block.BlockRenderLayer;
import com.reveltechnologies.revel_lib.api.block.BlockSettings;
import com.reveltechnologies.revel_lib.api.block.BlockSoundGroup;
import com.reveltechnologies.revel_lib.api.block.BlockStateProperty;
import com.reveltechnologies.technify.TechnifyMod;
import com.reveltechnologies.technify.registry.ModBlockEntities;
import com.reveltechnologies.technify.registry.ModCreativeTabs;

/**
 * Redstone-Lamp-inspired Energy Lamp. Consumes a small amount of energy from a connected Technify
 * system to emit full light (15) and switch from dark smoked lapis glass to a bright cyan core.
 */
public final class EnergyLampBlock {
    public static final BlockStateProperty<Boolean> LIT = BlockStateProperty.bool("lit", false);

    private EnergyLampBlock() {
    }

    public static BlockSettings createSettings() {
        return BlockSettings.builder()
                .strength(0.3f, 0.3f)
                .soundGroup(BlockSoundGroup.GLASS)
                .renderLayer(BlockRenderLayer.SOLID)
                .mapColorRgb(0x38B6FF)
                .model(BlockModelSpec.cubeAll(ResourceId.of(TechnifyMod.MOD_ID, "blocks/energy_lamp_on"))
                        .withStateTexture("lit", "false", ResourceId.of(TechnifyMod.MOD_ID, "blocks/energy_lamp_off"))
                        .withStateTexture("lit", "true", ResourceId.of(TechnifyMod.MOD_ID, "blocks/energy_lamp_on")))
                .dropsSelf()
                .addStateProperty(LIT)
                .lightLevelProvider(state -> state.get(LIT) ? 15 : 0)
                .blockEntity(ModBlockEntities.ENERGY_LAMP)
                .creativeTab(ModCreativeTabs.TECHNIFY)
                .build();
    }
}
