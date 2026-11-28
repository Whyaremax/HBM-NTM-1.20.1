//? if forge {
package com.hbm_m.compat.projecte;

import com.electronwill.nightconfig.core.file.CommentedFileConfig;
import com.hbm_m.config.ModClothConfig;
import com.hbm_m.inventory.recipes.ArcWelderRecipes;
import com.hbm_m.lib.RefStrings;
import java.util.HashMap;
import java.util.HashSet;
import moze_intel.projecte.api.mapper.EMCMapper;
import moze_intel.projecte.api.mapper.IEMCMapper;
import moze_intel.projecte.api.mapper.collector.IMappingCollector;
import moze_intel.projecte.api.nss.NSSItem;
import moze_intel.projecte.api.nss.NormalizedSimpleStack;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.ReloadableServerResources;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.item.ItemStack;

/** Real dry structural welding only; no finished-item anchors or assumed reverse recipes. */
@EMCMapper(requiredMods={"hbm_m","projecte"})
public final class HbmArcWelderEMCMapper implements IEMCMapper<NormalizedSimpleStack,Long> {
    @Override public String getName(){return "HBMModernizedStructuralArcWelding";}
    @Override public String getDescription(){return "Actual HBM cast-plate to welded-plate recipes, preserving the complete material bill.";}
    @Override public boolean isAvailable(){return true;}
    @Override public void addMappings(IMappingCollector<NormalizedSimpleStack,Long> mapper,CommentedFileConfig config,
            ReloadableServerResources resources,RegistryAccess registries,ResourceManager manager){mapStructuralRecipes(mapper);}
    static void mapStructuralRecipes(IMappingCollector<NormalizedSimpleStack,Long> mapper){
        if(ModClothConfig.get().projectEPolicy!=ModClothConfig.ProjectEPolicy.PERMISSIVE)return;
        for(var recipe:ArcWelderRecipes.recipes){
            if(recipe==null||recipe.output==null||recipe.ingredients==null)continue;
            var output=recipe.output;var id=BuiltInRegistries.ITEM.getKey(output.getItem());
            if(output.isEmpty()||output.hasTag()||HbmMachineRecipeMapper.isExcluded(output)
                    ||!RefStrings.MODID.equals(id.getNamespace())||!id.getPath().startsWith("plate_welded_")
                    ||output.getCount()>output.getMaxStackSize()||recipe.duration<=0||recipe.consumption<0
                    ||recipe.fluid!=null||recipe.ingredients.length!=1)continue;
            var required=recipe.ingredients[0];if(required==null||required.count()<=0||required.ingredient()==null)continue;
            var visited=new HashSet<NormalizedSimpleStack>();
            for(var candidate:required.ingredient().getItems()){
                if(candidate.isEmpty()||candidate.hasTag()||required.count()>candidate.getMaxStackSize())continue;
                var input=candidate.copyWithCount(required.count());
                // Respect the actual welder's ordered lookup, including an
                // earlier overlapping item/tag recipe that would win instead.
                if(ArcWelderRecipes.getRecipe(input,ItemStack.EMPTY,ItemStack.EMPTY)!=recipe)continue;
                var source=NSSItem.createItem(input.copyWithCount(1));if(!visited.add(source))continue;
                var inputs=new HashMap<NormalizedSimpleStack,Integer>();inputs.put(source,required.count());
                mapper.addConversion(output.getCount(),NSSItem.createItem(output.copyWithCount(1)),inputs);
            }
        }
    }
}
//?}
