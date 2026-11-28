package com.hbm_m.gametest;

import com.hbm_m.config.ModClothConfig;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.inventory.material.MaterialType;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.industrial.WatzFuelDefinition;
import com.hbm_m.item.industrial.WatzPelletItem;
import com.hbm_m.item.industrial.WatzPellets;
import com.hbm_m.item.material.ItemCastMold;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.recipe.RotaryFurnaceRecipes;
import com.hbm_m.recipe.MoldCastingRecipes;
import java.lang.reflect.Proxy;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Optional signatures deliberately contain no ProjectE types: the ordinary server reflects this class too. */
@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class RotaryEmcGameTests {
    private record Conversion(int count,Object output,Map<?,?> inputs){}
    private static Class<?> collector()throws Exception{return Class.forName("moze_intel.projecte.api.mapper.collector.IMappingCollector");}
    private static Class<?> mapper()throws Exception{return Class.forName("com.hbm_m.compat.projecte.HbmRotaryFurnaceEMCMapper");}
    private static Object nss(ItemStack stack)throws Exception{return Class.forName("moze_intel.projecte.api.nss.NSSItem").getMethod("createItem",ItemStack.class).invoke(null,stack.copyWithCount(1));}
    private static Object fluid(String path)throws Exception{return Class.forName("moze_intel.projecte.api.nss.NSSFluid").getMethod("createFluid",ResourceLocation.class).invoke(null,ResourceLocation.fromNamespaceAndPath("hbm_m",path));}
    private static Object recorder(List<Conversion> values)throws Exception{return Proxy.newProxyInstance(collector().getClassLoader(),new Class<?>[]{collector()},(proxy,method,args)->{
        if(method.getName().equals("addConversion")&&args[2] instanceof Map<?,?> inputs){values.add(new Conversion((Integer)args[0],args[1],Map.copyOf(inputs)));return null;}
        if(method.getName().equals("hashCode"))return System.identityHashCode(proxy);if(method.getName().equals("equals"))return proxy==args[0];if(method.getName().equals("toString"))return "Rotary EMC recipe recorder";
        throw new AssertionError("Rotary mapper assigned an anchor or unexpected economic operation: "+method);
    });}
    private static void map(Object target,List<RotaryFurnaceRecipes.Entry> rows)throws Exception{var method=mapper().getDeclaredMethod("mapRecipeTable",collector(),List.class);method.setAccessible(true);method.invoke(null,target,rows);}
    private static List<Conversion> mapped(List<RotaryFurnaceRecipes.Entry> rows)throws Exception{var values=new ArrayList<Conversion>();map(recorder(values),rows);return values;}
    private static ItemStack dura(){return new ItemStack(ModItems.getPowder(ModIngots.DURA_STEEL).get());}
    private static ItemStack copper(){return new ItemStack(ModItems.COPPER_POWDER.get());}
    private static ItemStack saturnite(){return new ItemStack(ModItems.getIngot(ModIngots.SATURNITE).get());}
    private static RotaryFurnaceRecipes.Entry tuned(){return new RotaryFurnaceRecipes.Entry(ResourceLocation.fromNamespaceAndPath("hbm_m","test/tuned_rotary"),
            List.of(new RotaryFurnaceRecipes.CountedIngredient(Ingredient.of(dura()),3),new RotaryFurnaceRecipes.CountedIngredient(Ingredient.of(copper()),1)),
            ModFluids.REFORMGAS.getSource(),125,MaterialType.SATURNITE,1500,200,400);}
    @GameTest(template="pwr_vessel",batch="rotary_emc")
    public static void actualRotaryCastingCoefficientsIncludeAuxiliarySolventButNeverAddWholeUtilityCoalOrSteam(GameTestHelper h)throws Exception{
        if(!Boolean.getBoolean("hbm_m.expectProjectE")){h.succeed();return;}var config=ModClothConfig.get();var previous=config.projectEPolicy;
        try{
            var instance=mapper().getConstructor().newInstance();
            for(var policy:ModClothConfig.ProjectEPolicy.values()){
                config.projectEPolicy=policy;var values=mapped(RotaryFurnaceRecipes.all());boolean active=policy==ModClothConfig.ProjectEPolicy.PERMISSIVE;
                var callbacks=new ArrayList<Conversion>();mapper().getMethod("addMappings",collector(),com.electronwill.nightconfig.core.file.CommentedFileConfig.class,
                        net.minecraft.server.ReloadableServerResources.class,net.minecraft.core.RegistryAccess.class,net.minecraft.server.packs.resources.ResourceManager.class)
                        .invoke(instance,recorder(callbacks),null,null,null,null);
                h.assertTrue((Boolean)mapper().getMethod("isAvailable").invoke(instance)&&values.isEmpty()!=active&&callbacks.isEmpty()!=active,
                        "Rotary dependency availability was policy-dependent, or mappings leaked across OFF/BALANCED boundaries");
                h.assertTrue(new java.util.HashSet<>(callbacks).equals(new java.util.HashSet<>(values)),"Actual ProjectE callback omitted the real rotary conversion table");
                if(!active)continue;
                var target=nss(saturnite());var sourceDura=nss(dura());var sourceCopper=nss(copper());var reformgas=fluid("reformgas");
                h.assertTrue(values.stream().anyMatch(value->value.output().equals(target)&&value.count()==2&&value.inputs().size()==3
                        &&Integer.valueOf(4).equals(value.inputs().get(sourceDura))&&Integer.valueOf(1).equals(value.inputs().get(sourceCopper))&&Integer.valueOf(250).equals(value.inputs().get(reformgas))),
                        "Actual rotary2-ingot Saturnite bill lost4DURA dust/1copper dust/250reformgas or charged extra coal");
                var cast=nss(new ItemStack(ModItems.PLATE_CAST_STEEL.get()));var iron=nss(new ItemStack(Items.IRON_INGOT));var coal=nss(new ItemStack(Items.COAL));
                h.assertTrue(values.stream().anyMatch(value->value.output().equals(cast)&&value.count()==1&&value.inputs().size()==2
                        &&Integer.valueOf(2).equals(value.inputs().get(iron))&&Integer.valueOf(2).equals(value.inputs().get(coal))),"Original steel REDUCTANT coal was removed, or utility fuel was incorrectly charged on top");
                var steam=fluid("steam");var spent=fluid("spentsteam");
                h.assertTrue(values.stream().noneMatch(value->value.inputs().containsKey(steam)||value.inputs().containsKey(spent)),"Shared steam utility became an invented EMC price source");
                var allowed=mapper().getDeclaredMethod("outputAllowed",ItemStack.class);allowed.setAccessible(true);
                h.assertTrue(!(Boolean)allowed.invoke(null,new ItemStack(Items.IRON_INGOT)),"Rotary mapper silently prices third-party/vanilla outputs");
                var tagged=saturnite();tagged.getOrCreateTag().putInt("stored",1);h.assertTrue(!(Boolean)allowed.invoke(null,tagged),"State-bearing output was collapsed to a plain material");
                for(var kind:WatzFuelDefinition.values())for(var state:WatzPelletItem.State.values())h.assertTrue(!(Boolean)allowed.invoke(null,WatzPellets.stack(kind,state,1)),"Fuel/waste noEMC opt-out was bypassed");
            }
        }finally{config.projectEPolicy=previous;}h.succeed();
    }
    @GameTest(template="pwr_vessel",batch="rotary_emc")
    public static void tunedMaterialAmountsRemainExactAndEarlierMatchingRowsOrOversizedTagsDoNotInventConversions(GameTestHelper h)throws Exception{
        if(!Boolean.getBoolean("hbm_m.expectProjectE")){h.succeed();return;}var config=ModClothConfig.get();var previous=config.projectEPolicy;
        try{config.projectEPolicy=ModClothConfig.ProjectEPolicy.PERMISSIVE;var changed=tuned();var target=nss(saturnite());var sourceDura=nss(dura());var sourceCopper=nss(copper());var gas=fluid("reformgas");
            var values=mapped(List.of(changed));h.assertTrue(values.stream().anyMatch(value->value.output().equals(target)&&value.count()==3&&value.inputs().size()==3
                    &&Integer.valueOf(6).equals(value.inputs().get(sourceDura))&&Integer.valueOf(2).equals(value.inputs().get(sourceCopper))&&Integer.valueOf(250).equals(value.inputs().get(gas))),
                    "1500mB tuned output was rounded instead of exact2rotary batches→3ingots");
            var shadow=new RotaryFurnaceRecipes.Entry(ResourceLocation.fromNamespaceAndPath("hbm_m","test/earlier"),changed.ingredients(),changed.fluid(),changed.fluidAmount(),MaterialType.STEEL,1000,200,400);
            h.assertTrue(mapped(List.of(shadow,changed)).stream().noneMatch(value->value.output().equals(target)),"Later shadowed rotary recipe received a conversion the real first-match machine cannot execute");
            var tagged=dura();tagged.getOrCreateTag().putInt("state",1);var stateful=new RotaryFurnaceRecipes.Entry(changed.id(),List.of(new RotaryFurnaceRecipes.CountedIngredient(Ingredient.of(tagged),3)),changed.fluid(),125,MaterialType.SATURNITE,1500,200,400);
            h.assertTrue(mapped(List.of(stateful)).isEmpty(),"NBT-sensitive rotary feed was silently flattened into plain material EMC");
            var exotic=new RotaryFurnaceRecipes.Entry(changed.id(),changed.ingredients(),changed.fluid(),125,MaterialType.SCHRABIDIUM,1500,200,400);
            h.assertTrue(mapped(List.of(exotic)).isEmpty(),"Ordinary rotary bridge expanded into nuclear/exotic fuel-material economics");
            var many=BuiltInRegistries.ITEM.stream().filter(item->item!=Items.AIR&&item.getMaxDamage()==0&&BuiltInRegistries.ITEM.getKey(item).getNamespace().equals("minecraft")).limit(65).map(ItemStack::new).toArray(ItemStack[]::new);
            var oversized=new RotaryFurnaceRecipes.Entry(changed.id(),List.of(new RotaryFurnaceRecipes.CountedIngredient(Ingredient.of(many),1)),null,0,MaterialType.STEEL,1000,200,100);
            h.assertTrue(mapped(List.of(oversized)).isEmpty(),"Large ingredient tag was truncated to an arbitrary price-inflating subset instead of bounded rejection");
        }finally{config.projectEPolicy=previous;}h.succeed();
    }
    @GameTest(template="pwr_vessel",batch="rotary_emc")
    public static void realProjecteArithmeticConservesFractionalRotaryBatchesAndSubsequentActualCastPlates(GameTestHelper h)throws Exception{
        if(!Boolean.getBoolean("hbm_m.expectProjectE")){h.succeed();return;}var config=ModClothConfig.get();var previous=config.projectEPolicy;
        try{config.projectEPolicy=ModClothConfig.ProjectEPolicy.PERMISSIVE;
            var arithmetic=Class.forName("moze_intel.projecte.api.mapper.arithmetic.IValueArithmetic");var hidden=Class.forName("moze_intel.projecte.emc.arithmetic.HiddenBigFractionArithmetic").getConstructor().newInstance();
            var graphClass=Class.forName("moze_intel.projecte.emc.SimpleGraphMapper");var graph=graphClass.getConstructor(arithmetic).newInstance(hidden);var extended=Class.forName("moze_intel.projecte.api.mapper.collector.IExtendedMappingCollector");
            var adapter=Class.forName("moze_intel.projecte.emc.collector.LongToBigFractionCollector").getConstructor(extended).newInstance(graph);var set=collector().getMethod("setValueBefore",Object.class,Comparable.class);
            set.invoke(adapter,nss(dura()),100L);set.invoke(adapter,nss(copper()),11L);set.invoke(adapter,fluid("reformgas"),1L);
            map(adapter,List.of(tuned()));
            // Include the REAL existing subsequent melt→cast route, so integer
            // ingot rounding cannot be bypassed by a more expensive direct cast.
            var cast=Class.forName("com.hbm_m.compat.projecte.HbmFoundryPipeEMCMapper").getDeclaredMethod("mapMold",collector(),ItemCastMold.MoldType.class);cast.setAccessible(true);cast.invoke(null,adapter,ItemCastMold.MoldType.PLATE_CAST);
            @SuppressWarnings("unchecked")var values=(Map<Object,Object>)graphClass.getMethod("generateValues").invoke(graph);
            var ingotValue=values.get(nss(saturnite()));var plateValue=values.get(nss(new ItemStack(ModItems.PLATE_CAST_SATURNITE.get())));
            h.assertTrue(ingotValue!=null&&plateValue!=null,"Actual ProjectE solver could not compose rotary feed and real foundry casting");
            var numerator=(BigInteger)ingotValue.getClass().getMethod("getNumerator").invoke(ingotValue);var denominator=(BigInteger)ingotValue.getClass().getMethod("getDenominator").invoke(ingotValue);
            var plateNumerator=(BigInteger)plateValue.getClass().getMethod("getNumerator").invoke(plateValue);var plateDenominator=(BigInteger)plateValue.getClass().getMethod("getDenominator").invoke(plateValue);
            h.assertTrue(numerator.equals(BigInteger.valueOf(290))&&denominator.equals(BigInteger.ONE)&&plateNumerator.equals(BigInteger.valueOf(580))&&plateDenominator.equals(BigInteger.ONE),
                    "Real ProjectE rounding overvalued3ingots beyond872feed EMC or a cast plate beyond two290EMC ingots: "+ingotValue+"/"+plateValue);
        }finally{config.projectEPolicy=previous;}h.succeed();
    }
    private static long price(ItemStack stack)throws Exception{var proxy=Class.forName("moze_intel.projecte.api.ProjectEAPI").getMethod("getEMCProxy").invoke(null);return ((Number)Class.forName("moze_intel.projecte.api.proxy.IEMCProxy").getMethod("getValue",ItemStack.class).invoke(proxy,stack)).longValue();}
    private static String copperTagPrices()throws Exception{
        var tag=net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ITEM,ResourceLocation.fromNamespaceAndPath("forge","dusts/copper"));
        var prices=new ArrayList<String>();for(var item:BuiltInRegistries.ITEM.getTagOrEmpty(tag))prices.add(BuiltInRegistries.ITEM.getKey(item.value())+"="+price(new ItemStack(item.value())));
        return prices.toString();
    }
    @GameTest(template="pwr_vessel",batch="rotary_emc")
    public static void livePermissiveSaturniteAndRealStructuralCastsStayPricedAndConservative(GameTestHelper h)throws Exception{
        if(!Boolean.getBoolean("hbm_m.expectProjectE")||ModClothConfig.get().projectEPolicy!=ModClothConfig.ProjectEPolicy.PERMISSIVE){h.succeed();return;}
        long ingot=price(saturnite()),plate=price(new ItemStack(ModItems.PLATE_CAST_SATURNITE.get()));
        h.assertTrue(ingot>0&&plate>0&&plate<=ingot*2,"Actual PERMISSIVE Saturnite remained unpriced or casting increased material EMC: "+ingot+"/"+plate
                +" feeds[dura_dust="+price(dura())+",copper_dust="+price(copper())+",dura_ingot="+price(new ItemStack(ModItems.getIngot(ModIngots.DURA_STEEL).get()))
                +",steel="+price(new ItemStack(ModItems.getIngot(ModIngots.STEEL).get()))+",tungsten="+price(new ItemStack(ModItems.getIngot(ModIngots.TUNGSTEN).get()))
                +",cobalt="+price(new ItemStack(ModItems.getIngot(ModIngots.COBALT).get()))+",all_copper_dusts="+copperTagPrices()+"]");
        h.assertTrue(price(copper())>0&&price(copper())<=price(new ItemStack(Items.COPPER_INGOT)),"Original tagged copper-ingot shredding did not preserve derived dust EMC");
        // Some materials intentionally have no published pipe form; only test
        // the existing source output when that actual item is registered.
        var pipe=MoldCastingRecipes.getOutput(ItemCastMold.MoldType.PIPE,MaterialType.SATURNITE);
        if(!pipe.isEmpty()){long value=price(pipe);h.assertTrue(value>0&&value<=ingot,"Actual one-ingot Saturnite pipe lost pricing or exceeded its real casting material cost");}h.succeed();
    }
}
