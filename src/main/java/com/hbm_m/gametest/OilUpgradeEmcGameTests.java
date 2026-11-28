package com.hbm_m.gametest;

import com.hbm_m.blockentity.machines.MachineRefineryBlockEntity;
import com.hbm_m.config.ModClothConfig;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.item.ModItems;
import com.hbm_m.recipe.HydrotreatingRecipes;
import com.hbm_m.recipe.VacuumDistillRecipes;
import java.lang.reflect.Proxy;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Optional actual ProjectE collector/solver, never an assertion about prices from a mocked graph. */
@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class OilUpgradeEmcGameTests {
    private record Conversion(int count,Object output,Map<?,?> bill){}
    private record Graph(Object graph,Object collector){}
    private record Fraction(BigInteger numerator,BigInteger denominator){
        Fraction times(long amount){return new Fraction(numerator.multiply(BigInteger.valueOf(amount)),denominator);}
        Fraction plus(Fraction value){return new Fraction(numerator.multiply(value.denominator).add(value.numerator.multiply(denominator)),denominator.multiply(value.denominator));}
        boolean atMost(long value){return numerator.compareTo(denominator.multiply(BigInteger.valueOf(value)))<=0;}
    }
    private static Class<?> collector()throws Exception{return Class.forName("moze_intel.projecte.api.mapper.collector.IMappingCollector");}
    private static Object fluid(Fluid value)throws Exception{return Class.forName("moze_intel.projecte.api.nss.NSSFluid").getMethod("createFluid",Fluid.class).invoke(null,value);}
    private static Object fluid(String path)throws Exception{return Class.forName("moze_intel.projecte.api.nss.NSSFluid").getMethod("createFluid",ResourceLocation.class).invoke(null,ResourceLocation.fromNamespaceAndPath("hbm_m",path));}
    private static Object item(ItemStack value)throws Exception{return Class.forName("moze_intel.projecte.api.nss.NSSItem").getMethod("createItem",ItemStack.class).invoke(null,value.copyWithCount(1));}
    private static void map(String name,Object target)throws Exception{
        var type=Class.forName("com.hbm_m.compat.projecte."+name);java.lang.reflect.Method method;
        try{method=type.getDeclaredMethod("mapActual",collector());}catch(NoSuchMethodException alias){method=type.getDeclaredMethod("addActualMappings",collector());}
        method.setAccessible(true);method.invoke(null,target);
    }
    private static Object recorder(List<Conversion> rows)throws Exception{
        return Proxy.newProxyInstance(collector().getClassLoader(),new Class<?>[]{collector()},(proxy,method,args)->{
            if(method.getName().equals("addConversion")&&args[2] instanceof Map<?,?> bill){rows.add(new Conversion((Integer)args[0],args[1],Map.copyOf(bill)));return null;}
            return switch(method.getName()){case "toString"->"oil-upgrade-no-anchor-recorder";case "hashCode"->System.identityHashCode(proxy);case "equals"->proxy==args[0];default->throw new AssertionError("Unexpected oil anchor or operation: "+method);};
        });
    }
    private static Graph graph()throws Exception{
        var arithmetic=Class.forName("moze_intel.projecte.api.mapper.arithmetic.IValueArithmetic");
        var hidden=Class.forName("moze_intel.projecte.emc.arithmetic.HiddenBigFractionArithmetic").getConstructor().newInstance();
        var graph=Class.forName("moze_intel.projecte.emc.SimpleGraphMapper").getConstructor(arithmetic).newInstance(hidden);
        var adapter=Class.forName("moze_intel.projecte.emc.collector.LongToBigFractionCollector").getConstructor(Class.forName("moze_intel.projecte.api.mapper.collector.IExtendedMappingCollector")).newInstance(graph);
        return new Graph(graph,adapter);
    }
    private static void anchor(Graph graph,Object source,long value)throws Exception{collector().getMethod("setValueBefore",Object.class,Comparable.class).invoke(graph.collector(),source,value);}
    @SuppressWarnings("unchecked") private static Map<Object,Object> values(Graph graph)throws Exception{return (Map<Object,Object>)graph.graph().getClass().getMethod("generateValues").invoke(graph.graph());}
    private static Fraction price(GameTestHelper h,Map<Object,Object> prices,Object value)throws Exception{
        var actual=prices.get(value);h.assertTrue(actual!=null,"Actual ProjectE solver lost source-derived "+value);
        return new Fraction((BigInteger)actual.getClass().getMethod("getNumerator").invoke(actual),(BigInteger)actual.getClass().getMethod("getDenominator").invoke(actual));
    }
    private static void exact(GameTestHelper h,Map<Object,Object> prices,Object target,long numerator,long denominator)throws Exception{
        var value=price(h,prices,target);h.assertTrue(value.numerator.multiply(BigInteger.valueOf(denominator)).equals(value.denominator.multiply(BigInteger.valueOf(numerator))),"Wrong actual fraction for "+target+": "+value);
    }
    @GameTest(template="empty",batch="oil_upgrade_emc")
    public static void actualPressureFacilitiesAndSourceMixerInvoicesConserveEveryProductAndRespectOff(GameTestHelper h)throws Exception{
        if(!Boolean.getBoolean("hbm_m.expectProjectE")){h.succeed();return;}var config=ModClothConfig.get();var before=config.projectEPolicy;
        try{for(var policy:ModClothConfig.ProjectEPolicy.values()){
            config.projectEPolicy=policy;var rows=new ArrayList<Conversion>();map("HbmOilUpgradeEMCMapper",recorder(rows));
            if(policy==ModClothConfig.ProjectEPolicy.OFF){h.assertTrue(rows.isEmpty(),"OFF emitted oil-upgrading mappings");continue;}
            h.assertTrue(VacuumDistillRecipes.all().size()==2&&HydrotreatingRecipes.all().size()==6,"Actual source facility catalogs are not2+6");
            for(var source:VacuumDistillRecipes.all()){
                var bill=Map.of(fluid(source.input()),100);int units=source.outputs().stream().mapToInt(VacuumDistillRecipes.Output::amount).sum();
                for(var output:source.outputs()){var target=fluid(output.fluid());h.assertTrue(rows.stream().anyMatch(r->r.count()==units&&r.output().equals(target)&&r.bill().equals(bill)),"Vacuum duplicated/missed its four-output source invoice");}
            }
            for(var source:HydrotreatingRecipes.all()){
                var bill=new HashMap<Object,Integer>();bill.put(fluid(source.input()),100);bill.put(fluid("hydrogen"),source.hydrogenAmount());
                for(var output:List.of(source.first(),source.second())){var target=fluid(output);h.assertTrue(rows.stream().anyMatch(r->r.count()==source.firstAmount()+source.secondAmount()&&r.output().equals(target)&&r.bill().equals(bill)),"Hydro discarded hydrogen/reused a full independent product invoice");}
            }
            var reformate=fluid("reformate");
            for(var pair:List.of(List.of("diesel","diesel_reform"),List.of("diesel_crack","diesel_crack_reform"))){
                var feed=fluid(pair.get(0));var product=fluid(pair.get(1));h.assertTrue(rows.stream().anyMatch(r->r.count()==1000&&r.output().equals(product)&&r.bill().equals(Map.of(feed,900,reformate,100))),"Restored900:100Mixer blend lost its real bill");
            }
            var lye=fluid("lye");var water=fluid(Fluids.WATER);var wood=item(new ItemStack(ModItems.WOOD_ASH_POWDER.get()));
            var lyeBill=rows.stream().filter(r->r.output().equals(lye)).findFirst().orElseThrow();
            h.assertTrue(lyeBill.count()==100&&lyeBill.bill().size()==2&&Integer.valueOf(100).equals(lyeBill.bill().get(water)),"Lye omitted actual vanilla water");
            var group=lyeBill.bill().keySet().stream().filter(key->!key.equals(water)).findFirst().orElseThrow();
            h.assertTrue(rows.stream().anyMatch(r->r.output().equals(group)&&r.count()==1&&r.bill().equals(Map.of(wood,1))),"Lye received a fake wood-ash seed instead of the real item");
            h.assertTrue(rows.size()==24,"Oil upgrade mapper emitted unknown conversions/anchors or consumed reusable catalyst");
        }}finally{config.projectEPolicy=before;}h.succeed();
    }
    @GameTest(template="empty",batch="oil_upgrade_emc")
    public static void realHiddenFractionGraphPricesUpgradingAndBothDieselBlendsWithoutPressureOrEnergyAnchors(GameTestHelper h)throws Exception{
        if(!Boolean.getBoolean("hbm_m.expectProjectE")){h.succeed();return;}var config=ModClothConfig.get();var before=config.projectEPolicy;
        try{
            config.projectEPolicy=ModClothConfig.ProjectEPolicy.BALANCED;var graph=graph();
            anchor(graph,fluid("crude_oil"),1);anchor(graph,fluid("hydrogen"),2);anchor(graph,fluid("diesel"),4);anchor(graph,fluid("diesel_crack"),5);
            anchor(graph,fluid(Fluids.WATER),1);anchor(graph,item(new ItemStack(ModItems.WOOD_ASH_POWDER.get())),32);
            map("HbmOilUpgradeEMCMapper",graph.collector());var prices=values(graph);
            for(var output:List.of("heavyoil_vacuum","reformate","lightoil_vacuum","sourgas"))exact(h,prices,fluid(output),1,1);
            // Actual ProjectE HiddenBigFractionArithmetic.div keeps values in
            // [0,1) fractional, but truncates values>=1 through longValue().
            // Thus110/105,3700/1000,4600/1000 and132/100 become1,3,4,1.
            // The exact collector invoices above remain110,3700,4600 and132;
            // do not replace production quantities to force unrounded prices.
            exact(h,prices,fluid("crude_oil"),1,1);exact(h,prices,fluid("hydrogen"),2,1);
            exact(h,prices,fluid("oil_ds"),1,1);exact(h,prices,fluid("diesel_reform"),3,1);exact(h,prices,fluid("diesel_crack_reform"),4,1);exact(h,prices,fluid("lye"),1,1);
            var hydro=price(h,prices,fluid("oil_ds")).times(90).plus(price(h,prices,fluid("sourgas")).times(15));
            h.assertTrue(hydro.atMost(110),"Actual hydro products exceeded oil100+hydrogen5*2");
            h.assertTrue(price(h,prices,fluid("reformate")).times(100).atMost(100),"Actual vacuum products exceeded one finite oil invoice");
        }finally{config.projectEPolicy=before;}h.succeed();
    }
    @GameTest(template="empty",batch="oil_upgrade_emc")
    public static void restoredRefineryTarsReceiveOneSharedSourcePoolRatherThanUnpricedNegativeCycles(GameTestHelper h)throws Exception{
        if(!Boolean.getBoolean("hbm_m.expectProjectE")){h.succeed();return;}var config=ModClothConfig.get();var before=config.projectEPolicy;
        try{for(var policy:ModClothConfig.ProjectEPolicy.values()){
            config.projectEPolicy=policy;var rows=new ArrayList<Conversion>();map("HbmOilProcessingEMCMapper",recorder(rows));
            if(policy==ModClothConfig.ProjectEPolicy.OFF){h.assertTrue(rows.isEmpty(),"OFF emitted restored tar conversions");continue;}
            for(var feed:List.of(ModFluids.CRACKOIL.getSource(),ModFluids.OIL_DS.getSource(),ModFluids.CRACKOIL_DS.getSource())){
                var source=MachineRefineryBlockEntity.resolveRefineryRecipe(feed);var solid=source.solidByproduct();h.assertTrue(!solid.isEmpty(),"Actual refinery still drops its source tar");
                int total=solid.getCount();for(var amount:source.outputAmounts())total+=10*amount;int units=total;var bill=Map.of(fluid(feed),1000);var target=item(solid);
                h.assertTrue(rows.stream().anyMatch(r->r.count()==units&&r.output().equals(target)&&r.bill().equals(bill)),"New tar cannot get its first legitimate producer-derived value");
                for(var output:source.outputFluids()){var product=fluid(output);h.assertTrue(rows.stream().anyMatch(r->r.count()==units&&r.output().equals(product)&&r.bill().equals(bill)),"Refinery fluid did not share its solid's complete invoice");}
            }
            var graph=graph();for(var feed:List.of("crackoil","oil_ds","crackoil_ds"))anchor(graph,fluid(feed),1);
            map("HbmOilProcessingEMCMapper",graph.collector());var prices=values(graph);
            for(var feed:List.of(ModFluids.CRACKOIL.getSource(),ModFluids.OIL_DS.getSource(),ModFluids.CRACKOIL_DS.getSource())){
                var source=MachineRefineryBlockEntity.resolveRefineryRecipe(feed);var all=price(h,prices,item(source.solidByproduct())).times(source.solidByproduct().getCount());
                for(int i=0;i<source.outputFluids().length;i++)all=all.plus(price(h,prices,fluid(source.outputFluids()[i])).times(source.outputAmounts()[i]*10L));
                h.assertTrue(all.numerator.signum()>0&&all.atMost(1000),"Actual refinery tar+all liquids minted duplicate EMC");
            }
        }}finally{config.projectEPolicy=before;}h.succeed();
    }
}
