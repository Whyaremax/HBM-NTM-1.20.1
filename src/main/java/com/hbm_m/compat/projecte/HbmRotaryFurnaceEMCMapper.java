//? if forge {
package com.hbm_m.compat.projecte;

import com.electronwill.nightconfig.core.file.CommentedFileConfig;
import com.hbm_m.config.ModClothConfig;
import com.hbm_m.inventory.material.MaterialType;
import com.hbm_m.item.material.ItemCastMold;
import com.hbm_m.lib.RefStrings;
import com.hbm_m.recipe.MoldCastingRecipes;
import com.hbm_m.recipe.RotaryFurnaceRecipes;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluids;

/** Composes real rotary feed/solvent bills with existing reusable foundry molds; no molten or finished-item anchors. */
@EMCMapper(requiredMods={"hbm_m","projecte"})
public final class HbmRotaryFurnaceEMCMapper implements IEMCMapper<NormalizedSimpleStack,Long> {
    static final int MAX_ALTERNATIVES=64,MAX_COMBINATIONS=128,MAX_ROWS=256;
    private static final Set<MaterialType> MATERIALS=Set.of(MaterialType.STEEL,MaterialType.DESH,MaterialType.GUNMETAL,
            MaterialType.WEAPON_STEEL,MaterialType.SATURNITE,MaterialType.ALUMINIUM);
    private static final EnumSet<ItemCastMold.MoldType> NORMAL_MOLDS=EnumSet.of(ItemCastMold.MoldType.PLATE,ItemCastMold.MoldType.PLATES,
            ItemCastMold.MoldType.PLATE_CAST,ItemCastMold.MoldType.PLATES_CAST,ItemCastMold.MoldType.INGOT,ItemCastMold.MoldType.INGOTS,
            ItemCastMold.MoldType.NUGGET,ItemCastMold.MoldType.BLOCK,ItemCastMold.MoldType.WIRE,ItemCastMold.MoldType.WIRE_DENSE,
            ItemCastMold.MoldType.WIRES_DENSE,ItemCastMold.MoldType.SHELL,ItemCastMold.MoldType.PIPE,ItemCastMold.MoldType.BILLET);
    @Override public String getName(){return "HBMModernizedRotaryCasting";}
    @Override public String getDescription(){return "Actual rotary solids and auxiliary fluid composed into exact molten-material casting batches.";}
    // ProjectE persists this value as the enabledMappers default. Policy is a
    // reload-time conversion filter, not dependency availability: returning
    // false in BALANCED permanently disabled a later PERMISSIVE session.
    // requiredMods above already ensures this mapper is only discovered when
    // both integrations exist. Explicit ProjectE mapper opt-outs remain valid.
    @Override public boolean isAvailable(){return true;}
    @Override public void addMappings(IMappingCollector<NormalizedSimpleStack,Long> mapper,CommentedFileConfig config,
            ReloadableServerResources resources,RegistryAccess registries,ResourceManager manager){
        mapActualRecipes(mapper);
    }
    static void mapActualRecipes(IMappingCollector<NormalizedSimpleStack,Long> mapper){mapRecipeTable(mapper,RotaryFurnaceRecipes.all());}
    private static boolean outputAllowed(ItemStack output){
        return !output.isEmpty()&&!output.hasTag()&&output.getCount()<=output.getMaxStackSize()
                &&RefStrings.MODID.equals(BuiltInRegistries.ITEM.getKey(output.getItem()).getNamespace())&&!HbmMachineRecipeMapper.isExcluded(output);
    }
    private static boolean inputAllowed(ItemStack input,int count){
        return !input.isEmpty()&&!input.hasTag()&&input.getMaxDamage()==0&&count>0&&count<=input.getMaxStackSize()
                &&!HbmMachineRecipeMapper.isExcluded(input);
    }
    /** Table parameter is used by regression tests without mutating live recipes or tags. */
    static void mapRecipeTable(IMappingCollector<NormalizedSimpleStack,Long> mapper,List<RotaryFurnaceRecipes.Entry> rows){
        if(ModClothConfig.get().projectEPolicy!=ModClothConfig.ProjectEPolicy.PERMISSIVE||rows.size()>MAX_ROWS)return;
        var molds=EnumSet.noneOf(ItemCastMold.MoldType.class);
        for(var item:BuiltInRegistries.ITEM)if(item instanceof ItemCastMold mold&&NORMAL_MOLDS.contains(mold.getMoldType()))molds.add(mold.getMoldType());
        var emitted=new HashSet<Conversion>();
        for(var row:rows){
            if(row==null||!MATERIALS.contains(row.output())||row.ingredients().isEmpty()&&row.fluid()==null)continue;
            if(row.fluid()!=null){var fluidId=BuiltInRegistries.FLUID.getKey(row.fluid());
                if(row.fluid()==Fluids.EMPTY||fluidId==null||!BuiltInRegistries.FLUID.containsKey(fluidId)
                        ||fluidId.equals(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(RefStrings.MODID,"none")))continue;}
            var alternatives=new ArrayList<List<ItemStack>>();long combinations=1;boolean valid=true;
            for(var required:row.ingredients()){
                var candidates=new ArrayList<ItemStack>();var seen=new HashSet<NormalizedSimpleStack>();
                // Do not truncate a large tag to an arbitrary expensive subset.
                // The entire unsupported row is left unmapped instead.
                for(var candidate:required.ingredient().getItems())if(inputAllowed(candidate,required.count())){
                    var plain=candidate.copyWithCount(required.count());
                    if(seen.add(NSSItem.createItem(plain.copyWithCount(1))))candidates.add(plain);
                    if(candidates.size()>MAX_ALTERNATIVES){valid=false;break;}
                }
                if(!valid||candidates.isEmpty()){valid=false;break;}
                candidates.sort(java.util.Comparator.comparing(stack->BuiltInRegistries.ITEM.getKey(stack.getItem()).toString()));
                alternatives.add(List.copyOf(candidates));combinations*=candidates.size();
                if(combinations>MAX_COMBINATIONS){valid=false;break;}
            }
            if(valid)enumerate(mapper,rows,row,molds,alternatives,0,new ItemStack[]{ItemStack.EMPTY,ItemStack.EMPTY,ItemStack.EMPTY},emitted);
        }
    }
    private static void enumerate(IMappingCollector<NormalizedSimpleStack,Long> mapper,List<RotaryFurnaceRecipes.Entry> rows,
            RotaryFurnaceRecipes.Entry row,Set<ItemCastMold.MoldType> molds,List<List<ItemStack>> alternatives,int index,ItemStack[] inputs,Set<Conversion> emitted){
        if(index<alternatives.size()){
            for(var candidate:alternatives.get(index)){inputs[index]=candidate;enumerate(mapper,rows,row,molds,alternatives,index+1,inputs,emitted);}return;
        }
        RotaryFurnaceRecipes.Entry first=null;for(var candidate:rows)if(candidate!=null&&candidate.match(inputs)!=null){first=candidate;break;}
        if(first!=row)return; // Exactly the machine's ordered item lookup, not an assumed tag equivalence.
        for(var mold:molds){
            int cost=MoldCastingRecipes.getCost(mold);if(cost<=0)continue;var output=MoldCastingRecipes.getOutput(mold,row.output());if(!outputAllowed(output))continue;
            try{
                int divisor=gcd(cost,row.amountMb()),cycles=cost/divisor;
                int produced=positive(Math.multiplyExact((long)output.getCount(),row.amountMb()/divisor));
                var bill=new HashMap<NormalizedSimpleStack,Integer>();
                for(int i=0;i<row.ingredients().size();i++){
                    var source=NSSItem.createItem(inputs[i].copyWithCount(1));
                    bill.merge(source,positive(Math.multiplyExact((long)row.ingredients().get(i).count(),cycles)),Math::addExact);
                }
                if(row.fluid()!=null)bill.merge(NSSFluid.createFluid(row.fluid()),positive(Math.multiplyExact((long)row.fluidAmount(),cycles)),Math::addExact);
                // Heat fuel and shared steam are utility costs, like furnace
                // fuel in vanilla ProjectE, not extra one-coal-per-alloy inputs.
                // Coal that IS an original recipe reagent remains in the bill.
                var target=NSSItem.createItem(output.copyWithCount(1));var conversion=new Conversion(produced,target,Map.copyOf(bill));
                if(!bill.isEmpty()&&emitted.add(conversion))mapper.addConversion(produced,target,bill);
            }catch(ArithmeticException unsupportedBatch){/* Overflow never becomes a discounted conversion. */}
        }
    }
    private record Conversion(int produced,NormalizedSimpleStack target,Map<NormalizedSimpleStack,Integer> inputs){}
    private static int positive(long value){if(value<=0||value>Integer.MAX_VALUE)throw new ArithmeticException("Unrepresentable rotary/casting batch");return (int)value;}
    private static int gcd(int a,int b){while(b!=0){int rest=a%b;a=b;b=rest;}return a;}
}
//?}
