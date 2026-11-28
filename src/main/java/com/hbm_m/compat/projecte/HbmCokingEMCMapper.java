//? if forge {
package com.hbm_m.compat.projecte;

import com.electronwill.nightconfig.core.file.CommentedFileConfig;
import com.hbm_m.config.ModClothConfig;
import com.hbm_m.recipe.CokerRecipes;
import java.util.HashMap;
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

/** Exact finite coking invoices. No duplicated solid/fluid credit or vanilla repricing. */
@EMCMapper(requiredMods={"hbm_m","projecte"})
public final class HbmCokingEMCMapper implements IEMCMapper<NormalizedSimpleStack,Long> {
    @Override public String getName(){return "HBMModernizedCoking";}
    @Override public String getDescription(){return "Actual heat-bound Coker products with shared coproduct value; vanilla solids reserved, never repriced.";}
    @Override public boolean isAvailable(){return true;}
    @Override public void addMappings(IMappingCollector<NormalizedSimpleStack,Long> collector,CommentedFileConfig config,
            ReloadableServerResources resources,RegistryAccess registries,ResourceManager manager){mapActual(collector);}
    static void mapActual(IMappingCollector<NormalizedSimpleStack,Long> collector){
        if(ModClothConfig.get().projectEPolicy==ModClothConfig.ProjectEPolicy.OFF)return;
        for(var row:CokerRecipes.all()){
            if(!"hbm_m".equals(BuiltInRegistries.FLUID.getKey(row.input()).getNamespace()))continue;
            var solid=row.output();if(solid.isEmpty()||solid.hasTag()||solid.getMaxDamage()!=0||HbmMachineRecipeMapper.isExcluded(solid))continue;
            if(row.byproduct()!=null&&!"hbm_m".equals(BuiltInRegistries.FLUID.getKey(row.byproduct()).getNamespace()))continue;
            var bill=new HashMap<NormalizedSimpleStack,Integer>();bill.put(NSSFluid.createFluid(row.input()),row.inputAmount());
            var item=NSSItem.createItem(solid.copyWithCount(1));
            boolean reserve=!"hbm_m".equals(BuiltInRegistries.ITEM.getKey(solid.getItem()).getNamespace())
                    ||solid.is(com.hbm_m.item.ModItems.SULFUR.get())
                    ||solid.is(com.hbm_m.item.ModItems.getPowders(com.hbm_m.item.tags_and_tiers.ModPowders.LIMESTONE).get());
            if(reserve){
                // Genuine WOODOIL charcoal and REDMUD iron already have vanilla
                // value. The same applies to refinery sulfur and the powder
                // already priced by crushing mined limestone. Reserve the solid
                // before pricing fluid; do not grant it a second full invoice.
                if(row.byproduct()==null)continue;
                bill.merge(item,-solid.getCount(),Math::addExact);
                collector.addConversion(row.byproductAmount(),NSSFluid.createFluid(row.byproduct()),bill);
            }else{
                int units=Math.addExact(solid.getCount(),row.byproductAmount());
                collector.addConversion(units,item,new HashMap<>(bill));
                if(row.byproduct()!=null)collector.addConversion(units,NSSFluid.createFluid(row.byproduct()),new HashMap<>(bill));
            }
        }
    }
}
//?}
