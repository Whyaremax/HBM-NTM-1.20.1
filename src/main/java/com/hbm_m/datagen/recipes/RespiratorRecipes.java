package com.hbm_m.datagen.recipes;

import java.util.function.Consumer;

import com.hbm_m.datagen.recipes.custom.ForgeMaterialCompat;
import com.hbm_m.item.ModItems;

import net.minecraft.advancements.critereon.InventoryChangeTrigger;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.recipes.FinishedRecipe;
import net.minecraft.data.recipes.RecipeBuilder;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.recipes.ShapelessRecipeBuilder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.common.Tags;

/** Ordinary survival recipes for the original masks and their replaceable filters. */
public final class RespiratorRecipes {
    private RespiratorRecipes() {}

    public static void generate(Consumer<FinishedRecipe> out) {
        var steel = material("plates/steel");
        var iron = material("plates/iron");
        var rubber = material("ingots/rubber");
        save(out, ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, ModItems.GOGGLES.get())
                .pattern("P P").pattern("GPG").define('P', steel).define('G', Tags.Items.GLASS_PANES), ModItems.PLATE_STEEL.get());
        save(out, ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, ModItems.GAS_MASK.get())
                .pattern("PPP").pattern("GPG").pattern(" F ").define('P', steel)
                .define('G', Tags.Items.GLASS_PANES).define('F', iron), ModItems.PLATE_STEEL.get());
        save(out, ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, ModItems.GAS_MASK_M65.get())
                .pattern("PPP").pattern("GPG").pattern(" F ").define('P', rubber)
                .define('G', Tags.Items.GLASS_PANES).define('F', iron), ModItems.PLATE_IRON.get());
        save(out, ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, ModItems.GAS_MASK_OLDE.get())
                .pattern("PPP").pattern("GPG").pattern(" F ").define('P', Items.LEATHER)
                .define('G', Tags.Items.GLASS_PANES).define('F', Tags.Items.INGOTS_IRON), Items.LEATHER);
        save(out, ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, ModItems.GAS_MASK_MONO.get())
                .pattern(" P ").pattern("PPP").define('P', rubber), ModItems.PLATE_IRON.get());

        Item rag = ModItems.RAG.get();
        Item damp = ModItems.RAG_DAMP.get();
        Item treated = ModItems.RAG_PISS.get();
        save(out, ShapedRecipeBuilder.shaped(RecipeCategory.MISC, rag, 4)
                .pattern("SW").pattern("WS").define('S', Items.STRING).define('W', ItemTags.WOOL), Items.STRING);
        save(out, ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, damp)
                .requires(rag).requires(Items.WATER_BUCKET), rag);
        save(out, ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, treated)
                .requires(damp).requires(Items.YELLOW_DYE), damp);
        save(out, ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, ModItems.MASK_RAG.get())
                .pattern("RRR").define('R', damp), damp);
        save(out, ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, ModItems.MASK_PISS.get())
                .pattern("RRR").define('R', treated), treated);

        Item filter = ModItems.GAS_MASK_FILTER.get();
        Item clay = ModItems.CATALYST_CLAY.get();
        save(out, ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, clay)
                .requires(material("dusts/iron")).requires(Items.CLAY_BALL), Items.CLAY_BALL);
        save(out, ShapedRecipeBuilder.shaped(RecipeCategory.MISC, filter).pattern("I").pattern("F")
                .define('I', iron).define('F', ModItems.FILTER_COAL.get()), ModItems.FILTER_COAL.get());
        save(out, ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.GAS_MASK_FILTER_MONO.get())
                .pattern("ZZZ").pattern("ZCZ").pattern("ZZZ").define('Z', material("nuggets/zirconium"))
                .define('C', clay), clay);
        save(out, ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.GAS_MASK_FILTER_COMBO.get())
                .pattern("ZCZ").pattern("CFC").pattern("ZCZ").define('Z', material("ingots/zirconium"))
                .define('C', clay).define('F', filter), filter);
        save(out, ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.GAS_MASK_FILTER_RAG.get())
                .pattern("I").pattern("F").define('I', Tags.Items.INGOTS_IRON).define('F', damp), damp);
        save(out, ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.GAS_MASK_FILTER_PISS.get())
                .pattern("I").pattern("F").define('I', Tags.Items.INGOTS_IRON).define('F', treated), treated);
    }

    private static TagKey<Item> material(String path) {
        return ForgeMaterialCompat.itemTag(ResourceLocation.fromNamespaceAndPath("forge", path));
    }

    private static void save(Consumer<FinishedRecipe> out, RecipeBuilder recipe, ItemLike unlock) {
        var itemId = BuiltInRegistries.ITEM.getKey(recipe.getResult());
        recipe.unlockedBy("has_material", InventoryChangeTrigger.TriggerInstance.hasItems(unlock))
                .save(out, ResourceLocation.fromNamespaceAndPath(itemId.getNamespace(), "armor/" + itemId.getPath()));
    }
}
