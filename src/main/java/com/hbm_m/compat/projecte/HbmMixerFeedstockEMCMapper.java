//? if forge {
package com.hbm_m.compat.projecte;

import com.electronwill.nightconfig.core.file.CommentedFileConfig;
import com.hbm_m.config.ModClothConfig;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.recipe.MixerRecipes;
import java.util.HashMap;
import java.util.HashSet;
import moze_intel.projecte.api.mapper.EMCMapper;
import moze_intel.projecte.api.mapper.IEMCMapper;
import moze_intel.projecte.api.mapper.collector.IMappingCollector;
import moze_intel.projecte.api.nss.NSSFake;
import moze_intel.projecte.api.nss.NSSFluid;
import moze_intel.projecte.api.nss.NSSItem;
import moze_intel.projecte.api.nss.NormalizedSimpleStack;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.ReloadableServerResources;
import net.minecraft.server.packs.resources.ResourceManager;

/** Actual restored biological feedstock rows, not arbitrary future Mixer chemistry. */
@EMCMapper(requiredMods={"hbm_m","projecte"})
public final class HbmMixerFeedstockEMCMapper implements IEMCMapper<NormalizedSimpleStack,Long> {
    @Override public String getName(){return "HBMModernizedMixerFeedstocks";}
    @Override public String getDescription(){return "Real egg/radiosolvent, raw-fish and sunflower Mixer invoices; no finished-fluid anchors.";}
    @Override public boolean isAvailable(){return true;}
    @Override public void addMappings(IMappingCollector<NormalizedSimpleStack,Long> collector,CommentedFileConfig config,
            ReloadableServerResources resources,RegistryAccess registries,ResourceManager manager){mapActual(collector);}
    static void mapActual(IMappingCollector<NormalizedSimpleStack,Long> collector){
        if(ModClothConfig.get().projectEPolicy==ModClothConfig.ProjectEPolicy.OFF)return;
        for(var row:MixerRecipes.getAll()){
            boolean egg=row.output()==ModFluids.EGG.getSource();
            if(!egg&&row.output()!=ModFluids.FISHOIL.getSource()&&row.output()!=ModFluids.SUNFLOWEROIL.getSource())continue;
            if(row.solidInput()==null||row.solidCount()!=1||row.duration()!=50||row.energyPerTick()!=50)continue;
            if(egg?(row.inputA()!=ModFluids.RADIOSOLVENT.getSource()||row.amountA()!=500||row.amountB()!=0||row.outputAmount()!=1000)
                    :(row.amountA()!=0||row.amountB()!=0||row.outputAmount()!=100))continue;
            var choices=row.solidInput().getItems();if(choices.length==0||choices.length>256)continue;
            var alternatives=new HashSet<NormalizedSimpleStack>();boolean valid=true;
            for(var stack:choices){if(stack.isEmpty()||stack.hasTag()||stack.getMaxDamage()!=0){valid=false;break;}alternatives.add(NSSItem.createItem(stack.copyWithCount(1)));}
            if(!valid)continue;
            var group=NSSFake.create("hbm_mixer_feedstock_"+BuiltInRegistries.FLUID.getKey(row.output()).getPath());
            for(var candidate:alternatives){var source=new HashMap<NormalizedSimpleStack,Integer>();source.put(candidate,1);collector.addConversion(1,group,source);}
            var bill=new HashMap<NormalizedSimpleStack,Integer>();bill.put(group,row.solidCount());
            if(row.amountA()>0)bill.merge(NSSFluid.createFluid(row.inputA()),row.amountA(),Math::addExact);
            if(row.amountB()>0)bill.merge(NSSFluid.createFluid(row.inputB()),row.amountB(),Math::addExact);
            collector.addConversion(row.outputAmount(),NSSFluid.createFluid(row.output()),bill);
        }
    }
}
//?}
