//? if forge {
package com.hbm_m.compat.projecte;

import com.electronwill.nightconfig.core.file.CommentedFileConfig;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.config.ModClothConfig;
import com.hbm_m.item.ModItems;
import com.hbm_m.lib.RefStrings;
import com.hbm_m.recipe.AssemblerRecipe;
import com.hbm_m.recipe.ChemicalPlantRecipe;
import java.util.Collection;
import java.util.HashMap;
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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;

/** Composes actual lithium-battery chemistry into FEL construction without ever pricing a battery. */
@EMCMapper(requiredMods = {"hbm_m", "projecte"})
public final class HbmLaserMachineEMCMapper implements IEMCMapper<NormalizedSimpleStack, Long> {
    @Override public String getName() { return "HBMModernizedLaserConstruction"; }
    @Override public String getDescription() { return "Actual FEL construction plus its consumed lithium-battery bill; charged batteries remain untransmutable."; }
    @Override public boolean isAvailable() { return true; }
    @Override public void addMappings(IMappingCollector<NormalizedSimpleStack, Long> mapper, CommentedFileConfig config,
            ReloadableServerResources resources, RegistryAccess registries, ResourceManager manager) {
        if (ModClothConfig.get().projectEPolicy == ModClothConfig.ProjectEPolicy.PERMISSIVE) addRecipeMappings(mapper, resources.getRecipeManager().getRecipes());
    }
    private static int positive(long value) {
        if (value <= 0 || value > Integer.MAX_VALUE) throw new ArithmeticException("Unrepresentable FEL batch");
        return (int) value;
    }
    private static boolean allowedTarget(ItemStack stack) {
        return !stack.isEmpty() && !stack.hasTag() && stack.is(ModBlocks.FEL.get().asItem())
                && RefStrings.MODID.equals(BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace())
                && !HbmMachineRecipeMapper.isExcluded(stack);
    }
    private static boolean exactBattery(Ingredient ingredient) {
        var matches = ingredient.getItems();
        return matches.length == 1 && !matches[0].hasTag() && matches[0].is(ModItems.BATTERY_LITHIUM.get());
    }
    private static void merge(Map<NormalizedSimpleStack, Integer> result, Map<NormalizedSimpleStack, Integer> part) {
        part.forEach((key, count) -> result.merge(key, count, Math::addExact));
    }
    private static boolean ingredient(IMappingCollector<NormalizedSimpleStack, Long> mapper, INSSFakeGroupManager groups,
            Map<NormalizedSimpleStack, Integer> inputs, Ingredient ingredient, int count) {
        var part = new HashMap<NormalizedSimpleStack, Integer>();
        if (!HbmMachineRecipeMapper.addCountedIngredient(mapper, groups, part, ingredient, count)) return false;
        merge(inputs, part); return true;
    }
    static void addRecipeMappings(IMappingCollector<NormalizedSimpleStack, Long> mapper, Collection<? extends Recipe<?>> recipes) {
        if (ModClothConfig.get().projectEPolicy != ModClothConfig.ProjectEPolicy.PERMISSIVE) return;
        Map<Set<NormalizedSimpleStack>, NormalizedSimpleStack> created = new HashMap<>();
        INSSFakeGroupManager groups = alternatives -> {
            var key = Set.copyOf(alternatives); var previous = created.get(key);
            if (previous != null) return new Tuple<>(previous, false);
            var group = NSSFake.create("hbm_fel_material_" + created.size()); created.put(key, group);
            return new Tuple<>(group, true);
        };
        var batteries = recipes.stream().filter(r -> r instanceof ChemicalPlantRecipe)
                .map(r -> (ChemicalPlantRecipe) r).filter(r -> r.getItemOutputs().size() == 1 && r.getFluidOutputs().isEmpty()
                        && !r.getItemOutputs().get(0).hasTag() && r.getItemOutputs().get(0).is(ModItems.BATTERY_LITHIUM.get())
                        && r.getItemOutputs().get(0).getCount() > 0 && r.getItemOutputs().get(0).getCount() <= 64).toList();
        for (var candidate : recipes) if (candidate instanceof AssemblerRecipe assembler) {
            var output = assembler.getResultItem(null); if (!allowedTarget(output) || assembler.getInputDisplaySlots().isEmpty()) continue;
            try {
                int needed = 0; boolean ambiguous = false;
                for (var slot : assembler.getInputDisplaySlots()) {
                    if (exactBattery(slot.ingredient())) needed = Math.addExact(needed, positive(slot.count()));
                    else if (slot.ingredient().test(new ItemStack(ModItems.BATTERY_LITHIUM.get()))) ambiguous = true;
                }
                if (needed <= 0 || ambiguous) continue;
                for (var battery : batteries) {
                    int produced = battery.getItemOutputs().get(0).getCount(), divisor = gcd(needed, produced);
                    int assemblyCycles = produced / divisor, chemicalCycles = needed / divisor;
                    var inputs = new HashMap<NormalizedSimpleStack, Integer>(); boolean valid = true;
                    for (var slot : assembler.getInputDisplaySlots()) if (!exactBattery(slot.ingredient())) {
                        int count = positive(Math.multiplyExact((long) slot.count(), assemblyCycles));
                        if (!ingredient(mapper, groups, inputs, slot.ingredient(), count)) { valid = false; break; }
                    }
                    if (!valid) continue;
                    for (var slot : battery.getItemInputs()) {
                        int count = positive(Math.multiplyExact((long) slot.count(), chemicalCycles));
                        if (slot.ingredient().test(new ItemStack(ModItems.BATTERY_LITHIUM.get()))
                                || !ingredient(mapper, groups, inputs, slot.ingredient(), count)) { valid = false; break; }
                    }
                    if (!valid) continue;
                    for (var fluid : battery.getFluidInputs()) {
                        var part = new HashMap<NormalizedSimpleStack, Integer>();
                        HbmMachineRecipeMapper.addFluid(part, fluid.fluidId(), positive(Math.multiplyExact((long) fluid.amount(), chemicalCycles)));
                        merge(inputs, part);
                    }
                    int outputCount = positive(Math.multiplyExact((long) output.getCount(), assemblyCycles));
                    if (!inputs.isEmpty()) mapper.addConversion(outputCount, NSSItem.createItem(output), inputs);
                }
            } catch (ArithmeticException malformedBatch) { /* Never turn overflow into an economic shortcut. */ }
        }
    }
    private static int gcd(int a, int b) { while (b != 0) { int remainder = a % b; a = b; b = remainder; } return a; }
}
//?}
