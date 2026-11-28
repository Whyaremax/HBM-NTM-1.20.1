package com.hbm_m.datagen.recipes;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.datagen.recipes.custom.ShredderRecipeBuilder;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.item.tags_and_tiers.ModPowders;
import com.hbm_m.lib.RefStrings;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.advancements.critereon.InventoryChangeTrigger;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.FinishedRecipe;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.SimpleCookingRecipeBuilder;
import net.minecraft.data.recipes.ShapelessRecipeBuilder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;

/** Complete entry-level processing for the existing non-metal ores and strata IDs. */
public final class CommonResourceRecipeGenerator {
    private CommonResourceRecipeGenerator() {}

    public static Map<String, List<Block>> strata() {
        return Map.of(
                "limestone", List.of(ModBlocks.RESOURCE_LIMESTONE.get(), ModBlocks.STONE_RESOURCE_LIMESTONE.get()),
                "asbestos", List.of(ModBlocks.RESOURCE_ASBESTOS.get(), ModBlocks.STONE_RESOURCE_ASBESTOS.get()),
                "bauxite", List.of(ModBlocks.RESOURCE_BAUXITE.get(), ModBlocks.STONE_RESOURCE_BAUXITE.get()),
                "hematite", List.of(ModBlocks.RESOURCE_HEMATITE.get(), ModBlocks.STONE_RESOURCE_HEMATITE.get()),
                "malachite", List.of(ModBlocks.RESOURCE_MALACHITE.get(), ModBlocks.STONE_RESOURCE_MALACHITE.get()),
                "sulfur", List.of(ModBlocks.RESOURCE_SULFUR.get(), ModBlocks.STONE_RESOURCE_SULFUR.get()));
    }

    public static TagKey<Item> strataTag(String material) {
        return tag(RefStrings.MODID, "resource_strata/" + material);
    }

    public static void generate(Consumer<FinishedRecipe> writer) {
        // Original limestone stone-resource grinding: four powders per block.
        grind(writer, "resource_limestone", Ingredient.of(strataTag("limestone")),
                ModItems.getPowders(ModPowders.LIMESTONE).get(), 4);
        grind(writer, "resource_asbestos", Ingredient.of(strataTag("asbestos")),
                ModItems.getPowder(ModIngots.ASBESTOS).get(), 4);
        grind(writer, "resource_bauxite", Ingredient.of(strataTag("bauxite")),
                ModItems.getPowder(ModIngots.ALUMINUM).get(), 2);
        grind(writer, "resource_hematite", Ingredient.of(strataTag("hematite")),
                ModItems.getPowders(ModPowders.IRON).get(), 2);
        grind(writer, "resource_malachite", Ingredient.of(strataTag("malachite")), ModItems.COPPER_POWDER.get(), 2);
        grind(writer, "resource_sulfur", Ingredient.of(strataTag("sulfur")), ModItems.SULFUR.get(), 6);
        grind(writer, "asbestos_ore", ore("asbestos"), ModItems.getPowder(ModIngots.ASBESTOS).get(), 2);
        grind(writer, "lignite_ore", ore("lignite"), ModItems.LIGNITE_POWDER.get(), 4);
        grind(writer, "lignite", Ingredient.of(ModItems.LIGNITE.get()), ModItems.LIGNITE_POWDER.get(), 1);
        grind(writer, "sulfur_ore", ore("sulfur"), ModItems.SULFUR.get(), 4);
        grind(writer, "fluorite_ore", ore("fluorite"), ModItems.FLUORITE.get(), 3);
        grind(writer, "cinnabar_ore", ore("cinnabar"), ModItems.CINNABAR.get(), 2);
        grind(writer, "malachite_chunk", Ingredient.of(ModItems.MALACHITE_CHUNK.get()), ModItems.COPPER_POWDER.get(), 1);

        // Mineable cave decorations and deep deposits must not be dead-end blocks.
        grind(writer, "asbestos_cave_deposits", Ingredient.of(ModBlocks.STALACTITE_ASBESTOS.get(),
                ModBlocks.STALAGMITE_ASBESTOS.get()), ModItems.getPowder(ModIngots.ASBESTOS).get(), 1);
        grind(writer, "sulfur_cave_deposits", Ingredient.of(ModBlocks.STALACTITE_SULFUR.get(),
                ModBlocks.STALAGMITE_SULFUR.get()), ModItems.SULFUR.get(), 1);
        grind(writer, "depth_borax", Ingredient.of(ModBlocks.DEPTH_BORAX.get()), ModItems.BORAX.get(), 5);
        grind(writer, "depth_cinnabar", Ingredient.of(ModBlocks.DEPTH_CINNABAR.get()), ModItems.CINNABAR.get(), 5);
        grind(writer, "slag_cement", Ingredient.of(ModBlocks.BLOCK_SLAG.get()), ModItems.getPowders(ModPowders.CEMENT).get(), 4);

        // Low-tech fallbacks: less productive than powered processing, and no
        // reversible powder -> stratum recipe that could multiply mined resources.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ModItems.getPowders(ModPowders.LIMESTONE).get())
                .requires(ModItems.LIMESTONE.get())
                .unlockedBy("has_limestone", InventoryChangeTrigger.TriggerInstance.hasItems(ModItems.LIMESTONE.get()))
                .save(writer, ResourceLocation.fromNamespaceAndPath(RefStrings.MODID, "crafting/limestone_crushing"));
        ShapelessRecipeBuilder.shapeless(RecipeCategory.BUILDING_BLOCKS, ModBlocks.CONCRETE.get(), 4)
                .requires(tag("forge", "dusts/cement")).requires(Items.SAND, 2).requires(Items.GRAVEL, 2)
                .requires(Items.WATER_BUCKET)
                .unlockedBy("has_cement", InventoryChangeTrigger.TriggerInstance.hasItems(ModItems.getPowders(ModPowders.CEMENT).get()))
                .save(writer, ResourceLocation.fromNamespaceAndPath(RefStrings.MODID, "crafting/hand_mixed_concrete"));
        // Legacy borax refining returned three tiny boron dusts per borax.
        // Batch three into one full powder using the working chemical plant.
        com.hbm_m.datagen.recipes.custom.ChemicalPlantRecipeBuilder.chemicalPlantRecipe(300, 100)
                .addItemInput(ModItems.BORAX.get(), 3)
                .addFluidInput(com.hbm_m.inventory.fluid.ModFluids.SULFURIC_ACID.getSource(), 1500)
                .addItemOutput(new ItemStack(ModItems.getPowder(ModIngots.BORON).get()))
                .save(writer, ResourceLocation.fromNamespaceAndPath(RefStrings.MODID, "chemplant/resource_borax_refining"));

        // Explicit HBM fallback yields; these do not claim to port the entire
        // legacy Bayer-process/crucible facility. Grinding rewards machine use.
        cookStratum(writer, "bauxite", ModItems.getIngot(ModIngots.ALUMINUM).get());
        cookStratum(writer, "hematite", Items.IRON_INGOT);
        cookStratum(writer, "malachite", Items.COPPER_INGOT);
        cookStratum(writer, "asbestos", ModItems.getIngot(ModIngots.ASBESTOS).get());
        cookStratum(writer, "sulfur", ModItems.SULFUR.get());
        cook(writer, "asbestos_ore", ore("asbestos"), ModItems.getIngot(ModIngots.ASBESTOS).get(), ModBlocks.ASBESTOS_ORE.get(), 0.1F);
        cook(writer, "lignite_ore", ore("lignite"), ModItems.LIGNITE.get(), ModBlocks.LIGNITE_ORE.get(), 0.1F);
        cook(writer, "sulfur_ore", ore("sulfur"), ModItems.SULFUR.get(), ModBlocks.SULFUR_ORE.get(), 0.1F);
        cook(writer, "fluorite_ore", ore("fluorite"), ModItems.FLUORITE.get(), ModBlocks.FLUORITE_ORE.get(), 0.1F);
        cook(writer, "cinnabar_ore", ore("cinnabar"), ModItems.CINNABAR.get(), ModBlocks.CINNABAR_ORE.get(), 0.1F);
        cook(writer, "lignite_powder", Ingredient.of(tag("forge", "dusts/lignite")), ModItems.LIGNITE.get(), ModItems.LIGNITE_POWDER.get(), 0F);
        cook(writer, "malachite_chunk", Ingredient.of(ModItems.MALACHITE_CHUNK.get()), Items.COPPER_INGOT, ModItems.MALACHITE_CHUNK.get(), 0.1F);
    }

    private static void cookStratum(Consumer<FinishedRecipe> writer, String material, ItemLike output) {
        cook(writer, "resource_" + material, Ingredient.of(strataTag(material)), output,
                strata().get(material).get(0), 0.1F);
    }

    private static Ingredient ore(String material) {
        return Ingredient.of(tag("forge", "ores/" + material));
    }

    private static TagKey<Item> tag(String namespace, String path) {
        return TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath(namespace, path));
    }

    private static void grind(Consumer<FinishedRecipe> writer, String name, Ingredient input, ItemLike output, int count) {
        ShredderRecipeBuilder.shredderRecipe(input, new ItemStack(output, count))
                .save(writer, ResourceLocation.fromNamespaceAndPath(RefStrings.MODID, "shredder/" + name));
    }

    private static void cook(Consumer<FinishedRecipe> writer, String name, Ingredient input,
                             ItemLike output, ItemLike unlock, float xp) {
        SimpleCookingRecipeBuilder.smelting(input, RecipeCategory.MISC, output, xp, 200)
                .unlockedBy("has_material", InventoryChangeTrigger.TriggerInstance.hasItems(unlock))
                .save(writer, ResourceLocation.fromNamespaceAndPath(RefStrings.MODID, "smelting/" + name));
        SimpleCookingRecipeBuilder.blasting(input, RecipeCategory.MISC, output, xp, 100)
                .unlockedBy("has_material", InventoryChangeTrigger.TriggerInstance.hasItems(unlock))
                .save(writer, ResourceLocation.fromNamespaceAndPath(RefStrings.MODID, "blasting/" + name));
    }
}
