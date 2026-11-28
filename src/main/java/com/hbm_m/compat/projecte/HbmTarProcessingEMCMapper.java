//? if forge {
package com.hbm_m.compat.projecte;

import com.electronwill.nightconfig.core.file.CommentedFileConfig;
import com.hbm_m.config.ModClothConfig;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.item.ModItems;
import com.hbm_m.recipe.MixerRecipes;
import com.hbm_m.recipe.PyroOvenRecipes;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import moze_intel.projecte.api.mapper.EMCMapper;
import moze_intel.projecte.api.mapper.IEMCMapper;
import moze_intel.projecte.api.mapper.collector.IMappingCollector;
import moze_intel.projecte.api.nss.NSSFake;
import moze_intel.projecte.api.nss.NSSFluid;
import moze_intel.projecte.api.nss.NSSItem;
import moze_intel.projecte.api.nss.NormalizedSimpleStack;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.ReloadableServerResources;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.item.crafting.Ingredient;

/** Actual tar utility routes only: one input-value pool for every simultaneous Pyro output. */
@EMCMapper(requiredMods={"hbm_m","projecte"})
public final class HbmTarProcessingEMCMapper implements IEMCMapper<NormalizedSimpleStack,Long> {
    @Override public String getName(){return "HBMModernizedTarProcessing";}
    @Override public String getDescription(){return "Actual ANY_TAR Mixer and Pyro routes with exact source input counts and a shared coproduct budget; no price anchors.";}
    @Override public boolean isAvailable(){return true;}
    @Override public void addMappings(IMappingCollector<NormalizedSimpleStack,Long> collector,CommentedFileConfig config,
            ReloadableServerResources resources,RegistryAccess registries,ResourceManager manager){mapActual(collector);}
    static void mapActual(IMappingCollector<NormalizedSimpleStack,Long> collector){
        if(ModClothConfig.get().projectEPolicy==ModClothConfig.ProjectEPolicy.OFF)return;
        for(var row:MixerRecipes.getAll()){
            if(row.output()!=ModFluids.BITUMEN.getSource()||row.solidInput()==null||row.amountA()!=0||row.amountB()!=0)continue;
            var group=group(collector,row.solidInput(),"mixer_tar");if(group==null)continue;
            collector.addConversion(row.outputAmount(),NSSFluid.createFluid(row.output()),new HashMap<>(Map.of(group,row.solidCount())));
        }
        var row=PyroOvenRecipes.get(ResourceLocation.fromNamespaceAndPath("hbm_m","pyrooven/tar_soot"));
        if(row==null||row.input()==null||row.fluidInput()!=null||row.output().isEmpty()||row.output().hasTag()
                ||!row.output().is(ModItems.SOOT_POWDER.get()))return;
        // No fixed vanilla solids or excluded coproducts are silently assigned
        // part of this pool. Other Pyro recipes require their own contracts.
        int units=row.output().getCount();
        for(var gas:row.fluidOutputs()){
            if(!"hbm_m".equals(BuiltInRegistries.FLUID.getKey(gas.fluid()).getNamespace()))return;
            units=Math.addExact(units,gas.amount());
        }
        var group=group(collector,row.input(),"pyro_tar");if(group==null)return;
        var bill=new HashMap<NormalizedSimpleStack,Integer>();bill.put(group,row.inputCount());
        collector.addConversion(units,NSSItem.createItem(row.output().copyWithCount(1)),new HashMap<>(bill));
        for(var gas:row.fluidOutputs())collector.addConversion(units,NSSFluid.createFluid(gas.fluid()),new HashMap<>(bill));
    }
    private static NormalizedSimpleStack group(IMappingCollector<NormalizedSimpleStack,Long> collector,Ingredient ingredient,String name){
        var candidates=ingredient.getItems();if(candidates.length==0||candidates.length>256)return null;
        var alternatives=new HashSet<NormalizedSimpleStack>();
        for(var stack:candidates){if(stack.isEmpty()||stack.hasTag()||stack.getMaxDamage()!=0)return null;alternatives.add(NSSItem.createItem(stack.copyWithCount(1)));}
        var group=NSSFake.create("hbm_tar_processing_"+name);
        for(var source:alternatives)collector.addConversion(1,group,new HashMap<>(Map.of(source,1)));
        return group;
    }
}
//?}
