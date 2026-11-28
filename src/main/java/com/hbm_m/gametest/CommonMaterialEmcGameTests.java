package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.config.ModClothConfig;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.item.tags_and_tiers.ModPowders;
import com.hbm_m.main.MainRegistry;
import java.lang.reflect.Method;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Validate the generated recipe and installed ProjectE's real, post-load prices. */
@GameTestHolder("hbm_m_common_materials")
@PrefixGameTestTemplate(false)
public final class CommonMaterialEmcGameTests {
    @GameTest(template = "empty", batch = "common_materials")
    public static void limestoneLumpCrushesAndKeepsFourEmcThroughCement(GameTestHelper h) throws Exception {
        var grid = new TransientCraftingContainer(new AbstractContainerMenu(null, -1) {
            @Override public ItemStack quickMoveStack(Player player, int slot) { return ItemStack.EMPTY; }
            @Override public boolean stillValid(Player player) { return true; }
        }, 3, 3);
        var level = h.getLevel();
        var manager = level.getRecipeManager();
        var limestone = new ItemStack(ModItems.LIMESTONE.get());
        grid.setItem(0, limestone);
        var crush = manager.getRecipeFor(RecipeType.CRAFTING, grid, level).orElseThrow();
        var powder = crush.assemble(grid, level.registryAccess());
        h.assertTrue(crush.getId().equals(ResourceLocation.fromNamespaceAndPath("hbm_m", "crafting/limestone_crushing"))
                        && powder.is(ModItems.getPowders(ModPowders.LIMESTONE).get()) && powder.getCount() == 1,
                "Limestone crushing must make one different item (powder), not a lump or a block");
        grid.setItem(0, powder);
        for (int slot : new int[]{1, 3, 4}) grid.setItem(slot, new ItemStack(Items.CLAY_BALL));
        var cement = manager.getRecipeFor(RecipeType.CRAFTING, grid, level).orElseThrow()
                .assemble(grid, level.registryAccess());
        h.assertTrue(cement.is(ModItems.getPowders(ModPowders.CEMENT).get()) && cement.getCount() == 4,
                "One powder and three clay balls must make four cement");

        if (!Boolean.getBoolean("hbm_m.expectProjectE")) {
            h.succeed();
            return;
        }
        h.assertTrue(ModList.get().isLoaded("projecte"), "Missing real ProjectE runtime");
        var proxy = Class.forName("moze_intel.projecte.api.ProjectEAPI").getMethod("getEMCProxy").invoke(null);
        var value = Class.forName("moze_intel.projecte.api.proxy.IEMCProxy").getMethod("getValue", ItemStack.class);
        var policy = ModClothConfig.get().projectEPolicy;
        var expected = System.getProperty("hbm_m.expectCommonMaterialPolicy");
        if (expected != null) h.assertTrue(policy.name().equals(expected), "Wrong ProjectE fixture policy: " + policy);
        long lumpPrice = emc(proxy, value, ModItems.LIMESTONE.get());
        long powderPrice = emc(proxy, value, powder.getItem());
        long sulfurPrice = emc(proxy, value, ModItems.SULFUR.get());
        if (policy == ModClothConfig.ProjectEPolicy.OFF) {
            h.assertTrue(lumpPrice == 0L && powderPrice == 0L && sulfurPrice == 0L, "OFF assigned a common-source EMC value");
        } else {
            h.assertTrue(lumpPrice == 4 && powderPrice == 4 && sulfurPrice == 64,
                    "Live common material prices: lump=" + lumpPrice + ", powder=" + powderPrice + ", sulfur=" + sulfurPrice);
            long cementPrice = emc(proxy, value, cement.getItem());
            long clayPrice = emc(proxy, value, Items.CLAY_BALL);
            h.assertTrue(cementPrice > 0 && 4 * cementPrice <= powderPrice + 3 * clayPrice,
                    "Cement did not keep a conservative derived EMC value: cement=" + cementPrice + ", clay=" + clayPrice);
        }

        var report = new TreeMap<String, Long>();
        for (var entry : Map.<String, ItemLike>of(
                "asbestos_ingot", ModItems.getIngot(ModIngots.ASBESTOS).get(),
                "borax", ModItems.BORAX.get(),
                "cement", cement.getItem(),
                "cinnabar", ModItems.CINNABAR.get(),
                "concrete", ModBlocks.CONCRETE.get(),
                "fluorite", ModItems.FLUORITE.get(),
                "lignite", ModItems.LIGNITE.get(),
                "limestone_stratum", ModBlocks.RESOURCE_LIMESTONE.get(),
                "malachite_chunk", ModItems.MALACHITE_CHUNK.get()).entrySet()) {
            report.put(entry.getKey(), emc(proxy, value, entry.getValue()));
        }
        MainRegistry.LOGGER.info("HBM_COMMON_MATERIAL_EMC_PASS policy={} limestone={} powder={} sulfur={} nearby={}",
                policy, lumpPrice, powderPrice, sulfurPrice, report);
        h.succeed();
    }

    private static long emc(Object proxy, Method value, ItemLike item) throws Exception {
        return ((Number) value.invoke(proxy, new ItemStack(item))).longValue();
    }
}
