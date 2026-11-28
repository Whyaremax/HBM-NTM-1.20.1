package com.hbm_m.compat.jei;

import com.hbm_m.item.ModItems;
import com.hbm_m.item.rbmk.RBMKFuelCycle;
import com.hbm_m.item.rbmk.RBMKRodItem;
import com.hbm_m.recipe.RBMKFuelCycleRecipe;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

/** Display actual dynamic crafting states, including all burnup/Xe outputs and the casing remainder. */
public record RBMKFuelCycleJeiRecipe(RBMKFuelCycleRecipe source, List<Ingredient> ingredients,
        ItemStack example, ItemStack output, ItemStack remainder) {
    public static List<RBMKFuelCycleJeiRecipe> fromAll() {
        var level = Minecraft.getInstance().level;
        if (level == null) return List.of();
        var result = new ArrayList<RBMKFuelCycleJeiRecipe>();
        for (var recipe : level.getRecipeManager().getRecipes()) if (recipe instanceof RBMKFuelCycleRecipe cycle) {
            if (cycle.mode == RBMKFuelCycleRecipe.Mode.DISASSEMBLE) {
                for (int stage = 0; stage < 5; stage++) for (boolean xenon : new boolean[]{false, true}) {
                    if (xenon && !cycle.fuel.supportsXenon()) continue;
                    var input = RBMKFuelCycle.fresh(cycle.fuel);
                    double enrichment = stage == 0 ? .98 : stage == 4 ? 0 : .9 - .2 * stage;
                    RBMKRodItem.setYield(input, ((RBMKRodItem) input.getItem()).yield * enrichment);
                    RBMKRodItem.setPoison(input, xenon ? 50 : 0);
                    var output = RBMKFuelCycle.disassemble(input, cycle.fuel);
                    if (output.isEmpty() || !(output.getItem() instanceof RBMKFuelCycle.SpentPellet pellet)
                            || pellet.stage != stage || pellet.xenon != xenon)
                        throw new IllegalStateException("Invalid actual RBMK recovery display state: " + cycle.getId());
                    result.add(new RBMKFuelCycleJeiRecipe(cycle, List.of(), input, output, new ItemStack(ModItems.RBMK_FUEL_EMPTY.get())));
                }
            } else result.add(new RBMKFuelCycleJeiRecipe(cycle, List.copyOf(cycle.getIngredients()), ItemStack.EMPTY,
                    cycle.getResultItem(level.registryAccess()), cycle.mode == RBMKFuelCycleRecipe.Mode.LEGACY_RECYCLE
                            ? new ItemStack(ModItems.RBMK_FUEL_EMPTY.get()) : ItemStack.EMPTY));
        }
        return List.copyOf(result);
    }
}
