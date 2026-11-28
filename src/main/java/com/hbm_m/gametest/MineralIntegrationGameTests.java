package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.MachineChemicalPlantBlockEntity;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.item.tags_and_tiers.ModPowders;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("hbm_m")
@PrefixGameTestTemplate(false)
public final class MineralIntegrationGameTests {
    @GameTest(template = "empty")
    public static void limestoneCraftsConcreteAndReturnsBucket(GameTestHelper helper) {
        var grid = new TransientCraftingContainer(new AbstractContainerMenu(null, -1) {
            @Override public ItemStack quickMoveStack(Player player, int slot) { return ItemStack.EMPTY; }
            @Override public boolean stillValid(Player player) { return true; }
        }, 3, 3);
        var recipes = helper.getLevel().getRecipeManager();
        grid.setItem(0, new ItemStack(ModItems.LIMESTONE.get()));
        var crushed = recipes.getRecipeFor(RecipeType.CRAFTING, grid, helper.getLevel()).orElseThrow(() -> new AssertionError("No limestone crushing recipe"))
                .assemble(grid, helper.getLevel().registryAccess());
        helper.assertTrue(crushed.is(ModItems.getPowders(ModPowders.LIMESTONE).get()) && crushed.getCount() == 1, "Limestone lump cannot be crushed");
        grid.setItem(0, crushed);
        for (int slot : new int[]{1, 3, 4}) grid.setItem(slot, new ItemStack(Items.CLAY_BALL));
        var cement = recipes.getRecipeFor(RecipeType.CRAFTING, grid, helper.getLevel()).orElseThrow(() -> new AssertionError("No limestone/clay cement recipe"))
                .assemble(grid, helper.getLevel().registryAccess());
        helper.assertTrue(cement.is(ModItems.getPowders(ModPowders.CEMENT).get()) && cement.getCount() == 4, "Limestone cannot make cement");
        grid.clearContent();
        grid.setItem(0, cement.copyWithCount(1));
        grid.setItem(1, new ItemStack(Items.SAND));
        grid.setItem(2, new ItemStack(Items.SAND));
        grid.setItem(3, new ItemStack(Items.GRAVEL));
        grid.setItem(4, new ItemStack(Items.GRAVEL));
        grid.setItem(5, new ItemStack(Items.WATER_BUCKET));
        var concrete = recipes.getRecipeFor(RecipeType.CRAFTING, grid, helper.getLevel()).orElseThrow(() -> new AssertionError("No hand-mixed concrete recipe"));
        helper.assertTrue(concrete.assemble(grid, helper.getLevel().registryAccess()).is(ModBlocks.CONCRETE.get().asItem()), "Cement cannot make concrete");
        helper.assertTrue(concrete.getRemainingItems(grid).get(5).is(Items.BUCKET), "Concrete consumed the water bucket itself");
        for (String name : List.of("asbestos_cave_deposits", "sulfur_cave_deposits", "depth_borax", "depth_cinnabar", "slag_cement"))
            helper.assertFalse(recipes.byKey(id("hbm_m:shredder/" + name)).orElseThrow().isIncomplete(), "Empty mineral recipe: " + name);
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 500, batch = "mineral_processing")
    public static void boraxRefinesIntoUsableBoronInChemicalPlant(GameTestHelper helper) {
        var pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, ModBlocks.CHEMICAL_PLANT.get());
        var plant = (MachineChemicalPlantBlockEntity) helper.getBlockEntity(pos);
        plant.getInventory().setStackInSlot(0, new ItemStack(ModItems.CREATIVE_BATTERY.get()));
        plant.getInventory().setStackInSlot(4, new ItemStack(ModItems.BORAX.get(), 3));
        plant.getInputTanks()[0].fillMb(ModFluids.SULFURIC_ACID.getSource(), 1500);
        helper.succeedWhen(() -> {
            var output = plant.getInventory().getStackInSlot(7);
            helper.assertTrue(output.is(ModItems.getPowder(ModIngots.BORON).get()) && output.getCount() == 1, "Borax refining did not produce boron powder");
            helper.assertTrue(plant.getInventory().getStackInSlot(4).isEmpty() && plant.getInputTanks()[0].getFluidAmountMb() == 0, "Borax refining did not consume its inputs");
        });
    }

    @GameTest(template = "empty")
    public static void tinkersIntegrationIsOptionalAndMetalTagsResolve(GameTestHelper helper) throws Exception {
        boolean loaded = ModList.get().isLoaded("tconstruct");
        helper.assertTrue(!Boolean.getBoolean("hbm_m.expectTinkers") || loaded, "Tinkers fixture is missing");
        var recipes = helper.getLevel().getRecipeManager();
        for (String name : List.of("hematite", "malachite", "bauxite", "malachite_chunk", "billet_cobalt")) {
            var recipe = recipes.byKey(id("hbm_m:compat/tconstruct/melting/" + name));
            helper.assertTrue(recipe.isPresent() == loaded, "Optional recipe condition failed: " + name);
            if (loaded) {
                helper.assertFalse(recipe.orElseThrow().isIncomplete(), "Empty Tinkers mineral ingredient: " + name);
                var output = (FluidStack) recipe.orElseThrow().getClass().getMethod("getOutput").invoke(recipe.orElseThrow());
                helper.assertTrue(!output.isEmpty(), "Missing molten mineral output: " + name);
            }
        }
        // Nickel is not a registered HBM ingot in this port; do not invent one.
        if (loaded) for (String metal : List.of("aluminum", "cobalt", "copper", "gold", "iron", "lead", "steel", "tungsten", "uranium")) {
            var recipe = recipes.byKey(id("tconstruct:smeltery/melting/metal/" + metal + "/ingot")).orElseThrow(() -> new AssertionError("Missing Tinkers ingot recipe: " + metal));
            var hbm = new ItemStack(BuiltInRegistries.ITEM.get(id("hbm_m:" + metal + "_ingot")));
            if (metal.equals("iron")) hbm = new ItemStack(Items.IRON_INGOT);
            if (metal.equals("gold")) hbm = new ItemStack(Items.GOLD_INGOT);
            if (metal.equals("copper")) hbm = new ItemStack(Items.COPPER_INGOT);
            var stack = hbm;
            helper.assertTrue(!stack.isEmpty() && recipe.getIngredients().stream().anyMatch(i -> i.test(stack)), "Tinkers rejects HBM metal: " + metal);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 1800, batch = "tinkers_melting")
    public static void minedStrataActuallyMeltAndCastIntoIngots(GameTestHelper helper) {
        if (!ModList.get().isLoaded("tconstruct")) { helper.succeed(); return; }
        String[] strata = {"stone_resource_hematite", "resource_malachite", "stone_resource_bauxite"};
        String[] metals = {"iron", "copper", "aluminum"};
        IFluidHandler[] melters = new IFluidHandler[3], tables = new IFluidHandler[3];
        Container[] casts = new Container[3];
        boolean[] poured = new boolean[3];
        for (int i = 0; i < 3; i++) {
            var melter = new BlockPos(1 + i * 3, 2, 1);
            helper.setBlock(melter, BuiltInRegistries.BLOCK.get(id("tconstruct:seared_melter")));
            // Place the fuel tank second so the normal neighbor update forms the melter.
            helper.setBlock(melter.below(), BuiltInRegistries.BLOCK.get(id("tconstruct:seared_fuel_tank")));
            var fuel = helper.getBlockEntity(melter.below()).getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);
            helper.assertTrue(fuel.fill(new FluidStack(Fluids.LAVA, 4000), IFluidHandler.FluidAction.EXECUTE) == 4000, "Melter rejected lava fuel");
            var be = helper.getBlockEntity(melter);
            var items = be.getCapability(ForgeCapabilities.ITEM_HANDLER).orElseThrow(AssertionError::new);
            helper.assertTrue(items.insertItem(0, new ItemStack(BuiltInRegistries.ITEM.get(id("hbm_m:" + strata[i]))), false).isEmpty(), "Melter rejected mined stratum");
            melters[i] = be.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);
            var table = melter.offset(0, -1, 1);
            helper.setBlock(table, BuiltInRegistries.BLOCK.get(id("tconstruct:seared_table")));
            casts[i] = (Container) helper.getBlockEntity(table);
            casts[i].setItem(0, new ItemStack(BuiltInRegistries.ITEM.get(id("tconstruct:ingot_cast"))));
            tables[i] = helper.getBlockEntity(table).getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);
        }
        helper.succeedWhen(() -> {
            for (int i = 0; i < 3; i++) {
                if (!poured[i]) {
                    var melt = melters[i].getFluidInTank(0);
                    helper.assertTrue(melt.getAmount() >= 180 && melt.getFluid() == BuiltInRegistries.FLUID.get(id("tconstruct:molten_" + metals[i])), "Stratum did not melt into " + metals[i]);
                    var portion = melters[i].drain(90, IFluidHandler.FluidAction.SIMULATE);
                    helper.assertTrue(tables[i].fill(portion, IFluidHandler.FluidAction.EXECUTE) == 90, "Casting table rejected molten " + metals[i]);
                    melters[i].drain(90, IFluidHandler.FluidAction.EXECUTE);
                    poured[i] = true;
                }
                var output = casts[i].getItem(1);
                var tag = net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ITEM, id("forge:ingots/" + metals[i]));
                helper.assertTrue(output.is(tag) && output.getCount() == 1, "Casting table did not produce usable " + metals[i] + " ingot");
                helper.assertTrue(!casts[i].getItem(0).isEmpty(), "Reusable ingot cast disappeared");
            }
        });
    }

    private static ResourceLocation id(String value) { return new ResourceLocation(value); }
}
