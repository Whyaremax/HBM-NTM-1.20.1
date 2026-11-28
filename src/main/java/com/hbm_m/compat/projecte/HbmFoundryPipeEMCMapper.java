//? if forge {
package com.hbm_m.compat.projecte;

import com.electronwill.nightconfig.core.file.CommentedFileConfig;
import com.hbm_m.config.ModClothConfig;
import com.hbm_m.item.material.ItemCastMold;
import com.hbm_m.lib.RefStrings;
import com.hbm_m.recipe.CrucibleSmeltingRecipes;
import com.hbm_m.recipe.MoldCastingRecipes;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Set;
import moze_intel.projecte.api.mapper.EMCMapper;
import moze_intel.projecte.api.mapper.IEMCMapper;
import moze_intel.projecte.api.mapper.collector.IMappingCollector;
import moze_intel.projecte.api.nss.NSSItem;
import moze_intel.projecte.api.nss.NormalizedSimpleStack;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.ReloadableServerResources;
import net.minecraft.server.packs.resources.ResourceManager;

/** Composes real melting and reusable-mold structural casting without pricing molten fluids. */
@EMCMapper(requiredMods = {"hbm_m", "projecte"})
public final class HbmFoundryPipeEMCMapper implements IEMCMapper<NormalizedSimpleStack, Long> {
    @Override public String getName() { return "HBMModernizedFoundryPipes"; }
    @Override public String getDescription() { return "Actual HBM crucible-to-pipe, dense-wire and cast-plate conversions, conserving molten material."; }
    @Override public boolean isAvailable() {
        return true;
    }

    @Override public void addMappings(IMappingCollector<NormalizedSimpleStack, Long> mapper,
            CommentedFileConfig config, ReloadableServerResources resources, RegistryAccess registries, ResourceManager manager) {
        if (ModClothConfig.get().projectEPolicy == ModClothConfig.ProjectEPolicy.OFF) return;
        for (var mold : new ItemCastMold.MoldType[]{ItemCastMold.MoldType.PIPE, ItemCastMold.MoldType.WIRE_DENSE,
                ItemCastMold.MoldType.PLATE_CAST, ItemCastMold.MoldType.PLATES_CAST})
            mapMold(mapper, mold);
    }
    static void mapMold(IMappingCollector<NormalizedSimpleStack, Long> mapper, ItemCastMold.MoldType mold) {
        if (mold != ItemCastMold.MoldType.PIPE && mold != ItemCastMold.MoldType.WIRE_DENSE
                && mold != ItemCastMold.MoldType.PLATE_CAST && mold != ItemCastMold.MoldType.PLATES_CAST) return;
        var policy = ModClothConfig.get().projectEPolicy;
        if (policy == ModClothConfig.ProjectEPolicy.OFF
                || mold != ItemCastMold.MoldType.PIPE && policy != ModClothConfig.ProjectEPolicy.PERMISSIVE) return;
        int cost = MoldCastingRecipes.getCost(mold);
        if (cost <= 0) return;
        Set<NormalizedSimpleStack> visited = new HashSet<>();
        for (var entry : CrucibleSmeltingRecipes.getRecipes()) {
            for (var candidate : entry.input().getItems()) {
                if (candidate.isEmpty() || candidate.hasTag()) continue;
                var input = candidate.copyWithCount(1);
                var source = NSSItem.createItem(input);
                if (!visited.add(source)) continue;
                // Resolve through the same first-match rule as the crucible,
                // rather than assuming overlapping material tags are equivalent.
                var actual = CrucibleSmeltingRecipes.resolve(input);
                if (actual == null) continue;
                var output = MoldCastingRecipes.getOutput(mold, actual.output());
                if (output.isEmpty() || output.hasTag() || HbmMachineRecipeMapper.isExcluded(output)
                        || !RefStrings.MODID.equals(BuiltInRegistries.ITEM.getKey(output.getItem()).getNamespace())) continue;
                // Exact integer batch: inputCount * moltenAmount = casts * moldCost.
                // No rounding, fluid anchor, reusable-mold charge, or assumed reverse recipe.
                long scaledCost = (long) cost * actual.amountDenominator();
                long divisor = gcd(scaledCost, actual.amountNumerator());
                long count = scaledCost / divisor;
                if (count <= 0 || count > Integer.MAX_VALUE) continue;
                int inputCount = (int) count;
                long outputCount = (long) output.getCount() * (actual.amountNumerator() / divisor);
                if (outputCount <= 0 || outputCount > Integer.MAX_VALUE) continue;
                var inputs = new HashMap<NormalizedSimpleStack, Integer>();
                inputs.put(source, inputCount);
                mapper.addConversion((int) outputCount, NSSItem.createItem(output), inputs);
            }
        }
    }

    private static long gcd(long a, long b) {
        while (b != 0) { long remainder = a % b; a = b; b = remainder; }
        return a;
    }
}
//?}
