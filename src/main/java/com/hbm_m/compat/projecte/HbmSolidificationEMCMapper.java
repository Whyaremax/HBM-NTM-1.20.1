//? if forge {
package com.hbm_m.compat.projecte;

import com.electronwill.nightconfig.core.file.CommentedFileConfig;
import com.hbm_m.config.ModClothConfig;
import com.hbm_m.recipe.SolidificationRecipes;
import java.util.HashMap;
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

/** Exact bound owned-material conversions, never a fluid, machine or finished-item price anchor. */
@EMCMapper(requiredMods={"hbm_m","projecte"})
public final class HbmSolidificationEMCMapper implements IEMCMapper<NormalizedSimpleStack,Long> {
    @Override public String getName(){return "HBMModernizedSolidification";}
    @Override public String getDescription(){return "Actual owned Solidifier outputs and eligible trait-driven fuels with exact finite input quantities; no vanilla price overrides or anchors.";}
    @Override public boolean isAvailable(){return true;}
    @Override public void addMappings(IMappingCollector<NormalizedSimpleStack,Long> collector,CommentedFileConfig config,
            ReloadableServerResources resources,RegistryAccess registries,ResourceManager manager){mapActual(collector);}
    static void mapActual(IMappingCollector<NormalizedSimpleStack,Long> collector){
        if(ModClothConfig.get().projectEPolicy==ModClothConfig.ProjectEPolicy.OFF)return;
        for(var row:SolidificationRecipes.all()){
            var stack=row.output();
            if(!"hbm_m".equals(BuiltInRegistries.FLUID.getKey(row.input()).getNamespace())
                    ||!"hbm_m".equals(BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace())
                    ||stack.hasTag()||stack.getMaxDamage()!=0||HbmMachineRecipeMapper.isExcluded(stack))continue;
            // A mutable HashMap is required by ProjectE's real collector, which
            // probes null keys. No independent solid/fluid coproduct pool exists.
            collector.addConversion(stack.getCount(),NSSItem.createItem(stack.copyWithCount(1)),
                    new HashMap<>(Map.of(NSSFluid.createFluid(row.input()),row.inputAmount())));
        }
    }
}
//?}
