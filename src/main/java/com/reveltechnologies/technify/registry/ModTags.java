package com.reveltechnologies.technify.registry;

import com.reveltechnologies.revel_lib.api.RegistryService;
import com.reveltechnologies.revel_lib.api.ResourceId;
import com.reveltechnologies.revel_lib.api.resource.ItemTagSpec;
import com.reveltechnologies.technify.TechnifyMod;

/**
 * Cross-mod item tags bridging Technify's Titanium family with standard {@code c:} (Fabric /
 * NeoForge) and {@code forge:} (Forge) conventions so other mods' Titanium works in Technify
 * recipes and Technify's Titanium works in theirs.
 */
public final class ModTags {
    public static final ResourceId TITANIUM_INGOTS = ResourceId.of(TechnifyMod.MOD_ID, "titanium_ingots");
    public static final ResourceId TITANIUM_PLATES = ResourceId.of(TechnifyMod.MOD_ID, "titanium_plates");
    public static final ResourceId RAW_TITANIUM = ResourceId.of(TechnifyMod.MOD_ID, "raw_titanium");
    public static final ResourceId TITANIUM_ORES = ResourceId.of(TechnifyMod.MOD_ID, "titanium_ores");
    public static final ResourceId TITANIUM_BLOCKS = ResourceId.of(TechnifyMod.MOD_ID, "titanium_blocks");
    public static final ResourceId RAW_TITANIUM_BLOCKS = ResourceId.of(TechnifyMod.MOD_ID, "raw_titanium_blocks");

    private ModTags() {
    }

    public static void register() {
        // Technify bridge tags (our items + optional #c: / #forge: common tags)
        RegistryService.INSTANCE.registerItemTag(
                ItemTagSpec.builder(TITANIUM_INGOTS)
                        .addItem(ModItems.TITANIUM_INGOT)
                        .addOptionalTag(ResourceId.of("c", "ingots/titanium"))
                        .addOptionalTag(ResourceId.of("forge", "ingots/titanium"))
                        .addOptionalTag(ResourceId.of("c", "titanium_ingots"))
                        .build()
        );
        RegistryService.INSTANCE.registerItemTag(
                ItemTagSpec.builder(TITANIUM_PLATES)
                        .addItem(ModItems.TITANIUM_PLATE)
                        .addOptionalTag(ResourceId.of("c", "plates/titanium"))
                        .addOptionalTag(ResourceId.of("forge", "plates/titanium"))
                        .addOptionalTag(ResourceId.of("c", "titanium_plates"))
                        .build()
        );
        RegistryService.INSTANCE.registerItemTag(
                ItemTagSpec.builder(RAW_TITANIUM)
                        .addItem(ModItems.RAW_TITANIUM)
                        .addOptionalTag(ResourceId.of("c", "raw_materials/titanium"))
                        .addOptionalTag(ResourceId.of("forge", "raw_materials/titanium"))
                        .addOptionalTag(ResourceId.of("c", "raw_titanium_ores"))
                        .build()
        );
        RegistryService.INSTANCE.registerItemTag(
                ItemTagSpec.builder(TITANIUM_ORES)
                        .addItem(ModBlocks.TITANIUM_ORE)
                        .addItem(ModBlocks.DEEPSLATE_TITANIUM_ORE)
                        .addOptionalTag(ResourceId.of("c", "ores/titanium"))
                        .addOptionalTag(ResourceId.of("forge", "ores/titanium"))
                        .addOptionalTag(ResourceId.of("c", "titanium_ores"))
                        .build()
        );
        RegistryService.INSTANCE.registerItemTag(
                ItemTagSpec.builder(TITANIUM_BLOCKS)
                        .addItem(ModBlocks.TITANIUM_BLOCK)
                        .addOptionalTag(ResourceId.of("c", "storage_blocks/titanium"))
                        .addOptionalTag(ResourceId.of("forge", "storage_blocks/titanium"))
                        .addOptionalTag(ResourceId.of("c", "titanium_blocks"))
                        .build()
        );
        RegistryService.INSTANCE.registerItemTag(
                ItemTagSpec.builder(RAW_TITANIUM_BLOCKS)
                        .addItem(ModBlocks.RAW_TITANIUM_BLOCK)
                        .addOptionalTag(ResourceId.of("c", "storage_blocks/raw_titanium"))
                        .addOptionalTag(ResourceId.of("forge", "storage_blocks/raw_titanium"))
                        .build()
        );

        // Publish Technify's Titanium into standard common tags for other mods
        publishCommon(ModItems.TITANIUM_INGOT, "c:ingots/titanium", "forge:ingots/titanium", "c:titanium_ingots");
        publishCommon(ModItems.TITANIUM_PLATE, "c:plates/titanium", "forge:plates/titanium", "c:titanium_plates");
        publishCommon(ModItems.RAW_TITANIUM, "c:raw_materials/titanium", "forge:raw_materials/titanium");
        publishCommon(ModBlocks.TITANIUM_BLOCK, "c:storage_blocks/titanium", "forge:storage_blocks/titanium");
        publishCommon(ModBlocks.RAW_TITANIUM_BLOCK, "c:storage_blocks/raw_titanium", "forge:storage_blocks/raw_titanium");

        for (String tagStr : new String[]{"c:ores/titanium", "forge:ores/titanium"}) {
            RegistryService.INSTANCE.registerItemTag(
                    ItemTagSpec.builder(ResourceId.parse(tagStr))
                            .addItem(ModBlocks.TITANIUM_ORE)
                            .addItem(ModBlocks.DEEPSLATE_TITANIUM_ORE)
                            .build()
            );
        }
    }

    private static void publishCommon(ResourceId itemId, String... tagIds) {
        for (String tagStr : tagIds) {
            RegistryService.INSTANCE.registerItemTag(
                    ItemTagSpec.builder(ResourceId.parse(tagStr))
                            .addItem(itemId)
                            .build()
            );
        }
    }
}
