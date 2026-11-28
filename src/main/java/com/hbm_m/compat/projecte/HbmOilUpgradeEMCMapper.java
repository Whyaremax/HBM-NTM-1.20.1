//? if forge {
package com.hbm_m.compat.projecte;

import com.electronwill.nightconfig.core.file.CommentedFileConfig;
import com.hbm_m.config.ModClothConfig;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.recipe.HydrotreatingRecipes;
import com.hbm_m.recipe.MixerRecipes;
import com.hbm_m.recipe.VacuumDistillRecipes;
import java.util.HashMap;
import java.util.LinkedHashSet;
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
import net.minecraft.world.level.material.Fluids;

/** Real pressurized-oil invoices, shared coproduct pools and the three restored source Mixer rows. */
@EMCMapper(requiredMods={"hbm_m","projecte"})
public final class HbmOilUpgradeEMCMapper implements IEMCMapper<NormalizedSimpleStack,Long> {
    @Override public String getName(){return "HBMModernizedOilUpgrading";}
    @Override public String getDescription(){return "Actual Vacuum/Hydrotreater coproduct pools and original diesel/lye Mixer invoices; no fluid anchors or invented pressure aliases.";}
    @Override public boolean isAvailable(){return true;}
    @Override public void addMappings(IMappingCollector<NormalizedSimpleStack,Long> collector,CommentedFileConfig config,
            ReloadableServerResources resources,RegistryAccess registries,ResourceManager manager){mapActual(collector);}

    static void mapActual(IMappingCollector<NormalizedSimpleStack,Long> collector){
        if(ModClothConfig.get().projectEPolicy==ModClothConfig.ProjectEPolicy.OFF)return;
        // Compression consumes power, not additional material. NSSFluid describes
        // material identity only; native P2/P1 remains a real machine prerequisite,
        // never an independently transmutable pressure-bearing Forge fluid.
        for(var row:VacuumDistillRecipes.all()){
            var bill=new HashMap<NormalizedSimpleStack,Integer>();
            bill.put(NSSFluid.createFluid(row.input()),VacuumDistillRecipes.INPUT_AMOUNT);
            int units=0;var outputs=new LinkedHashSet<NormalizedSimpleStack>();
            for(var product:row.outputs()){units=Math.addExact(units,product.amount());outputs.add(NSSFluid.createFluid(product.fluid()));}
            for(var output:outputs)collector.addConversion(units,output,new HashMap<>(bill));
        }
        for(var row:HydrotreatingRecipes.all()){
            var bill=new HashMap<NormalizedSimpleStack,Integer>();
            bill.merge(NSSFluid.createFluid(row.input()),HydrotreatingRecipes.INPUT_AMOUNT,Math::addExact);
            bill.merge(NSSFluid.createFluid(ModFluids.HYDROGEN.getSource()),row.hydrogenAmount(),Math::addExact);
            int units=Math.addExact(row.firstAmount(),row.secondAmount());
            for(var output:new LinkedHashSet<>(java.util.List.of(NSSFluid.createFluid(row.first()),NSSFluid.createFluid(row.second()))))
                collector.addConversion(units,output,new HashMap<>(bill));
            // The converter remains installed; do not consume or price it per batch.
        }
        for(var row:MixerRecipes.getAll()){
            boolean diesel=row.output()==ModFluids.DIESEL_REFORM.getSource()&&row.inputA()==ModFluids.DIESEL.getSource();
            boolean cracked=row.output()==ModFluids.DIESEL_CRACK_REFORM.getSource()&&row.inputA()==ModFluids.DIESEL_CRACK.getSource();
            if((diesel||cracked)&&row.inputB()==ModFluids.REFORMATE.getSource()&&row.amountA()==900&&row.amountB()==100
                    &&row.solidInput()==null&&row.outputAmount()==1000&&row.duration()==50&&row.energyPerTick()==50){
                var bill=new HashMap<NormalizedSimpleStack,Integer>();
                bill.merge(NSSFluid.createFluid(row.inputA()),row.amountA(),Math::addExact);
                bill.merge(NSSFluid.createFluid(row.inputB()),row.amountB(),Math::addExact);
                collector.addConversion(row.outputAmount(),NSSFluid.createFluid(row.output()),bill);
            }else if(row.output()==ModFluids.LYE.getSource()&&row.inputA()==Fluids.WATER&&row.amountA()==100&&row.amountB()==0
                    &&row.solidInput()!=null&&row.solidCount()==1&&row.outputAmount()==100&&row.duration()==100&&row.energyPerTick()==50){
                var alternatives=new LinkedHashSet<NormalizedSimpleStack>();boolean valid=true;
                var choices=row.solidInput().getItems();if(choices.length==0||choices.length>256)continue;
                for(var choice:choices){
                    if(choice.isEmpty()||choice.hasTag()||choice.getMaxDamage()!=0||HbmMachineRecipeMapper.isExcluded(choice)){valid=false;break;}
                    alternatives.add(NSSItem.createItem(choice.copyWithCount(1)));
                }
                if(!valid)continue;
                var group=NSSFake.create("hbm_mixer_original_lye_wood_ash");
                for(var material:alternatives)collector.addConversion(1,group,new HashMap<>(java.util.Map.of(material,1)));
                var bill=new HashMap<NormalizedSimpleStack,Integer>();bill.put(group,1);bill.put(NSSFluid.createFluid(Fluids.WATER),100);
                collector.addConversion(100,NSSFluid.createFluid(row.output()),bill);
            }
        }
    }
}
//?}
