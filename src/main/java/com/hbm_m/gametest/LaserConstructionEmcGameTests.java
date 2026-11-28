package com.hbm_m.gametest;

import com.google.gson.JsonParser;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.config.ModClothConfig;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.fekal_electric.ModBatteryItem;
import com.hbm_m.item.material.ItemCastMold;
import com.hbm_m.recipe.AssemblerRecipe;
import com.hbm_m.recipe.ChemicalPlantRecipe;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import net.minecraft.core.NonNullList;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Cost composition must never price charge-bearing batteries or invent molten-resource anchors. */
@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class LaserConstructionEmcGameTests {
    private record Conversion(int count, Object output, Map<?, ?> inputs) {}
    private static ResourceLocation id(String name) { return ResourceLocation.fromNamespaceAndPath("hbm_m", name); }
    private static Class<?> collectorType() throws ClassNotFoundException { return Class.forName("moze_intel.projecte.api.mapper.collector.IMappingCollector"); }
    private static Object recorder(List<Conversion> result) throws ClassNotFoundException {
        var type = collectorType();
        return Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, (proxy, method, args) -> {
            if (method.getName().equals("addConversion") && args[2] instanceof Map<?, ?> inputs) {
                result.add(new Conversion((Integer) args[0], args[1], Map.copyOf(inputs))); return null;
            }
            if (method.getName().equals("toString")) return "HBM laser cost test";
            if (method.getName().equals("hashCode")) return System.identityHashCode(proxy);
            if (method.getName().equals("equals")) return proxy == args[0];
            throw new AssertionError("Recipe-derived mapping changed a fixed value: " + method);
        });
    }
    private static Object nss(ItemStack stack) throws ReflectiveOperationException {
        return Class.forName("moze_intel.projecte.api.nss.NSSItem").getMethod("createItem", ItemStack.class).invoke(null, stack);
    }
    private static Object oxygen() throws ReflectiveOperationException {
        return Class.forName("moze_intel.projecte.api.nss.NSSFluid").getMethod("createFluid", ResourceLocation.class).invoke(null, id("oxygen"));
    }
    private static List<Conversion> compose(Collection<? extends Recipe<?>> recipes) throws ReflectiveOperationException {
        var result = new ArrayList<Conversion>();
        var helper = Class.forName("com.hbm_m.compat.projecte.HbmLaserMachineEMCMapper")
                .getDeclaredMethod("addRecipeMappings", collectorType(), Collection.class); helper.setAccessible(true);
        helper.invoke(null, recorder(result), recipes); return result;
    }
    private static AssemblerRecipe assembly(int gold) {
        return AssemblerRecipe.Serializer.INSTANCE.fromJson(id("test/tuned_fel"),
                JsonParser.parseString("""
                    {"duration":400,"power":100,
                     "ingredients":[{"item":"hbm_m:battery_lithium","count":3},{"item":"minecraft:gold_ingot","count":GOLD},{"item":"minecraft:iron_ingot","count":7}],
                     "output":{"item":"hbm_m:fel","count":2}}
                    """.replace("GOLD", Integer.toString(gold))).getAsJsonObject());
    }
    private static ChemicalPlantRecipe chemistry(int yield) {
        return ChemicalPlantRecipe.Serializer.INSTANCE.fromJson(id("test/tuned_lithium_battery"),
                JsonParser.parseString("""
                    {"duration":100,"power":1000,"item_inputs":[{"item":"minecraft:copper_ingot","count":4},{"item":"minecraft:coal","count":2}],
                     "fluid_inputs":[{"fluid":"hbm_m:oxygen","amount":250}],
                     "item_outputs":[{"item":"hbm_m:battery_lithium","count":YIELD}],"fluid_outputs":[]}
                    """.replace("YIELD", Integer.toString(yield))).getAsJsonObject());
    }

    @GameTest(template="empty", batch="laser_emc")
    public static void composedLithiumBatteryBillsUseExactLcmAndRejectAmbiguousOrStatefulRoutes(GameTestHelper h) throws Exception {
        if (!Boolean.getBoolean("hbm_m.expectProjectE")) { h.succeed(); return; }
        var config = ModClothConfig.get(); var old = config.projectEPolicy;
        try {
            var target = nss(new ItemStack(ModBlocks.FEL.get()));
            var battery = nss(new ItemStack(ModItems.BATTERY_LITHIUM.get()));
            var type = Class.forName("com.hbm_m.compat.projecte.HbmLaserMachineEMCMapper");
            var mapper = type.getConstructor().newInstance();
            for (var policy : ModClothConfig.ProjectEPolicy.values()) {
                config.projectEPolicy = policy;
                var found = compose(List.of(assembly(5), chemistry(2)));
                boolean enabled = policy == ModClothConfig.ProjectEPolicy.PERMISSIVE;
                h.assertTrue((boolean) type.getMethod("isAvailable").invoke(mapper) && found.isEmpty() != enabled,
                        "Laser battery composition bypassed its policy");
                if (!enabled) continue;
                var conversion = found.stream().filter(c -> c.output().equals(target)).findFirst().orElseThrow();
                //3 batteries/assembly and2/battery cycle:2assemblies+3chemical
                //cycles yield4FEL with no fractional or state-bearing battery.
                h.assertTrue(conversion.count() == 4 && conversion.inputs().size() == 5
                        && Integer.valueOf(10).equals(conversion.inputs().get(nss(new ItemStack(Items.GOLD_INGOT))))
                        && Integer.valueOf(14).equals(conversion.inputs().get(nss(new ItemStack(Items.IRON_INGOT))))
                        && Integer.valueOf(12).equals(conversion.inputs().get(nss(new ItemStack(Items.COPPER_INGOT))))
                        && Integer.valueOf(6).equals(conversion.inputs().get(nss(new ItemStack(Items.COAL))))
                        && Integer.valueOf(750).equals(conversion.inputs().get(oxygen()))
                        && !conversion.inputs().containsKey(battery) && found.stream().noneMatch(c -> c.output().equals(battery)),
                        "Actual tuned recipes lost material/oxygen coefficients or created transmutable battery state");
            }
            config.projectEPolicy = ModClothConfig.ProjectEPolicy.PERMISSIVE;
            var changed = compose(List.of(assembly(6), chemistry(4))).stream().filter(c -> c.output().equals(target)).findFirst().orElseThrow();
            h.assertTrue(changed.count() == 8
                    && Integer.valueOf(24).equals(changed.inputs().get(nss(new ItemStack(Items.GOLD_INGOT))))
                    && Integer.valueOf(28).equals(changed.inputs().get(nss(new ItemStack(Items.IRON_INGOT))))
                    && Integer.valueOf(12).equals(changed.inputs().get(nss(new ItemStack(Items.COPPER_INGOT)))),
                    "Changed recipe bills reused stale coefficients");
            var coproduct = chemistry(2); coproduct.getFluidOutputs().add(dev.architectury.fluid.FluidStack.create(com.hbm_m.inventory.fluid.ModFluids.STEAM.getSource(), 100));
            h.assertTrue(compose(List.of(assembly(5), coproduct)).isEmpty(), "Unreserved chemical coproduct was silently discarded");
            var stateful = chemistry(2); stateful.getItemOutputs().get(0).getOrCreateTag().putLong("energy", 123);
            h.assertTrue(compose(List.of(assembly(5), stateful)).isEmpty(), "State-bearing battery output was collapsed into a stateless cost");
            var overflow = new AssemblerRecipe(id("test/overflow_fel"), new ItemStack(ModBlocks.FEL.get()), NonNullList.create(),
                    List.of(new AssemblerRecipe.AssemblerInputSlot(Ingredient.of(ModItems.BATTERY_LITHIUM.get()), 3),
                            new AssemblerRecipe.AssemblerInputSlot(Ingredient.of(Items.GOLD_INGOT), Integer.MAX_VALUE)), 100, 100, null);
            h.assertTrue(compose(List.of(overflow, chemistry(2))).isEmpty(), "Overflowed material counts became an economic shortcut");
            var optedOut = assembly(5).getResultItem(null); optedOut.getOrCreateTag().putBoolean("test_state", true);
            var taggedMachine = new AssemblerRecipe(id("test/stateful_fel"), optedOut, NonNullList.create(), assembly(5).getInputDisplaySlots(), 100, 100, null);
            h.assertTrue(compose(List.of(taggedMachine, chemistry(2))).isEmpty(), "Stateful machine identity was collapsed by the composition mapper");
        } finally { config.projectEPolicy = old; }
        h.succeed();
    }

    private static long price(ItemStack stack) throws ReflectiveOperationException {
        var proxy = Class.forName("moze_intel.projecte.api.ProjectEAPI").getMethod("getEMCProxy").invoke(null);
        return ((Number) Class.forName("moze_intel.projecte.api.proxy.IEMCProxy").getMethod("getValue", ItemStack.class).invoke(proxy, stack)).longValue();
    }
    @GameTest(template="empty", batch="laser_emc")
    public static void actualRegisteredFelBillUsesChemistryWhileChargedAndEmptyBatteriesStayUnpriced(GameTestHelper h) throws Exception {
        if (!Boolean.getBoolean("hbm_m.expectProjectE")) { h.succeed(); return; }
        var empty = new ItemStack(ModItems.BATTERY_LITHIUM.get()); var charged = empty.copy(); ModBatteryItem.setEnergy(charged, 100000);
        h.assertTrue(ModBatteryItem.getEnergy(charged) == 100000 && price(empty) == 0 && price(charged) == 0,
                "Pricing the FEL made battery charge a transmutable source");
        if (ModClothConfig.get().projectEPolicy == ModClothConfig.ProjectEPolicy.PERMISSIVE) {
            var target = nss(new ItemStack(ModBlocks.FEL.get())); var battery = nss(empty);
            var oxygen = oxygen();
            var conversions = compose(h.getLevel().getRecipeManager().getRecipes());
            var route = conversions.stream().filter(c -> c.output().equals(target) && c.count() == 1
                    && Integer.valueOf(2000).equals(c.inputs().get(oxygen))).findFirst().orElseThrow();
            h.assertTrue(!route.inputs().containsKey(battery) && route.inputs().values().stream().mapToInt(v -> (Integer) v).sum() == 2140
                    && conversions.stream().noneMatch(c -> c.output().equals(battery)),
                    "Actual original FEL and battery bills were not composed exactly");
            h.assertTrue(price(new ItemStack(ModBlocks.FEL.get())) > 0 && price(new ItemStack(ModItems.WIRE_DENSE_GOLD.get())) > 0,
                    "Live recipe-derived FEL/dense gold wire prices are still missing");
        }
        h.succeed();
    }

    @GameTest(template="empty", batch="laser_emc")
    public static void denseWireFoundryMappingUsesActualMeltingCostAndKeepsExistingBalancedPipes(GameTestHelper h) throws Exception {
        if (!Boolean.getBoolean("hbm_m.expectProjectE")) { h.succeed(); return; }
        var type = Class.forName("com.hbm_m.compat.projecte.HbmFoundryPipeEMCMapper");
        var map = type.getDeclaredMethod("mapMold", collectorType(), ItemCastMold.MoldType.class); map.setAccessible(true);
        var config = ModClothConfig.get(); var old = config.projectEPolicy;
        try {
            var target = nss(new ItemStack(ModItems.WIRE_DENSE_GOLD.get())); var gold = nss(new ItemStack(Items.GOLD_INGOT));
            for (var policy : ModClothConfig.ProjectEPolicy.values()) {
                config.projectEPolicy = policy;
                var wire = new ArrayList<Conversion>(); map.invoke(null, recorder(wire), ItemCastMold.MoldType.WIRE_DENSE);
                h.assertTrue(wire.isEmpty() == (policy != ModClothConfig.ProjectEPolicy.PERMISSIVE), "Dense-wire casting leaked its policy");
                if (policy == ModClothConfig.ProjectEPolicy.PERMISSIVE)
                    h.assertTrue(wire.stream().anyMatch(c -> c.output().equals(target) && c.count() == 1 && c.inputs().size() == 1
                            && Integer.valueOf(1).equals(c.inputs().get(gold))), "Actual gold melting/dense-wire mold mass was not1→1");
                var pipe = new ArrayList<Conversion>(); map.invoke(null, recorder(pipe), ItemCastMold.MoldType.PIPE);
                h.assertTrue(pipe.isEmpty() == (policy == ModClothConfig.ProjectEPolicy.OFF), "New dense-wire support changed existing balanced pipe compatibility");
            }
        } finally { config.projectEPolicy = old; }
        h.succeed();
    }
}

