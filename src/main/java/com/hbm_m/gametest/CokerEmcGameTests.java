package com.hbm_m.gametest;

import com.hbm_m.config.ModClothConfig;
import com.hbm_m.inventory.fluid.FluidType;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.inventory.fluid.trait.FT_Flammable;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.tags_and_tiers.ModPowders;
import com.hbm_m.recipe.CokerRecipes;
import com.hbm_m.recipe.MixerRecipes;
import java.lang.reflect.Proxy;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Optional real ProjectE coefficients and graph; discovery has no optional class signatures. */
@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class CokerEmcGameTests {
    private record Conversion(int count,Object output,Map<?,?> inputs){}
    private record Graph(Object graph,Object collector){}
    private record Fraction(BigInteger n,BigInteger d){
        Fraction times(long value){return new Fraction(n.multiply(BigInteger.valueOf(value)),d);}
        Fraction plus(Fraction other){return new Fraction(n.multiply(other.d).add(other.n.multiply(d)),d.multiply(other.d));}
        boolean atMost(Fraction other){return n.multiply(other.d).compareTo(other.n.multiply(d))<=0;}
    }
    private static Class<?> collector()throws Exception{return Class.forName("moze_intel.projecte.api.mapper.collector.IMappingCollector");}
    private static Object fluid(Fluid fluid)throws Exception{return Class.forName("moze_intel.projecte.api.nss.NSSFluid").getMethod("createFluid",Fluid.class).invoke(null,fluid);}
    private static Object fluid(String name)throws Exception{return Class.forName("moze_intel.projecte.api.nss.NSSFluid").getMethod("createFluid",ResourceLocation.class).invoke(null,ResourceLocation.fromNamespaceAndPath("hbm_m",name));}
    private static Object item(ItemStack item)throws Exception{return Class.forName("moze_intel.projecte.api.nss.NSSItem").getMethod("createItem",ItemStack.class).invoke(null,item.copyWithCount(1));}
    private static void map(String name,Object target)throws Exception{
        var type=Class.forName("com.hbm_m.compat.projecte."+name);java.lang.reflect.Method method;
        try{method=type.getDeclaredMethod("mapActual",collector());}catch(NoSuchMethodException alias){method=type.getDeclaredMethod("addActualMappings",collector());}
        method.setAccessible(true);method.invoke(null,target);
    }
    private static boolean excluded(ItemStack stack)throws Exception{var method=Class.forName("com.hbm_m.compat.projecte.HbmMachineRecipeMapper").getDeclaredMethod("isExcluded",ItemStack.class);method.setAccessible(true);return (boolean)method.invoke(null,stack);}
    private static Object record(ArrayList<Conversion> rows)throws Exception{
        var type=collector();return Proxy.newProxyInstance(type.getClassLoader(),new Class<?>[]{type},(proxy,method,args)->{
            if(method.getName().equals("addConversion")&&args[2] instanceof Map<?,?> bill){rows.add(new Conversion((Integer)args[0],args[1],Map.copyOf(bill)));return null;}
            return switch(method.getName()){case "toString"->"coker-no-anchor-recorder";case "hashCode"->System.identityHashCode(proxy);case "equals"->proxy==args[0];default->throw new AssertionError("Coker mapper published an anchor/unsupported operation: "+method);};
        });
    }
    private static Graph graph()throws Exception{
        var arithmetic=Class.forName("moze_intel.projecte.api.mapper.arithmetic.IValueArithmetic");var hidden=Class.forName("moze_intel.projecte.emc.arithmetic.HiddenBigFractionArithmetic").getConstructor().newInstance();
        var graph=Class.forName("moze_intel.projecte.emc.SimpleGraphMapper").getConstructor(arithmetic).newInstance(hidden);
        var target=Class.forName("moze_intel.projecte.emc.collector.LongToBigFractionCollector").getConstructor(Class.forName("moze_intel.projecte.api.mapper.collector.IExtendedMappingCollector")).newInstance(graph);return new Graph(graph,target);
    }
    private static void anchorFeed(Graph graph,Object feed,long value)throws Exception{collector().getMethod("setValueBefore",Object.class,Comparable.class).invoke(graph.collector(),feed,value);}
    @SuppressWarnings("unchecked")private static Map<Object,Object> values(Graph graph)throws Exception{return (Map<Object,Object>)graph.graph().getClass().getMethod("generateValues").invoke(graph.graph());}
    private static Fraction price(GameTestHelper h,Map<Object,Object> values,Object stack,String label)throws Exception{
        var actual=values.get(stack);h.assertTrue(actual!=null,"Actual ProjectE graph lost source-derived "+label);
        return new Fraction((BigInteger)actual.getClass().getMethod("getNumerator").invoke(actual),(BigInteger)actual.getClass().getMethod("getDenominator").invoke(actual));
    }
    private static void exact(GameTestHelper h,Map<Object,Object> values,Object stack,long numerator,long denominator,String label)throws Exception{
        var actual=price(h,values,stack,label);h.assertTrue(actual.n.multiply(BigInteger.valueOf(denominator)).equals(BigInteger.valueOf(numerator).multiply(actual.d)),"Actual source fraction changed "+label+"="+actual);
    }
    @GameTest(template="empty",batch="coker_emc")
    public static void actualCokerCatalogSharesItemAndFluidInvoicesReservesVanillaSolidsAndHonorsEveryPolicy(GameTestHelper h)throws Exception{
        if(!Boolean.getBoolean("hbm_m.expectProjectE")){h.succeed();return;}var config=ModClothConfig.get();var previous=config.projectEPolicy;
        try{for(var policy:ModClothConfig.ProjectEPolicy.values()){
            config.projectEPolicy=policy;var rows=new ArrayList<Conversion>();map("HbmCokingEMCMapper",record(rows));
            if(policy==ModClothConfig.ProjectEPolicy.OFF){h.assertTrue(rows.isEmpty(),"OFF emitted coking conversions");continue;}
            h.assertTrue(CokerRecipes.all().size()==33,"Default actual source Coker catalog lost one of33rows");int expected=0;
            for(var source:CokerRecipes.all()){
                var feed=fluid(source.input());var solid=item(source.output());var solidId=BuiltInRegistries.ITEM.getKey(source.output().getItem());
                if(excluded(source.output())){h.assertTrue(rows.stream().noneMatch(row->Integer.valueOf(source.inputAmount()).equals(row.inputs().get(feed))),"Excluded coking product leaked value through another coproduct: "+source.id());continue;}
                var bill=new HashMap<Object,Integer>();bill.put(feed,source.inputAmount());
                boolean fixed=!solidId.getNamespace().equals("hbm_m")||source.output().is(ModItems.SULFUR.get())
                        ||policy==ModClothConfig.ProjectEPolicy.PERMISSIVE&&source.output().is(ModItems.getPowders(ModPowders.LIMESTONE).get());
                if(fixed){
                    h.assertTrue(source.byproduct()!=null,"Unexpected vanilla Coker row without a recoverable fluid");bill.put(solid,-source.output().getCount());var output=fluid(source.byproduct());expected++;
                    h.assertTrue(rows.stream().anyMatch(row->row.output().equals(output)&&row.count()==source.byproductAmount()&&row.inputs().equals(bill))
                            &&rows.stream().noneMatch(row->row.output().equals(solid)),"Coker repriced fixed charcoal/iron/sulfur/permissive limestone or lost its exact negative reservation");
                }else{
                    int units=source.output().getCount()+source.byproductAmount();expected++;
                    h.assertTrue(rows.stream().anyMatch(row->row.output().equals(solid)&&row.count()==units&&row.inputs().equals(bill)),"Coker owned solid received an independent or incorrect source pool: "+source.id());
                    if(source.byproduct()!=null){expected++;var output=fluid(source.byproduct());h.assertTrue(rows.stream().anyMatch(row->row.output().equals(output)&&row.count()==units&&row.inputs().equals(bill)),"Coker fluid did not share the solid's complete source invoice: "+source.id());}
                }
            }
            h.assertTrue(rows.size()==expected,"Coker emitted extra/missing conversions outside actual allowed catalog");
        }}finally{config.projectEPolicy=previous;}h.succeed();
    }
    @GameTest(template="empty",batch="coker_emc")
    public static void actualCokingGraphConservesEveryRecoveredProductAndSemanticHeatChangesRebuildTheFeedInvoice(GameTestHelper h)throws Exception{
        if(!Boolean.getBoolean("hbm_m.expectProjectE")){h.succeed();return;}var config=ModClothConfig.get();var previous=config.projectEPolicy;
        var original=FluidType.getTrait(ModFluids.NAPHTHA.getSource(),FT_Flammable.class);
        try{
            config.projectEPolicy=ModClothConfig.ProjectEPolicy.PERMISSIVE;var graph=graph();
            for(var feed:new String[]{"naphtha","woodoil","redmud","slop","sourgas"})anchorFeed(graph,fluid(feed),1);
            anchorFeed(graph,item(new ItemStack(Items.CHARCOAL)),128);anchorFeed(graph,item(new ItemStack(Items.IRON_INGOT)),256);
            anchorFeed(graph,item(new ItemStack(ModItems.getPowders(ModPowders.LIMESTONE).get())),8);anchorFeed(graph,item(new ItemStack(ModItems.SULFUR.get())),64);
            map("HbmCokingEMCMapper",graph.collector());var prices=values(graph);
            exact(h,prices,item(new ItemStack(Items.CHARCOAL)),128,1,"unchanged vanilla charcoal");exact(h,prices,item(new ItemStack(Items.IRON_INGOT)),256,1,"unchanged vanilla iron");
            exact(h,prices,item(new ItemStack(ModItems.getPowders(ModPowders.LIMESTONE).get())),8,1,"unchanged anchored permissive limestone");exact(h,prices,item(new ItemStack(ModItems.SULFUR.get())),64,1,"unchanged sulfur");
            exact(h,prices,fluid("colloid"),3,1,"actual1000slop-minus-limestone/250colloid integer loss");
            for(var feed:new Fluid[]{ModFluids.NAPHTHA.getSource(),ModFluids.WOODOIL.getSource(),ModFluids.REDMUD.getSource(),ModFluids.SLOP.getSource(),ModFluids.SOURGAS.getSource()}){
                var row=CokerRecipes.resolve(feed);var output=price(h,prices,item(row.output()),"actual coking solid").times(row.output().getCount());
                output=output.plus(price(h,prices,fluid(row.byproduct()),"actual coking fluid").times(row.byproductAmount()));
                h.assertTrue(output.n.signum()>0&&output.atMost(new Fraction(BigInteger.valueOf(row.inputAmount()),BigInteger.ONE)),"Actual recovered solid+fluid exceeded one finite Coker source invoice: "+row.id()+"/"+output);
            }
            var before=CokerRecipes.resolve(ModFluids.NAPHTHA.getSource());h.assertTrue(original!=null&&before!=null,"Actual NAPHTHA source heat contract absent");
            FluidType.addTrait(ModFluids.NAPHTHA.getSource(),new FT_Flammable(Math.multiplyExact(before.sourceEnergyPerBucket(),2)));
            var tuned=CokerRecipes.resolve(ModFluids.NAPHTHA.getSource());h.assertTrue(tuned!=null&&tuned!=before&&tuned.inputAmount()!=before.inputAmount(),"Changed semantic source heat retained a stale coking recipe/EMC invoice");
            var rows=new ArrayList<Conversion>();map("HbmCokingEMCMapper",record(rows));var feed=fluid(tuned.input());var target=item(tuned.output());
            h.assertTrue(rows.stream().anyMatch(row->row.output().equals(target)&&row.inputs().equals(Map.of(feed,tuned.inputAmount()))&&row.count()==tuned.output().getCount()+tuned.byproductAmount()),"EMC mapper reused the old fuel quantity after actual trait tuning");
        }finally{if(original!=null){FluidType.addTrait(ModFluids.NAPHTHA.getSource(),original);CokerRecipes.resolve(ModFluids.NAPHTHA.getSource());}config.projectEPolicy=previous;}h.succeed();
    }
    @GameTest(template="empty",batch="coker_emc")
    public static void realEggExtractionFractionationAndCholesterolReformingReserveTheEntireReturnedSolventWithoutValueGain(GameTestHelper h)throws Exception{
        if(!Boolean.getBoolean("hbm_m.expectProjectE")){h.succeed();return;}var config=ModClothConfig.get();var previous=config.projectEPolicy;
        try{for(var policy:ModClothConfig.ProjectEPolicy.values()){
            config.projectEPolicy=policy;var rows=new ArrayList<Conversion>();map("HbmMixerFeedstockEMCMapper",record(rows));
            if(policy==ModClothConfig.ProjectEPolicy.OFF){h.assertTrue(rows.isEmpty(),"OFF emitted biological feedstock mappings");continue;}
            int expected=0;for(var source:MixerRecipes.getAll())if(source.output()==ModFluids.EGG.getSource()||source.output()==ModFluids.FISHOIL.getSource()||source.output()==ModFluids.SUNFLOWEROIL.getSource()){
                expected+=source.solidInput().getItems().length+1;var product=fluid(source.output());
                h.assertTrue(rows.stream().anyMatch(row->row.output().equals(product)&&row.count()==source.outputAmount()
                        &&row.inputs().size()==(source.amountA()>0?2:1)
                        &&(source.amountA()==0||Integer.valueOf(source.amountA()).equals(row.inputs().get(fluidUnchecked(source.inputA()))))),"Actual Mixer feedstock output lost its full solid/fluid bill");
            }
            h.assertTrue(rows.size()==expected,"Biological mapper added unsupported alternative ingredients or dropped a real source row");
            var fractions=new ArrayList<Conversion>();map("HbmOilProcessingEMCMapper",record(fractions));var solvent=fluid("radiosolvent");var cholesterol=fluid("cholesterol");
            h.assertTrue(fractions.stream().noneMatch(row->row.output().equals(solvent))&&fractions.stream().anyMatch(row->row.output().equals(cholesterol)&&row.count()==50
                    &&row.inputs().equals(Map.of(fluidUnchecked("egg"),100,solvent,-50))),"Actual egg fractionation repriced returned solvent or omitted its negative reservation");
            var graph=graph();anchorFeed(graph,item(new ItemStack(Items.EGG)),32);anchorFeed(graph,fluid("radiosolvent"),1);
            anchorFeed(graph,item(new ItemStack(Items.COD)),3200);anchorFeed(graph,item(new ItemStack(Items.SUNFLOWER)),3200);
            map("HbmMixerFeedstockEMCMapper",graph.collector());map("HbmOilProcessingEMCMapper",graph.collector());map("HbmReformingEMCMapper",graph.collector());var prices=values(graph);
            exact(h,prices,fluid("egg"),133,250,"egg32+solvent500→1000EGG");exact(h,prices,fluid("radiosolvent"),1,1,"unchanged returned source solvent");
            exact(h,prices,fluid("cholesterol"),8,125,"actual cholesterol after fixed returned-solvent reservation");
            for(var product:new String[]{"estradiol","reformgas","hydrogen"})exact(h,prices,fluid(product),8,125,"actual cholesterol Reformer coproduct "+product);
            exact(h,prices,fluid("fishoil"),32,1,"actual raw fish source");exact(h,prices,fluid("sunfloweroil"),32,1,"actual single sunflower source");
            h.assertTrue(1000L*133==532L*250&&500L*8+500L*125==532L*125,"Full egg/solvent transaction did not conserve its actual532EMC source bill");
        }}finally{config.projectEPolicy=previous;}h.succeed();
    }
    private static Object fluidUnchecked(Fluid value){try{return fluid(value);}catch(Exception failure){throw new AssertionError(failure);}}
    private static Object fluidUnchecked(String value){try{return fluid(value);}catch(Exception failure){throw new AssertionError(failure);}}
}
