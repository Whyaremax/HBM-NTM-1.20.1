package com.hbm_m.gametest;

import com.hbm_m.blockentity.machines.MachineGasCentrifugeBlockEntity;
import com.hbm_m.config.ModClothConfig;
import com.hbm_m.item.ModItems;
import com.hbm_m.recipe.ChemicalPlantRecipe;
import com.hbm_m.recipe.PseudoFluidType;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Public ProjectE item prices must conserve the actual, coupled UF6 process. */
@GameTestHolder("hbm_m")
@PrefixGameTestTemplate(false)
public final class GasCascadeEmcGameTests {
    private static long price(ItemStack stack) throws ReflectiveOperationException {
        var proxy = Class.forName("moze_intel.projecte.api.ProjectEAPI").getMethod("getEMCProxy").invoke(null);
        return ((Number) Class.forName("moze_intel.projecte.api.proxy.IEMCProxy").getMethod("getValue", ItemStack.class)
                .invoke(proxy, stack.copyWithCount(1))).longValue();
    }
    @GameTest(template = "empty", batch = "gas_emc")
    public static void minedFluoriteHasAnOwnedSourceValueInBothActivePolicies(GameTestHelper h) throws Exception {
        if (!Boolean.getBoolean("hbm_m.expectProjectE") || ModClothConfig.get().projectEPolicy == ModClothConfig.ProjectEPolicy.OFF) { h.succeed(); return; }
        h.assertTrue(price(new ItemStack(ModItems.FLUORITE.get())) == 64, "Mined HBM fluorite lost its ordinary source value"); h.succeed();
    }
    @GameTest(template = "empty", batch = "gas_emc")
    public static void coupledMapperHonorsExplicitOutputOptOutAndAllThreePolicies(GameTestHelper h) throws Exception {
        if (!Boolean.getBoolean("hbm_m.expectProjectE")) { h.succeed(); return; }
        // Reflection keeps ProjectE's optional interfaces out of this common
        // test class's linkage. No live registry tags or datapacks are mutated.
        var mapperClass = Class.forName("com.hbm_m.compat.projecte.HbmGasCentrifugeEMCMapper");
        var gate = mapperClass.getDeclaredMethod("isOutputAllowed", ItemStack.class); gate.setAccessible(true);
        var mapper = mapperClass.getConstructor().newInstance();
        var available = mapperClass.getMethod("isAvailable");
        var target = new ItemStack(ModItems.NUGGET_URANIUM_FUEL.get());
        var optedOut = new ItemStack(ModItems.SAT_COORD.get());
        var noEmc = TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("hbm_m", "projecte_no_emc"));
        h.assertTrue(optedOut.is(noEmc) && !optedOut.hasTag(), "Opt-out fixture is not a plain explicitly excluded owned item");
        var tagged = target.copy(); tagged.getOrCreateTag().putString("test_state", "must_not_collapse");
        var config = ModClothConfig.get(); var previous = config.projectEPolicy;
        try {
            for (var policy : ModClothConfig.ProjectEPolicy.values()) {
                config.projectEPolicy = policy;
                boolean permitted = policy == ModClothConfig.ProjectEPolicy.PERMISSIVE;
                h.assertTrue((boolean) available.invoke(mapper) && (boolean) gate.invoke(null, target) == permitted,
                        "Coupled nuclear output escaped its PERMISSIVE-only policy: " + policy);
                h.assertTrue(!(boolean) gate.invoke(null, optedOut) && !(boolean) gate.invoke(null, tagged)
                        && !(boolean) gate.invoke(null, ItemStack.EMPTY) && !(boolean) gate.invoke(null, new ItemStack(Items.IRON_INGOT)),
                        "Coupled mapper ignored explicit no_emc, stateful, empty or third-party output bounds: " + policy);
            }
        } finally { config.projectEPolicy = previous; }
        h.succeed();
    }
    @GameTest(template = "empty", batch = "gas_emc")
    public static void chemicalSourceAndRealTwoStageCascadeReserveEveryCoproductWithoutEMCGain(GameTestHelper h) throws Exception {
        if (!Boolean.getBoolean("hbm_m.expectProjectE") || ModClothConfig.get().projectEPolicy != ModClothConfig.ProjectEPolicy.PERMISSIVE) { h.succeed(); return; }
        var chemical = (ChemicalPlantRecipe) h.getLevel().getRecipeManager().byKey(ResourceLocation.fromNamespaceAndPath("hbm_m", "chemplant/chem_uf6")).orElseThrow();
        long input = 0, output = 0;
        for (var counted : chemical.getItemInputs()) {
            long cheapest = Long.MAX_VALUE;
            for (var alternative : counted.ingredient().getItems()) { long candidate = price(alternative); if (candidate > 0) cheapest = Math.min(cheapest, candidate); }
            h.assertTrue(cheapest != Long.MAX_VALUE, "UF6 source ingredient lost EMC: " + counted.ingredient().toJson());
            input += cheapest * counted.count();
        }
        h.assertTrue(chemical.getFluidInputs().size() == 1 && chemical.getFluidInputs().get(0).fluidId().equals(ResourceLocation.fromNamespaceAndPath("minecraft", "water")),
                "Conservation fixture's free natural-water assumption no longer matches the real recipe");
        for (var product : chemical.getItemOutputs()) output += price(product) * product.getCount();
        var first = PseudoFluidType.NUF6; var second = MachineGasCentrifugeBlockEntity.getUncascadedInputStage();
        long realGas = chemical.getFluidOutputs().get(0).getAmount();
        h.assertTrue(realGas % first.getFluidConsumed() == 0, "Source no longer forms an exact first-stage batch");
        long firstCycles = realGas / first.getFluidConsumed();
        long intermediate = firstCycles * first.getFluidProduced();
        h.assertTrue(intermediate % second.getFluidConsumed() == 0, "Source no longer forms an exact second-stage batch");
        long secondCycles = intermediate / second.getFluidConsumed(), finalGas = secondCycles * second.getFluidProduced();
        h.assertTrue(finalGas % MachineGasCentrifugeBlockEntity.getUncascadedInputAmount() == 0, "Cascade no longer forms an exact MEU batch");
        long finalCycles = finalGas / MachineGasCentrifugeBlockEntity.getUncascadedInputAmount();
        for (var product : first.getOutput()) output += price(product) * product.getCount() * firstCycles;
        for (var product : second.getOutput()) output += price(product) * product.getCount() * secondCycles;
        for (var product : MachineGasCentrifugeBlockEntity.getUncascadedOutputs()) {
            h.assertTrue(price(product) > 0, "A real terminal cascade product lost its item value: " + product);
            output += price(product) * product.getCount() * finalCycles;
        }
        h.assertTrue(input >= output, "Actual UF6 source/cascade creates EMC: source=" + input + ", all products=" + output);
        h.succeed();
    }
}
