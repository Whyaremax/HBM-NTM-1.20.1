package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.config.ModClothConfig;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.industrial.PWRFuelDefinition;
import com.hbm_m.item.industrial.PWRFuelItem;
import com.hbm_m.item.industrial.PWRFuels;
import com.hbm_m.recipe.PurexRecipe;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Optional ProjectE must not collapse time-earned isotope state into transmutable fuel. */
@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class PurexEmcGameTests {
    private static long value(ItemStack stack) throws ReflectiveOperationException {
        var proxy = Class.forName("moze_intel.projecte.api.ProjectEAPI").getMethod("getEMCProxy").invoke(null);
        return ((Number) Class.forName("moze_intel.projecte.api.proxy.IEMCProxy").getMethod("getValue", ItemStack.class).invoke(proxy, stack)).longValue();
    }
    @GameTest(template="empty", batch="purex_emc")
    public static void machineryAndFreshBlendsRemainDerivedWhileAllSpentStateStaysUnpriced(GameTestHelper h) throws Exception {
        if (!Boolean.getBoolean("hbm_m.expectProjectE")) { h.succeed(); return; }
        for (var item : ModItems.HOT_RESEARCH_PLATES.values()) h.assertTrue(value(new ItemStack(item.get())) == 0, "Hot research spent state acquired EMC");
        for (var definition : PWRFuelDefinition.values()) for (var state : java.util.List.of(PWRFuelItem.State.HOT, PWRFuelItem.State.DEPLETED))
            h.assertTrue(value(PWRFuels.stack(definition, state, 1)) == 0, "PUREX made reactor-earned PWR state transmutable: " + definition + "/" + state);
        for (var item : java.util.List.of(ModItems.WASTE_PLATE_U233, ModItems.WASTE_PLATE_U235, ModItems.WASTE_PLATE_PU239,
                ModItems.WASTE_PLATE_MOX, ModItems.WASTE_PLATE_SA326, ModItems.WASTE_PLATE_RA226BE, ModItems.WASTE_PLATE_PU238BE))
            h.assertTrue(value(new ItemStack(item.get())) == 0, "Typed research spent state acquired EMC");
        for (var item : java.util.List.of(ModItems.ROD_ZIRNOX_LES_FUEL_DEPLETED, ModItems.ROD_ZIRNOX_MOX_FUEL_DEPLETED,
                ModItems.ROD_ZIRNOX_PLUTONIUM_FUEL_DEPLETED, ModItems.ROD_ZIRNOX_THORIUM_FUEL_DEPLETED,
                ModItems.ROD_ZIRNOX_U233_FUEL_DEPLETED, ModItems.ROD_ZIRNOX_U235_FUEL_DEPLETED,
                ModItems.ROD_ZIRNOX_URANIUM_FUEL_DEPLETED, ModItems.ROD_ZIRNOX_ZFB_MOX_DEPLETED,
                ModItems.WASTE_MOX, ModItems.WASTE_PLUTONIUM, ModItems.WASTE_SCHRABIDIUM,
                ModItems.WASTE_THORIUM, ModItems.WASTE_URANIUM, ModItems.WASTE_ZFB_MOX))
            h.assertTrue(value(new ItemStack(item.get())) == 0, "Typed Zirnox spent state acquired EMC: " + item.get());
        if (ModClothConfig.get().projectEPolicy == ModClothConfig.ProjectEPolicy.PERMISSIVE) {
            h.assertTrue(value(new ItemStack(ModBlocks.MACHINE_PUREX.get())) > 0, "PUREX construction lost its material-derived EMC");
            for (var fuel : java.util.List.of(PWRFuelDefinition.MEN, PWRFuelDefinition.MOX))
                h.assertTrue(value(PWRFuels.stack(fuel, PWRFuelItem.State.FRESH, 1)) > 0, "Authentic fresh fuel blend lost EMC: " + fuel);
        }
        h.succeed();
    }
    @GameTest(template="empty", batch="purex_emc")
    public static void nuclearReprocessingMappingIsStrictlyPermissiveOnly(GameTestHelper h) throws Exception {
        if (!Boolean.getBoolean("hbm_m.expectProjectE")) { h.succeed(); return; }
        var mapperClass = Class.forName("com.hbm_m.compat.projecte.HbmMachineRecipeMapper");
        var mapper = mapperClass.getConstructor().newInstance();
        var canHandle = mapperClass.getMethod("canHandle", RecipeType.class);
        var available = mapperClass.getMethod("isAvailable");
        var config = ModClothConfig.get(); var old = config.projectEPolicy;
        try {
            for (var policy : ModClothConfig.ProjectEPolicy.values()) {
                config.projectEPolicy = policy;
                h.assertTrue((boolean) canHandle.invoke(mapper, PurexRecipe.Type.INSTANCE) == (policy == ModClothConfig.ProjectEPolicy.PERMISSIVE)
                        && (boolean) available.invoke(mapper), "PUREX bypassed policy: " + policy);
            }
        } finally { config.projectEPolicy = old; }
        h.succeed();
    }
}
