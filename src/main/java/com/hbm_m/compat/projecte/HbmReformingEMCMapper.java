//? if forge {
package com.hbm_m.compat.projecte;

import com.electronwill.nightconfig.core.file.CommentedFileConfig;
import com.hbm_m.config.ModClothConfig;
import com.hbm_m.recipe.ReformingRecipes;
import java.util.HashMap;
import java.util.LinkedHashSet;
import moze_intel.projecte.api.mapper.EMCMapper;
import moze_intel.projecte.api.mapper.IEMCMapper;
import moze_intel.projecte.api.mapper.collector.IMappingCollector;
import moze_intel.projecte.api.nss.NSSFluid;
import moze_intel.projecte.api.nss.NormalizedSimpleStack;
import net.minecraft.core.RegistryAccess;
import net.minecraft.server.ReloadableServerResources;
import net.minecraft.server.packs.resources.ResourceManager;

/** All three fractions share one real feed invoice; the installed catalyst is reusable. */
@EMCMapper(requiredMods={"hbm_m","projecte"})
public final class HbmReformingEMCMapper implements IEMCMapper<NormalizedSimpleStack,Long> {
    @Override public String getName(){return "HBMModernizedCatalyticReforming";}
    @Override public String getDescription(){return "Nine actual catalytic reforming rows, all three coproducts in one conserved feed-value pool; no finished-fluid anchors.";}
    @Override public boolean isAvailable(){return true;}
    @Override public void addMappings(IMappingCollector<NormalizedSimpleStack,Long> collector,CommentedFileConfig config,
            ReloadableServerResources resources,RegistryAccess registries,ResourceManager manager){mapActual(collector);}
    static void mapActual(IMappingCollector<NormalizedSimpleStack,Long> collector){
        if(ModClothConfig.get().projectEPolicy==ModClothConfig.ProjectEPolicy.OFF)return;
        for(var row:ReformingRecipes.all()){
            var bill=new HashMap<NormalizedSimpleStack,Integer>();
            bill.put(NSSFluid.createFluid(row.input()),ReformingRecipes.INPUT_AMOUNT);
            int total=Math.addExact(Math.addExact(row.firstAmount(),row.secondAmount()),row.thirdAmount());
            var targets=new LinkedHashSet<NormalizedSimpleStack>();
            targets.add(NSSFluid.createFluid(row.first()));targets.add(NSSFluid.createFluid(row.second()));targets.add(NSSFluid.createFluid(row.third()));
            for(var target:targets)collector.addConversion(total,target,new HashMap<>(bill));
        }
    }
}
//?}
