package com.hbm_m.gametest;

import com.hbm_m.config.ModClothConfig;
import com.hbm_m.item.ModItems;
import com.hbm_m.recipe.*;
import java.lang.reflect.Proxy;
import java.util.List;
import net.minecraft.core.RegistryAccess;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Dependency metadata must not become a persisted substitute for runtime HBM policy. */
@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class ProjectePolicyGameTests {
    private static Class<?> collector()throws Exception{return Class.forName("moze_intel.projecte.api.mapper.collector.IMappingCollector");}
    private static Object recorder(int[] count)throws Exception{
        return Proxy.newProxyInstance(collector().getClassLoader(),new Class<?>[]{collector()},(proxy,method,args)->{
            if(method.getName().equals("addConversion")){count[0]++;return null;}
            if(method.getName().equals("hashCode"))return System.identityHashCode(proxy);
            if(method.getName().equals("equals"))return proxy==args[0];
            if(method.getName().equals("toString"))return "HBM policy conversion recorder";
            throw new AssertionError("Policy callback attempted an anchor or unsupported operation: "+method);
        });
    }
    @GameTest(template="empty",batch="projecte_policy")
    public static void persistedMapperEnableCannotBypassOffOrPermissiveOnlyCallbackGuards(GameTestHelper h)throws Exception{
        if(!Boolean.getBoolean("hbm_m.expectProjectE")){h.succeed();return;}
        var config=ModClothConfig.get();var previous=config.projectEPolicy;
        var permissiveOnly=List.of("HbmRotaryFurnaceEMCMapper","HbmArcWelderEMCMapper","HbmCyclotronEMCMapper","HbmGasCentrifugeEMCMapper","HbmLaserMachineEMCMapper");
        try{
            for(var name:List.of("HbmRotaryFurnaceEMCMapper","HbmArcWelderEMCMapper","HbmCyclotronEMCMapper","HbmGasCentrifugeEMCMapper","HbmLaserMachineEMCMapper","HbmFoundryPipeEMCMapper","HbmOilProcessingEMCMapper","HbmSolidificationEMCMapper","HbmTarProcessingEMCMapper","HbmCrackingEMCMapper","HbmReformingEMCMapper","HbmCokingEMCMapper","HbmMixerFeedstockEMCMapper","HbmOilUpgradeEMCMapper")){
                var type=Class.forName("com.hbm_m.compat.projecte."+name);var instance=type.getConstructor().newInstance();
                for(var policy:ModClothConfig.ProjectEPolicy.values()){
                    config.projectEPolicy=policy;
                    h.assertTrue((boolean)type.getMethod("isAvailable").invoke(instance),"Loaded dependency availability became a sticky policy disable: "+name+"/"+policy);
                    if(policy!=ModClothConfig.ProjectEPolicy.OFF&&!(policy==ModClothConfig.ProjectEPolicy.BALANCED&&permissiveOnly.contains(name)))continue;
                    int[] count={0};
                    // Deliberately invoke the callback as if ProjectE's persisted
                    // enabled flag were true. Blocked policy must short-circuit
                    // BEFORE accessing resources or emitting any conversion.
                    type.getMethod("addMappings",collector(),com.electronwill.nightconfig.core.file.CommentedFileConfig.class,
                            net.minecraft.server.ReloadableServerResources.class,RegistryAccess.class,net.minecraft.server.packs.resources.ResourceManager.class)
                            .invoke(instance,recorder(count),null,null,null,null);
                    h.assertTrue(count[0]==0,"Persisted enable bypassed actual callback policy: "+name+"/"+policy);
                }
            }
        }finally{config.projectEPolicy=previous;}h.succeed();
    }
    @GameTest(template="empty",batch="projecte_policy")
    public static void ordinaryRecipeCanHandleAndDefensiveHandleBothEnforceOffWithoutDroppingActiveConversions(GameTestHelper h)throws Exception{
        if(!Boolean.getBoolean("hbm_m.expectProjectE")){h.succeed();return;}
        var config=ModClothConfig.get();var previous=config.projectEPolicy;
        var type=Class.forName("com.hbm_m.compat.projecte.HbmMachineRecipeMapper");var instance=type.getConstructor().newInstance();
        var canHandle=type.getMethod("canHandle",RecipeType.class);
        var handle=type.getMethod("handleRecipe",collector(),Recipe.class,RegistryAccess.class,Class.forName("moze_intel.projecte.api.mapper.recipe.INSSFakeGroupManager"));
        var actual=h.getLevel().getRecipeManager().byKey(ResourceLocation.fromNamespaceAndPath("hbm_m","shredder/copper_ingot_to_powder")).orElseThrow();
        var ordinaryTypes=List.of(AssemblerRecipe.Type.INSTANCE,PressRecipe.Type.INSTANCE,ArcFurnaceRecipe.Type.INSTANCE,BlastFurnaceRecipe.Type.INSTANCE,
                ShredderRecipe.Type.INSTANCE,CombinationOvenRecipe.Type.INSTANCE,ChemicalPlantRecipe.Type.INSTANCE,CentrifugeRecipe.Type.INSTANCE,AnvilRecipe.Type.INSTANCE);
        try{
            for(var policy:ModClothConfig.ProjectEPolicy.values()){
                config.projectEPolicy=policy;boolean active=policy!=ModClothConfig.ProjectEPolicy.OFF;
                h.assertTrue((boolean)type.getMethod("isAvailable").invoke(instance),"Ordinary recipe dependency metadata persisted an OFF disable");
                for(var recipeType:ordinaryTypes)h.assertTrue((boolean)canHandle.invoke(instance,recipeType)==active,"Ordinary recipe selection ignored policy: "+recipeType+"/"+policy);
                int[] count={0};
                if(!active){
                    // Real published tagged recipe, called directly despite
                    // canHandle=false: no groups, registry access, or prices may
                    // be required while integration is OFF.
                    handle.invoke(instance,recorder(count),actual,null,null);
                    h.assertTrue(count[0]==0,"Defensive ordinary callback emitted a conversion while OFF");
                }else{
                    // A concrete equivalent of the actual 1:1 copper source
                    // bill makes this positive control independent of modpack
                    // fake-group implementation details.
                    var concrete=new ShredderRecipe(actual.getId(),Ingredient.of(Items.COPPER_INGOT),new ItemStack(ModItems.COPPER_POWDER.get()));
                    handle.invoke(instance,recorder(count),concrete,h.getLevel().registryAccess(),null);
                    h.assertTrue(count[0]==1,"Active ordinary machine mapping was disabled with metadata fix: "+policy);
                }
            }
        }finally{config.projectEPolicy=previous;}h.succeed();
    }
}
