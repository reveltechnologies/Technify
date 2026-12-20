package com.reveltechnologies.technify.block;

import com.reveltechnologies.revel_lib.api.ResourceId;
import com.reveltechnologies.revel_lib.api.block.BlockRenderLayer;
import com.reveltechnologies.revel_lib.api.block.BlockSettings;
import com.reveltechnologies.revel_lib.api.block.BlockSoundGroup;
import com.reveltechnologies.technify.TechnifyMod;
import com.reveltechnologies.technify.registry.ModCreativeTabs;

/**
 * Translucent, softly glowing holographic glass pane matching {@link HolographicGlassBlock}.
 * Uses Revel Lib's zero-JSON {@code paneModel} shortcut.
 */
public final class HolographicGlassPaneBlock {
    private HolographicGlassPaneBlock() {
    }

    public static BlockSettings createSettings() {
        return BlockSettings.builder()
                .strength(0.3f, 0.3f)
                .soundGroup(BlockSoundGroup.GLASS)
                .renderLayer(BlockRenderLayer.TRANSLUCENT)
                .noOcclusion()
                .noCollision()
                .waterloggable()
                .connectableByNeighbors(false)
                .mapColorRgb(0x4CE4FF)
                .lightLevel(4)
                .paneModel(
                        ResourceId.of(TechnifyMod.MOD_ID, "blocks/holographic_glass"),
                        ResourceId.of(TechnifyMod.MOD_ID, "blocks/holographic_glass_pane_top")
                )
                .dropsSelf()
                .creativeTab(ModCreativeTabs.TECHNIFY)
                .build();
    }
}
