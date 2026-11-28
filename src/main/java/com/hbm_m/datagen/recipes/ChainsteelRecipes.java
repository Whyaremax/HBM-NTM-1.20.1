package com.hbm_m.datagen.recipes;

import com.hbm_m.datagen.recipes.custom.ForgeMaterialCompat;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.item.tags_and_tiers.ModPowders;
import com.hbm_m.lib.RefStrings;
import java.util.function.Consumer;
import net.minecraft.advancements.critereon.InventoryChangeTrigger;
import net.minecraft.data.recipes.FinishedRecipe;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.ShapelessRecipeBuilder;
import net.minecraft.data.recipes.SimpleCookingRecipeBuilder;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.Ingredient;

/** Steel and coal dust begin a ten-fold sequence. Every cooled grade can be reheated. */
public final class ChainsteelRecipes {
    private ChainsteelRecipes() {}

    public static void generate(Consumer<FinishedRecipe> writer) {
        var steel = ModItems.getIngot(ModIngots.STEEL).get();
        var coalDust = ModItems.getPowders(ModPowders.COAL).get();
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ModItems.dustedSteel(0, false).get())
                .requires(ForgeMaterialCompat.ingredient(steel))
                .requires(ForgeMaterialCompat.ingredient(coalDust))
                .unlockedBy("has_steel", InventoryChangeTrigger.TriggerInstance.hasItems(steel))
                .save(writer, RefStrings.resourceLocation("chainsteel/dust_steel"));
        for (int fold = 0; fold < ModItems.CHAINSTEEL_FOLDS; fold++) {
            reheat(writer, ModItems.dustedSteel(fold, false).get(), ModItems.dustedSteel(fold, true).get(), "dusted_" + fold);
        }
        reheat(writer, ModItems.getIngot(ModIngots.CHAINSSTEEL).get(), ModItems.getIngot(ModIngots.CHAINSTEEL_HOT).get(), "chainsteel");
    }

    private static void reheat(Consumer<FinishedRecipe> writer, Item cold, Item hot, String stage) {
        SimpleCookingRecipeBuilder.smelting(Ingredient.of(cold), RecipeCategory.MISC, hot, 0, 200)
                .unlockedBy("has_cold_ingot", InventoryChangeTrigger.TriggerInstance.hasItems(cold))
                .save(writer, RefStrings.resourceLocation("chainsteel/reheat_" + stage));
    }
}
