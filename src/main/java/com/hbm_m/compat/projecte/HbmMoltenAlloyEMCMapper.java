//? if forge {
package com.hbm_m.compat.projecte;

import com.electronwill.nightconfig.core.file.CommentedFileConfig;
import com.hbm_m.config.ModClothConfig;
import com.hbm_m.inventory.material.MaterialType;
import com.hbm_m.item.material.ItemCastMold;
import com.hbm_m.lib.RefStrings;
import com.hbm_m.recipe.CrucibleSmeltingRecipes;
import com.hbm_m.recipe.MoldCastingRecipes;
import com.hbm_m.recipe.MoltenAlloyRecipe;
import com.hbm_m.recipe.MoltenAlloyRecipes;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import moze_intel.projecte.api.mapper.EMCMapper;
import moze_intel.projecte.api.mapper.IEMCMapper;
import moze_intel.projecte.api.mapper.collector.IMappingCollector;
import moze_intel.projecte.api.nss.NSSFake;
import moze_intel.projecte.api.nss.NSSItem;
import moze_intel.projecte.api.nss.NormalizedSimpleStack;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.ReloadableServerResources;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.item.ItemStack;

/** Real first-match melting, exact alloy quanta and normal casting; no molten-fluid or finished-item anchors. */
@EMCMapper(requiredMods={"hbm_m","projecte"})
public final class HbmMoltenAlloyEMCMapper implements IEMCMapper<NormalizedSimpleStack,Long> {
    private static final int MAX_ROWS=256,MAX_TAG_ITEMS=256;
    private static final Set<ItemCastMold.MoldType> MOLDS=EnumSet.of(ItemCastMold.MoldType.INGOT,ItemCastMold.MoldType.INGOTS,
            ItemCastMold.MoldType.PLATE,ItemCastMold.MoldType.PLATES,ItemCastMold.MoldType.PLATE_CAST,ItemCastMold.MoldType.PLATES_CAST,
            ItemCastMold.MoldType.NUGGET,ItemCastMold.MoldType.BLOCK,ItemCastMold.MoldType.WIRE,ItemCastMold.MoldType.WIRE_DENSE,
            ItemCastMold.MoldType.WIRES_DENSE,ItemCastMold.MoldType.SHELL,ItemCastMold.MoldType.PIPE,ItemCastMold.MoldType.BILLET);
    @Override public String getName(){return "HBMModernizedExactMoltenAlloying";}
    @Override public String getDescription(){return "Actual crucible melting, exact fractional alloying and reusable-mold casting, with no material or finished-item anchors.";}
    @Override public boolean isAvailable(){return true;}
    @Override public void addMappings(IMappingCollector<NormalizedSimpleStack,Long> collector,CommentedFileConfig config,
            ReloadableServerResources resources,RegistryAccess registries,ResourceManager manager){mapActual(collector);}
    static NormalizedSimpleStack materialToken(MaterialType material){return NSSFake.create("hbm_exact_molten_ninth_"+material.id);}
    private static boolean plain(ItemStack stack){return !stack.isEmpty()&&!stack.hasTag()&&stack.getMaxDamage()==0&&!HbmMachineRecipeMapper.isExcluded(stack);}
    private static boolean ownedOutput(ItemStack stack){return plain(stack)&&stack.getCount()<=stack.getMaxStackSize()&&RefStrings.MODID.equals(BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace());}
    static void mapActual(IMappingCollector<NormalizedSimpleStack,Long> collector){mapTable(collector,MoltenAlloyRecipes.getRecipes());}
    /** Explicit table parameter enables bounds/conservation tests without mutating live recipes. */
    static void mapTable(IMappingCollector<NormalizedSimpleStack,Long> collector,List<MoltenAlloyRecipe> rows){
        if(ModClothConfig.get().projectEPolicy!=ModClothConfig.ProjectEPolicy.PERMISSIVE||rows.isEmpty()||rows.size()>MAX_ROWS)return;
        var materials=EnumSet.noneOf(MaterialType.class);
        for(var row:rows){if(row==null)return;materials.addAll(row.inputNinths().keySet());materials.addAll(row.outputNinths().keySet());}
        // Never truncate a large tag to an arbitrary expensive subset.
        for(var entry:CrucibleSmeltingRecipes.getRecipes())if(materials.contains(entry.output())&&entry.input().getItems().length>MAX_TAG_ITEMS)return;
        var visited=new HashSet<NormalizedSimpleStack>();
        for(var entry:CrucibleSmeltingRecipes.getRecipes())for(var candidate:entry.input().getItems()){
            if(!plain(candidate))continue;var source=NSSItem.createItem(candidate.copyWithCount(1));if(!visited.add(source))continue;
            var actual=CrucibleSmeltingRecipes.resolve(candidate);if(actual==null||!materials.contains(actual.output()))continue;
            // ProjectE's real MappingCollector probes containsKey(null), so a
            // Map.of singleton (which rejects null queries) is not compatible.
            try{collector.addConversion(positive(actual.amountNinths()),materialToken(actual.output()),new HashMap<>(Map.of(source,1)));}
            catch(ArithmeticException unsupported){/* Unrepresentable tuned melting never becomes an economic discount. */}
        }
        for(var row:rows)try{
            long total=0;for(long quantity:row.outputNinths().values())total=Math.addExact(total,quantity);
            int pooledOutput=positive(total);var bill=new HashMap<NormalizedSimpleStack,Integer>();
            for(var input:row.inputNinths().entrySet())bill.merge(materialToken(input.getKey()),positive(input.getValue()),Math::addExact);
            // Every simultaneously earned output shares one input-value pool.
            // Single-output source alloys (including BSCCO) retain exact costs.
            for(var output:row.outputNinths().keySet())collector.addConversion(pooledOutput,materialToken(output),new HashMap<>(bill));
        }catch(ArithmeticException unsupported){/* Bounded exact integer coefficients only. */}
        var molds=EnumSet.noneOf(ItemCastMold.MoldType.class);
        for(var item:BuiltInRegistries.ITEM)if(item instanceof ItemCastMold mold&&MOLDS.contains(mold.getMoldType()))molds.add(mold.getMoldType());
        for(var material:materials)for(var mold:molds){
            int cost=MoldCastingRecipes.getCost(mold);if(cost<=0)continue;var output=MoldCastingRecipes.getOutput(mold,material);if(!ownedOutput(output))continue;
            long costNinths=(long)cost*9;var remelt=CrucibleSmeltingRecipes.resolve(output);
            if(remelt!=null&&remelt.output()==material&&remelt.amountNinths()*output.getCount()>costNinths)continue;
            try{collector.addConversion(output.getCount(),NSSItem.createItem(output.copyWithCount(1)),new HashMap<>(Map.of(materialToken(material),positive(costNinths))));}
            catch(ArithmeticException unsupported){/* No partial/fractionally rounded finished-item conversion. */}
        }
    }
    private static int positive(long amount){if(amount<=0||amount>Integer.MAX_VALUE)throw new ArithmeticException("Unrepresentable exact alloy coefficient");return (int)amount;}
}
//?}
