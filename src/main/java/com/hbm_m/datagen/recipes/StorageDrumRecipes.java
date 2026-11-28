package com.hbm_m.datagen.recipes;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.item.ModItems;
import java.util.function.Consumer;
import net.minecraft.advancements.critereon.InventoryChangeTrigger;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.FinishedRecipe;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
/** Original CraftingManager799: eight lead plates surrounding a steel tank. */
public final class StorageDrumRecipes {
    private StorageDrumRecipes() {}
    public static void generate(Consumer<FinishedRecipe> writer) {
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModBlocks.MACHINE_STORAGE_DRUM.get())
                .pattern("LLL").pattern("LTL").pattern("LLL")
                .define('L', TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("forge", "plates/lead")))
                .define('T', ModItems.TANK_STEEL.get())
                .unlockedBy("has_steel_tank", InventoryChangeTrigger.TriggerInstance.hasItems(ModItems.TANK_STEEL.get()))
                .save(writer, ResourceLocation.fromNamespaceAndPath("hbm_m", "machine_storage_drum"));
    }
}
