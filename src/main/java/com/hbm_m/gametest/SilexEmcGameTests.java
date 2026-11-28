package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.config.ModClothConfig;
import com.hbm_m.item.ModItems;
import com.hbm_m.recipe.SilexRecipe;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class SilexEmcGameTests {
    private static long value(ItemStack stack) throws Exception {
        var api = Class.forName("moze_intel.projecte.api.ProjectEAPI");
        var proxy = api.getMethod("getEMCProxy").invoke(null);
        return ((Number) Class.forName("moze_intel.projecte.api.proxy.IEMCProxy").getMethod("getValue", ItemStack.class).invoke(proxy, stack)).longValue();
    }
    @GameTest(template="empty", batch="silex_emc")
    public static void realLaserConstructionIsDerivedButAllTypedEarnedStatesStayUnpriced(GameTestHelper h) throws Exception {
        if (!Boolean.getBoolean("hbm_m.expectProjectE")) { h.succeed(); return; }
        var components = new java.util.LinkedHashMap<String, Long>();
        for (String path : java.util.List.of("fel", "silex", "intake", "battery_lithium", "lithium_powder", "lithium_ingot",
                "cobalt_powder", "cobalt_ingot", "polymer_ingot", "glass_polarized", "capacitor", "plate_cast_steel",
                "wire_dense_gold", "glass_quartz", "quartz_powder", "sand_quartz", "circuit_basic")) {
            var id = net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("hbm_m", path);
            if (net.minecraft.core.registries.BuiltInRegistries.ITEM.containsKey(id))
                components.put(path, value(new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(id))));
        }
        com.hbm_m.main.MainRegistry.LOGGER.info("HBM_SILEX_EMC_COMPONENTS {}", components);
        for (var item : ModItems.TYPED_NUCLEAR_WASTE.values())
            h.assertTrue(value(new ItemStack(item.get())) == 0, "Isotope/age-specific waste acquired EMC: " + item.getId());
        for (var item : ModItems.SPENT_RBMK_PELLETS.values())
            h.assertTrue(value(new ItemStack(item.get())) == 0, "Burnup/Xe-specific spent pellet acquired EMC: " + item.getId());
        // RBMK rods store their spent yield, heat and source provenance on the
        // same item ID. Never collapse those states to a generic EMC price.
        for (var kind : com.hbm_m.item.rbmk.RBMKFuelCycle.Kind.values()) {
            var rod = com.hbm_m.item.rbmk.RBMKFuelCycle.fresh(kind);
            h.assertTrue(value(rod) == 0, "Stateful original RBMK rod acquired EMC: " + kind);
            com.hbm_m.item.rbmk.RBMKRodItem.setYield(rod, 0);
            com.hbm_m.item.rbmk.RBMKRodItem.setHullHeat(rod, 500);
            com.hbm_m.item.rbmk.RBMKRodItem.setPoison(rod, 75);
            h.assertTrue(value(rod) == 0, "Spent/hot/Xe RBMK rod could be transmuted back to fresh fuel: " + kind);
        }
        if (ModClothConfig.get().projectEPolicy == ModClothConfig.ProjectEPolicy.PERMISSIVE)
            for (var item : java.util.List.of(ModBlocks.FEL, ModBlocks.SILEX, ModBlocks.INTAKE))
                h.assertTrue(value(new ItemStack(item.get())) > 0, "Actual laser source/construction lost recipe-derived EMC: " + item.getId() + " components=" + components);
        h.succeed();
    }
    @GameTest(template="empty", batch="silex_emc")
    public static void weightedIsotopeOutcomesAreNeverMappedAsGuaranteedConversions(GameTestHelper h) throws Exception {
        if (!Boolean.getBoolean("hbm_m.expectProjectE")) { h.succeed(); return; }
        var mapperClass = Class.forName("com.hbm_m.compat.projecte.HbmMachineRecipeMapper");
        var mapper = mapperClass.getConstructor().newInstance();
        var method = mapperClass.getMethod("canHandle", RecipeType.class);
        var config = ModClothConfig.get(); var old = config.projectEPolicy;
        try {
            for (var policy : ModClothConfig.ProjectEPolicy.values()) {
                config.projectEPolicy = policy;
                h.assertTrue(!(boolean) method.invoke(mapper, SilexRecipe.Type.INSTANCE), "SILEX gave guaranteed EMC to weighted outputs under " + policy);
            }
        } finally { config.projectEPolicy = old; }
        h.succeed();
    }
}
