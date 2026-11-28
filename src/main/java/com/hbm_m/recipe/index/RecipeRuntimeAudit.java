package com.hbm_m.recipe.index;

import com.hbm_m.main.MainRegistry;
import com.hbm_m.recipe.AnvilRecipe;
import com.hbm_m.recipe.ArcFurnaceRecipe;
import com.hbm_m.recipe.AssemblerRecipe;
import com.hbm_m.recipe.BlastFurnaceRecipe;
import com.hbm_m.recipe.CentrifugeRecipe;
import com.hbm_m.recipe.ChemicalPlantRecipe;
import com.hbm_m.recipe.CombinationOvenRecipe;
import com.hbm_m.recipe.PressRecipe;
import com.hbm_m.recipe.ShredderRecipe;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.crafting.RecipeManager;

/** Emits one stable production-runtime marker for packaged machine recipes. */
public final class RecipeRuntimeAudit {
    private RecipeRuntimeAudit() {}

    public static void log(MinecraftServer server) {
        RecipeManager recipes = server.getRecipeManager();
        MainRegistry.LOGGER.info(
                "HBM_RECIPE_RUNTIME_READY assembler={} chemicalPlant={} shredder={} press={} "
                        + "anvil={} centrifuge={} blastFurnace={} arcFurnace={} combinationOven={}",
                recipes.getAllRecipesFor(AssemblerRecipe.Type.INSTANCE).size(),
                recipes.getAllRecipesFor(ChemicalPlantRecipe.Type.INSTANCE).size(),
                recipes.getAllRecipesFor(ShredderRecipe.Type.INSTANCE).size(),
                recipes.getAllRecipesFor(PressRecipe.Type.INSTANCE).size(),
                recipes.getAllRecipesFor(AnvilRecipe.Type.INSTANCE).size(),
                recipes.getAllRecipesFor(CentrifugeRecipe.Type.INSTANCE).size(),
                recipes.getAllRecipesFor(BlastFurnaceRecipe.Type.INSTANCE).size(),
                recipes.getAllRecipesFor(ArcFurnaceRecipe.Type.INSTANCE).size(),
                recipes.getAllRecipesFor(CombinationOvenRecipe.Type.INSTANCE).size());
    }
}
