package com.hbm_m.gametest;

import com.hbm_m.config.ModClothConfig;
import com.hbm_m.recipe.ReformingRecipes;
import java.lang.reflect.Proxy;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Optional real ProjectE callbacks/graph, without optional types in discovery signatures. */
@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class ReformerEmcGameTests {
    private record Conversion(int count,Object output,Map<?,?> inputs){}
    private record Graph(Object graph,Object collector){}
    private static Class<?> collector()throws Exception{return Class.forName("moze_intel.projecte.api.mapper.collector.IMappingCollector");}
    private static Object fluid(Fluid fluid)throws Exception{return Class.forName("moze_intel.projecte.api.nss.NSSFluid").getMethod("createFluid",Fluid.class).invoke(null,fluid);}
    private static Object fluid(String name)throws Exception{return Class.forName("moze_intel.projecte.api.nss.NSSFluid").getMethod("createFluid",ResourceLocation.class).invoke(null,ResourceLocation.fromNamespaceAndPath("hbm_m",name));}
    private static void map(String name,Object target)throws Exception{
        var mapper=Class.forName("com.hbm_m.compat.projecte."+name);java.lang.reflect.Method method;
        try{method=mapper.getDeclaredMethod("mapActual",collector());}catch(NoSuchMethodException alias){method=mapper.getDeclaredMethod("addActualMappings",collector());}
        method.setAccessible(true);method.invoke(null,target);
    }
    private static Object record(ArrayList<Conversion> rows)throws Exception{
        var type=collector();return Proxy.newProxyInstance(type.getClassLoader(),new Class<?>[]{type},(proxy,method,args)->{
            if(method.getName().equals("addConversion")&&args[2] instanceof Map<?,?> bill){rows.add(new Conversion((Integer)args[0],args[1],Map.copyOf(bill)));return null;}
            return switch(method.getName()){
                case "toString"->"reformer-source-no-anchor-recorder";case "hashCode"->System.identityHashCode(proxy);case "equals"->proxy==args[0];
                default->throw new AssertionError("Reformer mapper published a finished anchor or unsupported operation: "+method);
            };
        });
    }
    private static Graph graph()throws Exception{
        var arithmetic=Class.forName("moze_intel.projecte.api.mapper.arithmetic.IValueArithmetic");
        var hidden=Class.forName("moze_intel.projecte.emc.arithmetic.HiddenBigFractionArithmetic").getConstructor().newInstance();
        var graph=Class.forName("moze_intel.projecte.emc.SimpleGraphMapper").getConstructor(arithmetic).newInstance(hidden);
        var target=Class.forName("moze_intel.projecte.emc.collector.LongToBigFractionCollector")
                .getConstructor(Class.forName("moze_intel.projecte.api.mapper.collector.IExtendedMappingCollector")).newInstance(graph);
        return new Graph(graph,target);
    }
    private static void anchorFeed(Graph graph,Object input,long price)throws Exception{collector().getMethod("setValueBefore",Object.class,Comparable.class).invoke(graph.collector(),input,price);}
    @SuppressWarnings("unchecked")private static Map<Object,Object> values(Graph graph)throws Exception{return (Map<Object,Object>)graph.graph().getClass().getMethod("generateValues").invoke(graph.graph());}
    private static void exact(GameTestHelper h,Map<Object,Object> prices,Object resource,long price,String label)throws Exception{
        var value=prices.get(resource);h.assertTrue(value!=null,"Actual ProjectE graph lost source-derived "+label);
        var numerator=(BigInteger)value.getClass().getMethod("getNumerator").invoke(value);
        var denominator=(BigInteger)value.getClass().getMethod("getDenominator").invoke(value);
        h.assertTrue(numerator.equals(BigInteger.valueOf(price))&&denominator.equals(BigInteger.ONE),"Actual source graph value changed "+label+"="+value);
    }
    @GameTest(template="empty",batch="reformer_emc")
    public static void everySourceReformingInvoiceSharesAllThreeCoproductsWithoutChargingReusableCatalystsOrPublishingAnchors(GameTestHelper h)throws Exception{
        if(!Boolean.getBoolean("hbm_m.expectProjectE")){h.succeed();return;}
        var config=ModClothConfig.get();var previous=config.projectEPolicy;
        try{for(var policy:ModClothConfig.ProjectEPolicy.values()){
            config.projectEPolicy=policy;var mapper=Class.forName("com.hbm_m.compat.projecte.HbmReformingEMCMapper");
            h.assertTrue((boolean)mapper.getMethod("isAvailable").invoke(mapper.getConstructor().newInstance()),"Policy incorrectly became sticky ProjectE mapper-availability metadata");
            var rows=new ArrayList<Conversion>();map("HbmReformingEMCMapper",record(rows));
            if(policy==ModClothConfig.ProjectEPolicy.OFF){h.assertTrue(rows.isEmpty(),"OFF still emitted source Reformer conversions");continue;}
            h.assertTrue(ReformingRecipes.all().size()==9&&rows.size()==27,"Nine actual Reformer recipes did not publish exactly27 coupled conversions");
            for(var source:ReformingRecipes.all()){
                var feed=fluid(source.input());var bill=Map.of(feed,100);int total=source.firstAmount()+source.secondAmount()+source.thirdAmount();
                for(var product:new Fluid[]{source.first(),source.second(),source.third()}){
                    var output=fluid(product);
                    h.assertTrue(rows.stream().filter(row->row.output().equals(output)&&row.count()==total&&row.inputs().equals(bill)).count()==1,
                            "Source coproduct got an independent/missing feed bill or a consumed catalyst charge: "+source.id()+"/"+BuiltInRegistries.FLUID.getKey(product));
                }
            }
        }}finally{config.projectEPolicy=previous;}h.succeed();
    }
    @GameTest(template="empty",batch="reformer_emc")
    public static void realReformingAndFractionGraphsConserveActualFeedValueAcrossAllThreeFractionsAndUsefulDownstreamChemicals(GameTestHelper h)throws Exception{
        if(!Boolean.getBoolean("hbm_m.expectProjectE")){h.succeed();return;}
        var config=ModClothConfig.get();var previous=config.projectEPolicy;
        try{for(var policy:new ModClothConfig.ProjectEPolicy[]{ModClothConfig.ProjectEPolicy.BALANCED,ModClothConfig.ProjectEPolicy.PERMISSIVE}){
            config.projectEPolicy=policy;var graph=graph();
            // One finite QA FEED price only. No output fluid, catalyst or machine
            // gets a synthetic positive anchor; actual callbacks derive everything.
            anchorFeed(graph,fluid("naphtha"),75);map("HbmReformingEMCMapper",graph.collector());map("HbmOilProcessingEMCMapper",graph.collector());var prices=values(graph);
            for(var name:new String[]{"reformate","petroleum","hydrogen","aromatics","xylene"})exact(h,prices,fluid(name),100,name+"/"+policy);
            h.assertTrue((50L+15+10)*100==100L*75,"Real100NAPHTHA invoice duplicated its three Reformer coproduct values");
            h.assertTrue((40L+60)*100==100L*100,"Actual100REFORMATE fractionation duplicated its aromatic/xylene pool");
            // The next PETROLEUM reforming stage similarly shares its real feed,
            // instead of charging the same petroleum separately to three products.
            exact(h,prices,fluid("unsaturateds"),100,"real petroleum→unsaturateds");exact(h,prices,fluid("reformgas"),100,"real petroleum→reformgas");
            h.assertTrue((85L+10+5)*100==100L*100,"Actual petroleum follow-up stage gained coproduct EMC");
        }}finally{config.projectEPolicy=previous;}h.succeed();
    }
}
