package com.hbm_m.module.machine;

import com.hbm_m.blockentity.machines.MachinePurexBlockEntity;
import com.hbm_m.recipe.PurexRecipe;
import com.hbm_m.api.fluids.VanillaFluidEquivalence;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;

/** Paid work retains its fingerprint; ingredients are consumed only at atomic completion. */
public final class MachineModulePurex extends MachineModuleBase<PurexRecipe> {
    private final MachinePurexBlockEntity machine;
    public MachineModulePurex(MachinePurexBlockEntity machine) {
        super(0, machine, machine.getInventory(), null); this.machine = machine;
        inputSlots = new int[]{4,5,6}; outputSlots = new int[]{7,8,9,10,11,12};
    }
    @Override protected RecipeType<PurexRecipe> getRecipeType() { return PurexRecipe.Type.INSTANCE; }
    @Override protected PurexRecipe findRecipeForInputs() { return machine.selectedRecipe(); }
    @Override protected boolean requiresFullEnergyBufferToStart() { return false; }
    @Override protected boolean keepProgressWhenBlocked(PurexRecipe recipe) { return recipe != null && matchesCurrentRecipe(recipe); }
    @Override protected boolean matchesCurrentRecipe(PurexRecipe recipe) { return recipe != null && recipe.getId().equals(selectedRecipeId); }
    @Override protected boolean isRecipeAllowedByBlueprint(PurexRecipe recipe, ItemStack folder) { return isBlueprintAllowedForPool(recipe.getBlueprintPool(), folder); }
    @Override protected int getRecipeDuration(PurexRecipe recipe) { return recipe.getDuration(); }
    @Override protected long getRecipeEnergyCost(PurexRecipe recipe) { return recipe.getPowerConsumption(); }
    @Override protected PurexRecipe findRecipeForItem(ItemStack stack) {
        for (var recipe : machine.getAvailableRecipes()) for (var input : recipe.getItemInputs()) if (input.ingredient().test(stack)) return recipe;
        return null;
    }
    @Override protected boolean canProcess(PurexRecipe recipe) {
        if (recipe == null || machine.isRecoveryPaused() || !machine.canRetype(recipe)) return false;
        for (int i=0;i<recipe.getItemInputs().size();i++) {
            var req=recipe.getItemInputs().get(i); var stack=itemHandler.getStackInSlot(inputSlots[i]);
            if (!req.ingredient().test(stack) || stack.getCount()<req.count()) return false;
        }
        for (int i=0;i<recipe.getFluidInputs().size();i++) {
            var req=recipe.getFluidInputs().get(i); var tank=machine.getInputTanks()[i];
            if (!VanillaFluidEquivalence.sameSubstance(tank.getStoredFluid(),BuiltInRegistries.FLUID.get(req.fluidId())) || tank.getFluidAmountMb()<req.amount()) return false;
        }
        if (!canFitAllItemOutputs(recipe.getItemOutputs(),outputSlots)) return false;
        for (var output:recipe.getFluidOutputs()) {
            var tank=machine.getOutputTanks()[0];
            if (tank.getFluidAmountMb()+output.getAmount()>tank.getCapacityMb()) return false;
        }
        return true;
    }
    @Override protected void processCraft(PurexRecipe recipe) {
        // The base invokes this only after the complete six-output placement has fitted.
        for (int i=0;i<recipe.getItemInputs().size();i++) itemHandler.getStackInSlot(inputSlots[i]).shrink(recipe.getItemInputs().get(i).count());
        for (int i=0;i<recipe.getFluidInputs().size();i++) machine.getInputTanks()[i].drainMb(recipe.getFluidInputs().get(i).amount());
        placeAllItemOutputs(recipe.getItemOutputs(),outputSlots);
        for (var output:recipe.getFluidOutputs()) machine.getOutputTanks()[0].fillMb(output.getFluid(),(int)output.getAmount());
        machine.setChanged();
    }
    @Override protected void writeExtraToNbt(CompoundTag tag) { if (selectedRecipeId!=null) tag.putString("SelectedRecipe",selectedRecipeId.toString()); }
    @Override protected void readExtraFromNbt(CompoundTag tag) {
        String selected = tag.getString("SelectedRecipe");
        // ResourceLocation accepts an empty path: tryParse("") is minecraft:, not null.
        // Missing/cleared selection must stay null in both update packets and saved worlds.
        selectedRecipeId = selected.isBlank() ? null : ResourceLocation.tryParse(selected);
        // Also recover saves previously poisoned by the missing-key parsing bug.
        if (selectedRecipeId != null && selectedRecipeId.getPath().isEmpty()) selectedRecipeId = null;
    }
}
