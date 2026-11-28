package com.hbm_m.gametest;

import com.hbm_m.config.ModClothConfig;
import com.hbm_m.item.ModItems;
import java.lang.reflect.Proxy;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Optional ProjectE regression with its actual collector and hidden sub-unit arithmetic. */
@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class OilProcessingEmcGameTests {
    private record Conversion(int count, Object output, Map<?, ?> inputs) {}
    private static Class<?> collectorClass() throws ClassNotFoundException {
        return Class.forName("moze_intel.projecte.api.mapper.collector.IMappingCollector");
    }
    private static Object fluid(String path) throws ReflectiveOperationException {
        return Class.forName("moze_intel.projecte.api.nss.NSSFluid").getMethod("createFluid", ResourceLocation.class)
                .invoke(null, ResourceLocation.fromNamespaceAndPath("hbm_m", path));
    }
    private static Object sulfur() throws ReflectiveOperationException {
        return Class.forName("moze_intel.projecte.api.nss.NSSItem").getMethod("createItem", ItemStack.class)
                .invoke(null, new ItemStack(ModItems.SULFUR.get()));
    }
    private static void addActual(Object collector) throws ReflectiveOperationException {
        var type = Class.forName("com.hbm_m.compat.projecte.HbmOilProcessingEMCMapper");
        var method = type.getDeclaredMethod("addActualMappings", collectorClass()); method.setAccessible(true);
        method.invoke(null, collector);
    }

    @GameTest(template = "empty", batch = "oil_emc")
    public static void actualOilCoefficientsReserveSulfurAndRespectAllThreePoliciesWithoutAnchors(GameTestHelper h) throws Exception {
        if (!Boolean.getBoolean("hbm_m.expectProjectE")) { h.succeed(); return; }
        var type = Class.forName("com.hbm_m.compat.projecte.HbmOilProcessingEMCMapper");
        var mapper = type.getConstructor().newInstance();
        var available = type.getMethod("isAvailable");
        var config = ModClothConfig.get(); var previous = config.projectEPolicy;
        try {
            for (var policy : ModClothConfig.ProjectEPolicy.values()) {
                config.projectEPolicy = policy;
                var conversions = new ArrayList<Conversion>();
                var collector = Proxy.newProxyInstance(collectorClass().getClassLoader(), new Class<?>[]{collectorClass()}, (proxy, method, args) -> {
                    if (method.getName().equals("addConversion") && args[2] instanceof Map<?, ?> inputs) {
                        conversions.add(new Conversion((Integer) args[0], args[1], Map.copyOf(inputs))); return null;
                    }
                    if (method.getName().equals("toString")) return "HBM oil test collector";
                    if (method.getName().equals("hashCode")) return System.identityHashCode(proxy);
                    if (method.getName().equals("equals")) return proxy == args[0];
                    throw new AssertionError("Oil mapping changed anchors or used an unaccounted operation: " + method);
                });
                addActual(collector);
                boolean enabled = policy != ModClothConfig.ProjectEPolicy.OFF;
                h.assertTrue((boolean) available.invoke(mapper) && conversions.isEmpty() != enabled,
                        "Oil mapping leaked across active/OFF policy gates: " + policy);
                if (!enabled) continue;
                var crude = fluid("crude_oil"); var sulfur = sulfur();
                for (String output : List.of("heavyoil", "naphtha", "lightoil", "petroleum")) {
                    var target = fluid(output);
                    h.assertTrue(conversions.stream().anyMatch(c -> c.output().equals(target) && c.count() == 1000
                            && c.inputs().size() == 2 && Integer.valueOf(1000).equals(c.inputs().get(crude))
                            && Integer.valueOf(-1).equals(c.inputs().get(sulfur))),
                            "Full actual refinery cycle omitted its sulfur reservation: " + output);
                }
                var light = fluid("lightoil");
                for (String output : List.of("diesel", "kerosene")) {
                    var target = fluid(output);
                    h.assertTrue(conversions.stream().anyMatch(c -> c.output().equals(target) && c.count() == 100
                            && c.inputs().size() == 1 && Integer.valueOf(100).equals(c.inputs().get(light))),
                            "Passive fractionation duplicated full input cost across coproducts: " + output);
                }
                h.assertTrue(conversions.stream().noneMatch(c -> c.output().equals(sulfur)),
                        "The refinery granted its solid value twice");
            }
        } finally { config.projectEPolicy = previous; }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "oil_emc")
    public static void realProjectEHiddenFractionsConserveTheCoupledRefineryAndKeroseneChain(GameTestHelper h) throws Exception {
        if (!Boolean.getBoolean("hbm_m.expectProjectE")) { h.succeed(); return; }
        var config = ModClothConfig.get(); var previous = config.projectEPolicy;
        try {
            config.projectEPolicy = ModClothConfig.ProjectEPolicy.PERMISSIVE;
            var arithmeticType = Class.forName("moze_intel.projecte.api.mapper.arithmetic.IValueArithmetic");
            var hidden = Class.forName("moze_intel.projecte.emc.arithmetic.HiddenBigFractionArithmetic").getConstructor().newInstance();
            var graphType = Class.forName("moze_intel.projecte.emc.SimpleGraphMapper");
            var graph = graphType.getConstructor(arithmeticType).newInstance(hidden);
            var extended = Class.forName("moze_intel.projecte.api.mapper.collector.IExtendedMappingCollector");
            var adapter = Class.forName("moze_intel.projecte.emc.collector.LongToBigFractionCollector").getConstructor(extended).newInstance(graph);
            var setValue = collectorClass().getMethod("setValueBefore", Object.class, Comparable.class);
            setValue.invoke(adapter, fluid("crude_oil"), 1L);
            setValue.invoke(adapter, sulfur(), 64L);
            // Deliberately install the pre-existing chemical500mB pool at2EMC:
            // the genuine refinery route must lower it instead of permitting
            // the actual1000mB refinery pool plus64EMC sulfur to yield1064.
            var add = collectorClass().getMethod("addConversion", int.class, Object.class, Map.class);
            for (String output : List.of("naphtha", "lightoil", "petroleum")) {
                var feed = new java.util.HashMap<Object, Integer>(); feed.put(fluid("crude_oil"), 1000);
                add.invoke(adapter, 500, fluid(output), feed);
            }
            addActual(adapter);
            @SuppressWarnings("unchecked") var values = (Map<Object, Object>) graphType.getMethod("generateValues").invoke(graph);
            for (String output : List.of("heavyoil", "naphtha", "lightoil", "petroleum", "diesel", "kerosene")) {
                var value = values.get(fluid(output));
                h.assertTrue(value != null, "Actual ProjectE solver lost an oil coproduct: " + output);
                var numerator = (BigInteger) value.getClass().getMethod("getNumerator").invoke(value);
                var denominator = (BigInteger) value.getClass().getMethod("getDenominator").invoke(value);
                h.assertTrue(numerator.equals(BigInteger.valueOf(117)) && denominator.equals(BigInteger.valueOf(125)),
                        "Sub-unit oil cost was truncated or duplicated by actual ProjectE arithmetic: " + output + "=" + value);
            }
            // Four actual fractions total1000mB:1000*(117/125)+64=1000.
            h.assertTrue(BigInteger.valueOf(1000).multiply(BigInteger.valueOf(117))
                    .add(BigInteger.valueOf(64).multiply(BigInteger.valueOf(125)))
                    .equals(BigInteger.valueOf(1000).multiply(BigInteger.valueOf(125))), "Oil coproduct conservation arithmetic changed");
        } finally { config.projectEPolicy = previous; }
        h.succeed();
    }
}

