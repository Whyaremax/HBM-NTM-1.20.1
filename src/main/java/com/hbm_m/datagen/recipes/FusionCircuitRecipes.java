package com.hbm_m.datagen.recipes;

import com.hbm_m.datagen.recipes.custom.AssemblerRecipeBuilder;
import com.hbm_m.item.ModItems;
import com.google.gson.JsonArray;
import java.util.function.Consumer;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.FinishedRecipe;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

/** Original normal-mode AssemblyMachineRecipes131–134, not the optional528 precision recipes. */
public final class FusionCircuitRecipes {
    public static final String QUANTUM_CHIP_RECIPE = "chipquantum";
    public static final String ATOMIC_CLOCK_RECIPE = "atomicclock";

    private FusionCircuitRecipes() {}

    private static TagKey<Item> tag(String path) {
        return TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("forge", path));
    }

    private static Ingredient hardPlastic() {
        var alternatives = new JsonArray();
        alternatives.add(Ingredient.of(tag("ingots/pvc")).toJson());
        alternatives.add(Ingredient.of(tag("ingots/pc")).toJson());
        return Ingredient.fromJson(alternatives);
    }

    public static void generate(Consumer<FinishedRecipe> out) {
        // Source fine wire is9/72ingot; modern press/casting also produces8/ingot.
        // Source and modern dense wire are both one full ingot: no form-mass adaptation.
        AssemblerRecipeBuilder.assemblerRecipe(new ItemStack(ModItems.QUANTUM_CHIP.get()), 200, 15_000)
                .addIngredient(hardPlastic(), 2)
                .addIngredient(ModItems.WIRE_DENSE_BSCCO.get(), 1)
                .addIngredient(ModItems.PELLET_CHARGED.get(), 1)
                .addIngredient(ModItems.WIRE_GOLD.get(), 8)
                .save(out, QUANTUM_CHIP_RECIPE);
        AssemblerRecipeBuilder.assemblerRecipe(new ItemStack(ModItems.ATOMIC_CLOCK.get()), 300, 1_000)
                .addIngredient(Ingredient.of(tag("ingots/plastic")), 2)
                .addIngredient(ModItems.MICROCHIP.get(), 3)
                .addIngredient(Ingredient.of(tag("dusts/strontium")), 1)
                .save(out, ATOMIC_CLOCK_RECIPE);
    }
}
