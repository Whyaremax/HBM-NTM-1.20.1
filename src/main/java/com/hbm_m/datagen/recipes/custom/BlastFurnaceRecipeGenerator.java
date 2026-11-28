package com.hbm_m.datagen.recipes.custom;
//? if forge {
import com.hbm_m.datagen.recipes.ModRecipeProvider;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.item.tags_and_tiers.ModPowders;
import com.hbm_m.item.ModItems;
import com.hbm_m.lib.RefStrings;
import net.minecraft.data.recipes.FinishedRecipe;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.common.Tags;

import java.util.function.Consumer;

/**
 * Handles Blast Furnace recipe generation to keep {@link ModRecipeProvider} focused on orchestration.
 * Recipes based on original HBM BlastFurnaceRecipes.
 */
public final class BlastFurnaceRecipeGenerator {

    private BlastFurnaceRecipeGenerator() {}

    public static void generate(Consumer<FinishedRecipe> writer) {
        // Legacy PaA plate: gold and the assembler's mixed plate.
        BlastFurnaceRecipeBuilder.blastFurnaceRecipe(
                new ItemStack(ModItems.PLATE_PAA.get()),
                Ingredient.of(forgeItemTag("ingots/gold")),
                Ingredient.of(ModItems.PLATE_MIXED.get())
        ).save(writer, ResourceLocation.fromNamespaceAndPath(RefStrings.MODID, "blast_furnace/plate_paa"));

        // Classic HBM Blast Furnace: the powder alloy needs cobalt; Saturnite
        // then alloys the finished meteorite ingot into two Starmetal ingots.
        BlastFurnaceRecipeBuilder.blastFurnaceRecipe(
                new ItemStack(ModItems.getIngot(ModIngots.METEORITE).get()),
                ForgeMaterialCompat.ingredient(ModItems.getIngot(ModIngots.COBALT).get()),
                ForgeMaterialCompat.ingredient(ModItems.getPowder(ModIngots.METEORITE).get())
        ).save(writer, RefStrings.resourceLocation("blast_furnace/meteorite"));
        BlastFurnaceRecipeBuilder.blastFurnaceRecipe(
                new ItemStack(ModItems.getIngot(ModIngots.STARMETAL).get(), 2),
                ForgeMaterialCompat.ingredient(ModItems.getIngot(ModIngots.SATURNITE).get()),
                ForgeMaterialCompat.ingredient(ModItems.getIngot(ModIngots.METEORITE).get())
        ).save(writer, RefStrings.resourceLocation("blast_furnace/starmetal"));

        // IRON + COAL -> steel x1
        BlastFurnaceRecipeBuilder.blastFurnaceRecipe(
                new ItemStack(ModItems.getIngot(ModIngots.STEEL).get()),
                Ingredient.of(Items.IRON_INGOT),
                Ingredient.of(ItemTags.COALS)
        //? if fabric && < 1.21.1 {
        /*).save(writer, new ResourceLocation(RefStrings.MODID, "blast_furnace/steel_from_ingot"));
        *///?} else {
                ).save(writer, ResourceLocation.fromNamespaceAndPath(RefStrings.MODID, "blast_furnace/steel_from_ingot"));
        //?}


        // IRON.ore() + COAL -> steel x2
        BlastFurnaceRecipeBuilder.blastFurnaceRecipe(
                new ItemStack(ModItems.getIngot(ModIngots.STEEL).get(), 2),
                Ingredient.of(Tags.Items.ORES_IRON),
                Ingredient.of(ItemTags.COALS)
        //? if fabric && < 1.21.1 {
        /*).save(writer, new ResourceLocation(RefStrings.MODID, "blast_furnace/steel_from_ore"));
        *///?} else {
                ).save(writer, ResourceLocation.fromNamespaceAndPath(RefStrings.MODID, "blast_furnace/steel_from_ore"));
        //?}


        // IRON.ore() + COAL_BLOCK -> steel x3 (coal block burns hotter, like coke)
        BlastFurnaceRecipeBuilder.blastFurnaceRecipe(
                new ItemStack(ModItems.getIngot(ModIngots.STEEL).get(), 3),
                Ingredient.of(Tags.Items.ORES_IRON),
                Ingredient.of(Items.COAL_BLOCK)
        //? if fabric && < 1.21.1 {
        /*).save(writer, new ResourceLocation(RefStrings.MODID, "blast_furnace/steel_from_ore_coal_block"));
        *///?} else {
                ).save(writer, ResourceLocation.fromNamespaceAndPath(RefStrings.MODID, "blast_furnace/steel_from_ore_coal_block"));
        //?}


        // IRON.ore() + coal powder -> steel x3 (flux-like)
        BlastFurnaceRecipeBuilder.blastFurnaceRecipe(
                new ItemStack(ModItems.getIngot(ModIngots.STEEL).get(), 3),
                Ingredient.of(Tags.Items.ORES_IRON),
                Ingredient.of(ModItems.getPowders(ModPowders.COAL).get())
        //? if fabric && < 1.21.1 {
        /*).save(writer, new ResourceLocation(RefStrings.MODID, "blast_furnace/steel_from_ore_powder"));
        *///?} else {
                ).save(writer, ResourceLocation.fromNamespaceAndPath(RefStrings.MODID, "blast_furnace/steel_from_ore_powder"));
        //?}


        // CU + REDSTONE -> red_copper x2
        BlastFurnaceRecipeBuilder.blastFurnaceRecipe(
                new ItemStack(ModItems.getIngot(ModIngots.RED_COPPER).get(), 2),
                Ingredient.of(forgeItemTag("ingots/copper")),
                Ingredient.of(Items.REDSTONE)
        //? if fabric && < 1.21.1 {
        /*).save(writer, new ResourceLocation(RefStrings.MODID, "blast_furnace/red_copper"));
        *///?} else {
                ).save(writer, ResourceLocation.fromNamespaceAndPath(RefStrings.MODID, "blast_furnace/red_copper"));
        //?}


        // STEEL + RED_COPPER (MINGRADE analogue) -> advanced_alloy x2
        BlastFurnaceRecipeBuilder.blastFurnaceRecipe(
                new ItemStack(ModItems.getIngot(ModIngots.ADVANCED_ALLOY).get(), 2),
                Ingredient.of(forgeItemTag("ingots/steel")),
                Ingredient.of(forgeItemTag("ingots/red_copper"))
        //? if fabric && < 1.21.1 {
        /*).save(writer, new ResourceLocation(RefStrings.MODID, "blast_furnace/advanced_alloy"));
        *///?} else {
                ).save(writer, ResourceLocation.fromNamespaceAndPath(RefStrings.MODID, "blast_furnace/advanced_alloy"));
        //?}

        // Legacy BlastFurnaceRecipes: tungsten + one SA326 nugget produces
        // magnetized tungsten. The old powder -> ingot smelting recipe is only
        // recycling and must not be the material's sole apparent source.
        BlastFurnaceRecipeBuilder.blastFurnaceRecipe(
                new ItemStack(ModItems.getIngot(ModIngots.MAGNETIZED_TUNGSTEN).get()),
                Ingredient.of(forgeItemTag("ingots/tungsten")),
                Ingredient.of(forgeItemTag("nuggets/schrabidium"))
        ).save(writer, ResourceLocation.fromNamespaceAndPath(
                RefStrings.MODID, "blast_furnace/magnetized_tungsten"));

    }

    private static TagKey<Item> forgeItemTag(String path) {
        return TagKey.create(Registries.ITEM,
                ResourceLocation.fromNamespaceAndPath("forge", path));
    }
}
//?}
