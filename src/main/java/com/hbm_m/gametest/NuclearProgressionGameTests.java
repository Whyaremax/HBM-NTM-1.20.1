package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.MachineArcWelderBlockEntity;
import com.hbm_m.blockentity.machines.MachineAssemblerBlockEntity;
import com.hbm_m.blockentity.machines.MachineFoundryBasinBlockEntity;
import com.hbm_m.blockentity.machines.MachineChemicalPlantBlockEntity;
import com.hbm_m.blockentity.machines.rbmk.RBMKControlAutoBlockEntity;
import com.hbm_m.recipe.ChemicalPlantRecipe;
import net.minecraft.core.registries.BuiltInRegistries;
import com.hbm_m.inventory.fluid.FluidType;
import com.hbm_m.inventory.material.MaterialType;
import com.hbm_m.inventory.recipes.ArcWelderRecipes;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.gametest.*;

@GameTestHolder("hbm_m")
@PrefixGameTestTemplate(false)
public final class NuclearProgressionGameTests {
    @GameTest(template = "empty", batch = "nuclear_progression", timeoutTicks = 400)
    public static void wasteAndRecoveryBridgesCannotMultiplyProjectEValue(GameTestHelper h) throws Exception {
        if (!Boolean.getBoolean("hbm_m.expectProjectE") || com.hbm_m.config.ModClothConfig.get().projectEPolicy
                != com.hbm_m.config.ModClothConfig.ProjectEPolicy.PERMISSIVE) { h.succeed(); return; }
        var api = Class.forName("moze_intel.projecte.api.ProjectEAPI");
        var proxy = api.getMethod("getEMCProxy").invoke(null);
        var value = Class.forName("moze_intel.projecte.api.proxy.IEMCProxy").getMethod("getValue", ItemStack.class);
        h.succeedWhen(() -> {
            try {
                long waste = ((Number) value.invoke(proxy, new ItemStack(ModItems.NUCLEAR_WASTE.get()))).longValue();
                long tiny = ((Number) value.invoke(proxy, new ItemStack(ModItems.NUCLEAR_WASTE_TINY.get()))).longValue();
                h.assertTrue(waste > 0 && tiny > 0, "Waste has no usable ProjectE mapping: full=" + waste + " tiny=" + tiny);
                h.assertTrue(tiny * 9 == waste, "Packing/unpacking waste creates EMC through rounding");
                for (var name : java.util.List.of("rbmk_pellet_leu235", "rbmk_pellet_heu235", "rbmk_pellet_lep", "rbmk_pellet_hep239", "rbmk_pellet_mox")) {
                    var recipe = h.getLevel().getRecipeManager().byKey(ResourceLocation.fromNamespaceAndPath("hbm_m", "rbmk/" + name)).orElseThrow();
                    long input = 0;
                    for (var ingredient : recipe.getIngredients()) {
                        long cheapest = Long.MAX_VALUE;
                        for (var match : ingredient.getItems()) {
                            long emc = ((Number) value.invoke(proxy, match.copyWithCount(1))).longValue();
                            h.assertTrue(emc > 0, "Fuel input has no ProjectE mapping");
                            cheapest = Math.min(cheapest, emc);
                        }
                        input += cheapest;
                    }
                    h.assertTrue(input >= waste * 4, "Fresh fuel -> recycled/packed waste multiplies EMC: " + name + " " + input + " -> " + waste * 4);
                }
                long gunpowder = ((Number) value.invoke(proxy, new ItemStack(Items.GUNPOWDER))).longValue();
                long niter = ((Number) value.invoke(proxy, new ItemStack(ModItems.CRYSTAL_NITER.get()))).longValue();
                h.assertTrue(gunpowder * 16 >= niter, "Niter recovery multiplies EMC before even accounting for peroxide");
            } catch (ReflectiveOperationException error) { throw new AssertionError("Cannot inspect ProjectE value", error); }
        });
    }

    private static TransientCraftingContainer craftingGrid() {
        return new TransientCraftingContainer(new AbstractContainerMenu(null, -1) {
            @Override public ItemStack quickMoveStack(Player player, int slot) { return ItemStack.EMPTY; }
            @Override public boolean stillValid(Player player) { return true; }
        }, 3, 3);
    }

    @GameTest(template = "empty", batch = "nuclear_progression")
    public static void wastePackingAndAutomaticControlRecipesAreUsable(GameTestHelper h) {
        var grid = craftingGrid();
        for (var name : java.util.List.of("pack_waste", "unpack_waste", "control_auto", "rbmk_control_mod_auto")) {
            var raw = h.getLevel().getRecipeManager().byKey(ResourceLocation.fromNamespaceAndPath("hbm_m", "rbmk/" + name)).orElseThrow();
            grid.clearContent();
            for (int i = 0; i < raw.getIngredients().size(); i++) grid.setItem(i, raw.getIngredients().get(i).getItems()[0].copy());
            var selected = h.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, grid, h.getLevel()).orElseThrow();
            var result = selected.assemble(grid, h.getLevel().registryAccess());
            h.assertTrue(ItemStack.matches(result, raw.getResultItem(h.getLevel().registryAccess())), "Shadowed RBMK crafting recipe: " + name);
            if (name.equals("pack_waste")) h.assertTrue(result.is(ModItems.NUCLEAR_WASTE.get()) && result.getCount() == 1 && raw.getIngredients().size() == 9, "Waste packing is not 9:1");
            if (name.equals("unpack_waste")) h.assertTrue(result.is(ModItems.NUCLEAR_WASTE_TINY.get()) && result.getCount() == 9, "Waste unpacking is not 1:9");
        }
        var pos = new BlockPos(1, 1, 1);
        h.setBlock(pos, ModBlocks.RBMK_CONTROL_AUTO.get());
        var control = (RBMKControlAutoBlockEntity) h.getBlockEntity(pos);
        control.heatLower = 100; control.heatUpper = 400;
        control.levelLower = 100; control.levelUpper = 0;
        control.heat = 50;
        RBMKControlAutoBlockEntity.tick(h.getLevel(), control.getBlockPos(), control.getBlockState(), control);
        h.assertTrue(control.targetLevel == 1 && control.level > 0, "Automatic rod did not respond to cold setpoint");
        control.heat = 500;
        RBMKControlAutoBlockEntity.tick(h.getLevel(), control.getBlockPos(), control.getBlockState(), control);
        h.assertTrue(control.targetLevel == 0, "Automatic rod did not respond to hot setpoint");
        var save = control.saveWithFullMetadata();
        control.load(save);
        h.assertTrue(control.heatUpper == 400 && control.levelLower == 100 && control.levelUpper == 0, "Control curve lost on reload");
        h.setBlock(pos.east(), net.minecraft.world.level.block.Blocks.REDSTONE_BLOCK);
        control.level = 1;
        RBMKControlAutoBlockEntity.tick(h.getLevel(), control.getBlockPos(), control.getBlockState(), control);
        h.assertTrue(control.level == 0 && control.targetLevel == 0, "Automatic rod ignored redstone SCRAM");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "nuclear_progression")
    public static void survivalChemicalBridgesProcessWithForgePower(GameTestHelper h) {
        var pos = new BlockPos(1, 1, 1);
        h.setBlock(pos, ModBlocks.CHEMICAL_PLANT.get());
        var plant = (MachineChemicalPlantBlockEntity) h.getBlockEntity(pos);
        var fe = plant.getCapability(ForgeCapabilities.ENERGY).orElseThrow(() -> new AssertionError("Missing plant FE"));
        for (var name : java.util.List.of("coal_liquefaction", "niter_recovery")) {
            var recipe = (ChemicalPlantRecipe) h.getLevel().getRecipeManager().byKey(
                    ResourceLocation.fromNamespaceAndPath("hbm_m", "progression/" + name)).orElseThrow();
            for (var tank : plant.getInputTanks()) tank.setFluid(Fluids.EMPTY, 0);
            for (var tank : plant.getOutputTanks()) tank.setFluid(Fluids.EMPTY, 0);
            for (int slot = 4; slot <= 9; slot++) plant.getInventory().setStackInSlot(slot, ItemStack.EMPTY);
            plant.setSelectedRecipe(recipe.getId());
            for (int i = 0; i < recipe.getItemInputs().size(); i++) {
                var input = recipe.getItemInputs().get(i);
                plant.getInventory().setStackInSlot(4 + i, input.ingredient().getItems()[0].copyWithCount(input.count()));
            }
            for (int i = 0; i < recipe.getFluidInputs().size(); i++) {
                var input = recipe.getFluidInputs().get(i);
                plant.getInputTanks()[i].fillMb(BuiltInRegistries.FLUID.get(input.fluidId()), input.amount());
            }
            plant.setEnergyStored(0);
            for (int tick = 0; tick < recipe.getDuration(); tick++) {
                h.assertTrue(fe.receiveEnergy(recipe.getPowerConsumption(), false) == recipe.getPowerConsumption(), "Plant rejected recipe power");
                MachineChemicalPlantBlockEntity.tick(h.getLevel(), plant.getBlockPos(), plant.getBlockState(), plant);
            }
            for (int i = 0; i < recipe.getFluidOutputs().size(); i++) {
                var output = recipe.getFluidOutputs().get(i);
                h.assertTrue(plant.getOutputTanks()[i].getStoredFluid() == output.getFluid()
                        && plant.getOutputTanks()[i].getFluidAmountMb() == output.getAmount(), "Wrong liquid output: " + name);
            }
            for (int i = 0; i < recipe.getItemOutputs().size(); i++)
                h.assertTrue(ItemStack.matches(plant.getInventory().getStackInSlot(7 + i), recipe.getItemOutputs().get(i)), "Wrong solid output: " + name);
            for (var tank : plant.getInputTanks()) h.assertTrue(tank.isEmpty(), "Bridge did not consume fluids");
            for (int slot = 4; slot <= 6; slot++) h.assertTrue(plant.getInventory().getStackInSlot(slot).isEmpty(), "Bridge did not consume items");
            h.assertTrue(plant.getEnergyStored() == 0, "Bridge power cost not honored");
        }
        h.succeed();
    }

    private static void tick(MachineArcWelderBlockEntity welder) {
        MachineArcWelderBlockEntity.tick(welder.getLevel(), welder.getBlockPos(), welder.getBlockState(), welder);
    }
    private static MachineArcWelderBlockEntity welder(GameTestHelper h) {
        var pos = new BlockPos(1, 1, 1);
        h.setBlock(pos, ModBlocks.ARC_WELDER.get());
        return (MachineArcWelderBlockEntity) h.getBlockEntity(pos);
    }

    @GameTest(template = "empty", batch = "nuclear_progression")
    public static void everyArcWelderRecipeActuallyProducesAndConsumes(GameTestHelper h) {
        var be = welder(h);
        var fe = be.getCapability(ForgeCapabilities.ENERGY).orElseThrow(() -> new AssertionError("Missing welder FE"));
        for (var recipe : ArcWelderRecipes.recipes) {
            for (int slot = 0; slot <= 3; slot++) be.getInventory().setStackInSlot(slot, ItemStack.EMPTY);
            for (int i = 0; i < recipe.ingredients.length; i++) {
                var input = recipe.ingredients[i];
                h.assertTrue(input.ingredient().getItems().length > 0, "Welder has empty input: " + recipe.output);
                be.getInventory().setStackInSlot(i, input.ingredient().getItems()[0].copyWithCount(input.count()));
            }
            if (recipe.fluid != null) be.tank.setFluid(recipe.fluid.type().getFluid(), recipe.fluid.amount());
            // Only Forge Energy supplies this machine. No creative battery shortcut.
            be.setEnergyStored(0);
            for (int t = 0; t < recipe.duration; t++) {
                fe.receiveEnergy((int) recipe.consumption, false);
                tick(be);
            }
            var output = be.getInventory().getStackInSlot(3);
            h.assertTrue(ItemStack.matches(output, recipe.output), "Welder produced wrong output: " + recipe.output);
            for (int slot = 0; slot < 3; slot++) h.assertTrue(be.getInventory().getStackInSlot(slot).isEmpty(), "Welder did not consume exact inputs");
            h.assertTrue(be.getEnergyStored() == 0, "Welder energy cost differs from recipe");
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "nuclear_progression")
    public static void welderPausesStacksAndReloadsWithoutDuplication(GameTestHelper h) {
        var be = welder(h);
        var recipe = ArcWelderRecipes.recipes.get(0);
        for (int i = 0; i < recipe.ingredients.length; i++) {
            var input = recipe.ingredients[i];
            be.getInventory().setStackInSlot(i, input.ingredient().getItems()[0].copyWithCount(input.count()));
        }
        be.setEnergyStored(100_000);
        for (int i = 0; i < 40; i++) tick(be);
        be.setEnergyStored(0);
        for (int i = 0; i < 20; i++) tick(be);
        h.assertTrue(be.progress == 40, "Power loss discarded paid progress");
        be.setEnergyStored(100_000);
        be.getInventory().setStackInSlot(3, new ItemStack(Items.DIRT, 64));
        for (int i = 0; i < 20; i++) tick(be);
        h.assertTrue(be.progress == 40 && be.getEnergyStored() == 100_000, "Blocked output consumed power/progress");
        be.getInventory().setStackInSlot(3, recipe.output.copyWithCount(60));
        var saved = be.saveWithFullMetadata();
        saved.putLong("capacity", 100_000); // pre-repair placed machine
        var restored = new MachineArcWelderBlockEntity(be.getBlockPos(), be.getBlockState());
        restored.setLevel(h.getLevel());
        restored.load(saved);
        h.assertTrue(restored.getMaxEnergyStored() == MachineArcWelderBlockEntity.MAX_ENERGY, "Old welder buffer not migrated");
        for (int i = 40; i < recipe.duration; i++) tick(restored);
        h.assertTrue(restored.getInventory().getStackInSlot(3).getCount() == 60 + recipe.output.getCount(), "Output did not stack after restart");
        for (int i = 0; i < 20; i++) tick(restored);
        h.assertTrue(restored.getInventory().getStackInSlot(3).getCount() == 60 + recipe.output.getCount(), "Reload produced duplicate output");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "nuclear_progression")
    public static void overlappingWelderIngredientsUseDistinctSlots(GameTestHelper h) {
        var broad = new ArcWelderRecipes.ArcIngredient(Ingredient.of(Items.IRON_INGOT, Items.COPPER_INGOT), 1);
        var exact = ArcWelderRecipes.item(new ItemStack(Items.IRON_INGOT));
        var recipe = new ArcWelderRecipes.ArcWelderRecipe(new ItemStack(Items.GOLD_INGOT), 1, 1, broad, exact);
        h.assertTrue(ArcWelderRecipes.matchSlots(recipe, new ItemStack[]{new ItemStack(Items.IRON_INGOT), new ItemStack(Items.COPPER_INGOT), ItemStack.EMPTY}) != null,
                "Greedy tag matching rejected valid slot permutation");
        h.assertTrue(ArcWelderRecipes.matchSlots(recipe, new ItemStack[]{new ItemStack(Items.IRON_INGOT), ItemStack.EMPTY, ItemStack.EMPTY}) == null,
                "One input slot satisfied two different requirements");
        var be = welder(h);
        var player = CompatibilityGameTests.makeHeadlessPlayer(h, be.getBlockPos().above(5));
        try {
            player.getInventory().setItem(9, new ItemStack(Items.IRON_INGOT));
            var menu = new com.hbm_m.inventory.menu.MachineArcWelderMenu(1, player.getInventory(), be);
            menu.quickMoveStack(player, 8);
            h.assertTrue(be.getInventory().getStackInSlot(0).is(Items.IRON_INGOT)
                    && be.getInventory().getStackInSlot(4).isEmpty(), "Shift-click put recipe input into battery/identifier/upgrade slots");
        } finally { player.discard(); }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "nuclear_progression")
    public static void welderForgeFluidSimulationConsumptionAndInvalidation(GameTestHelper h) {
        var be = welder(h);
        var capability = be.getCapability(ForgeCapabilities.FLUID_HANDLER);
        var fluids = capability.orElseThrow(() -> new AssertionError("Missing welder fluid capability"));
        var water = new FluidStack(Fluids.WATER, 1000);
        h.assertTrue(fluids.fill(water, IFluidHandler.FluidAction.SIMULATE) == 1000 && be.tank.isEmpty(), "Simulated fluid fill mutated tank");
        fluids.fill(water, IFluidHandler.FluidAction.EXECUTE);
        var recipe = new ArcWelderRecipes.ArcWelderRecipe(new ItemStack(Items.GOLD_INGOT), 3, 10,
                new ArcWelderRecipes.FluidRequirement(FluidType.forFluid(Fluids.WATER), 500), ArcWelderRecipes.item(new ItemStack(Items.IRON_INGOT)));
        ArcWelderRecipes.recipes.add(0, recipe);
        try {
            be.getInventory().setStackInSlot(0, new ItemStack(Items.IRON_INGOT));
            be.setEnergyStored(30);
            for (int i = 0; i < 3; i++) tick(be);
            h.assertTrue(be.tank.getFill() == 500 && be.getInventory().getStackInSlot(3).is(Items.GOLD_INGOT), "Fluid/input/output job not atomic");
        } finally { ArcWelderRecipes.recipes.remove(recipe); }
        be.invalidateCaps();
        h.assertFalse(capability.isPresent(), "Removed welder retained fluid capability");
        be.reviveCaps();
        h.assertTrue(be.getCapability(ForgeCapabilities.FLUID_HANDLER).isPresent(), "Revived welder lost fluid capability");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "nuclear_progression")
    public static void handConstructionAndMoldPatternsResolveCorrectly(GameTestHelper h) {
        var grid = craftingGrid();
        int tested = 0;
        for (var raw : h.getLevel().getRecipeManager().getRecipes()) {
            if (!(raw instanceof ShapedRecipe recipe) || !recipe.getId().getPath().startsWith("progression/")) continue;
            grid.clearContent();
            for (int y = 0; y < recipe.getHeight(); y++) for (int x = 0; x < recipe.getWidth(); x++) {
                var input = recipe.getIngredients().get(y * recipe.getWidth() + x);
                if (!input.isEmpty()) {
                    h.assertTrue(input.getItems().length > 0, "Empty progression recipe tag: " + recipe.getId());
                    grid.setItem(y * 3 + x, input.getItems()[0].copy());
                }
            }
            var selected = h.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, grid, h.getLevel()).orElseThrow();
            h.assertTrue(ItemStack.matches(selected.assemble(grid, h.getLevel().registryAccess()), recipe.getResultItem(h.getLevel().registryAccess())),
                    "Ambiguous/unmatchable hand-crafting recipe: " + recipe.getId());
            tested++;
        }
        h.assertTrue(tested >= 20, "Expected bootstrap machinery and working mold recipes");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "nuclear_progression")
    public static void pipeMoldActuallyCastsAndIsReusable(GameTestHelper h) {
        var pos = new BlockPos(1, 1, 1);
        h.setBlock(pos, ModBlocks.FOUNDRY_BASIN.get());
        var basin = (MachineFoundryBasinBlockEntity) h.getBlockEntity(pos);
        basin.insertMold(new ItemStack(ModItems.MOLD_PIPE.get()));
        basin.type = MaterialType.STEEL;
        basin.amount = basin.getCapacity();
        for (int i = 0; i < 100; i++) MachineFoundryBasinBlockEntity.tick(h.getLevel(), basin.getBlockPos(), basin.getBlockState(), basin);
        h.assertTrue(basin.getOutputSlot().is(ModItems.PIPE_STEEL.get()) && basin.getOutputSlot().getCount() == 1, "New mold route does not cast steel pipe");
        h.assertTrue(basin.amount == 0 && basin.getMoldSlot().is(ModItems.MOLD_PIPE.get()), "Casting consumed reusable mold or retained molten input");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "nuclear_progression")
    public static void allAssemblerCostsFitAndExistingBuffersUpgrade(GameTestHelper h) {
        var pos = new BlockPos(1, 1, 1);
        h.setBlock(pos, ModBlocks.MACHINE_ASSEMBLER.get());
        var assembler = (MachineAssemblerBlockEntity) h.getBlockEntity(pos);
        var save = assembler.saveWithFullMetadata();
        save.putLong("capacity", 100_000);
        assembler.load(save);
        for (var raw : h.getLevel().getRecipeManager().getRecipes()) if (raw instanceof com.hbm_m.recipe.AssemblerRecipe recipe)
            h.assertTrue(recipe.getPowerConsumption() <= assembler.getMaxEnergyStored(), "Assembler cost exceeds buffer: " + recipe.getId());
        var fe = assembler.getCapability(ForgeCapabilities.ENERGY).orElseThrow(() -> new AssertionError("Missing assembler FE"));
        h.assertTrue(fe.receiveEnergy(5_000_000, true) == 5_000_000 && assembler.getEnergyStored() == 0, "FE simulation changed assembler");
        h.assertTrue(fe.receiveEnergy(5_000_000, false) == 5_000_000, "Endgame assembler cannot intake Forge power");
        h.succeed();
    }
}
