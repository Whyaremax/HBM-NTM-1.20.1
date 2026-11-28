package com.hbm_m.gametest;

import com.hbm_m.config.ModClothConfig;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.recipe.CrackingRecipes;
import com.hbm_m.recipe.SolidificationRecipes;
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

/** Real optional ProjectE callbacks and arithmetic; no optional types in discovery signatures. */
@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class OilAcquisitionEmcGameTests {
    private record Conversion(int count,Object output,Map<?,?> inputs){}
    private record Graph(Object graph,Object collector){}
    private static ResourceLocation id(String path){return ResourceLocation.fromNamespaceAndPath("hbm_m",path);}
    private static Class<?> collector()throws Exception{return Class.forName("moze_intel.projecte.api.mapper.collector.IMappingCollector");}
    private static Object item(ItemStack stack)throws Exception{return Class.forName("moze_intel.projecte.api.nss.NSSItem").getMethod("createItem",ItemStack.class).invoke(null,stack.copyWithCount(1));}
    private static Object fluid(String name)throws Exception{return Class.forName("moze_intel.projecte.api.nss.NSSFluid").getMethod("createFluid",ResourceLocation.class).invoke(null,id(name));}
    private static void map(String mapper,Object target)throws Exception{var type=Class.forName("com.hbm_m.compat.projecte."+mapper);java.lang.reflect.Method method;try{method=type.getDeclaredMethod("mapActual",collector());}catch(NoSuchMethodException oldName){method=type.getDeclaredMethod("addActualMappings",collector());}method.setAccessible(true);method.invoke(null,target);}
    private static Object groups()throws Exception{
        var type=Class.forName("moze_intel.projecte.api.mapper.recipe.INSSFakeGroupManager");var known=new HashMap<Set<?>,Object>();
        return Proxy.newProxyInstance(type.getClassLoader(),new Class<?>[]{type},(proxy,method,args)->{
            if(method.getName().equals("getOrCreateFakeGroup")){var choices=Set.copyOf((java.util.Collection<?>)args[0]);var previous=known.get(choices);if(previous!=null)return new Tuple<>(previous,false);var fake=Class.forName("moze_intel.projecte.api.nss.NSSFake").getMethod("create",String.class).invoke(null,"hbm_oil_acquisition_qa_"+known.size());known.put(choices,fake);return new Tuple<>(fake,true);}
            return switch(method.getName()){case "toString"->"actual-oil-source-fake-groups";case "hashCode"->System.identityHashCode(proxy);case "equals"->proxy==args[0];default->throw new AssertionError("Unexpected fake group operation: "+method);};
        });
    }
    private static Recipe<?> recipe(GameTestHelper h,String path){return h.getLevel().getRecipeManager().byKey(id(path)).orElseThrow();}
    private static void machine(GameTestHelper h,Object target,Object groups,String path)throws Exception{var type=Class.forName("com.hbm_m.compat.projecte.HbmMachineRecipeMapper");type.getMethod("handleRecipe",collector(),Recipe.class,net.minecraft.core.RegistryAccess.class,Class.forName("moze_intel.projecte.api.mapper.recipe.INSSFakeGroupManager")).invoke(type.getConstructor().newInstance(),target,recipe(h,path),h.getLevel().registryAccess(),groups);}
    private static Object record(ArrayList<Conversion> rows)throws Exception{var type=collector();return Proxy.newProxyInstance(type.getClassLoader(),new Class<?>[]{type},(proxy,method,args)->{
        if(method.getName().equals("addConversion")&&args[2] instanceof Map<?,?> inputs){rows.add(new Conversion((Integer)args[0],args[1],Map.copyOf(inputs)));return null;}
        return switch(method.getName()){case "toString"->"oil-no-anchor-recorder";case "hashCode"->System.identityHashCode(proxy);case "equals"->proxy==args[0];default->throw new AssertionError("Oil acquisition callback published an anchor or unsupported operation: "+method);};
    });}
    private static Graph graph()throws Exception{var arithmetic=Class.forName("moze_intel.projecte.api.mapper.arithmetic.IValueArithmetic");var hidden=Class.forName("moze_intel.projecte.emc.arithmetic.HiddenBigFractionArithmetic").getConstructor().newInstance();var graph=Class.forName("moze_intel.projecte.emc.SimpleGraphMapper").getConstructor(arithmetic).newInstance(hidden);var target=Class.forName("moze_intel.projecte.emc.collector.LongToBigFractionCollector").getConstructor(Class.forName("moze_intel.projecte.api.mapper.collector.IExtendedMappingCollector")).newInstance(graph);return new Graph(graph,target);}
    private static void anchor(Graph graph,Object stack,long value)throws Exception{collector().getMethod("setValueBefore",Object.class,Comparable.class).invoke(graph.collector(),stack,value);}
    @SuppressWarnings("unchecked") private static Map<Object,Object> values(Graph graph)throws Exception{return (Map<Object,Object>)graph.graph().getClass().getMethod("generateValues").invoke(graph.graph());}
    private static void fraction(GameTestHelper h,Map<Object,Object> values,Object stack,long numerator,long denominator,String name)throws Exception{var value=values.get(stack);h.assertTrue(value!=null,"Actual graph lost "+name);var n=(BigInteger)value.getClass().getMethod("getNumerator").invoke(value);var d=(BigInteger)value.getClass().getMethod("getDenominator").invoke(value);h.assertTrue(n.equals(BigInteger.valueOf(numerator))&&d.equals(BigInteger.valueOf(denominator)),"ProjectE source arithmetic mismatch "+name+"="+value);}
    private static void crafting(GameTestHelper h,Graph graph,Object groups,String path)throws Exception{
        var recipe=recipe(h,path);var bill=new HashMap<Object,Integer>();var type=Class.forName("com.hbm_m.compat.projecte.HbmMachineRecipeMapper");var method=type.getDeclaredMethod("addItemIngredients",collector(),Class.forName("moze_intel.projecte.api.mapper.recipe.INSSFakeGroupManager"),Map.class,java.util.Collection.class);method.setAccessible(true);
        if(!(boolean)method.invoke(null,graph.collector(),groups,bill,recipe.getIngredients()))throw new AssertionError("Unbound actual crafting input: "+path);var output=recipe.getResultItem(h.getLevel().registryAccess());collector().getMethod("addConversion",int.class,Object.class,Map.class).invoke(graph.collector(),output.getCount(),item(output),new HashMap<>(bill));
    }

    @GameTest(template="empty",batch="oil_acquisition_emc")
    public static void allTwelveActualCrackingInvoicesShareBothPaidInputsAndAllOutputsWithoutAnchors(GameTestHelper h)throws Exception{
        if(!Boolean.getBoolean("hbm_m.expectProjectE")){h.succeed();return;}var config=ModClothConfig.get();var previous=config.projectEPolicy;
        try{for(var policy:ModClothConfig.ProjectEPolicy.values()){
            config.projectEPolicy=policy;var rows=new ArrayList<Conversion>();map("HbmCrackingEMCMapper",record(rows));if(policy==ModClothConfig.ProjectEPolicy.OFF){h.assertTrue(rows.isEmpty(),"OFF still priced cracking");continue;}h.assertTrue(rows.size()==35,"Actual12source cracking rows lost/added a coproduct conversion");
            var steam=fluid("steam");var none=fluid("none");h.assertTrue(rows.stream().noneMatch(row->row.output().equals(none)),"Kerosene's absent NONE0 coproduct was assigned EMC");
            for(var source:CrackingRecipes.all()){
                var feed=Class.forName("moze_intel.projecte.api.nss.NSSFluid").getMethod("createFluid",net.minecraft.world.level.material.Fluid.class).invoke(null,source.input());var expected=Map.of(feed,100,steam,200);var outputs=new ArrayList<Object>();outputs.add(fluid(source.left()==ModFluids.NONE.getSource()?"none":net.minecraft.core.registries.BuiltInRegistries.FLUID.getKey(source.left()).getPath()));if(source.rightAmount()>0)outputs.add(Class.forName("moze_intel.projecte.api.nss.NSSFluid").getMethod("createFluid",net.minecraft.world.level.material.Fluid.class).invoke(null,source.right()));outputs.add(fluid("spentsteam"));
                for(var output:outputs)h.assertTrue(rows.stream().anyMatch(row->row.output().equals(output)&&row.count()==source.leftAmount()+source.rightAmount()+2&&row.inputs().equals(expected)),"Actual source cracker pool omitted feed/steam or split its value: "+source.id());
            }
        }}finally{config.projectEPolicy=previous;}h.succeed();
    }

    @GameTest(template="empty",batch="oil_acquisition_emc")
    public static void actualWoodAndBalefireRecipeCallbacksReserveFixedCoproductsAndRespectWholeRowPolicy(GameTestHelper h)throws Exception{
        if(!Boolean.getBoolean("hbm_m.expectProjectE")){h.succeed();return;}var config=ModClothConfig.get();var previous=config.projectEPolicy;
        try{for(var policy:ModClothConfig.ProjectEPolicy.values()){
            config.projectEPolicy=policy;var charcoal=item(new ItemStack(Items.CHARCOAL));var woodOil=fluid("woodoil");var powder=item(new ItemStack(ModItems.POWDER_BALEFIRE.get()));var bf=fluid("balefire");
            for(var path:List.of("combination_oven/log_pyrolysis","combination_oven/sapling_pyrolysis","chemplant/chem_balefire")){
                var rows=new ArrayList<Conversion>();machine(h,record(rows),groups(),path);if(policy==ModClothConfig.ProjectEPolicy.OFF||path.equals("chemplant/chem_balefire")&&policy!=ModClothConfig.ProjectEPolicy.PERMISSIVE){h.assertTrue(rows.isEmpty(),"Recipe callback bypassed whole-row policy: "+path+"/"+policy);continue;}
                if(path.endsWith("log_pyrolysis")){var output=rows.stream().filter(row->row.output().equals(woodOil)).findFirst().orElseThrow();h.assertTrue(output.count()==250&&output.inputs().size()==2&&Integer.valueOf(-1).equals(output.inputs().get(charcoal))&&rows.stream().noneMatch(row->row.output().equals(charcoal)),"Log pyrolysis duplicated its vanilla charcoal value or lost its negative reservation");}
                else if(path.endsWith("sapling_pyrolysis")){var ash=item(new ItemStack(ModItems.WOOD_ASH_POWDER.get()));var oil=rows.stream().filter(row->row.output().equals(woodOil)).findFirst().orElseThrow();var solid=rows.stream().filter(row->row.output().equals(ash)).findFirst().orElseThrow();h.assertTrue(oil.count()==51&&solid.count()==51&&oil.inputs().equals(solid.inputs()),"Sapling coproducts received independent input pools");}
                else{var row=rows.stream().filter(output->output.output().equals(bf)).findFirst().orElseThrow();var shard=item(new ItemStack(ModItems.EGG_BALEFIRE_SHARD.get()));h.assertTrue(row.count()==8000&&row.inputs().size()==3&&Integer.valueOf(-1).equals(row.inputs().get(powder))&&Integer.valueOf(1).equals(row.inputs().get(shard))&&Integer.valueOf(6000).equals(row.inputs().get(fluid("kerosene")))&&rows.stream().noneMatch(output->output.output().equals(powder)),"Balefire duplicated its returned powder or changed the exact shard+kerosene invoice");}
            }
        }}finally{config.projectEPolicy=previous;}h.succeed();
    }

    @GameTest(template="empty",batch="oil_acquisition_emc")
    public static void realCrackingAndWoodGraphsConserveCoproductsThroughActualCrackAndWoodTarSolidification(GameTestHelper h)throws Exception{
        if(!Boolean.getBoolean("hbm_m.expectProjectE")){h.succeed();return;}var config=ModClothConfig.get();var previous=config.projectEPolicy;
        try{
            config.projectEPolicy=ModClothConfig.ProjectEPolicy.PERMISSIVE;var cracked=graph();anchor(cracked,fluid("crude_oil"),1);anchor(cracked,fluid("steam"),1);map("HbmCrackingEMCMapper",cracked.collector());map("HbmSolidificationEMCMapper",cracked.collector());var solved=values(cracked);
            for(var output:List.of("crackoil","petroleum","spentsteam"))fraction(h,solved,fluid(output),2,1,"one300EMCsourceinvoice/102coproductunits: "+output);fraction(h,solved,item(new ItemStack(ModItems.CRACK_TAR.get())),400,1,"actual200crackoil→tar");h.assertTrue((80L+20+2)*2<=100L+200,"Actual source cracker minted coproduct EMC");
            var logOnly=graph();anchor(logOnly,item(new ItemStack(Items.OAK_LOG)),1000);anchor(logOnly,item(new ItemStack(Items.CHARCOAL)),128);machine(h,logOnly.collector(),groups(),"combination_oven/log_pyrolysis");fraction(h,values(logOnly),fluid("woodoil"),3,1,"actual(1000log-128charcoal)/250woodOil integer truncation");
            var wood=graph();anchor(wood,item(new ItemStack(Items.OAK_LOG)),1000);anchor(wood,item(new ItemStack(Items.OAK_SAPLING)),32);anchor(wood,item(new ItemStack(Items.CHARCOAL)),128);var groups=groups();machine(h,wood.collector(),groups,"combination_oven/log_pyrolysis");machine(h,wood.collector(),groups,"combination_oven/sapling_pyrolysis");map("HbmSolidificationEMCMapper",wood.collector());var w=values(wood);
            fraction(h,w,item(new ItemStack(Items.CHARCOAL)),128,1,"unchanged vanilla charcoal");fraction(h,w,fluid("woodoil"),32,51,"actual sapling51unit pool");fraction(h,w,item(new ItemStack(ModItems.WOOD_ASH_POWDER.get())),32,51,"shared actual wood ash");fraction(h,w,item(new ItemStack(ModItems.WOOD_TAR.get())),627,1,"actual1000mBwoodOil→tar with integer loss");
        }finally{config.projectEPolicy=previous;}h.succeed();
    }

    @GameTest(template="empty",batch="oil_acquisition_emc")
    public static void realRawMaterialCraftingAndBalefireRefundCannotCreateValueOrAFreeFinishedFuelAnchor(GameTestHelper h)throws Exception{
        if(!Boolean.getBoolean("hbm_m.expectProjectE")){h.succeed();return;}var config=ModClothConfig.get();var previous=config.projectEPolicy;
        try{
            config.projectEPolicy=ModClothConfig.ProjectEPolicy.PERMISSIVE;var graph=graph();var groups=groups();
            // Only raw QA material inputs get prices. Powder, shard, Balefire
            // fluid and finished fuel must all be derived from actual recipes.
            anchor(graph,item(new ItemStack(Items.ENCHANTED_BOOK)),400);anchor(graph,item(new ItemStack(Items.REDSTONE)),16);anchor(graph,item(new ItemStack(Items.GLOWSTONE_DUST)),24);anchor(graph,item(new ItemStack(ModItems.getIngot(ModIngots.EUPHEMIUM).get())),9000);
            var spark=recipe(h,"crafting/spark_mix_powder");var desh=spark.getIngredients().get(0).getItems()[0];anchor(graph,item(desh),40);anchor(graph,fluid("crude_oil"),1);anchor(graph,item(new ItemStack(ModItems.SULFUR.get())),64);map("HbmOilProcessingEMCMapper",graph.collector());
            for(var path:List.of("crafting/magic_powder","crafting/spark_mix_powder","crafting/nugget_euphemium","crafting/balefire_powder","crafting/egg_balefire_shard"))crafting(h,graph,groups,path);
            machine(h,graph.collector(),groups,"chemplant/chem_balefire");map("HbmSolidificationEMCMapper",graph.collector());var solved=values(graph);
            fraction(h,solved,item(new ItemStack(ModItems.POWDER_MAGIC.get())),100,1,"actualenchantedbook→4magic");fraction(h,solved,item(new ItemStack(ModItems.POWDER_SPARK_MIX.get())),20,1,"actualrawDesh/redstone/glowstone→4spark");fraction(h,solved,item(new ItemStack(ModItems.NUGGET_EUPHEMIUM.get())),1000,1,"actualeuphemium9packing");fraction(h,solved,item(new ItemStack(ModItems.POWDER_BALEFIRE.get())),560,1,"actual2Balefirepowder");fraction(h,solved,item(new ItemStack(ModItems.EGG_BALEFIRE_SHARD.get())),2240,1,"actualfourpowdershard");fraction(h,solved,fluid("kerosene"),117,125,"actualrawcrude/refinery/fractionkerosene");fraction(h,solved,fluid("balefire"),114,125,"actualshard+6000kerosene-minusreturnedpowder");
            var fuel=SolidificationRecipes.resolve(ModFluids.BALEFIRE.getSource());h.assertTrue(fuel!=null,"Actual Balefire source solidification missing");long expected=(long)fuel.inputAmount()*114/125;fraction(h,solved,item(fuel.output()),expected,1,"actualtraitvaluedpaidBalefirefuel");h.assertTrue(8000L*114+560L*125==2240L*125+6000L*117,"Actual returned powder plus Balefire fluid exceeded source material EMC");
        }finally{config.projectEPolicy=previous;}h.succeed();
    }
}
