package com.hbm_m.gametest;

import com.hbm_m.config.ModClothConfig;
import com.hbm_m.inventory.material.MaterialType;
import com.hbm_m.item.ModItems;
import java.lang.reflect.Proxy;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** No optional ProjectE types in common class signatures: vanilla-only GameTest discovery must remain safe. */
@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class MoltenAlloyEmcGameTests {
    private record Conversion(int count,Object output,Map<?,?> bill){}
    private static Class<?> collector()throws Exception{return Class.forName("moze_intel.projecte.api.mapper.collector.IMappingCollector");}
    private static Class<?> mapper()throws Exception{return Class.forName("com.hbm_m.compat.projecte.HbmMoltenAlloyEMCMapper");}
    private static Object nss(ItemStack stack)throws Exception{return Class.forName("moze_intel.projecte.api.nss.NSSItem").getMethod("createItem",ItemStack.class).invoke(null,stack);}
    private static Object token(MaterialType material)throws Exception{var method=mapper().getDeclaredMethod("materialToken",MaterialType.class);method.setAccessible(true);return method.invoke(null,material);}
    private static void map(Object collector)throws Exception{var method=mapper().getDeclaredMethod("mapActual",collector());method.setAccessible(true);method.invoke(null,collector);}
    @GameTest(template="pwr_vessel",batch="fusion_emc")
    public static void actualExactAlloyCoefficientsRetainSourceNuggetsAndStrictPolicyAndStateBoundaries(GameTestHelper h)throws Exception{
        if(!Boolean.getBoolean("hbm_m.expectProjectE")){h.succeed();return;}
        var config=ModClothConfig.get();var previous=config.projectEPolicy;
        try{for(var policy:ModClothConfig.ProjectEPolicy.values()){
            config.projectEPolicy=policy;var conversions=new ArrayList<Conversion>();
            Object collector=Proxy.newProxyInstance(collector().getClassLoader(),new Class<?>[]{collector()},(proxy,method,args)->{
                if(method.getName().equals("addConversion")&&args[2] instanceof Map<?,?> bill){conversions.add(new Conversion((Integer)args[0],args[1],Map.copyOf(bill)));return null;}
                if(method.getName().equals("toString"))return "exact-alloy-collector";if(method.getName().equals("hashCode"))return System.identityHashCode(proxy);if(method.getName().equals("equals"))return proxy==args[0];
                throw new AssertionError("Exact alloy mapping published a price anchor or unaccounted operation: "+method);
            });map(collector);
            h.assertTrue((boolean)mapper().getMethod("isAvailable").invoke(mapper().getConstructor().newInstance())
                    &&conversions.isEmpty()!=(policy==ModClothConfig.ProjectEPolicy.PERMISSIVE),"Exact molten mapping leaked acrossOFF/BALANCED or used persistent policy availability");
            if(policy!=ModClothConfig.ProjectEPolicy.PERMISSIVE)continue;
            var bi=token(MaterialType.BISMUTH);var sr=token(MaterialType.STRONTIUM);var ca=token(MaterialType.CALCIUM);var cu=token(MaterialType.COPPER);var bscco=token(MaterialType.BSCCO);
            h.assertTrue(conversions.stream().anyMatch(c->c.output().equals(bscco)&&c.count()==9000&&c.bill().size()==4
                    &&Integer.valueOf(2000).equals(c.bill().get(bi))&&Integer.valueOf(2000).equals(c.bill().get(sr))&&Integer.valueOf(2000).equals(c.bill().get(ca))&&Integer.valueOf(3000).equals(c.bill().get(cu))),"BSCCO economic coefficient lost the exact2/2/2/3 source nugget proportions");
            var nugget=nss(new ItemStack(ModItems.NUGGET_COPPER.get()));
            h.assertTrue(conversions.stream().anyMatch(c->c.output().equals(cu)&&c.count()==1000&&Integer.valueOf(1).equals(c.bill().get(nugget))),"One real copper nugget was truncated to999ninth-mB during mapping");
            var wire=nss(new ItemStack(ModItems.WIRE_DENSE_BSCCO.get()));
            h.assertTrue(conversions.stream().anyMatch(c->c.output().equals(wire)&&c.count()==1&&c.bill().size()==1&&Integer.valueOf(9000).equals(c.bill().get(bscco))),"Real one-ingot BSCCO dense-wire mold bill changed");
            h.assertTrue(conversions.stream().anyMatch(c->c.output().equals(nugget)&&c.count()==9&&Integer.valueOf(9000).equals(c.bill().get(cu))),"Economic nugget casting retained an111mB/one-nugget mass gain");
            var allowed=mapper().getDeclaredMethod("ownedOutput",ItemStack.class);allowed.setAccessible(true);
            for(var item:List.of(ModItems.BLOWTORCH.get(),ModItems.ACETYLENE_TORCH.get(),ModItems.WATZ_PELLETS.values().iterator().next().get()))
                h.assertTrue(!(boolean)allowed.invoke(null,new ItemStack(item)),"Stateful/noEMC output bypassed exact molten casting policy");
        }}finally{config.projectEPolicy=previous;}h.succeed();
    }
    @GameTest(template="pwr_vessel",batch="fusion_emc")
    public static void realHiddenFractionsCarrySubUnitMaterialCostsThroughAlloyingWithoutRoundingOrGain(GameTestHelper h)throws Exception{
        if(!Boolean.getBoolean("hbm_m.expectProjectE")){h.succeed();return;}
        var config=ModClothConfig.get();var previous=config.projectEPolicy;
        try{
            config.projectEPolicy=ModClothConfig.ProjectEPolicy.PERMISSIVE;
            var arithmetic=Class.forName("moze_intel.projecte.api.mapper.arithmetic.IValueArithmetic");
            var hidden=Class.forName("moze_intel.projecte.emc.arithmetic.HiddenBigFractionArithmetic").getConstructor().newInstance();
            var graphType=Class.forName("moze_intel.projecte.emc.SimpleGraphMapper");var graph=graphType.getConstructor(arithmetic).newInstance(hidden);
            var extended=Class.forName("moze_intel.projecte.api.mapper.collector.IExtendedMappingCollector");
            var adapter=Class.forName("moze_intel.projecte.emc.collector.LongToBigFractionCollector").getConstructor(extended).newInstance(graph);
            var set=collector().getMethod("setValueBefore",Object.class,Comparable.class);
            // Controlled test source prices only, never production anchors.
            set.invoke(adapter,nss(new ItemStack(ModItems.NUGGET_BISMUTH.get())),9L);set.invoke(adapter,nss(new ItemStack(ModItems.NUGGET_STRONTIUM.get())),18L);
            set.invoke(adapter,nss(new ItemStack(ModItems.NUGGET_CALCIUM.get())),27L);set.invoke(adapter,nss(new ItemStack(ModItems.NUGGET_COPPER.get())),36L);
            map(adapter);
            @SuppressWarnings("unchecked") var values=(Map<Object,Object>)graphType.getMethod("generateValues").invoke(graph);
            var wire=values.get(nss(new ItemStack(ModItems.WIRE_DENSE_BSCCO.get())));
            h.assertTrue(wire!=null,"Real fractional ProjectE solver lost the four-source BSCCO casting chain");
            var numerator=(BigInteger)wire.getClass().getMethod("getNumerator").invoke(wire);var denominator=(BigInteger)wire.getClass().getMethod("getDenominator").invoke(wire);
            h.assertTrue(numerator.equals(BigInteger.valueOf(216))&&denominator.equals(BigInteger.ONE),"Exact2*9+2*18+2*27+3*36 input value was truncated or duplicated: "+wire);
            var material=values.get(token(MaterialType.BSCCO));h.assertTrue(material!=null,"Virtual ninth-mB value was discarded before casting");
            var materialNum=(BigInteger)material.getClass().getMethod("getNumerator").invoke(material);var materialDen=(BigInteger)material.getClass().getMethod("getDenominator").invoke(material);
            h.assertTrue(materialNum.equals(BigInteger.valueOf(3))&&materialDen.equals(BigInteger.valueOf(125)),"Sub-unit BSCCO unit did not remain216/9000 through actual arithmetic: "+material);
        }finally{config.projectEPolicy=previous;}h.succeed();
    }
    @GameTest(template="pwr_vessel",batch="fusion_emc")
    public static void actualLoadedProjectEValuesReportFusionFeedstockAndFinishedCostsWithoutInventedAnchors(GameTestHelper h)throws Exception{
        if(!Boolean.getBoolean("hbm_m.expectProjectE")){h.succeed();return;}
        var proxy=Class.forName("moze_intel.projecte.api.ProjectEAPI").getMethod("getEMCProxy").invoke(null);
        var getValue=Class.forName("moze_intel.projecte.api.proxy.IEMCProxy").getMethod("getValue",ItemStack.class);
        var values=new java.util.LinkedHashMap<String,Long>();
        var items=List.of(ModItems.getPowder(com.hbm_m.item.tags_and_tiers.ModIngots.CALCIUM).get(),ModItems.getIngot(com.hbm_m.item.tags_and_tiers.ModIngots.CALCIUM).get(),
                ModItems.NUGGET_CALCIUM.get(),ModItems.getIngot(com.hbm_m.item.tags_and_tiers.ModIngots.STRONTIUM).get(),ModItems.NUGGET_STRONTIUM.get(),ModItems.NUGGET_BISMUTH.get(),
                ModItems.NUGGET_COPPER.get(),ModItems.getIngot(com.hbm_m.item.tags_and_tiers.ModIngots.BSCCO).get(),ModItems.WIRE_DENSE_BSCCO.get(),
                com.hbm_m.block.ModBlocks.FUSION_COMPONENT.get().asItem(),com.hbm_m.block.ModBlocks.KLYSTRON.get().asItem());
        for(var item:items){long value=((Number)getValue.invoke(proxy,new ItemStack(item))).longValue();h.assertTrue(value>=0,"Actual ProjectE value was negative");values.put(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item).toString(),value);}
        com.hbm_m.main.MainRegistry.LOGGER.info("HBM_FUSION_EMC_SOURCES policy={} values={} zeroMeansUnpricedNotSurvivalMissing=true",ModClothConfig.get().projectEPolicy,values);
        h.succeed();
    }
}
