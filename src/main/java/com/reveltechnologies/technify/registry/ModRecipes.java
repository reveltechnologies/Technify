package com.reveltechnologies.technify.registry;

import com.reveltechnologies.revel_lib.api.RegistryService;
import com.reveltechnologies.revel_lib.api.ResourceId;
import com.reveltechnologies.revel_lib.api.resource.RecipeSpec;
import com.reveltechnologies.technify.TechnifyMod;
import com.reveltechnologies.technify.item.EnergyCellChargingRecipe;
import com.reveltechnologies.technify.item.LaserPointerItem;

public final class ModRecipes {
    private ModRecipes() {
    }

    public static void register() {
        for (LaserPointerItem.Variant variant : LaserPointerItem.Variant.values()) {
            RegistryService.INSTANCE.registerRecipe(RecipeSpec.shapeless(
                    ResourceId.of(TechnifyMod.MOD_ID, variant.itemPath() + "_from_pane"),
                    variant.itemId(),
                    RecipeSpec.Ingredient.tag(ModItems.LASER_POINTERS_TAG),
                    RecipeSpec.Ingredient.item(variant.paneIngredient())
            ));
        }

        RegistryService.INSTANCE.registerRecipe(RecipeSpec.shapeless(
                ResourceId.of(TechnifyMod.MOD_ID, "laser_pointer_reset"),
                ModItems.LASER_POINTER,
                RecipeSpec.Ingredient.tag(ModItems.LASER_POINTERS_TAG),
                RecipeSpec.Ingredient.item(ResourceId.minecraft("glass_pane"))
        ));

        RegistryService.INSTANCE.registerRecipe(RecipeSpec.dynamic(
                ResourceId.of(TechnifyMod.MOD_ID, "energy_cell_charging"),
                new EnergyCellChargingRecipe()
        ));
    }
}
