package com.hbm_m.compat.jei;

import com.hbm_m.blockentity.machines.MachineRefineryBlockEntity;
import com.hbm_m.recipe.FractionRecipes;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;

/** Exact runtime fluid transactions; refinery solid byproducts use an integral full-cycle batch. */
public record OilProcessingJeiRecipe(ResourceLocation id, FluidStack input, List<FluidStack> outputs,
        ItemStack solid, int duration, long power) {
    public static List<OilProcessingJeiRecipe> fractionation() {
        var result = new ArrayList<OilProcessingJeiRecipe>();
        for (var entry : FractionRecipes.all()) result.add(new OilProcessingJeiRecipe(
                BuiltInRegistries.FLUID.getKey(entry.input()), new FluidStack(entry.input(), FractionRecipes.INPUT_AMOUNT),
                List.of(new FluidStack(entry.left(), entry.leftAmount()), new FluidStack(entry.right(), entry.rightAmount())),
                ItemStack.EMPTY, FractionRecipes.DURATION, 0));
        return List.copyOf(result);
    }
    public static List<OilProcessingJeiRecipe> refinery() {
        var result = new ArrayList<OilProcessingJeiRecipe>();
        int cycles = MachineRefineryBlockEntity.getSulfurCycle();
        for (var input : BuiltInRegistries.FLUID) {
            if (!input.defaultFluidState().isSource()) continue;
            var recipe = MachineRefineryBlockEntity.resolveRefineryRecipe(input);
            if (recipe == null) continue;
            var fluids = new ArrayList<FluidStack>();
            for (int i = 0; i < recipe.outputFluids().length; i++) fluids.add(new FluidStack(recipe.outputFluids()[i], recipe.outputAmounts()[i] * cycles));
            result.add(new OilProcessingJeiRecipe(BuiltInRegistries.FLUID.getKey(input),
                    new FluidStack(input, MachineRefineryBlockEntity.getInputConsumptionMb() * cycles), List.copyOf(fluids),
                    recipe.solidByproduct().copy(), MachineRefineryBlockEntity.getProcessingIntervalTicks() * cycles,
                    MachineRefineryBlockEntity.getEnergyPerTick()));
        }
        return List.copyOf(result);
    }
}
