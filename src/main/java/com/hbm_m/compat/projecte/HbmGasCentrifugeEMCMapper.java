//? if forge {
package com.hbm_m.compat.projecte;

import com.electronwill.nightconfig.core.file.CommentedFileConfig;
import com.hbm_m.blockentity.machines.MachineGasCentrifugeBlockEntity;
import com.hbm_m.config.ModClothConfig;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.item.ModItems;
import com.hbm_m.lib.RefStrings;
import com.hbm_m.recipe.ChemicalPlantRecipe;
import com.hbm_m.recipe.PseudoFluidType;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import moze_intel.projecte.api.mapper.EMCMapper;
import moze_intel.projecte.api.mapper.IEMCMapper;
import moze_intel.projecte.api.mapper.collector.IMappingCollector;
import moze_intel.projecte.api.mapper.recipe.INSSFakeGroupManager;
import moze_intel.projecte.api.nss.NSSFake;
import moze_intel.projecte.api.nss.NSSItem;
import moze_intel.projecte.api.nss.NormalizedSimpleStack;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.ReloadableServerResources;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.Tuple;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Actual chemical UF6 + two-stage MEU production, reserving every co-product. */
@EMCMapper(requiredMods = {"hbm_m", "projecte"})
public final class HbmGasCentrifugeEMCMapper implements IEMCMapper<NormalizedSimpleStack, Long> {
    @Override public String getName() { return "HBMModernizedMEUCascade"; }
    @Override public String getDescription() { return "Actual two-stage MEU cascade with recycled fluorite and reserved co-products."; }
    @Override public boolean isAvailable() { return true; }

    /** Same explicit output opt-outs/NBT boundary as the other owned machine mappers. */
    static boolean isOutputAllowed(ItemStack output) {
        return ModClothConfig.get().projectEPolicy == ModClothConfig.ProjectEPolicy.PERMISSIVE
                && !output.isEmpty() && !output.hasTag()
                && RefStrings.MODID.equals(BuiltInRegistries.ITEM.getKey(output.getItem()).getNamespace())
                && !HbmMachineRecipeMapper.isExcluded(output);
    }

    @Override public void addMappings(IMappingCollector<NormalizedSimpleStack, Long> mapper, CommentedFileConfig config,
            ReloadableServerResources resources, RegistryAccess registries, ResourceManager manager) {
        if (ModClothConfig.get().projectEPolicy != ModClothConfig.ProjectEPolicy.PERMISSIVE) return;
        var first = PseudoFluidType.FLUID_CONVERSIONS.get(ModFluids.UF6.getSource());
        var second = MachineGasCentrifugeBlockEntity.getUncascadedInputStage();
        var finalStage = MachineGasCentrifugeBlockEntity.getUncascadedOutputStage();
        int terminalAmount = MachineGasCentrifugeBlockEntity.getUncascadedInputAmount();
        if (first == null || first.getOutputType() != second || second.getOutputType() != finalStage
                || first.getFluidConsumed() <= 0 || first.getFluidProduced() <= 0 || second.getFluidConsumed() <= 0
                || second.getFluidProduced() <= 0 || terminalAmount <= 0 || terminalAmount % second.getFluidProduced() != 0) return;
        int secondCycles = terminalAmount / second.getFluidProduced();
        long intermediateNeeded = (long) secondCycles * second.getFluidConsumed();
        if (intermediateNeeded % first.getFluidProduced() != 0 || intermediateNeeded / first.getFluidProduced() > Integer.MAX_VALUE) return;
        int firstCycles = (int) (intermediateNeeded / first.getFluidProduced());
        long realInput = (long) firstCycles * first.getFluidConsumed();
        if (realInput <= 0 || realInput > Integer.MAX_VALUE) return;
        var products = new LinkedHashMap<Item, Integer>();
        if (!products(products, first.getOutput(), firstCycles) || !products(products, second.getOutput(), secondCycles)
                || !products(products, MachineGasCentrifugeBlockEntity.getUncascadedOutputs(), 1)) return;
        Item fuel = ModItems.NUGGET_URANIUM_FUEL.get();
        if (products.getOrDefault(fuel, 0) <= 0 || !isOutputAllowed(new ItemStack(fuel))) return;
        Map<Set<NormalizedSimpleStack>, NormalizedSimpleStack> groups = new HashMap<>();
        INSSFakeGroupManager fakeGroups = alternatives -> {
            var key = Set.copyOf(alternatives); var previous = groups.get(key);
            if (previous != null) return new Tuple<>(previous, false);
            var created = NSSFake.create("hbm_meu_chemical_input_" + groups.size()); groups.put(key, created); return new Tuple<>(created, true);
        };
        for (var chemical : resources.getRecipeManager().getAllRecipesFor(ChemicalPlantRecipe.Type.INSTANCE)) {
            if (!"hbm_m".equals(chemical.getId().getNamespace()) || chemical.getFluidOutputs().size() != 1) continue;
            var gas = chemical.getFluidOutputs().get(0);
            if (gas.getFluid() != ModFluids.UF6.getSource() || gas.getAmount() <= 0 || gas.getAmount() > Integer.MAX_VALUE) continue;
            long divisor = gcd(realInput, gas.getAmount());
            long chemicalCycles = realInput / divisor, cascadeCycles = gas.getAmount() / divisor;
            Map<NormalizedSimpleStack, Integer> inputs = new HashMap<>(); boolean valid = true;
            try {
                for (var input : chemical.getItemInputs()) {
                    int amount = Math.toIntExact(Math.multiplyExact(chemicalCycles, input.count()));
                    if (!HbmMachineRecipeMapper.addCountedIngredient(mapper, fakeGroups, inputs, input.ingredient(), amount)) { valid = false; break; }
                }
                if (!valid) continue;
                for (var input : chemical.getFluidInputs()) HbmMachineRecipeMapper.addFluid(inputs, input.fluidId(), Math.toIntExact(Math.multiplyExact(chemicalCycles, input.amount())));
                // Signed remainder coefficients reserve actual coproduct value.
                // Recycled fluorite cancels its identical input exactly rather
                // than requiring a fabricated seed or pricing internal gases.
                for (var output : chemical.getItemOutputs()) {
                    if (output.hasTag()) { valid = false; break; }
                    if (!output.isEmpty()) inputs.merge(NSSItem.createItem(output), -Math.toIntExact(Math.multiplyExact(chemicalCycles, output.getCount())), Math::addExact);
                }
                if (!valid) continue;
                for (var output : products.entrySet()) if (output.getKey() != fuel)
                    inputs.merge(NSSItem.createItem(output.getKey()), -Math.toIntExact(Math.multiplyExact(cascadeCycles, output.getValue())), Math::addExact);
                inputs.values().removeIf(value -> value == 0);
                int fuelCount = Math.toIntExact(Math.multiplyExact(cascadeCycles, products.get(fuel)));
                if (fuelCount > 0 && inputs.values().stream().anyMatch(value -> value > 0)) mapper.addConversion(fuelCount, NSSItem.createItem(fuel), inputs);
            } catch (ArithmeticException malformedBatch) { /* Unrepresentable tuned batch is not an unsafe conversion. */ }
        }
    }
    private static boolean products(Map<Item, Integer> result, List<ItemStack> outputs, int cycles) {
        try {
            for (var stack : outputs) {
                if (stack.isEmpty()) continue;
                if (stack.hasTag()) return false;
                result.merge(stack.getItem(), Math.multiplyExact(stack.getCount(), cycles), Math::addExact);
            }
            return true;
        } catch (ArithmeticException oversized) { return false; }
    }
    private static long gcd(long a, long b) { while (b != 0) { long next = a % b; a = b; b = next; } return a; }
}
//?}
