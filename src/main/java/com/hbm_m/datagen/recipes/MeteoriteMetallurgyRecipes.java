package com.hbm_m.datagen.recipes;

import java.util.function.Consumer;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.datagen.recipes.custom.ForgeMaterialCompat;
import com.hbm_m.datagen.recipes.custom.ShredderRecipeBuilder;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.item.tags_and_tiers.ModPowders;
import com.hbm_m.lib.RefStrings;
import net.minecraft.advancements.critereon.InventoryChangeTrigger;
import net.minecraft.data.recipes.FinishedRecipe;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.ShapelessRecipeBuilder;
import net.minecraft.data.recipes.SimpleCookingRecipeBuilder;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

/** Legacy blend, recovery, and reheating for the FAU material branch. */
public final class MeteoriteMetallurgyRecipes {
    private MeteoriteMetallurgyRecipes() {}

    public static void generate(Consumer<FinishedRecipe> writer) {
        var powder = ModItems.getPowder(ModIngots.METEORITE).get();
        var tiny = ModItems.getTinyPowder(ModIngots.METEORITE).orElseThrow().get();
        var iron = ModItems.getPowders(ModPowders.IRON).get();
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, powder, 4)
                .requires(ForgeMaterialCompat.ingredient(iron))
                .requires(ForgeMaterialCompat.ingredient(ModItems.COPPER_POWDER.get()))
                .requires(ForgeMaterialCompat.ingredient(ModItems.LITHIUM_POWDER.get()))
                .requires(ForgeMaterialCompat.ingredient(ModItems.QUARTZ_POWDER.get()))
                .unlockedBy("has_quartz_powder", InventoryChangeTrigger.TriggerInstance.hasItems(ModItems.QUARTZ_POWDER.get()))
                .save(writer, RefStrings.resourceLocation("meteorite/blend"));

        ShredderRecipeBuilder.shredderRecipe(ModItems.FRAGMENT_METEORITE.get(), new ItemStack(tiny))
                .save(writer, RefStrings.resourceLocation("shredder/meteorite_fragment"));
        ShredderRecipeBuilder.shredderRecipe(ModBlocks.METEOR.get().asItem(), new ItemStack(powder, 10))
                .save(writer, RefStrings.resourceLocation("shredder/meteorite_rock"));
        var decor = new net.minecraft.world.item.Item[]{
                ModBlocks.METEOR_POLISHED.get().asItem(), ModBlocks.METEOR_BRICK.get().asItem(),
                ModBlocks.METEOR_BRICK_MOSSY.get().asItem(), ModBlocks.METEOR_BRICK_CRACKED.get().asItem(),
                ModBlocks.METEOR_BRICK_CHISELED.get().asItem(), ModBlocks.METEOR_PILLAR.get().asItem()
        };
        for (var block : decor) {
            ShredderRecipeBuilder.shredderRecipe(block, new ItemStack(powder))
                    .save(writer, RefStrings.resourceLocation("shredder/" + net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(block).getPath()));
        }

        reheat(writer, ModIngots.METEORITE, ModIngots.METEORITE_HOT);
        reheat(writer, ModIngots.METEORITE_FORGED, ModIngots.METEORITE_FORGED_HOT);
    }

    private static void reheat(Consumer<FinishedRecipe> writer, ModIngots cold, ModIngots hot) {
        var input = ModItems.getIngot(cold).get();
        SimpleCookingRecipeBuilder.smelting(Ingredient.of(input), RecipeCategory.MISC, ModItems.getIngot(hot).get(), 0, 200)
                .unlockedBy("has_cold_ingot", InventoryChangeTrigger.TriggerInstance.hasItems(input))
                .save(writer, RefStrings.resourceLocation("meteorite/reheat_" + cold.getName()));
    }
}
