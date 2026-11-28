//? if forge {
package com.hbm_m.compat.projecte;

import com.electronwill.nightconfig.core.file.CommentedFileConfig;
import com.hbm_m.config.ModClothConfig;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.lib.RefStrings;
import com.hbm_m.recipe.CyclotronRecipes;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import moze_intel.projecte.api.mapper.EMCMapper;
import moze_intel.projecte.api.mapper.IEMCMapper;
import moze_intel.projecte.api.mapper.collector.IMappingCollector;
import moze_intel.projecte.api.mapper.recipe.INSSFakeGroupManager;
import moze_intel.projecte.api.nss.NSSFake;
import moze_intel.projecte.api.nss.NSSFluid;
import moze_intel.projecte.api.nss.NSSItem;
import moze_intel.projecte.api.nss.NormalizedSimpleStack;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.ReloadableServerResources;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.Tuple;

/** Derives the nuclear source values superseded by real isotope breeding. */
@EMCMapper(requiredMods = {"hbm_m", "projecte"})
public final class HbmCyclotronEMCMapper implements IEMCMapper<NormalizedSimpleStack, Long> {
    @Override public String getName() { return "HBMModernizedCyclotronRecipes"; }
    @Override public String getDescription() { return "Actual HBM Cyclotron item conversions, accounting for their antimatter coproduct."; }
    @Override public boolean isAvailable() {
        return true;
    }
    @Override public void addMappings(IMappingCollector<NormalizedSimpleStack, Long> mapper,
            CommentedFileConfig config, ReloadableServerResources resources, RegistryAccess registries, ResourceManager manager) {
        if (ModClothConfig.get().projectEPolicy != ModClothConfig.ProjectEPolicy.PERMISSIVE) return;
        Map<Set<NormalizedSimpleStack>, NormalizedSimpleStack> groups = new HashMap<>();
        INSSFakeGroupManager fakeGroups = alternatives -> {
            var key = Set.copyOf(alternatives);
            var existing = groups.get(key);
            if (existing != null) return new Tuple<>(existing, false);
            var created = NSSFake.create("hbm_cyclotron_input_" + groups.size());
            groups.put(key, created);
            return new Tuple<>(created, true);
        };
        for (var recipe : CyclotronRecipes.getJeiRecipes()) {
            if (recipe.target().isEmpty() || recipe.input().isEmpty()
                    || recipe.target().getItems().length == 0 || recipe.input().getItems().length == 0) continue;
            var output = recipe.output();
            // This slice replaces only the old neptunium/plutonium anchors.
            // Do not silently rebalance every legacy alchemy chain or replace
            // unrelated vanilla/third-party material values.
            if (!output.is(ModItems.getPowder(ModIngots.NEPTUNIUM).get())
                    && !output.is(ModItems.getPowder(ModIngots.PLUTONIUM).get())) continue;
            if (output.isEmpty() || output.hasTag() || HbmMachineRecipeMapper.isExcluded(output)
                    || !RefStrings.MODID.equals(BuiltInRegistries.ITEM.getKey(output.getItem()).getNamespace())) continue;
            Map<NormalizedSimpleStack, Integer> inputs = new HashMap<>();
            if (!HbmMachineRecipeMapper.addItemIngredients(mapper, fakeGroups, inputs, List.of(recipe.target(), recipe.input()))
                    || inputs.isEmpty()) continue;
            // ProjectE's public collector supports signed counts (the vanilla
            // mapper uses -1 for reusable crafting remainders). Reserve the
            // exact existing EMC of the simultaneous antimatter output before
            // valuing the item; do not manufacture a second fluid conversion
            // or count the same input value twice.
            if (recipe.amatProduced() > 0)
                inputs.merge(NSSFluid.createFluid(ModFluids.AMAT.getSource()), -recipe.amatProduced(), Integer::sum);
            mapper.addConversion(output.getCount(), NSSItem.createItem(output), inputs);
        }
    }
}
//?}
