package com.hbm_m.datagen.recipes;

import com.hbm_m.item.ModItems;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.lib.RefStrings;
import net.minecraft.advancements.critereon.InventoryChangeTrigger;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.FinishedRecipe;
import net.minecraft.data.recipes.RecipeBuilder;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.recipes.ShapelessRecipeBuilder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.List;
import java.util.function.Consumer;

final class CombineAndRobesRecipes {
    private static final String[][] SHAPES = {{"MMM", "M M"}, {"M M", "MMM", "MMM"},
            {"MMM", "M M", "M M"}, {"M M", "M M"}};

    private CombineAndRobesRecipes() {}

    static void generate(Consumer<FinishedRecipe> out) {
        var combineSteel = ModItems.getIngot(ModIngots.COMBINE_STEEL).get();
        var rag = ModItems.RAG.get();
        pieces(out, List.of(ModItems.CMB_HELMET.get(), ModItems.CMB_PLATE.get(),
                ModItems.CMB_LEGS.get(), ModItems.CMB_BOOTS.get()), Ingredient.of(forge("ingots/combine_steel")), combineSteel);
        pieces(out, List.of(ModItems.ROBES_HELMET.get(), ModItems.ROBES_PLATE.get(), ModItems.ROBES_LEGS.get()),
                Ingredient.of(rag), rag);
        save(out, ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, ModItems.ROBES_BOOTS.get())
                .pattern("R R").pattern("P P").define('R', rag).define('P', forge("ingots/rubber")), rag);
        save(out, ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.IRON_CLADDING.get())
                .pattern("III").pattern("PDP").pattern("III").define('I', forge("plates/iron"))
                .define('P', ModItems.PLATE_POLYMER.get()).define('D', ModItems.DUCTTAPE.get()), ModItems.PLATE_IRON.get());
        save(out, ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.CANTEEN_VODKA.get())
                .pattern("O").pattern("P").define('O', Items.POTATO).define('P', forge("plates/steel")), Items.POTATO);
        save(out, ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ModItems.FIVE_HTP.get())
                .requires(forge("dusts/coal")).requires(forge("dusts/euphemium")).requires(ModItems.CANTEEN_VODKA.get()),
                ModItems.getPowder(ModIngots.EUPHEMIUM).get());
        save(out, ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ModItems.INJECTOR_5HTP.get())
                .requires(ModItems.FIVE_HTP.get()).requires(forge("circuits/basic")).requires(forge("plates/saturnite")),
                ModItems.FIVE_HTP.get());
        save(out, ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ModItems.INJECTOR_KNIFE.get())
                .requires(ModItems.INJECTOR_5HTP.get()).requires(Items.IRON_SWORD), ModItems.INJECTOR_5HTP.get());
    }

    private static void pieces(Consumer<FinishedRecipe> out, List<Item> pieces, Ingredient material, Item unlock) {
        for (int i = 0; i < pieces.size(); i++) {
            var recipe = ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, pieces.get(i)).define('M', material);
            for (var row : SHAPES[i]) recipe.pattern(row);
            save(out, recipe, unlock);
        }
    }

    private static TagKey<Item> forge(String path) {
        return TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("forge", path));
    }
    private static void save(Consumer<FinishedRecipe> out, RecipeBuilder recipe, Item unlock) {
        recipe.unlockedBy("has_material", InventoryChangeTrigger.TriggerInstance.hasItems(unlock))
                .save(out, RefStrings.resourceLocation("armor/" + BuiltInRegistries.ITEM.getKey(recipe.getResult()).getPath()));
    }
}
