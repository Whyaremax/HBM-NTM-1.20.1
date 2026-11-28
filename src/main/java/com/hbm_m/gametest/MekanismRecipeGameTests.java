package com.hbm_m.gametest;

import com.hbm_m.lib.RefStrings;
import com.hbm_m.main.MainRegistry;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Exercises optional Mekanism recipes without making its API a required dependency. */
@GameTestHolder(RefStrings.MODID)
@PrefixGameTestTemplate(false)
public final class MekanismRecipeGameTests {
    private MekanismRecipeGameTests() {}

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void adAstraVenusSandstoneRunsThroughRealMekanismCrusher(GameTestHelper helper) {
        if (!Boolean.getBoolean("hbm_m.expectAdAstra")) {
            helper.succeed();
            return;
        }
        helper.assertTrue(ModList.get().isLoaded("ad_astra"), "Ad Astra runtime is missing");
        var crusherBlock = BuiltInRegistries.BLOCK.get(id("mekanism", "crusher"));
        var sandstone = BuiltInRegistries.ITEM.get(id("ad_astra", "venus_sandstone"));
        var sand = BuiltInRegistries.ITEM.get(id("ad_astra", "venus_sand"));
        helper.assertFalse(crusherBlock == Blocks.AIR || sandstone == Items.AIR || sand == Items.AIR,
                "Required compatibility fixture content was not registered");
        var recipe = helper.getLevel().getRecipeManager()
                .byKey(id("mekanism", "crushing/venus_sandstone_to_venus_sand")).orElseThrow();
        helper.assertFalse(recipe.isIncomplete(), "Ad Astra's Venus sandstone input tag is still empty");

        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, crusherBlock);
        var crusher = helper.getBlockEntity(pos);
        // Mekanism's null-side capability is a read-only view. Insert through
        // the top (a default input regardless of horizontal rotation); use
        // the null-side view only to inspect the resulting inventory.
        var energy = crusher.getCapability(ForgeCapabilities.ENERGY, Direction.UP).orElseThrow(AssertionError::new);
        var input = crusher.getCapability(ForgeCapabilities.ITEM_HANDLER, Direction.UP).orElseThrow(AssertionError::new);
        var inventory = crusher.getCapability(ForgeCapabilities.ITEM_HANDLER).orElseThrow(AssertionError::new);
        helper.assertTrue(energy.receiveEnergy(Integer.MAX_VALUE, false) > 0, "Crusher did not accept FE");
        ItemStack remaining = new ItemStack(sandstone);
        for (int slot = 0; slot < input.getSlots() && !remaining.isEmpty(); slot++) {
            remaining = input.insertItem(slot, remaining, false);
        }
        helper.assertTrue(remaining.isEmpty(), "Crusher did not accept Venus sandstone");
        helper.succeedWhen(() -> {
            int inputCount = 0;
            int outputCount = 0;
            for (int slot = 0; slot < inventory.getSlots(); slot++) {
                ItemStack stack = inventory.getStackInSlot(slot);
                if (stack.is(sandstone)) inputCount += stack.getCount();
                if (stack.is(sand)) outputCount += stack.getCount();
            }
            helper.assertTrue(inputCount == 0 && outputCount == 2,
                    "Powered Mekanism crusher must consume one Venus sandstone and produce two Venus sand");
        });
    }

    private static ResourceLocation id(String namespace, String path) {
        return ResourceLocation.fromNamespaceAndPath(namespace, path);
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void allMekanismIngredientsResolveIncludingChemicals(GameTestHelper helper) {
        if (!Boolean.getBoolean("hbm_m.expectMekanism")) {
            helper.succeed();
            return;
        }
        helper.assertTrue(ModList.get().isLoaded("mekanism"), "Mekanism runtime is missing");
        try {
            Class<?> recipeClass = Class.forName("mekanism.api.recipes.MekanismRecipe");
            Method logMissingTags = recipeClass.getMethod("logMissingTags");
            List<String> broken = new ArrayList<>();
            int checked = 0;
            for (Recipe<?> recipe : helper.getLevel().getRecipeManager().getRecipes()) {
                if (!recipeClass.isInstance(recipe)) continue;
                checked++;
                // Vanilla getIngredients() does not expose Mekanism gas,
                // infusion or slurry inputs. Its own validator checks those
                // too, and is the source of the broken-tags login warning.
                if (recipe.isIncomplete()) {
                    broken.add(recipe.getId().toString());
                    MainRegistry.LOGGER.error("HBM_MEKANISM_RECIPE_INCOMPLETE {}", recipe.getId());
                    logMissingTags.invoke(recipe);
                }
            }
            helper.assertTrue(checked > 100, "Too few Mekanism recipes were loaded: " + checked);
            helper.assertTrue(broken.isEmpty(), "Mekanism recipes have missing ingredients: " + broken);
            MainRegistry.LOGGER.info("HBM_MEKANISM_RECIPES_READY checked={} incomplete=0", checked);
            helper.succeed();
        } catch (ReflectiveOperationException error) {
            throw new AssertionError("Cannot validate the installed Mekanism recipe API", error);
        }
    }
}
