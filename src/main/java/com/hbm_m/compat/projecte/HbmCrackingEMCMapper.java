//? if forge {
package com.hbm_m.compat.projecte;

import com.electronwill.nightconfig.core.file.CommentedFileConfig;
import com.hbm_m.config.ModClothConfig;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.recipe.CrackingRecipes;
import java.util.HashMap;
import moze_intel.projecte.api.mapper.EMCMapper;
import moze_intel.projecte.api.mapper.IEMCMapper;
import moze_intel.projecte.api.mapper.collector.IMappingCollector;
import moze_intel.projecte.api.nss.NSSFluid;
import moze_intel.projecte.api.nss.NormalizedSimpleStack;
import net.minecraft.core.RegistryAccess;
import net.minecraft.server.ReloadableServerResources;
import net.minecraft.server.packs.resources.ResourceManager;

/** One actual input-value pool for both oil fractions AND the spent-steam coproduct. */
@EMCMapper(requiredMods={"hbm_m","projecte"})
public final class HbmCrackingEMCMapper implements IEMCMapper<NormalizedSimpleStack,Long> {
    @Override public String getName(){return "HBMModernizedCatalyticCracking";}
    @Override public String getDescription(){return "Actual source catalytic cracking with both paid inputs and all coproducts in one conserved value pool; no anchors.";}
    @Override public boolean isAvailable(){return true;}
    @Override public void addMappings(IMappingCollector<NormalizedSimpleStack,Long> collector,CommentedFileConfig config,
            ReloadableServerResources resources,RegistryAccess registries,ResourceManager manager){mapActual(collector);}
    static void mapActual(IMappingCollector<NormalizedSimpleStack,Long> collector){
        if(ModClothConfig.get().projectEPolicy==ModClothConfig.ProjectEPolicy.OFF)return;
        for(var row:CrackingRecipes.all()){
            var bill=new HashMap<NormalizedSimpleStack,Integer>();
            bill.merge(NSSFluid.createFluid(row.input()),CrackingRecipes.INPUT_AMOUNT,Math::addExact);
            bill.merge(NSSFluid.createFluid(ModFluids.STEAM.getSource()),CrackingRecipes.STEAM_AMOUNT,Math::addExact);
            int total=Math.addExact(Math.addExact(row.leftAmount(),row.rightAmount()),CrackingRecipes.SPENT_AMOUNT);
            var targets=new java.util.LinkedHashSet<NormalizedSimpleStack>();
            targets.add(NSSFluid.createFluid(row.left()));
            if(row.rightAmount()>0)targets.add(NSSFluid.createFluid(row.right()));
            targets.add(NSSFluid.createFluid(ModFluids.SPENTSTEAM.getSource()));
            for(var target:targets)collector.addConversion(total,target,new HashMap<>(bill));
        }
    }
}
//?}
