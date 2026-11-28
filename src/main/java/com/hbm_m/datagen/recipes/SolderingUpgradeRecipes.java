package com.hbm_m.datagen.recipes;

import com.hbm_m.item.ModItems;
import java.util.function.Consumer;
import net.minecraft.advancements.critereon.InventoryChangeTrigger;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.FinishedRecipe;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

/** The genuine plastic/basic-circuit template variant from original CraftingManager306. */
public final class SolderingUpgradeRecipes {
    private SolderingUpgradeRecipes(){}
    private static TagKey<Item> tag(String name){return TagKey.create(Registries.ITEM,
            ResourceLocation.fromNamespaceAndPath("forge",name));}
    public static void generate(Consumer<FinishedRecipe> out){
        // Original ANY_PLASTIC alternative:2full plastic ingots,4fine copper wires,
        //2existing polymer plates,1basic/integrated circuit. No invented advanced-alloy substitute.
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC,ModItems.UPGRADE_TEMPLATE.get())
                .pattern("WIW").pattern("PCP").pattern("WIW")
                .define('W',tag("wires/copper")).define('I',tag("ingots/plastic"))
                .define('P',ModItems.PLATE_POLYMER.get()).define('C',ModItems.INTEGRATED_CIRCUIT.get())
                .unlockedBy("has_basic_circuit",InventoryChangeTrigger.TriggerInstance.hasItems(ModItems.INTEGRATED_CIRCUIT.get()))
                .save(out,ResourceLocation.fromNamespaceAndPath("hbm_m","crafting/upgrade_template"));
    }
}
