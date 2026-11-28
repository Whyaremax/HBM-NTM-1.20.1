package com.hbm_m.datagen.recipes;

import com.hbm_m.datagen.recipes.custom.AssemblerRecipeBuilder;
import com.hbm_m.datagen.recipes.custom.ChemicalPlantRecipeBuilder;
import com.hbm_m.datagen.recipes.custom.ForgeMaterialCompat;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.lib.RefStrings;
import com.hbm_m.powerarmor.NcrRocketAmmo;
import java.util.function.Consumer;
import net.minecraft.advancements.critereon.InventoryChangeTrigger;
import net.minecraft.data.recipes.FinishedRecipe;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.world.item.ItemStack;

/** The original Ammo Press bills adapted to the port's item and fluid machines. */
final class NcrRocketRecipes {
    private NcrRocketRecipes() {}

    static void generate(Consumer<FinishedRecipe> writer) {
        var wire = ModItems.WIRE_DENSE_GOLD.get();
        ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, ModItems.GUN_PA_RANGED.get())
                .pattern("C").pattern("W").pattern("P")
                .define('C', ForgeMaterialCompat.ingredient(ModItems.INTEGRATED_CIRCUIT.get()))
                .define('W', ForgeMaterialCompat.ingredient(wire))
                .define('P', ForgeMaterialCompat.ingredient(ModItems.getIngot(ModIngots.POLYMER).get()))
                .unlockedBy("has_dense_gold_wire", InventoryChangeTrigger.TriggerInstance.hasItems(wire))
                .save(writer, RefStrings.resourceLocation("armor/gun_pa_ranged"));

        var casing = ModItems.SHELL_STEEL.get();
        var highExplosive = ModItems.BALL_TATB.get();
        var dynamite = ModItems.BALL_DYNAMITE.get();
        for (boolean solid : new boolean[]{false, true}) {
            var propellant = solid ? ModItems.SOLID_FUEL.get() : ModItems.ROCKET_FUEL.get();
            int qty = solid ? 3 : 1;
            String suffix = solid ? "_solid" : "";
            for (var ammo : NcrRocketAmmo.values()) {
                var result = new ItemStack(ammo.item(), 2);
                if (ammo == NcrRocketAmmo.INCENDIARY) {
                    ChemicalPlantRecipeBuilder.chemicalPlantRecipe(80, 100)
                            .addItemInput(ForgeMaterialCompat.ingredient(casing), 1)
                            .addItemInput(ForgeMaterialCompat.ingredient(propellant), qty)
                            .addItemInput(ForgeMaterialCompat.ingredient(dynamite), 1)
                            .addFluidInput(ModFluids.DIESEL.getSource(), 1000).addItemOutput(result)
                            .save(writer, "ncr_rocket/inc" + suffix);
                    continue;
                }
                var recipe = AssemblerRecipeBuilder.assemblerRecipe(result, 80, 100)
                        .addIngredient(casing, 1).addIngredient(propellant, qty);
                switch (ammo) {
                    case HE -> recipe.addIngredient(dynamite, 1);
                    case HEAT -> recipe.addIngredient(ModItems.PLATE_COPPER.get(), 1).addIngredient(highExplosive, 1);
                    case DEMO -> recipe.addIngredient(highExplosive, 2);
                    case PHOSPHORUS -> recipe.addIngredient(ModItems.getIngot(ModIngots.PHOSPHORUS).get(), 1)
                            .addIngredient(highExplosive, 1);
                    default -> throw new IllegalStateException("Unsupported NCR ammo " + ammo);
                }
                recipe.save(writer, "ncr_rocket/" + ammo.id + suffix);
            }
        }
    }
}
