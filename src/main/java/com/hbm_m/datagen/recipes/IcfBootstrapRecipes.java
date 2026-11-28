package com.hbm_m.datagen.recipes;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.datagen.recipes.custom.AssemblerRecipeBuilder;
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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Blocks;

/** Actual ordinary bootstrap bills; source-anvil construction uses an explicit modern assembler envelope. */
public final class IcfBootstrapRecipes {
    private IcfBootstrapRecipes(){}
    private static TagKey<Item> tag(String path){return TagKey.create(Registries.ITEM,ResourceLocation.fromNamespaceAndPath("forge",path));}
    private static ResourceLocation id(String path){return ResourceLocation.fromNamespaceAndPath("hbm_m","icf_bootstrap/"+path);}
    public static void generate(Consumer<FinishedRecipe> out){
        // CraftingManager860, four genuine pneumatic parts, not engine-piston aliases.
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC,ModItems.PISTON_PNEUMATIC.get(),4)
                .pattern(" I ").pattern("CPC").pattern(" I ")
                .define('I',tag("ingots/iron")).define('C',tag("ingots/copper")).define('P',tag("plates/iron"))
                .unlockedBy("has_iron_plate",InventoryChangeTrigger.TriggerInstance.hasItems(ModItems.PLATE_IRON.get()))
                .save(out,id("piston_pneumatic"));
        // ToolRecipes147: source shell=4ingots, modern shell=1ingot. Fill
        // the three otherwise-unused cells with the missing three real shells.
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS,ModItems.BOLTGUN.get())
                .pattern("DPS").pattern("SRD").pattern("SDS")
                .define('D',tag("ingots/dura_steel")).define('P',ModItems.PISTON_PNEUMATIC.get())
                .define('R',tag("ingots/rubber")).define('S',ModItems.SHELL_STEEL.get())
                .unlockedBy("has_piston",InventoryChangeTrigger.TriggerInstance.hasItems(ModItems.PISTON_PNEUMATIC.get()))
                .save(out,id("boltgun"));
        // AnvilRecipes276–281. Ordinary plates retain one-ingot mass.
        // 100ticks×100HE is a documented modern envelope, not an invented source-anvil fee.
        AssemblerRecipeBuilder.assemblerRecipe(new ItemStack(ModBlocks.ASHPIT.get()),100,100)
                .addIngredient(Blocks.STONE.asItem(),8).addIngredient(Ingredient.of(tag("plates/steel")),2).addIngredient(Ingredient.of(tag("ingots/iron")),4)
                .save(out,"icf_bootstrap/ashpit");
        // AnvilRecipes501–508 plus CraftingManager458/465: eight source
        // grates=three steel ingots. Two chimneys preserve the exact1.5ingot
        // grate bill each without a fractional ingredient or inert new block.
        AssemblerRecipeBuilder.assemblerRecipe(new ItemStack(ModBlocks.CHIMNEY_INDUSTRIAL.get(),2),100,100)
                .addIngredient(Ingredient.of(tag("plates/steel")),32).addIngredient(Ingredient.of(tag("ingots/steel")),3)
                .addIngredient(Ingredient.of(tag("concrete")),64).addIngredient(Ingredient.of(tag("concrete")),64).addIngredient(ModItems.FILTER_COAL.get(),8)
                .save(out,"icf_bootstrap/industrial_chimney");
        // AssemblyMachineRecipes345: four original4-ingot shells become
        // sixteen current1-ingot shells. All remaining source forms retain mass.
        AssemblerRecipeBuilder.assemblerRecipe(new ItemStack(ModBlocks.SOLIDIFIER.get()),200,100)
                .addIngredient(ModItems.SHELL_STEEL.get(),16).addIngredient(Ingredient.of(tag("plates/aluminum")),12)
                .addIngredient(Ingredient.of(tag("ingots/plastic")),4).addIngredient(ModItems.CAPACITOR.get(),12)
                .addIngredient(ModItems.COIL_COPPER.get(),4).save(out,"solidifier");
    }
}
