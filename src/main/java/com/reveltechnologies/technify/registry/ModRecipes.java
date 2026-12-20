package com.reveltechnologies.technify.registry;

import com.reveltechnologies.revel_lib.api.RegistryService;
import com.reveltechnologies.revel_lib.api.ResourceId;
import com.reveltechnologies.revel_lib.api.compat.RecipeViewerInfoSpec;
import com.reveltechnologies.revel_lib.api.resource.DynamicRecipeHandler;
import com.reveltechnologies.revel_lib.api.resource.RecipeSpec;
import com.reveltechnologies.revel_lib.api.resource.RecipeSpec.Ingredient;
import com.reveltechnologies.technify.TechnifyMod;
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

        // --- Laser Pointer coloring & reset ---
        for (LaserPointerItem.Variant variant : LaserPointerItem.Variant.values()) {
            shapeless(
                    variant.itemPath() + "_from_pane",
                    variant.itemId(),
                    1,
                    tag(ModItems.LASER_POINTERS_TAG),
                    item(variant.paneIngredient())
            );
        }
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

        // --- Tier 1: Starter Components & Resources (no welder/cutter needed) ---
        shapeless("lapis_dust", ModItems.LAPIS_DUST, 2, mc("lapis_lazuli"), mc("redstone"));

        shaped("copper_wire_spool", ModItems.COPPER_WIRE_SPOOL, 2,
                List.of(" C ", "CIC", " C "),
                Map.of('C', mc("copper_ingot"), 'I', tiIngot));

        shaped("titanium_plate", ModItems.TITANIUM_PLATE, 2,
                List.of("III"),
                Map.of('I', tiIngot));

        shaped("induction_coil", ModItems.INDUCTION_COIL, 2,
                List.of(" W ", "WIW", " W "),
                Map.of('W', item(ModItems.COPPER_WIRE_SPOOL), 'I', tiIngot));

        shaped("lapis_core", ModItems.LAPIS_CORE,
                List.of("IDI", "DBD", "IDI"),
                Map.of('I', tiIngot, 'D', item(ModItems.LAPIS_DUST), 'B', mc("lapis_block")));

        shaped("circuit_board", ModItems.CIRCUIT_BOARD, 2,
                List.of("LGL", "CPC", "LGL"),
                Map.of('L', item(ModItems.LAPIS_DUST), 'G', mc("gold_nugget"), 'C', item(ModItems.COPPER_WIRE_SPOOL), 'P', tiPlate));

        shaped("display_screen", ModItems.DISPLAY_SCREEN,
                List.of("PGP", "LCL", "PPP"),
                Map.of('P', tiPlate, 'G', mc("glass_pane"), 'L', item(ModItems.LAPIS_DUST), 'C', item(ModItems.CIRCUIT_BOARD)));

        shaped("energy_cell", ModItems.ENERGY_CELL,
                List.of(" P ", "PLP", "PCP"),
                Map.of('P', tiPlate, 'L', item(ModItems.LAPIS_CORE), 'C', item(ModItems.CIRCUIT_BOARD)));

        // --- Tier 2: Powered Crafting Tools (consume energy via craftEnergyCost) ---
        shaped("arc_welder", ModItems.ARC_WELDER,
                List.of("  I", " PE", "P  "),
                Map.of('I', item(ModItems.INDUCTION_COIL), 'P', tiPlate, 'E', item(ModItems.ENERGY_CELL)));

        shaped("precision_cutter", ModItems.PRECISION_CUTTER,
                List.of("  D", " CE", "P  "),
                Map.of('D', mc("diamond"), 'C', item(ModItems.CIRCUIT_BOARD), 'E', item(ModItems.ENERGY_CELL), 'P', tiPlate));

        // --- Tier 2: Advanced Components (require Arc Welder or Precision Cutter) ---
        shaped("machine_casing", ModItems.MACHINE_CASING,
                List.of("PIP", "IWI", "PIP"),
                Map.of('P', tiPlate, 'I', tiIngot, 'W', item(ModItems.ARC_WELDER)));

        shaped("capacitor_bank", ModItems.CAPACITOR_BANK,
                List.of("PEP", "EWE", "PCP"),
                Map.of('P', tiPlate, 'E', item(ModItems.ENERGY_CELL), 'W', item(ModItems.ARC_WELDER), 'C', item(ModItems.CIRCUIT_BOARD)));

        shaped("photovoltaic_cell", ModItems.PHOTOVOLTAIC_CELL, 2,
                List.of("GGG", "LKL", "PQP"),
                Map.of('G', mc("glass_pane"), 'L', item(ModItems.LAPIS_DUST), 'K', item(ModItems.PRECISION_CUTTER), 'P', tiPlate, 'Q', mc("quartz")));

        shaped("laser_diode", ModItems.LASER_DIODE,
                List.of(" KG", " CL", "P  "),
                Map.of('K', item(ModItems.PRECISION_CUTTER), 'G', mc("glass_pane"), 'C', item(ModItems.CIRCUIT_BOARD), 'L', item(ModItems.LAPIS_CORE), 'P', tiPlate));

        shaped("hologram_emitter", ModItems.HOLOGRAM_EMITTER,
                List.of(" DK", "GLG", "PCP"),
                Map.of('D', item(ModItems.LASER_DIODE), 'K', item(ModItems.PRECISION_CUTTER), 'G', item(ModBlocks.HOLOGRAPHIC_GLASS), 'L', item(ModItems.LAPIS_CORE), 'P', tiPlate, 'C', item(ModItems.CIRCUIT_BOARD)));

        // --- Glass ---
        shaped("holographic_glass", ModBlocks.HOLOGRAPHIC_GLASS, 8,
                List.of("GGG", "GLG", "GGG"),
                Map.of('G', mc("glass"), 'L', item(ModItems.LAPIS_DUST)));
        shaped("holographic_glass_pane", ModBlocks.HOLOGRAPHIC_GLASS_PANE, 16,
                List.of("GGG", "GGG"),
                Map.of('G', item(ModBlocks.HOLOGRAPHIC_GLASS)));

        // --- Tier 1: Starter Blocks & Machines ---
        shaped("fuel_generator", ModBlocks.FUEL_GENERATOR,
                List.of("PWP", "IFI", "PCP"),
                Map.of('P', tiPlate, 'W', item(ModItems.COPPER_WIRE_SPOOL), 'I', item(ModItems.INDUCTION_COIL), 'F', mc("furnace"), 'C', item(ModItems.CIRCUIT_BOARD)));

        shaped("charger", ModBlocks.CHARGER,
                List.of("W W", "PEP", "PCP"),
                Map.of('W', item(ModItems.COPPER_WIRE_SPOOL), 'P', tiPlate, 'E', item(ModItems.ENERGY_CELL), 'C', item(ModItems.CIRCUIT_BOARD)));

        shaped("monitor", ModBlocks.MONITOR,
                List.of("PBP", "DSD", "PPP"),
                Map.of('P', tiPlate, 'B', item(ModItems.CIRCUIT_BOARD), 'D', item(ModItems.LAPIS_DUST), 'S', item(ModItems.DISPLAY_SCREEN)));

        shaped("energy_switch", ModBlocks.ENERGY_SWITCH,
                List.of(" R ", "LCL", "PPP"),
                Map.of('R', mc("redstone_torch"), 'L', item(ModItems.LAPIS_DUST), 'C', item(ModItems.CIRCUIT_BOARD), 'P', tiPlate));

        shaped("energy_lamp", ModBlocks.ENERGY_LAMP, 2,
                List.of("GLG", "LRL", "GLG"),
                Map.of('G', mc("glass"), 'L', item(ModItems.LAPIS_DUST), 'R', mc("glowstone_dust")));

        // --- Tier 2: Machines & Tools ---
        shaped("solar_panel", ModBlocks.SOLAR_PANEL,
                List.of("VVV", "EME", "PCP"),
                Map.of('V', item(ModItems.PHOTOVOLTAIC_CELL), 'E', item(ModItems.ENERGY_CELL), 'M', item(ModItems.MACHINE_CASING), 'P', tiPlate, 'C', item(ModItems.CIRCUIT_BOARD)));

        shaped("energy_router", ModBlocks.ENERGY_ROUTER,
                List.of("CLC", "PSP", "PPP"),
                Map.of('C', item(ModItems.CIRCUIT_BOARD), 'L', item(ModItems.LAPIS_CORE), 'P', tiPlate, 'S', item(ModBlocks.ENERGY_SWITCH)));

        shaped("energy_cog", ModBlocks.ENERGY_COG,
                List.of("PIP", "IMI", "PCP"),
                Map.of('P', tiPlate, 'I', item(ModItems.INDUCTION_COIL), 'M', item(ModItems.MACHINE_CASING), 'C', item(ModItems.CIRCUIT_BOARD)));

        shaped("kinetic_cog", ModBlocks.KINETIC_COG,
                List.of("PWP", "IMI", "PCP"),
                Map.of('P', tiPlate, 'W', item(ModItems.COPPER_WIRE_SPOOL), 'I', item(ModItems.INDUCTION_COIL), 'M', item(ModItems.MACHINE_CASING), 'C', item(ModItems.CIRCUIT_BOARD)));

        shaped("electric_furnace", ModBlocks.ELECTRIC_FURNACE,
                List.of("PIP", "IBI", "CMC"),
                Map.of('P', tiPlate, 'I', item(ModItems.INDUCTION_COIL), 'B', mc("blast_furnace"), 'C', item(ModItems.CIRCUIT_BOARD), 'M', item(ModItems.MACHINE_CASING)));

        shaped("diagnostic_scanner", ModItems.DIAGNOSTIC_SCANNER,
                List.of(" DS", " CE", "P  "),
                Map.of('D', item(ModItems.LASER_DIODE), 'S', item(ModItems.DISPLAY_SCREEN), 'C', item(ModItems.CIRCUIT_BOARD), 'E', item(ModItems.ENERGY_CELL), 'P', tiPlate));

        shaped("tech_pad", ModItems.TECH_PAD,
                List.of("PPP", "CSC", "PEP"),
                Map.of('P', tiPlate, 'C', item(ModItems.CIRCUIT_BOARD), 'S', item(ModItems.DISPLAY_SCREEN), 'E', item(ModItems.ENERGY_CELL)));

        shaped("laser_pointer", ModItems.LASER_POINTER,
                List.of("  D", " PE", "C  "),
                Map.of('D', item(ModItems.LASER_DIODE), 'P', tiPlate, 'E', item(ModItems.ENERGY_CELL), 'C', item(ModItems.CIRCUIT_BOARD)));

        // --- Tier 3: High-Power & End-Game ---
        shaped("lightning_collector", ModBlocks.LIGHTNING_COLLECTOR,
                List.of("IBI", "UMU", "PLP"),
                Map.of('I', item(ModItems.INDUCTION_COIL), 'B', item(ModItems.CAPACITOR_BANK), 'U', mc("copper_block"), 'M', item(ModItems.MACHINE_CASING), 'P', tiPlate, 'L', item(ModItems.LAPIS_CORE)));

        shaped("visor", ModItems.VISOR,
                List.of("SHS", "PXP"),
                Map.of('S', item(ModBlocks.HOLOGRAPHIC_GLASS_PANE), 'H', item(ModItems.HOLOGRAM_EMITTER), 'P', tiPlate, 'X', item(ModItems.DIAGNOSTIC_SCANNER)));

        shaped("hologram_armor_stand", ModBlocks.HOLOGRAM_ARMOR_STAND,
                List.of(" H ", "SAS", "PMP"),
                Map.of('H', item(ModItems.HOLOGRAM_EMITTER), 'S', item(ModBlocks.HOLOGRAPHIC_GLASS_PANE), 'A', mc("armor_stand"), 'P', tiPlate, 'M', item(ModItems.MACHINE_CASING)));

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
    }
}
