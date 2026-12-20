package com.reveltechnologies.technify.registry;

import com.reveltechnologies.revel_lib.api.RegistryService;
import com.reveltechnologies.revel_lib.api.ResourceId;
import com.reveltechnologies.revel_lib.api.compat.RecipeViewerInfoSpec;
import com.reveltechnologies.revel_lib.api.item.ItemStackData;
import com.reveltechnologies.revel_lib.api.resource.DynamicRecipeHandler;
import com.reveltechnologies.revel_lib.api.resource.RecipeSpec;
import com.reveltechnologies.revel_lib.api.resource.RecipeSpec.Ingredient;
import com.reveltechnologies.technify.TechnifyMod;
import com.reveltechnologies.technify.api.BlockVariants;
import com.reveltechnologies.technify.api.energy.ItemBattery;
import com.reveltechnologies.technify.item.EnergyCellChargingRecipe;
import com.reveltechnologies.technify.item.LaserPointerItem;

import java.util.List;
import java.util.Map;

public final class ModRecipes {
    private ModRecipes() {
    }

    private static ResourceId id(String path) {
        return ResourceId.of(TechnifyMod.MOD_ID, path);
    }

    private static Ingredient item(ResourceId itemId) {
        return Ingredient.item(itemId);
    }

    private static Ingredient tag(ResourceId tagId) {
        return Ingredient.tag(tagId);
    }

    private static Ingredient mc(String path) {
        return Ingredient.item(ResourceId.minecraft(path));
    }

    private static void shaped(String path, ResourceId result, int count, List<String> pattern, Map<Character, Ingredient> key) {
        RegistryService.INSTANCE.registerRecipe(RecipeSpec.shaped(id(path), result, count, pattern, key));
    }

    private static void shaped(String path, ResourceId result, List<String> pattern, Map<Character, Ingredient> key) {
        shaped(path, result, 1, pattern, key);
    }

    private static void shapeless(String path, ResourceId result, int count, Ingredient... ingredients) {
        RegistryService.INSTANCE.registerRecipe(RecipeSpec.shapeless(id(path), result, count, ingredients));
    }

    private static void smeltAndBlast(String sourceName, Ingredient input, ResourceId result, float xp) {
        RegistryService.INSTANCE.registerRecipe(RecipeSpec.smelting(
                id(result.path() + "_from_smelting_" + sourceName),
                input,
                result,
                xp
        ));
        RegistryService.INSTANCE.registerRecipe(RecipeSpec.blasting(
                id(result.path() + "_from_blasting_" + sourceName),
                input,
                result,
                xp
        ));
    }

    public static void register() {
        Ingredient tiIngot = tag(ModTags.TITANIUM_INGOTS);
        Ingredient tiPlate = tag(ModTags.TITANIUM_PLATES);
        Ingredient rawTi = tag(ModTags.RAW_TITANIUM);
        Ingredient tiOre = tag(ModTags.TITANIUM_ORES);
        Ingredient tiBlock = tag(ModTags.TITANIUM_BLOCKS);
        Ingredient rawTiBlock = tag(ModTags.RAW_TITANIUM_BLOCKS);

        // --- Laser Pointer direct recipes (all 17 variants) + recolor & reset ---
        for (LaserPointerItem.Variant variant : LaserPointerItem.Variant.values()) {
            shaped(
                    variant.itemPath(),
                    variant.itemId(),
                    List.of("  G", " BD", "IE "),
                    Map.of(
                            'G', item(variant.paneIngredient()),
                            'B', mc("stone_button"),
                            'D', item(ModItems.LASER_DIODE),
                            'I', mc("iron_ingot"),
                            'E', item(ModItems.ENERGY_CELL)
                    )
            );
            shapeless(
                    variant.itemPath() + "_from_pane",
                    variant.itemId(),
                    1,
                    tag(ModItems.LASER_POINTERS_TAG),
                    item(variant.paneIngredient())
            );
        }
        shaped(
                "laser_pointer_plain_lens",
                ModItems.LASER_POINTER,
                List.of("  G", " BD", "IE "),
                Map.of(
                        'G', mc("glass_pane"),
                        'B', mc("stone_button"),
                        'D', item(ModItems.LASER_DIODE),
                        'I', mc("iron_ingot"),
                        'E', item(ModItems.ENERGY_CELL)
                )
        );
        shapeless(
                "laser_pointer_reset",
                ModItems.LASER_POINTER,
                1,
                tag(ModItems.LASER_POINTERS_TAG),
                mc("glass_pane")
        );

        // --- Dynamic crafting-grid battery charging ---
        RegistryService.INSTANCE.registerRecipe(RecipeSpec.dynamic(
                id("energy_cell_charging"),
                new EnergyCellChargingRecipe()
        ));

        // --- Raw Titanium & Ores -> Titanium Ingot (accepts any mod's titanium via tags) ---
        smeltAndBlast("raw_titanium", rawTi, ModItems.TITANIUM_INGOT, 0.7f);
        smeltAndBlast("titanium_ores", tiOre, ModItems.TITANIUM_INGOT, 0.7f);

        // --- Raw Titanium Block <-> Raw Titanium ---
        shaped("raw_titanium_block", ModBlocks.RAW_TITANIUM_BLOCK,
                List.of("RRR", "RRR", "RRR"),
                Map.of('R', rawTi));
        shapeless("raw_titanium_from_block", ModItems.RAW_TITANIUM, 9, rawTiBlock);

        // --- Titanium Block <-> Titanium Ingots ---
        shaped("titanium_block", ModBlocks.TITANIUM_BLOCK,
                List.of("III", "III", "III"),
                Map.of('I', tiIngot));
        shapeless("titanium_ingot_from_block", ModItems.TITANIUM_INGOT, 9, tiBlock);

        // --- Tier 1: Starter Components & Resources (vanilla + Technify) ---
        shapeless("lapis_dust", ModItems.LAPIS_DUST, 2, mc("lapis_lazuli"), mc("redstone"));

        shaped("copper_wire_spool", ModItems.COPPER_WIRE_SPOOL, 2,
                List.of(" C ", "CSC", " C "),
                Map.of('C', mc("copper_ingot"), 'S', mc("stick")));

        shaped("titanium_plate", ModItems.TITANIUM_PLATE, 2,
                List.of("III"),
                Map.of('I', tiIngot));

        shaped("induction_coil", ModItems.INDUCTION_COIL, 2,
                List.of(" W ", "WNW", " W "),
                Map.of('W', item(ModItems.COPPER_WIRE_SPOOL), 'N', mc("iron_ingot")));

        shaped("lapis_core", ModItems.LAPIS_CORE,
                List.of("NDN", "DBD", "NDN"),
                Map.of('N', mc("iron_ingot"), 'D', item(ModItems.LAPIS_DUST), 'B', mc("lapis_block")));

        shaped("circuit_board", ModItems.CIRCUIT_BOARD, 2,
                List.of("RGR", "CPC", "LGL"),
                Map.of('R', mc("redstone"), 'G', mc("gold_nugget"), 'C', item(ModItems.COPPER_WIRE_SPOOL), 'P', tiPlate, 'L', item(ModItems.LAPIS_DUST)));

        shaped("display_screen", ModItems.DISPLAY_SCREEN,
                List.of("GGG", "BCB", "PPP"),
                Map.of('G', mc("glass_pane"), 'B', mc("glowstone_dust"), 'C', item(ModItems.CIRCUIT_BOARD), 'P', tiPlate));

        shaped("energy_cell", ModItems.ENERGY_CELL,
                List.of(" C ", "PLP", "PRP"),
                Map.of('C', mc("copper_ingot"), 'P', tiPlate, 'L', item(ModItems.LAPIS_CORE), 'R', mc("redstone")));

        // --- Tier 2: Powered Crafting Tools (consume energy via craftEnergyCost) ---
        shaped("arc_welder", ModItems.ARC_WELDER,
                List.of(" FI", " PE", "N  "),
                Map.of('F', mc("flint_and_steel"), 'I', item(ModItems.INDUCTION_COIL), 'P', tiPlate, 'E', item(ModItems.ENERGY_CELL), 'N', mc("iron_ingot")));

        shaped("precision_cutter", ModItems.PRECISION_CUTTER,
                List.of(" SD", " CE", "N  "),
                Map.of('S', mc("shears"), 'D', mc("diamond"), 'C', item(ModItems.CIRCUIT_BOARD), 'E', item(ModItems.ENERGY_CELL), 'N', mc("iron_ingot")));

        // --- Tier 2: Advanced Components (require Arc Welder or Precision Cutter) ---
        shaped("machine_casing", ModItems.MACHINE_CASING,
                List.of("PNP", "NWN", "PNP"),
                Map.of('P', tiPlate, 'N', mc("iron_ingot"), 'W', item(ModItems.ARC_WELDER)));

        shaped("capacitor_bank", ModItems.CAPACITOR_BANK,
                List.of("PEP", "EWE", "PRP"),
                Map.of('P', tiPlate, 'E', item(ModItems.ENERGY_CELL), 'W', item(ModItems.ARC_WELDER), 'R', mc("redstone_block")));

        shaped("photovoltaic_cell", ModItems.PHOTOVOLTAIC_CELL, 2,
                List.of("GGG", "LKL", "QPQ"),
                Map.of('G', mc("glass_pane"), 'L', item(ModItems.LAPIS_DUST), 'K', item(ModItems.PRECISION_CUTTER), 'Q', mc("quartz"), 'P', tiPlate));

        shaped("laser_diode", ModItems.LASER_DIODE,
                List.of(" KA", " CG", "N  "),
                Map.of('K', item(ModItems.PRECISION_CUTTER), 'A', mc("amethyst_shard"), 'C', item(ModItems.CIRCUIT_BOARD), 'G', mc("glass_pane"), 'N', mc("iron_ingot")));

        shaped("hologram_emitter", ModItems.HOLOGRAM_EMITTER,
                List.of(" DK", "EGE", "PCP"),
                Map.of('D', item(ModItems.LASER_DIODE), 'K', item(ModItems.PRECISION_CUTTER), 'E', mc("ender_pearl"), 'G', item(ModBlocks.HOLOGRAPHIC_GLASS), 'P', tiPlate, 'C', item(ModItems.CIRCUIT_BOARD)));

        // --- Glass ---
        shaped("holographic_glass", ModBlocks.HOLOGRAPHIC_GLASS, 8,
                List.of("GGG", "GLG", "GGG"),
                Map.of('G', mc("glass"), 'L', item(ModItems.LAPIS_DUST)));
        shaped("holographic_glass_pane", ModBlocks.HOLOGRAPHIC_GLASS_PANE, 16,
                List.of("GGG", "GGG"),
                Map.of('G', item(ModBlocks.HOLOGRAPHIC_GLASS)));

        // --- Tier 1: Starter Blocks & Machines ---
        shaped("fuel_generator", ModBlocks.FUEL_GENERATOR,
                List.of("NWN", "IFI", "PSP"),
                Map.of('N', mc("iron_ingot"), 'W', item(ModItems.COPPER_WIRE_SPOOL), 'I', item(ModItems.INDUCTION_COIL), 'F', mc("furnace"), 'P', tiPlate, 'S', mc("smooth_stone")));

        shaped("charger", ModBlocks.CHARGER,
                List.of("C C", "PEP", "SKS"),
                Map.of('C', mc("copper_ingot"), 'P', tiPlate, 'E', item(ModItems.ENERGY_CELL), 'S', mc("smooth_stone"), 'K', item(ModItems.CIRCUIT_BOARD)));

        shaped("monitor", ModBlocks.MONITOR,
                List.of("NKN", "DSD", "PQP"),
                Map.of('N', mc("iron_ingot"), 'K', item(ModItems.CIRCUIT_BOARD), 'D', item(ModItems.LAPIS_DUST), 'S', item(ModItems.DISPLAY_SCREEN), 'P', tiPlate, 'Q', mc("comparator")));

        shaped("energy_switch", ModBlocks.ENERGY_SWITCH,
                List.of(" L ", "DRD", "SPS"),
                Map.of('L', mc("lever"), 'D', item(ModItems.LAPIS_DUST), 'R', mc("repeater"), 'S', mc("smooth_stone"), 'P', tiPlate));

        shaped("energy_lamp", ModBlocks.ENERGY_LAMP, 2,
                List.of(" D ", "DRD", " D "),
                Map.of('D', item(ModItems.LAPIS_DUST), 'R', mc("redstone_lamp")));

        // --- Tier 2: Machines & Tools ---
        shaped("solar_panel", ModBlocks.SOLAR_PANEL,
                List.of("VVV", "PMP", "WDW"),
                Map.of('V', item(ModItems.PHOTOVOLTAIC_CELL), 'P', tiPlate, 'M', item(ModItems.MACHINE_CASING), 'W', item(ModItems.COPPER_WIRE_SPOOL), 'D', mc("daylight_detector")));

        shaped("energy_router", ModBlocks.ENERGY_ROUTER,
                List.of("RQR", "PSP", "NCN"),
                Map.of('R', mc("redstone"), 'Q', mc("comparator"), 'P', tiPlate, 'S', item(ModBlocks.ENERGY_SWITCH), 'N', mc("iron_ingot"), 'C', item(ModItems.CIRCUIT_BOARD)));

        shaped("energy_cog", ModBlocks.ENERGY_COG,
                List.of("NIN", "PMP", "NRN"),
                Map.of('N', mc("iron_ingot"), 'I', item(ModItems.INDUCTION_COIL), 'P', tiPlate, 'M', item(ModItems.MACHINE_CASING), 'R', mc("redstone")));

        shaped("kinetic_cog", ModBlocks.KINETIC_COG,
                List.of("CWC", "PMP", "CRC"),
                Map.of('C', mc("copper_ingot"), 'W', item(ModItems.COPPER_WIRE_SPOOL), 'P', tiPlate, 'M', item(ModItems.MACHINE_CASING), 'R', mc("redstone")));

        shaped("electric_furnace", ModBlocks.ELECTRIC_FURNACE,
                List.of("PIP", "IFI", "SMS"),
                Map.of('P', tiPlate, 'I', item(ModItems.INDUCTION_COIL), 'F', mc("furnace"), 'S', mc("smooth_stone"), 'M', item(ModItems.MACHINE_CASING)));

        shaped("energy_cube", ModBlocks.ENERGY_CUBE,
                List.of("PRP", "BMB", "PBP"),
                Map.of('P', tiPlate, 'R', mc("redstone_block"), 'B', item(ModItems.CAPACITOR_BANK), 'M', item(ModItems.MACHINE_CASING)));

        shaped("thermal_generator", ModBlocks.THERMAL_GENERATOR,
                List.of("POP", "IMI", "PGP"),
                Map.of('P', tiPlate, 'O', mc("obsidian"), 'I', item(ModItems.INDUCTION_COIL), 'M', item(ModItems.MACHINE_CASING), 'G', mc("magma_block")));

        shaped("diagnostic_scanner", ModItems.DIAGNOSTIC_SCANNER,
                List.of(" YS", " CE", "N  "),
                Map.of('Y', mc("spyglass"), 'S', item(ModItems.DISPLAY_SCREEN), 'C', item(ModItems.CIRCUIT_BOARD), 'E', item(ModItems.ENERGY_CELL), 'N', mc("iron_ingot")));

        shaped("tech_pad", ModItems.TECH_PAD,
                List.of("PNP", "CSC", "PEP"),
                Map.of('P', tiPlate, 'N', mc("iron_ingot"), 'C', item(ModItems.CIRCUIT_BOARD), 'S', item(ModItems.DISPLAY_SCREEN), 'E', item(ModItems.ENERGY_CELL)));

        // --- Tier 3: High-Power & End-Game ---
        shaped("lightning_collector", ModBlocks.LIGHTNING_COLLECTOR,
                List.of("IUI", "OMO", "PBP"),
                Map.of('I', item(ModItems.INDUCTION_COIL), 'U', mc("copper_block"), 'O', mc("obsidian"), 'M', item(ModItems.MACHINE_CASING), 'P', tiPlate, 'B', item(ModItems.CAPACITOR_BANK)));

        shaped("visor", ModItems.VISOR,
                List.of("SHS", "KXE"),
                Map.of('S', item(ModBlocks.HOLOGRAPHIC_GLASS_PANE), 'H', item(ModItems.HOLOGRAM_EMITTER), 'K', mc("iron_helmet"), 'X', item(ModItems.DIAGNOSTIC_SCANNER), 'E', item(ModItems.ENERGY_CELL)));

        shaped("hologram_armor_stand", ModBlocks.HOLOGRAM_ARMOR_STAND,
                List.of(" H ", "SAS", "LML"),
                Map.of('H', item(ModItems.HOLOGRAM_EMITTER), 'S', item(ModBlocks.HOLOGRAPHIC_GLASS_PANE), 'A', mc("armor_stand"), 'L', mc("smooth_stone_slab"), 'M', item(ModItems.MACHINE_CASING)));

        // --- Recipe Viewer (JEI / REI / EMI) Charging Info & Indicators ---
        RecipeViewerInfoSpec.Builder chargerInfo = RecipeViewerInfoSpec.builder(id("charger_info"))
                .workstation(ModBlocks.CHARGER)
                .titleKey("jei.technify.charger.title")
                .addTarget(ModBlocks.CHARGER)
                .addTargets(ItemBattery.getRegisteredIds())
                .addDescriptionKey("jei.technify.charger.desc_1")
                .addDescriptionKey("jei.technify.charger.desc_2");

        ResourceId[] chargeTargets = {
                ModItems.DIAGNOSTIC_SCANNER,
                ModItems.VISOR,
                ModItems.TECH_PAD,
                ModItems.ARC_WELDER,
                ModItems.PRECISION_CUTTER,
                ModItems.LASER_POINTER,
                ModItems.HOLOGRAPHIC_LASER_POINTER,
                ModItems.ENERGY_CELL,
                ModItems.CAPACITOR_BANK
        };
        for (ResourceId target : chargeTargets) {
            chargerInfo.addExample(new DynamicRecipeHandler.DisplayExample(
                    id("charger_" + target.path()),
                    List.of(ItemBattery.withEnergy(target, 0L)),
                    ItemBattery.withEnergy(target, ItemBattery.getCapacity(target)),
                    "jei.technify.charger.indicator"
            ));
        }
        RegistryService.INSTANCE.registerRecipeViewerInfo(chargerInfo.build());

        RegistryService.INSTANCE.registerRecipeViewerInfo(
                RecipeViewerInfoSpec.builder(id("portable_charging_info"))
                        .titleKey("jei.technify.portable_charging.title")
                        .addTarget(ModItems.ENERGY_CELL)
                        .addTarget(ModItems.CAPACITOR_BANK)
                        .addDescriptionKey("jei.technify.portable_charging.desc_1")
                        .addDescriptionKey("jei.technify.portable_charging.desc_2")
                        .addDescriptionKey("jei.technify.portable_charging.desc_3")
                        .build()
        );

        // --- Tech Pad Variant Conversions & Energy Router Config ---
        ItemStackData chargedTechPad = ItemBattery.withEnergy(ModItems.TECH_PAD, ModItems.TECH_PAD_CAPACITY);
        RecipeViewerInfoSpec.Builder techPadVariants = RecipeViewerInfoSpec.builder(id("tech_pad_variants"))
                .workstation(ModItems.TECH_PAD)
                .titleKey("jei.technify.tech_pad.title")
                .addTarget(ModItems.TECH_PAD)
                .addDescriptionKey("jei.technify.tech_pad.desc_1")
                .addDescriptionKey("jei.technify.tech_pad.desc_2");

        for (List<ResourceId> group : BlockVariants.getAllGroups()) {
            techPadVariants.addTargets(group);
            for (ResourceId from : group) {
                for (ResourceId to : group) {
                    if (!from.equals(to)) {
                        techPadVariants.addExample(new DynamicRecipeHandler.DisplayExample(
                                id("tech_pad_" + from.path() + "_to_" + to.path()),
                                List.of(ItemStackData.of(from, 1), chargedTechPad),
                                ItemStackData.of(to, 1),
                                "jei.technify.tech_pad.indicator"
                        ));
                    }
                }
            }
        }
        RegistryService.INSTANCE.registerRecipeViewerInfo(techPadVariants.build());

        RegistryService.INSTANCE.registerRecipeViewerInfo(
                RecipeViewerInfoSpec.builder(id("energy_router_pad_info"))
                        .workstation(ModItems.TECH_PAD)
                        .titleKey("jei.technify.energy_router.title")
                        .addTarget(ModBlocks.ENERGY_ROUTER)
                        .addTarget(ModItems.TECH_PAD)
                        .addDescriptionKey("jei.technify.energy_router.desc_1")
                        .addDescriptionKey("jei.technify.energy_router.desc_2")
                        .build()
        );
    }
}
