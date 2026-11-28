package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.ResearchReactorBlockEntity;
import com.hbm_m.inventory.menu.ResearchReactorMenu;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.industrial.ResearchFuelPlateItem;
import com.hbm_m.recipe.AssemblerRecipe;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("hbm_m")
@PrefixGameTestTemplate(false)
public final class ResearchReactorGameTests {
    private static ResearchReactorBlockEntity place(GameTestHelper h) {
        h.setBlock(new BlockPos(2, 2, 2), ModBlocks.REACTOR_SMALL.get());
        return (ResearchReactorBlockEntity) h.getBlockEntity(new BlockPos(2, 2, 2));
    }
    private static void pool(GameTestHelper h, boolean fill) {
        for (Direction side : Direction.Plane.HORIZONTAL) for (int y = 0; y < 3; y++)
            h.setBlock(new BlockPos(2, 2 + y, 2).relative(side), fill ? Blocks.WATER : Blocks.AIR);
        h.setBlock(new BlockPos(2, 1, 2), fill ? Blocks.WATER : Blocks.AIR);
        h.setBlock(new BlockPos(2, 5, 2), fill ? Blocks.WATER : Blocks.AIR);
    }
    private static void tick(ResearchReactorBlockEntity be, int count) {
        for (int i = 0; i < count && !be.isRemoved(); i++) ResearchReactorBlockEntity.tick(be.getLevel(), be.getBlockPos(), be.getBlockState(), be);
    }
    private static void starter(ResearchReactorBlockEntity be) {
        be.inventory.setItem(0, new ItemStack(ModItems.PLATE_FUEL_RA226BE.get()));
        be.inventory.setItem(1, new ItemStack(ModItems.PLATE_FUEL_U235.get()));
    }

    @GameTest(template = "empty", batch = "research_reactor")
    public static void placementPartsRecipesAndFuelAreReal(GameTestHelper h) {
        var be = place(h);
        h.assertBlockPresent(ModBlocks.UNIVERSAL_MACHINE_PART.get(), new BlockPos(2, 3, 2));
        h.assertBlockPresent(ModBlocks.UNIVERSAL_MACHINE_PART.get(), new BlockPos(2, 4, 2));
        h.assertTrue(h.getBlockEntity(new BlockPos(2, 3, 2)).getCapability(ForgeCapabilities.ITEM_HANDLER).isPresent(), "Middle part does not forward item automation");
        h.assertTrue(h.getBlockEntity(new BlockPos(2, 4, 2)).getCapability(ForgeCapabilities.FLUID_HANDLER).isPresent(), "Top part does not forward gas extraction");
        h.setBlock(new BlockPos(5, 4, 2), Blocks.DIAMOND_BLOCK);
        h.assertTrue(!ModBlocks.REACTOR_SMALL.get().defaultBlockState().canSurvive(h.getLevel(), h.absolutePos(new BlockPos(5, 2, 2))), "Placement would overwrite a blocked upper column");
        h.assertTrue(!be.getCapability(ForgeCapabilities.ENERGY).isPresent(), "Research reactor falsely advertises free electricity");
        var machines = new java.util.ArrayList<ItemStack>();
        com.hbm_m.main.CreativeModeTabEventHandler.populateMachinesTab((s, v) -> machines.add(s));
        h.assertTrue(machines.stream().filter(s -> s.is(ModBlocks.REACTOR_SMALL.get().asItem())).count() == 1, "Working research reactor is missing/duplicated in the normal machine tab");
        var fuels = new java.util.ArrayList<ItemStack>();
        com.hbm_m.main.CreativeModeTabEventHandler.populateFuelTab((s, v) -> fuels.add(s));
        h.assertTrue(fuels.stream().filter(s -> s.getItem() instanceof ResearchFuelPlateItem).count() == 7, "Fuel plates are missing/duplicated in the normal fuel tab");
        for (var name : java.util.List.of("reactor", "fuel_u233", "fuel_u235", "fuel_pu239", "fuel_mox", "fuel_sa326", "fuel_ra226be", "fuel_pu238be")) {
            var recipe = (AssemblerRecipe) h.getLevel().getRecipeManager().byKey(ResourceLocation.fromNamespaceAndPath("hbm_m", "research/" + name)).orElseThrow();
            h.assertTrue(recipe.getIngredients().stream().allMatch(i -> i.getItems().length > 0), "Research recipe has an empty tag: " + name);
            var result = recipe.getResultItem(h.getLevel().registryAccess());
            if (name.startsWith("fuel_")) h.assertTrue(result.getItem() instanceof ResearchFuelPlateItem && result.getMaxStackSize() == 1, "Fuel is an inert placeholder");
            else h.assertTrue(result.is(ModBlocks.REACTOR_SMALL.get().asItem()), "Wrong reactor output");
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "research_reactor")
    public static void coldStartCoolingIrradiationAndScram(GameTestHelper h) {
        var be = place(h); pool(h, true); starter(be);
        be.inventory.setItem(ResearchReactorBlockEntity.INPUT, new ItemStack(Items.GOLD_INGOT));
        be.setTarget(1); tick(be, 600);
        h.assertTrue(!be.isRemoved() && be.heat > 0 && be.heat < ResearchReactorBlockEntity.MAX_HEAT && be.waterCells == 14, "Pool-cooled reactor failed its cold start");
        h.assertTrue(!be.inventory.getItem(ResearchReactorBlockEntity.OUTPUT).isEmpty() && be.inventory.getItem(12).isEmpty(), "Neutron transmutation did not finish");
        h.assertTrue(ResearchFuelPlateItem.burnup(be.inventory.getItem(1)) > 0, "Fission fuel did not consume yield");
        be.setTarget(0); tick(be, 30);
        h.assertTrue(be.rodLevel == 0 && be.totalFlux == 0, "Manual SCRAM did not stop neutron production");
        be.setTarget(1); tick(be, 30);
        h.setBlock(new BlockPos(3, 2, 2), Blocks.REDSTONE_BLOCK); tick(be, 1);
        h.assertTrue(be.rodLevel == 0 && be.targetLevel == 0 && be.totalFlux == 0, "Redstone emergency stop failed");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "research_reactor")
    public static void operatingStateAndBurnupSurviveReload(GameTestHelper h) {
        var be = place(h); pool(h, true); starter(be);
        be.inventory.setItem(12, new ItemStack(Items.GOLD_INGOT)); be.setTarget(0.5); tick(be, 40);
        var saved = be.saveWithoutMetadata();
        var restored = new ResearchReactorBlockEntity(be.getBlockPos(), be.getBlockState());
        restored.setLevel(h.getLevel()); restored.load(saved);
        h.assertTrue(restored.rodLevel == be.rodLevel && restored.targetLevel == be.targetLevel
                && restored.heat == be.heat && restored.progress == be.progress
                && ItemStack.matches(restored.inventory.getItem(1), be.inventory.getItem(1)), "Reload lost running reactor state");
        tick(be, 10); tick(restored, 10);
        h.assertTrue(restored.heat == be.heat && restored.totalFlux == be.totalFlux && restored.progress == be.progress, "Reload changed neutron/cooling evolution");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "research_reactor")
    public static void allSevenFuelPlatesRetainTheirIdentityOnActualDepletion(GameTestHelper h) {
        var be = place(h); pool(h, true);
        var spent = new java.util.HashSet<net.minecraft.world.item.Item>();
        for (var registered : java.util.List.of(ModItems.PLATE_FUEL_U233, ModItems.PLATE_FUEL_U235, ModItems.PLATE_FUEL_PU239,
                ModItems.PLATE_FUEL_MOX, ModItems.PLATE_FUEL_SA326, ModItems.PLATE_FUEL_RA226BE, ModItems.PLATE_FUEL_PU238BE)) {
            be.inventory.clearContent(); be.setTarget(0); tick(be, 25);
            var stack = new ItemStack(registered.get()); var plate = (ResearchFuelPlateItem) stack.getItem();
            stack.getOrCreateTag().putInt("hbm_m:research_burnup", plate.lifetime() - 1);
            if (!plate.isSource()) be.inventory.setItem(1, new ItemStack(ModItems.PLATE_FUEL_RA226BE.get()));
            be.inventory.setItem(0, stack); be.setTarget(1); tick(be, 40);
            var result = be.inventory.getItem(0).copy();
            h.assertTrue(ItemStack.matches(result, plate.depleted()) && result.getCount() == 1
                    && !result.is(ModItems.NUCLEAR_WASTE.get()) && spent.add(result.getItem()),
                    "Plate depletion lost or conflated its isotope identity: " + registered.get());
            tick(be, 10); h.assertTrue(ItemStack.matches(result, be.inventory.getItem(0)), "Spent plate changed a second time");
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "research_reactor")
    public static void depletedFuelChangesOnceAndLegacyOversizedStacksArePreserved(GameTestHelper h) {
        var be = place(h); pool(h, true);
        var source = new ItemStack(ModItems.PLATE_FUEL_RA226BE.get());
        source.getOrCreateTag().putInt("hbm_m:research_burnup", ((ResearchFuelPlateItem) source.getItem()).lifetime() - 1);
        be.inventory.setItem(0, source); be.setTarget(1); tick(be, 25);
        h.assertTrue(be.inventory.getItem(0).is(com.hbm_m.item.industrial.ResearchSpentFuel.getHot(ResearchFuelPlateItem.Kind.RA226BE)), "Source did not become its hot depleted waste");
        tick(be, 30); h.assertTrue(be.totalFlux == 0 && be.inventory.getItem(0).getCount() == 1, "Spent source kept producing neutrons or duplicated waste");
        be.setTarget(0); tick(be, 25);
        var legacy = new ItemStack(ModItems.PLATE_FUEL_U235.get(), 64);
        be.inventory.setItem(1, legacy); be.setTarget(1); tick(be, 40);
        h.assertTrue(be.inventory.getItem(1).getCount() == 64 && ResearchFuelPlateItem.burnup(legacy) == 0 && be.targetLevel == 0,
                "Legacy placeholder stack was destroyed instead of requiring splitting");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "research_reactor")
    public static void tritiumBackpressureAndCapabilitiesAreConservative(GameTestHelper h) {
        var be = place(h); pool(h, true); starter(be);
        var items = be.getCapability(ForgeCapabilities.ITEM_HANDLER).orElseThrow(() -> new AssertionError("Missing research automation"));
        h.assertTrue(items.insertItem(0, new ItemStack(Items.DIRT), true).getCount() == 1, "Reactor accepts arbitrary fuel");
        be.inventory.setItem(12, new ItemStack(ModItems.LITHIUM_POWDER.get(), 2));
        be.gas.fillMb(com.hbm_m.inventory.fluid.ModFluids.TRITIUM.getSource(), 64000); be.setTarget(1); tick(be, 400);
        h.assertTrue(be.inventory.getItem(12).getCount() == 2 && be.progress == 0, "Full gas buffer consumed an irradiation input");
        var lazy = be.getCapability(ForgeCapabilities.FLUID_HANDLER);
        var handler = lazy.orElseThrow(() -> new AssertionError("Missing irradiation gas output"));
        h.assertTrue(handler.drain(1000, IFluidHandler.FluidAction.SIMULATE).getAmount() == 1000 && be.gas.getFill() == 64000, "Simulation drained real gas");
        handler.drain(1000, IFluidHandler.FluidAction.EXECUTE); tick(be, 500);
        h.assertTrue(be.inventory.getItem(12).getCount() == 1 && be.gas.getFill() == 64000, "Tritium recipe did not conserve 1000 mB per input");
        h.assertTrue(items.extractItem(0, 1, false).isEmpty(), "Automation pulled fuel from an operating reactor");
        be.invalidateCaps(); h.assertTrue(!lazy.isPresent(), "Removed capability remained valid");
        be.reviveCaps(); h.assertTrue(be.getCapability(ForgeCapabilities.FLUID_HANDLER).isPresent(), "Reload did not revive fluid capability");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "research_reactor")
    public static void dryFailureIsLocalAndLeavesNoLiveFuel(GameTestHelper h) {
        var be = place(h); starter(be);
        h.setBlock(new BlockPos(4, 2, 2), Blocks.DIAMOND_BLOCK);
        be.setTarget(1); tick(be, 2000);
        h.assertTrue(be.isRemoved() && be.inventory.isEmpty(), "Dry reactor did not fail or dropped live fuel");
        h.assertBlockPresent(ModBlocks.RBMK_DEBRIS_RADIATING.get(), new BlockPos(2, 2, 2));
        h.assertBlockPresent(Blocks.DIAMOND_BLOCK, new BlockPos(4, 2, 2));
        h.assertBlockPresent(Blocks.AIR, new BlockPos(2, 3, 2));
        h.succeed();
    }

    @GameTest(template = "empty", batch = "research_reactor")
    public static void menuUsesLiveSlotsAndServerAuthoritativeButtons(GameTestHelper h) {
        var be = place(h); var player = CompatibilityGameTests.makeHeadlessPlayer(h, be.getBlockPos().above(5));
        try {
            var menu = new ResearchReactorMenu(1, player.getInventory(), be);
            h.assertTrue(menu.slots.size() == 50, "Missing machine/player slots");
            player.getInventory().setItem(9, new ItemStack(ModItems.PLATE_FUEL_U235.get()));
            h.assertTrue(!menu.quickMoveStack(player, 14).isEmpty() && be.inventory.getItem(0).is(ModItems.PLATE_FUEL_U235.get()), "Shift-click did not load the real fuel inventory");
            h.assertTrue(menu.clickMenuButton(player, 2) && be.targetLevel == 1, "Start button bypassed or missed server state");
            tick(be, 25); h.assertTrue(!menu.getSlot(0).mayPickup(player), "GUI can remove live fuel");
            h.assertTrue(menu.clickMenuButton(player, 0) && be.targetLevel == 0 && !menu.clickMenuButton(player, 99), "Invalid or SCRAM button handling");
            h.assertTrue(ItemStack.matches(menu.getSlot(0).getItem(), be.inventory.getItem(0)), "GUI displays a detached fuel copy");
        } finally { player.discard(); }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "research_reactor", timeoutTicks = 400)
    public static void commonResearchRecipesRetainProjectEValuesWithoutWasteProfit(GameTestHelper h) throws Exception {
        if (!Boolean.getBoolean("hbm_m.expectProjectE") || com.hbm_m.config.ModClothConfig.get().projectEPolicy
                != com.hbm_m.config.ModClothConfig.ProjectEPolicy.PERMISSIVE) { h.succeed(); return; }
        var proxy = Class.forName("moze_intel.projecte.api.ProjectEAPI").getMethod("getEMCProxy").invoke(null);
        var value = Class.forName("moze_intel.projecte.api.proxy.IEMCProxy").getMethod("getValue", ItemStack.class);
        h.succeedWhen(() -> {
            try {
                long waste = ((Number) value.invoke(proxy, new ItemStack(ModItems.NUCLEAR_WASTE.get()))).longValue();
                StringBuilder diagnostic = new StringBuilder();
                var construction = h.getLevel().getRecipeManager().byKey(ResourceLocation.fromNamespaceAndPath("hbm_m", "research/reactor")).orElseThrow();
                for (var ingredient : construction.getIngredients()) for (var stack : ingredient.getItems())
                    diagnostic.append(stack.getItem()).append('=').append(value.invoke(proxy, stack)).append(' ');
                h.assertTrue(((Number) value.invoke(proxy, new ItemStack(ModBlocks.REACTOR_SMALL.get()))).longValue() > 0, "Research reactor lost its ProjectE mapping: " + diagnostic);
                for (var item : java.util.List.of(ModItems.PLATE_FUEL_U235.get(), ModItems.PLATE_FUEL_PU239.get(),
                        ModItems.PLATE_FUEL_MOX.get(), ModItems.PLATE_FUEL_RA226BE.get())) {
                    long fresh = ((Number) value.invoke(proxy, new ItemStack(item))).longValue();
                    long spent = ((Number) value.invoke(proxy, ((ResearchFuelPlateItem) item).depleted())).longValue();
                    h.assertTrue(fresh > 0 && fresh >= Math.max(waste, spent), "Fresh research fuel lacks EMC or gains value on depletion: " + item);
                }
            } catch (ReflectiveOperationException error) { throw new AssertionError(error); }
        });
    }
}
