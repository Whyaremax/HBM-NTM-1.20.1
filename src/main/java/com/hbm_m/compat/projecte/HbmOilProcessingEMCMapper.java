//? if forge {
package com.hbm_m.compat.projecte;

import com.electronwill.nightconfig.core.file.CommentedFileConfig;
import com.hbm_m.blockentity.machines.MachineRefineryBlockEntity;
import com.hbm_m.config.ModClothConfig;
import com.hbm_m.lib.RefStrings;
import com.hbm_m.recipe.FractionRecipes;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import moze_intel.projecte.api.mapper.EMCMapper;
import moze_intel.projecte.api.mapper.IEMCMapper;
import moze_intel.projecte.api.mapper.collector.IMappingCollector;
import moze_intel.projecte.api.nss.NSSFluid;
import moze_intel.projecte.api.nss.NSSItem;
import moze_intel.projecte.api.nss.NormalizedSimpleStack;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.ReloadableServerResources;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

/** Actual refinery/fraction pools: reserve fixed sulfur; owned tars share the complete invoice. */
@EMCMapper(requiredMods = {"hbm_m", "projecte"})
public final class HbmOilProcessingEMCMapper implements IEMCMapper<NormalizedSimpleStack, Long> {
    @Override public String getName() { return "HBMModernizedOilProcessing"; }
    @Override public String getDescription() { return "Actual refinery and passive fractionation; reserve fixed sulfur, share restored tar coproducts without unpriced negative cycles."; }
    @Override public boolean isAvailable() { return true; }
    @Override public void addMappings(IMappingCollector<NormalizedSimpleStack, Long> mapper, CommentedFileConfig config,
            ReloadableServerResources resources, RegistryAccess registries, ResourceManager manager) {
        if (ModClothConfig.get().projectEPolicy != ModClothConfig.ProjectEPolicy.OFF) addActualMappings(mapper);
    }
    private static boolean owned(Fluid fluid) {
        if (fluid == null || fluid == Fluids.EMPTY) return false;
        var id = BuiltInRegistries.FLUID.getKey(fluid);
        return id != null && RefStrings.MODID.equals(id.getNamespace()) && !"none".equals(id.getPath());
    }
    private static int positive(long value) {
        if (value <= 0 || value > Integer.MAX_VALUE) throw new ArithmeticException("Unrepresentable oil batch");
        return (int) value;
    }
    /** Separate helper lets optional runtime tests exercise the real collector without a datapack mutation. */
    static void addActualMappings(IMappingCollector<NormalizedSimpleStack, Long> mapper) {
        if (ModClothConfig.get().projectEPolicy == ModClothConfig.ProjectEPolicy.OFF) return;
        for (var fluid : BuiltInRegistries.FLUID) {
            if (!owned(fluid) || fluid instanceof FlowingFluid flowing && flowing.getSource() != fluid) continue;
            var recipe = MachineRefineryBlockEntity.resolveRefineryRecipe(fluid);
            if (recipe == null) continue;
            try {
                int cycles = positive(MachineRefineryBlockEntity.getSulfurCycle());
                int inputAmount = positive(Math.multiplyExact((long) cycles, MachineRefineryBlockEntity.getInputConsumptionMb()));
                var outputs = recipe.outputFluids(); var amounts = recipe.outputAmounts();
                if (outputs.length == 0 || outputs.length != amounts.length) continue;
                long produced = 0; boolean valid = true;
                for (int i = 0; i < outputs.length; i++) {
                    valid &= owned(outputs[i]) && amounts[i] > 0;
                    produced = Math.addExact(produced, Math.multiplyExact((long) cycles, amounts[i]));
                }
                if (!valid) continue;
                var inputs = new HashMap<NormalizedSimpleStack, Integer>();
                inputs.put(NSSFluid.createFluid(fluid), inputAmount);
                var solid = recipe.solidByproduct();
                if (solid.hasTag()) continue;
                boolean shareSolid = !solid.isEmpty() && !solid.is(com.hbm_m.item.ModItems.SULFUR.get());
                if (!solid.isEmpty()) {
                    if (!RefStrings.MODID.equals(BuiltInRegistries.ITEM.getKey(solid.getItem()).getNamespace())
                            || solid.getCount() <= 0 || solid.getCount() > solid.getMaxStackSize()
                            || HbmMachineRecipeMapper.isExcluded(solid)) continue;
                    // Sulfur has independent existing value. Restored owned
                    // tars instead need their first legitimate price, shared
                    // with ALL fluids from the same ten-transaction invoice.
                    // A negative unpriced tar reservation would deadlock the
                    // very producer that is supposed to make that tar.
                    if (!shareSolid) inputs.merge(NSSItem.createItem(solid), -solid.getCount(), Math::addExact);
                }
                int divisor = positive(Math.addExact(produced, shareSolid ? solid.getCount() : 0));
                if (shareSolid) mapper.addConversion(divisor, NSSItem.createItem(solid.copyWithCount(1)), new HashMap<>(inputs));
                var mapped = new HashSet<NormalizedSimpleStack>();
                for (var output : outputs) {
                    var target = NSSFluid.createFluid(output);
                    if (mapped.add(target)) mapper.addConversion(divisor, target, new HashMap<>(inputs));
                }
            } catch (ArithmeticException invalidBatch) { /* Tuned overflow is not an economic conversion. */ }
        }
        for (var recipe : FractionRecipes.all()) {
            if (!owned(recipe.input()) || !owned(recipe.left()) || !owned(recipe.right())
                    || recipe.leftAmount() <= 0 || recipe.rightAmount() <= 0) continue;
            if(recipe.input()==com.hbm_m.inventory.fluid.ModFluids.EGG.getSource()){
                // Original egg preparation consumes this solvent and fractionation
                // returns it in full. It is not newly manufactured radiosolvent:
                // pricing it again creates a cyclic discount as soon as EGG has EMC.
                if(recipe.left()!=com.hbm_m.inventory.fluid.ModFluids.CHOLESTEROL.getSource()
                        ||recipe.right()!=com.hbm_m.inventory.fluid.ModFluids.RADIOSOLVENT.getSource()
                        ||recipe.leftAmount()!=50||recipe.rightAmount()!=50)continue;
                var bill=new HashMap<NormalizedSimpleStack,Integer>();
                bill.put(NSSFluid.createFluid(recipe.input()),FractionRecipes.INPUT_AMOUNT);
                bill.put(NSSFluid.createFluid(recipe.right()),-recipe.rightAmount());
                mapper.addConversion(recipe.leftAmount(),NSSFluid.createFluid(recipe.left()),bill);
                continue;
            }
            try {
                int divisor = positive(Math.addExact((long) recipe.leftAmount(), recipe.rightAmount()));
                var inputs = new HashMap<NormalizedSimpleStack, Integer>();
                inputs.put(NSSFluid.createFluid(recipe.input()), positive(FractionRecipes.INPUT_AMOUNT));
                mapper.addConversion(divisor, NSSFluid.createFluid(recipe.left()), new HashMap<>(inputs));
                if (recipe.left() != recipe.right()) mapper.addConversion(divisor, NSSFluid.createFluid(recipe.right()), new HashMap<>(inputs));
            } catch (ArithmeticException invalidBatch) { /* Preserve exact bounded production contracts only. */ }
        }
    }
}
//?}

