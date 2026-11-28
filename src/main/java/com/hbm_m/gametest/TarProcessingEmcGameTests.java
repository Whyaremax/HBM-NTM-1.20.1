package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.config.ModClothConfig;
import com.hbm_m.item.ModItems;
import java.lang.reflect.Proxy;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Tuple;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Reflection keeps optional ProjectE classes out of common discovery signatures. */
@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class TarProcessingEmcGameTests {
    private record Conversion(int count,Object output,Map<?,?> bill){}
    private record Graph(Object graph,Object collector){}
    private static ResourceLocation id(String path){return ResourceLocation.fromNamespaceAndPath("hbm_m",path);}
    private static Class<?> collector()throws Exception{return Class.forName("moze_intel.projecte.api.mapper.collector.IMappingCollector");}
    private static Object item(ItemStack stack)throws Exception{return Class.forName("moze_intel.projecte.api.nss.NSSItem").getMethod("createItem",ItemStack.class).invoke(null,stack);}
    private static Object fluid(String name)throws Exception{return Class.forName("moze_intel.projecte.api.nss.NSSFluid").getMethod("createFluid",ResourceLocation.class).invoke(null,id(name));}
    private static void map(String name,Object target)throws Exception{var method=Class.forName("com.hbm_m.compat.projecte."+name).getDeclaredMethod("mapActual",collector());method.setAccessible(true);method.invoke(null,target);}
    private static Graph graph()throws Exception{
        var arithmetic=Class.forName("moze_intel.projecte.api.mapper.arithmetic.IValueArithmetic");
        var hidden=Class.forName("moze_intel.projecte.emc.arithmetic.HiddenBigFractionArithmetic").getConstructor().newInstance();
        var graph=Class.forName("moze_intel.projecte.emc.SimpleGraphMapper").getConstructor(arithmetic).newInstance(hidden);
        var extended=Class.forName("moze_intel.projecte.api.mapper.collector.IExtendedMappingCollector");
        var target=Class.forName("moze_intel.projecte.emc.collector.LongToBigFractionCollector").getConstructor(extended).newInstance(graph);
        return new Graph(graph,target);
    }
    private static void anchor(Graph graph,Object stack,long value)throws Exception{collector().getMethod("setValueBefore",Object.class,Comparable.class).invoke(graph.collector(),stack,value);}
    private static void conversion(Graph graph,int count,Object output,Map<Object,Integer> input)throws Exception{collector().getMethod("addConversion",int.class,Object.class,Map.class).invoke(graph.collector(),count,output,new HashMap<>(input));}
    @SuppressWarnings("unchecked") private static Map<Object,Object> solve(Graph graph)throws Exception{return (Map<Object,Object>)graph.graph().getClass().getMethod("generateValues").invoke(graph.graph());}
    private static void fraction(GameTestHelper h,Map<Object,Object> values,Object key,long numerator,long denominator,String name)throws Exception{
        var value=values.get(key);h.assertTrue(value!=null,"Actual ProjectE graph did not price "+name);
        var n=(BigInteger)value.getClass().getMethod("getNumerator").invoke(value);var d=(BigInteger)value.getClass().getMethod("getDenominator").invoke(value);
        h.assertTrue(n.equals(BigInteger.valueOf(numerator))&&d.equals(BigInteger.valueOf(denominator)),"Hidden fraction lost source conservation for "+name+": "+value);
    }
    private static Object groups()throws Exception{
        var type=Class.forName("moze_intel.projecte.api.mapper.recipe.INSSFakeGroupManager");var known=new HashMap<Set<?>,Object>();
        return Proxy.newProxyInstance(type.getClassLoader(),new Class<?>[]{type},(proxy,method,args)->{
            if(method.getName().equals("getOrCreateFakeGroup")){
                var alternatives=Set.copyOf((java.util.Collection<?>)args[0]);var existing=known.get(alternatives);
                if(existing!=null)return new Tuple<>(existing,false);
                var created=Class.forName("moze_intel.projecte.api.nss.NSSFake").getMethod("create",String.class).invoke(null,"hbm_tar_actual_recipe_qa_"+known.size());known.put(alternatives,created);return new Tuple<>(created,true);
            }
            return switch(method.getName()){case "toString"->"actual-tar-group-manager";case "hashCode"->System.identityHashCode(proxy);case "equals"->proxy==args[0];default->throw new AssertionError("Unexpected actual fake-group operation: "+method);};
        });
    }

    @GameTest(template="empty",batch="tar_emc")
    public static void actualTarCallbacksShareAllThreeCoproductCostsAndNeverPublishAnAnchorOrBypassOff(GameTestHelper h)throws Exception{
        if(!Boolean.getBoolean("hbm_m.expectProjectE")){h.succeed();return;}
        var config=ModClothConfig.get();var previous=config.projectEPolicy;
        try{for(var policy:ModClothConfig.ProjectEPolicy.values()){
            config.projectEPolicy=policy;var rows=new ArrayList<Conversion>();var type=collector();
            var recorder=Proxy.newProxyInstance(type.getClassLoader(),new Class<?>[]{type},(proxy,method,args)->{
                if(method.getName().equals("addConversion")&&args[2] instanceof Map<?,?> bill){rows.add(new Conversion((Integer)args[0],args[1],Map.copyOf(bill)));return null;}
                return switch(method.getName()){case "toString"->"tar-no-anchor-collector";case "hashCode"->System.identityHashCode(proxy);case "equals"->proxy==args[0];default->throw new AssertionError("Tar mapper published an anchor or unsupported operation: "+method);};
            });map("HbmTarProcessingEMCMapper",recorder);
            if(policy==ModClothConfig.ProjectEPolicy.OFF){h.assertTrue(rows.isEmpty(),"OFF still priced tar processing");continue;}
            var fake=Class.forName("moze_intel.projecte.api.nss.NSSFake");var alternatives=rows.stream().filter(row->fake.isInstance(row.output())).toList();var distinct=alternatives.stream().map(Conversion::output).distinct().toList();
            h.assertTrue(rows.size()==12&&alternatives.size()==8&&distinct.size()==2&&alternatives.stream().allMatch(row->row.count()==1&&row.bill().size()==1&&row.bill().containsValue(1)),"Actual ANY_TAR groups lost their four alternatives or created independent source value");
            for(var group:distinct)h.assertTrue(alternatives.stream().filter(row->row.output().equals(group)).count()==4,"Source ANY_TAR group does not contain all four genuine alternatives");
            var bitumen=fluid("bitumen");h.assertTrue(rows.stream().anyMatch(row->row.output().equals(bitumen)&&row.count()==50&&row.bill().size()==1&&row.bill().containsValue(1)&&fake.isInstance(row.bill().keySet().iterator().next())),"Mixer tar conversion does not use exact1tar→50mBbitumen");
            var coproducts=List.of(item(new ItemStack(ModItems.SOOT_POWDER.get())),fluid("carbondioxide"),fluid("hydrogen"));Map<?,?> shared=null;
            for(var output:coproducts){var row=rows.stream().filter(value->value.output().equals(output)).findFirst().orElseThrow();h.assertTrue(row.count()==1251&&row.bill().size()==1&&row.bill().containsValue(4)&&fake.isInstance(row.bill().keySet().iterator().next()),"Actual Pyro coproduct did not use4tar/1251 shared source pool");if(shared!=null)h.assertTrue(shared.equals(row.bill()),"Pyro coproducts were assigned different independent source bills");shared=row.bill();}
        }}finally{config.projectEPolicy=previous;}h.succeed();
    }

    @GameTest(template="empty",batch="tar_emc")
    public static void actualHiddenGraphConservesOilSandAndTarMixerPyroChemicalRoutesWithRealFakeGroups(GameTestHelper h)throws Exception{
        if(!Boolean.getBoolean("hbm_m.expectProjectE")){h.succeed();return;}
        var config=ModClothConfig.get();var previous=config.projectEPolicy;
        try{
            config.projectEPolicy=ModClothConfig.ProjectEPolicy.PERMISSIVE;var graph=graph();anchor(graph,fluid("crude_oil"),1);anchor(graph,fluid("slop"),1);var sand=item(new ItemStack(Items.SAND));anchor(graph,sand,1);
            map("HbmSolidificationEMCMapper",graph.collector());map("HbmTarProcessingEMCMapper",graph.collector());
            var recipe=h.getLevel().getRecipeManager().byKey(id("chemplant/chem_tarsand")).orElseThrow();var mapper=Class.forName("com.hbm_m.compat.projecte.HbmMachineRecipeMapper");var groupType=Class.forName("moze_intel.projecte.api.mapper.recipe.INSSFakeGroupManager");
            var chemicalRows=new ArrayList<Conversion>();var collectorType=collector();
            var recordingGraph=Proxy.newProxyInstance(collectorType.getClassLoader(),new Class<?>[]{collectorType},(proxy,method,args)->{
                if(method.getName().equals("addConversion")&&args[2] instanceof Map<?,?> bill)chemicalRows.add(new Conversion((Integer)args[0],args[1],Map.copyOf(bill)));
                return method.invoke(graph.collector(),args);
            });
            mapper.getMethod("handleRecipe",collector(),Recipe.class,net.minecraft.core.RegistryAccess.class,groupType).invoke(mapper.getConstructor().newInstance(),recordingGraph,recipe,h.getLevel().registryAccess(),groups());
            var bitumen=fluid("bitumen");var oilSand=item(new ItemStack(ModBlocks.OIL_SAND.get()));var fakeType=Class.forName("moze_intel.projecte.api.nss.NSSFake");var chemical=chemicalRows.stream().filter(row->row.output().equals(bitumen)).findFirst().orElseThrow();
            h.assertTrue(chemical.count()==1000&&chemical.bill().size()==3&&Integer.valueOf(16).equals(chemical.bill().get(oilSand))&&Integer.valueOf(-16).equals(chemical.bill().get(sand))&&chemical.bill().entrySet().stream().anyMatch(entry->fakeType.isInstance(entry.getKey())&&Integer.valueOf(1).equals(entry.getValue())),"Actual chem_tarsand callback did not reserve16vanillaSand before pricing1000bitumen");
            var values=solve(graph);fraction(h,values,item(new ItemStack(ModItems.CRUDE_TAR.get())),200,1,"source200mBcrude→tar");fraction(h,values,item(new ItemStack(ModBlocks.OIL_SAND.get())),250,1,"source250mBslop→oilSand");fraction(h,values,fluid("bitumen"),4,1,"actualtarMixercheaperthan4184/1000chemicalalternative");
            for(var product:List.of(item(new ItemStack(ModItems.SOOT_POWDER.get())),fluid("carbondioxide"),fluid("hydrogen")))fraction(h,values,product,800,1251,"sharedPyrocoproduct");
            // The real chemical invoice is16*250+200-16=4184. Reserving
            // existing vanilla sand cannot create another16EMC from the feed.
            h.assertTrue(chemicalRows.stream().noneMatch(row->row.output().equals(sand)),"Chemical mapper priced already-reserved vanilla sand again");
        }finally{config.projectEPolicy=previous;}h.succeed();
    }

    @GameTest(template="empty",batch="tar_emc")
    public static void sourceMercuryAndActualNineToOnePackingRespectProjecteRoundingWithoutAnyEmcGain(GameTestHelper h)throws Exception{
        if(!Boolean.getBoolean("hbm_m.expectProjectE")){h.succeed();return;}
        var config=ModClothConfig.get();var previous=config.projectEPolicy;
        try{
            config.projectEPolicy=ModClothConfig.ProjectEPolicy.PERMISSIVE;
            // First prove the source mapper itself has the FULL125mB drop,
            // independently of any lower-valued ordinary crafting route.
            var sourceOnly=graph();anchor(sourceOnly,fluid("mercury"),1);map("HbmSolidificationEMCMapper",sourceOnly.collector());
            var sourceValues=solve(sourceOnly);var full=item(new ItemStack(ModItems.NUGGET_MERCURY.get()));var tiny=item(new ItemStack(ModItems.NUGGET_MERCURY_TINY.get()));
            fraction(h,sourceValues,full,125,1,"source-only125mBfullmercurydrop");h.assertTrue(!sourceValues.containsKey(tiny),"Solidifier source independently priced a tiny mercury drop");
            // ProjectE's HiddenBigFractionArithmetic.div keeps ONLY sub-unit
            // values fractional. Above one EMC it truncates every value, not
            // merely item NSS:125/9→13. Do not invent a fractional item price
            // or fix that unavoidable rounding loss with a positive anchor.
            var arithmetic=Class.forName("moze_intel.projecte.emc.arithmetic.HiddenBigFractionArithmetic").getConstructor().newInstance();
            var number=Class.forName("moze_intel.projecte.shaded.org.apache.commons.math3.fraction.BigFraction");
            var rounded=arithmetic.getClass().getMethod("div",number,long.class).invoke(arithmetic,number.getConstructor(long.class).newInstance(125L),9L);
            fraction(h,Map.of(tiny,rounded),tiny,13,1,"actualHiddenBigFraction125dividedby9");
            var graph=graph();anchor(graph,fluid("mercury"),1);map("HbmSolidificationEMCMapper",graph.collector());
            for(var name:List.of("solidifier/mercury_from_tiny","solidifier/mercury_to_tiny")){
                var recipe=h.getLevel().getRecipeManager().byKey(id(name)).orElseThrow();var output=recipe.getResultItem(h.getLevel().registryAccess());var bill=new HashMap<Object,Integer>();
                for(var ingredient:recipe.getIngredients()){var candidates=ingredient.getItems();h.assertTrue(candidates.length==1,"Real mercury packing unexpectedly used an ambiguous substitute");bill.merge(item(candidates[0]),1,Integer::sum);}
                if(name.endsWith("from_tiny"))h.assertTrue(output.is(ModItems.NUGGET_MERCURY.get())&&output.getCount()==1&&bill.equals(Map.of(item(new ItemStack(ModItems.NUGGET_MERCURY_TINY.get())),9)),"Mercury compression is not exact9tiny→1full");
                else h.assertTrue(output.is(ModItems.NUGGET_MERCURY_TINY.get())&&output.getCount()==9&&bill.equals(Map.of(item(new ItemStack(ModItems.NUGGET_MERCURY.get())),1)),"Mercury decompression is not exact1full→9tiny");
                conversion(graph,output.getCount(),item(output),bill);
            }
            var values=solve(graph);fraction(h,values,full,117,1,"actualpackingloweredfullmercurydrop");fraction(h,values,tiny,13,1,"actualtinymercurydrop");
            var fullNumerator=(BigInteger)values.get(full).getClass().getMethod("getNumerator").invoke(values.get(full));
            var tinyNumerator=(BigInteger)values.get(tiny).getClass().getMethod("getNumerator").invoke(values.get(tiny));
            h.assertTrue(fullNumerator.equals(tinyNumerator.multiply(BigInteger.valueOf(9)))&&fullNumerator.compareTo(BigInteger.valueOf(125))<=0&&BigInteger.valueOf(125).subtract(fullNumerator).equals(BigInteger.valueOf(8)),"Real9:1 mercury cycle created EMC or hid a source invoice mismatch instead of its exact8EMC rounding loss");
        }finally{config.projectEPolicy=previous;}h.succeed();
    }
}
