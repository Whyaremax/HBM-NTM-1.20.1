package com.hbm_m.module.machine;

import java.util.List;

import org.jetbrains.annotations.Nullable;

import com.hbm_m.inventory.fluid.tank.FluidTank;
import com.hbm_m.recipe.ChemicalPlantRecipe;
import com.hbm_m.recipe.index.ModRecipeIndex;

import dev.architectury.fluid.FluidStack;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
public class MachineModuleChemplant extends MachineModuleBase<ChemicalPlantRecipe> {

    private final FluidTank[] inputTanks;
    private final FluidTank[] outputTanks;

    @Nullable private ChemicalPlantRecipe lastTankSetupRecipe;

    public MachineModuleChemplant(com.hbm_m.interfaces.IEnergyReceiver energy, com.hbm_m.platform.ModItemStackHandler inv,
                                  int[] solidIn, int[] solidOut,
                                  FluidTank[] fluidIn, FluidTank[] fluidOut,
                                  Level level) {
        super(0, energy, inv, level);
        this.inputSlots = solidIn;
        this.outputSlots = solidOut;
        this.inputTanks = fluidIn;
        this.outputTanks = fluidOut;
    }

    /**
     * Основной метод обновления — вызывается из BE каждый серверный тик.
     *
     * @param level мир (для поиска рецепта)
     * @param blueprint стак папки чертежей (может быть пуст)
     * @param speed множитель скорости (1.0 = базовая, модифицируется апгрейдами)
     * @param powerMul множитель потребления энергии (1.0 = базовое)
     * @return true, если состояние изменилось и нужен sync
     */
    public boolean updateAndGetDirty(double speed, double powerMul, boolean extraCondition, ItemStack blueprint) {
        // Нужно сохранить семантику химмашины: при несоответствии blueprint pool сбрасываем выбранный рецепт целиком.
        ChemicalPlantRecipe r = level == null ? null : peekRecipe(level);
        if (r != null && !isRecipeAllowedByBlueprint(r, blueprint)) {
            selectedRecipeId = null;
            lastTankSetupRecipe = null;
            resetProgress();
            return true;
        }

        if (r != null) setupTanks(r);
        super.update(speed, powerMul, extraCondition, blueprint);
        return needsSync;
    }

    @Override
    protected boolean requiresFullEnergyBufferToStart() {
        // Chemical-plant recipes consume power continuously. Requiring the
        // complete cycle cost up front makes long recipes impossible whenever
        // power * duration is larger than the plant's buffer (for example,
        // crude fractionation needs 2,500 HE/t for 300 ticks).
        return false;
    }

    @Override
    protected void onRecipeChanged(@Nullable ChemicalPlantRecipe previous, @Nullable ChemicalPlantRecipe current) {
        // Важно: не делаем reset/дренаж каждый тик — конфигурируем только при смене id.
        if (current == null) {
            lastTankSetupRecipe = null;
            return;
        }
        setupTanks(current);
    }

    /**
     * После выбора рецепта на сервере: немедленно конфигурирует входные/выходные баки,
     * чтобы блок-синх не уходил клиенту со старыми типами до следующего {@link #update}.
     */
    public void syncTankConfigurationToRecipe(Level level) {
        setLevel(level);
        if (selectedRecipeId == null) {
            lastTankSetupRecipe = null;
            return;
        }
        ChemicalPlantRecipe recipe = peekRecipe(level);
        if (recipe != null) {
            setupTanks(recipe);
        }
    }

    @Override
    protected net.minecraft.world.item.crafting.RecipeType<ChemicalPlantRecipe> getRecipeType() {
        return ChemicalPlantRecipe.Type.INSTANCE;
    }

    @Override
    protected @Nullable ChemicalPlantRecipe pickRecipeForTick() {
        // A nonstandard same-size reload can leave ModRecipeIndex unchanged.
        // Do not reinstall its old cached definition after the base correctly
        // cancels paid work against the authoritative manager replacement.
        if (preferredRecipeId == null && selectedRecipeId != null && level != null) return peekRecipe(level);
        return super.pickRecipeForTick();
    }

    @Override
    protected @Nullable ChemicalPlantRecipe findRecipeForInputs() {
        if (level == null) return null;

        // Explicit GUI selection remains authoritative. When no recipe was
        // selected, allow ordinary (non-blueprint) recipes to be discovered
        // from the contents already present in the machine. This restores the
        // useful legacy behavior for buckets/cells without letting a pooled
        // recipe bypass its blueprint folder.
        if (selectedRecipeId != null) {
            return getRecipeByIdCached(getRecipeType(), selectedRecipeId);
        }
        for (ChemicalPlantRecipe recipe : ModRecipeIndex.of(level.getRecipeManager()).getAll(getRecipeType())) {
            if (recipe.requiresBlueprint()) continue;
            if (canProcessInternal(recipe)) return recipe;
        }
        return null;
    }

    @Override
    protected boolean canProcess(@Nullable ChemicalPlantRecipe recipe) {
        if (recipe == null) return false;
        return canProcessInternal(recipe);
    }

    @Override
    protected void processCraft(ChemicalPlantRecipe recipe) {
        finishRecipe(recipe);
    }

    @Override
    protected boolean matchesCurrentRecipe(ChemicalPlantRecipe recipe) {
        if (recipe == null) return false;
        if (selectedRecipeId != null) return selectedRecipeId.equals(recipe.getId());
        return !recipe.requiresBlueprint() && canProcessInternal(recipe);
    }

    @Override
    protected int getRecipeDuration(ChemicalPlantRecipe recipe) {
        return recipe.getDuration();
    }

    @Override
    protected long getRecipeEnergyCost(ChemicalPlantRecipe recipe) {
        return recipe.getPowerConsumption();
    }

    @Override
    protected double effectivePowerMultiplier(ChemicalPlantRecipe recipe, double speed, double power) {
        // These two HBM IDs denote the published modern electrical-boiler
        // bridge, not a chemical reaction. POWER upgrades may not lower its
        // configured per-craft electrical work below its steam recovery value.
        // Keep normal chemistry and third-party namespaces entirely unchanged.
        return recipe.isElectricalHeating() ? Math.max(power, speed) : power;
    }

    @Override
    protected @Nullable ChemicalPlantRecipe findRecipeForItem(ItemStack stack) {
        if (level == null) return null;
        if (selectedRecipeId != null) {
            ChemicalPlantRecipe recipe = getRecipeByIdCached(getRecipeType(), selectedRecipeId);
            return recipe != null && acceptsItem(recipe, stack) ? recipe : null;
        }
        for (ChemicalPlantRecipe recipe : ModRecipeIndex.of(level.getRecipeManager()).getAll(getRecipeType())) {
            if (!recipe.requiresBlueprint() && acceptsItem(recipe, stack)) return recipe;
        }
        return null;
    }

    private static boolean acceptsItem(ChemicalPlantRecipe recipe, ItemStack stack) {
        for (ChemicalPlantRecipe.CountedIngredient input : recipe.getItemInputs()) {
            if (input.ingredient().test(stack)) return true;
        }
        return false;
    }

    @Override
    protected boolean isRecipeAllowedByBlueprint(ChemicalPlantRecipe recipe, @Nullable ItemStack blueprint) {
        return isBlueprintAllowedForPool(recipe.getBlueprintPool(), blueprint);
    }

    public void setupTanks(@Nullable ChemicalPlantRecipe recipe) {
        if (recipe == null || !canSetupTanks(recipe)) return;
        if (recipe == lastTankSetupRecipe && configurationMatches(recipe)) return;
        List<ChemicalPlantRecipe.FluidIngredient> fluidInputs = recipe.getFluidInputs();
        for (int i = 0; i < inputTanks.length; i++) {
            if (i < fluidInputs.size()) {
                var input = fluidInputs.get(i);
                Fluid fluid = BuiltInRegistries.FLUID.get(input.fluidId());
                if (fluid != null && fluid != Fluids.EMPTY) {
                    if (input.pressure() >= 0) inputTanks[i].conform(fluid, input.pressure());
                    else inputTanks[i].conform(fluid);
                } else {
                    inputTanks[i].resetTank();
                }
            } else {
                inputTanks[i].resetTank();
            }
        }
        List<FluidStack> fluidOutputs = recipe.getFluidOutputs();
        for (int i = 0; i < outputTanks.length; i++) {
            if (i < fluidOutputs.size() && !fluidOutputs.get(i).isEmpty()) {
                outputTanks[i].conform(fluidOutputs.get(i).getFluid());
            } else {
                outputTanks[i].resetTank();
            }
        }
        lastTankSetupRecipe = recipe;
    }

    /** Check the entire envelope before any conform/reset call can mutate it. */
    public boolean canSetupTanks(ChemicalPlantRecipe recipe) {
        if (recipe.getFluidInputs().size() > inputTanks.length || recipe.getFluidOutputs().size() > outputTanks.length) return false;
        for (int i = 0; i < inputTanks.length; i++) {
            Fluid expected = i < recipe.getFluidInputs().size() ? BuiltInRegistries.FLUID.get(recipe.getFluidInputs().get(i).fluidId()) : Fluids.EMPTY;
            if (i < recipe.getFluidInputs().size() && expected == Fluids.EMPTY) return false;
            if (!inputTanks[i].isEmpty() && !com.hbm_m.api.fluids.VanillaFluidEquivalence.sameSubstance(inputTanks[i].getStoredFluid(), expected)) return false;
            if (!inputTanks[i].isEmpty() && i < recipe.getFluidInputs().size()
                    && !recipe.getFluidInputs().get(i).acceptsPressure(inputTanks[i].getPressure())) return false;
        }
        for (int i = 0; i < outputTanks.length; i++) {
            Fluid expected = i < recipe.getFluidOutputs().size() ? recipe.getFluidOutputs().get(i).getFluid() : Fluids.EMPTY;
            if (!outputTanks[i].isEmpty() && !com.hbm_m.api.fluids.VanillaFluidEquivalence.sameSubstance(outputTanks[i].getStoredFluid(), expected)) return false;
        }
        return true;
    }
    private boolean configurationMatches(ChemicalPlantRecipe recipe) {
        for (int i = 0; i < inputTanks.length; i++) {
            Fluid expected = i < recipe.getFluidInputs().size() ? BuiltInRegistries.FLUID.get(recipe.getFluidInputs().get(i).fluidId()) : com.hbm_m.inventory.fluid.ModFluids.NONE.getSource();
            if (!com.hbm_m.api.fluids.VanillaFluidEquivalence.sameSubstance(inputTanks[i].getTankType(), expected)) return false;
            if (i < recipe.getFluidInputs().size() && !recipe.getFluidInputs().get(i).acceptsPressure(inputTanks[i].getPressure())) return false;
        }
        for (int i = 0; i < outputTanks.length; i++) {
            Fluid expected = i < recipe.getFluidOutputs().size() ? recipe.getFluidOutputs().get(i).getFluid() : com.hbm_m.inventory.fluid.ModFluids.NONE.getSource();
            if (!com.hbm_m.api.fluids.VanillaFluidEquivalence.sameSubstance(outputTanks[i].getTankType(), expected)) return false;
        }
        return true;
    }

    private boolean canProcessInternal(ChemicalPlantRecipe recipe) {
        if (!canSetupTanks(recipe)) return false;
        List<ChemicalPlantRecipe.CountedIngredient> itemInputs = recipe.getItemInputs();
        for (int i = 0; i < itemInputs.size(); i++) {
            if (i >= inputSlots.length) return false;
            int slot = inputSlots[i];
            ItemStack slotStack = itemHandler.getStackInSlot(slot);
            ChemicalPlantRecipe.CountedIngredient req = itemInputs.get(i);
            if (!req.ingredient().test(slotStack) || slotStack.getCount() < req.count()) return false;
        }

        List<ChemicalPlantRecipe.FluidIngredient> fluidInputs = recipe.getFluidInputs();
        for (int i = 0; i < fluidInputs.size(); i++) {
            if (i >= inputTanks.length) return false;
            ChemicalPlantRecipe.FluidIngredient req = fluidInputs.get(i);
            Fluid fluid = BuiltInRegistries.FLUID.get(req.fluidId());
            if (fluid == null) return false;
            FluidTank tank = inputTanks[i];
            if (tank.isEmpty()
                    || !req.acceptsPressure(tank.getPressure())
                    || !com.hbm_m.api.fluids.VanillaFluidEquivalence.sameSubstance(tank.getStoredFluid(), fluid)
                    || tank.getFluidAmountMb() < req.amount()) {
                return false;
            }
        }

        List<ItemStack> itemOutputs = recipe.getItemOutputs();
        if (!canFitAllItemOutputs(itemOutputs, outputSlots)) {
            return false;
        }

        List<FluidStack> fluidOutputs = recipe.getFluidOutputs();
        for (int i = 0; i < fluidOutputs.size(); i++) {
            FluidStack output = fluidOutputs.get(i);
            if (output.isEmpty()) continue;
            if (i >= outputTanks.length) return false;
            FluidTank tank = outputTanks[i];
            if (!tank.isEmpty() && !com.hbm_m.api.fluids.VanillaFluidEquivalence.sameSubstance(tank.getStoredFluid(), output.getFluid())) return false;
            if (tank.getFluidAmountMb() + (int) output.getAmount() > tank.getCapacityMb()) return false;
        }
        return true;
    }

    private void finishRecipe(ChemicalPlantRecipe recipe) {
        List<ChemicalPlantRecipe.CountedIngredient> itemInputs = recipe.getItemInputs();
        for (int i = 0; i < itemInputs.size(); i++) {
            int slot = inputSlots[i];
            itemHandler.getStackInSlot(slot).shrink(itemInputs.get(i).count());
        }

        List<ChemicalPlantRecipe.FluidIngredient> fluidInputs = recipe.getFluidInputs();
        for (int i = 0; i < fluidInputs.size(); i++) {
            inputTanks[i].drainMb(fluidInputs.get(i).amount());
        }

        List<ItemStack> itemOutputs = recipe.getItemOutputs();
        placeAllItemOutputs(itemOutputs, outputSlots);

        List<FluidStack> fluidOutputs = recipe.getFluidOutputs();
        for (int i = 0; i < fluidOutputs.size(); i++) {
            FluidStack output = fluidOutputs.get(i);
            if (output.isEmpty()) continue;
            outputTanks[i].fillMb(output.getFluid(), (int) output.getAmount());
        }
    }

    /** Рецепт из менеджера по id — для сети и капабилити. */
    @Nullable
    public ChemicalPlantRecipe peekRecipe(Level level) {
        setLevel(level);
        if (selectedRecipeId == null) return null;
        var recipe = level.getRecipeManager().byKey(selectedRecipeId).orElse(null);
        return recipe instanceof ChemicalPlantRecipe chemical ? chemical : null;
    }

    public void setSelectedRecipe(@Nullable ResourceLocation id) {
        setSelectedRecipeId(id);
        this.lastTankSetupRecipe = null;
    }
    public void setAutoDiscoveryEnabled(boolean enabled) { autoSelectRecipe = enabled; }

    @Override
    protected void writeExtraToNbt(CompoundTag nbt) {
        nbt.putBoolean("HasRecipe", selectedRecipeId != null);
        if (selectedRecipeId != null) {
            nbt.putString("SelectedRecipe", selectedRecipeId.toString());
        }
    }

    @Override
    protected void readExtraFromNbt(CompoundTag nbt) {
        if (nbt.contains("HasRecipe") && nbt.getBoolean("HasRecipe")) {
            String selected = nbt.getString("SelectedRecipe");
            selectedRecipeId = selected.isBlank() ? null : ResourceLocation.tryParse(selected);
            if (selectedRecipeId != null && selectedRecipeId.getPath().isEmpty()) selectedRecipeId = null;
        } else {
            selectedRecipeId = null;
        }
        lastTankSetupRecipe = null;
    }

    @Override
    protected void writeExtraToBuf(FriendlyByteBuf buf) {
        buf.writeBoolean(selectedRecipeId != null);
        if (selectedRecipeId != null) {
            buf.writeResourceLocation(selectedRecipeId);
        }
    }

    @Override
    protected void readExtraFromBuf(FriendlyByteBuf buf) {
        if (buf.readBoolean()) {
            selectedRecipeId = buf.readResourceLocation();
            if (selectedRecipeId.getPath().isEmpty()) selectedRecipeId = null;
        } else {
            selectedRecipeId = null;
        }
    }
}
