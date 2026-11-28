package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.rbmk.RBMKColumnBlock;
import com.hbm_m.blockentity.machines.rbmk.*;
import com.hbm_m.blockentity.machines.MachineSteamTurbineBlockEntity;
import com.hbm_m.handler.rbmk.NeutronNodeWorld;
import com.hbm_m.handler.rbmk.RBMKNeutronHandler;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.inventory.menu.RBMKControlMenu;
import com.hbm_m.inventory.menu.RBMKRodMenu;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.rbmk.RBMKRodItem;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.recipe.RBMKIrradiationRecipe;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.gametest.*;

@GameTestHolder("hbm_m")
@PrefixGameTestTemplate(false)
public final class RBMKGameTests {
    private static final IFluidHandler.FluidAction EXECUTE = IFluidHandler.FluidAction.EXECUTE;
    private static final IFluidHandler.FluidAction SIMULATE = IFluidHandler.FluidAction.SIMULATE;

    private static RBMKColumnBlockEntity column(GameTestHelper h, BlockPos p, Block block) {
        h.setBlock(p, block);
        ((RBMKColumnBlock) block).setPlacedBy(h.getLevel(), h.absolutePos(p), block.defaultBlockState(), null, new ItemStack(block));
        return (RBMKColumnBlockEntity) h.getBlockEntity(p);
    }
    private static IFluidHandler fluids(net.minecraft.world.level.block.entity.BlockEntity be) {
        return be.getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.UP).orElseThrow(() -> new AssertionError("No fluid connection"));
    }
    private static void tick(RBMKColumnBlockEntity be) {
        var l = be.getLevel(); var p = be.getBlockPos(); var s = be.getBlockState();
        if (be instanceof RBMKRodBlockEntity r) RBMKRodBlockEntity.tick(l, p, s, r);
        if (be instanceof RBMKBoilerBlockEntity b) RBMKBoilerBlockEntity.tick(l, p, s, b);
        if (be instanceof RBMKControlManualBlockEntity c) RBMKControlManualBlockEntity.tick(l, p, s, c);
        if (be instanceof RBMKOutgasserBlockEntity o) RBMKOutgasserBlockEntity.tick(l, p, s, o);
    }

    @GameTest(template = "empty", timeoutTicks = 60)
    public static void columnHasRealUpperCollisionAndFluidPorts(GameTestHelper h) {
        BlockPos p = new BlockPos(2, 2, 2);
        var boiler = (RBMKBoilerBlockEntity) column(h, p, ModBlocks.RBMK_BOILER.get());
        for (int i = 1; i <= 3; i++) {
            h.assertBlockPresent(ModBlocks.RBMK_COLUMN_PART.get(), p.above(i));
            h.assertTrue(!h.getBlockState(p.above(i)).getCollisionShape(h.getLevel(), h.absolutePos(p.above(i))).isEmpty(), "Upper column is not solid");
            h.assertTrue(fluids(h.getBlockEntity(p.above(i))).fill(new FluidStack(net.minecraft.world.level.material.Fluids.WATER, 1000), EXECUTE) == 1000, "Upper fluid port did not forward");
        }
        h.assertTrue(boiler.waterTank.getFill() == 3000, "Upper ports have separate inventories");
        var cached = boiler.getCapability(ForgeCapabilities.FLUID_HANDLER);
        h.setBlock(p.above(2), Blocks.AIR);
        h.assertTrue(!(h.getBlockEntity(p) instanceof RBMKColumnBlockEntity), "Breaking upper column left controller running");
        h.assertTrue(!cached.isPresent(), "Removed column retained fluid capability");
        h.assertBlockNotPresent(ModBlocks.RBMK_COLUMN_PART.get(), p.above(1));
        h.assertBlockNotPresent(ModBlocks.RBMK_COLUMN_PART.get(), p.above(3));
        h.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void coldReactorMakesSteamAndExportablePowerAndScrams(GameTestHelper h) {
        var west = (RBMKRodBlockEntity) column(h, new BlockPos(1, 2, 3), ModBlocks.RBMK_ROD_MOD.get());
        var control = (RBMKControlManualBlockEntity) column(h, new BlockPos(2, 2, 3), ModBlocks.RBMK_CONTROL.get());
        var east = (RBMKRodBlockEntity) column(h, new BlockPos(3, 2, 3), ModBlocks.RBMK_ROD_MOD.get());
        var boiler = (RBMKBoilerBlockEntity) column(h, new BlockPos(2, 2, 2), ModBlocks.RBMK_BOILER.get());
        west.load(new ItemStack(ModItems.RBMK_FUEL_LEU235.get())); east.load(new ItemStack(ModItems.RBMK_FUEL_LEU235.get()));
        control.setTarget(0.1);
        boiler.cycleCompressor(); boiler.cycleCompressor(); boiler.cycleCompressor();
        fluids(boiler).fill(new FluidStack(net.minecraft.world.level.material.Fluids.WATER, 10000), EXECUTE);
        BlockPos tp = new BlockPos(6, 2, 2);
        h.setBlock(tp, ModBlocks.STEAM_TURBINE.get());
        var turbine = (MachineSteamTurbineBlockEntity) h.getBlockEntity(tp);
        long power = 0, steam = 0;
        for (int i = 0; i < 3000; i++) {
            fluids(boiler).fill(new FluidStack(net.minecraft.world.level.material.Fluids.WATER, 10000), EXECUTE);
            tick(west); tick(control); tick(east); tick(boiler); NeutronNodeWorld.tick(h.getLevel());
            FluidStack available = fluids(boiler).drain(400, SIMULATE);
            int accepted = fluids(turbine).fill(available, EXECUTE);
            fluids(boiler).drain(accepted, EXECUTE); steam += accepted;
            MachineSteamTurbineBlockEntity.tick(h.getLevel(), turbine.getBlockPos(), turbine.getBlockState(), turbine);
            power += turbine.getCapability(ForgeCapabilities.ENERGY).orElseThrow(() -> new AssertionError("Missing turbine FE output")).extractEnergy(50000, false);
        }
        h.assertTrue(!west.isRemoved() && !east.isRemoved(), "Cooled LEU starter reactor melted: water=" + boiler.waterTank.getFill() + " steam=" + boiler.steamTank.getFill() + " heat=" + boiler.heat + " rods=" + west.heat + "," + east.heat);
        h.assertTrue(steam > 0 && power > 0, "Cold reactor did not produce steam/FE: steam=" + steam + " power=" + power + " heat=" + boiler.heat);
        h.assertTrue(west.lastFluxQuantity > 0, "No neutron exchange between rods");
        h.assertTrue(RBMKRodItem.getEnrichment(west.fuelSlot) < 1, "Fuel did not deplete");
        control.setTarget(0);
        for (int i = 0; i < 370; i++) { tick(control); tick(west); tick(east); NeutronNodeWorld.tick(h.getLevel()); }
        h.assertTrue(control.level == 0 && west.lastFluxQuantity == 0 && east.lastFluxQuantity == 0, "Fully inserted control failed to stop chain reaction");
        h.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 60)
    public static void boilerConservesWaterAndRespectsBackpressureAllGrades(GameTestHelper h) {
        var b = (RBMKBoilerBlockEntity) column(h, new BlockPos(2, 2, 2), ModBlocks.RBMK_BOILER.get());
        int[] output = {10000, 1000, 100, 10};
        for (int grade = 0; grade < 4; grade++) {
            fluids(b).fill(new FluidStack(net.minecraft.world.level.material.Fluids.WATER, 100), EXECUTE);
            b.heat = 800; tick(b);
            h.assertTrue(b.waterTank.getFill() == 0 && b.steamTank.getFill() == output[grade], "Wrong mass at steam grade " + grade);
            b.cycleCompressor(); h.assertTrue(b.steamGrade == grade, "Changed grade with a full tank");
            b.steamTank.setFill(b.steamTank.getMaxFill());
            fluids(b).fill(new FluidStack(net.minecraft.world.level.material.Fluids.WATER, 100), EXECUTE);
            tick(b); h.assertTrue(b.waterTank.getFill() == 100, "Backpressure destroyed coolant");
            b.waterTank.setFill(0); fluids(b).drain(Integer.MAX_VALUE, EXECUTE); b.cycleCompressor();
        }
        h.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 60)
    public static void irradiationProducesTritiumAndGoldAndPersists(GameTestHelper h) {
        var o = (RBMKOutgasserBlockEntity) column(h, new BlockPos(2, 2, 2), ModBlocks.RBMK_OUTGASSER.get());
        var handler = o.getCapability(ForgeCapabilities.ITEM_HANDLER).orElseThrow(() -> new AssertionError("Missing automation"));
        h.assertTrue(handler.insertItem(0, new ItemStack(ModItems.LITHIUM_POWDER.get()), false).isEmpty(), "Lithium rejected");
        var node = new RBMKNeutronHandler.RBMKNeutronNode(o, o.getRBMKType(), true);
        o.receiveFlux(new RBMKNeutronHandler.RBMKNeutronStream(node, net.minecraft.world.phys.Vec3.ZERO, 5000, 0)); tick(o);
        CompoundTag saved = o.saveWithoutMetadata();
        o.load(saved);
        h.assertTrue(o.progress == 5000 && o.rodSlot.getCount() == 1, "Irradiation progress not persisted");
        o.receiveFlux(new RBMKNeutronHandler.RBMKNeutronStream(node, net.minecraft.world.phys.Vec3.ZERO, 5000, 0)); tick(o);
        h.assertTrue(o.rodSlot.isEmpty() && fluids(o).drain(2000, EXECUTE).getAmount() == 1000, "Lithium did not produce exactly one bucket of tritium");
        handler.insertItem(0, new ItemStack(Items.GOLD_INGOT), false);
        o.receiveFlux(new RBMKNeutronHandler.RBMKNeutronStream(node, net.minecraft.world.phys.Vec3.ZERO, 10000, 0)); tick(o);
        h.assertTrue(handler.extractItem(1, 64, false).is(ModItems.getIngot(ModIngots.AU198).get()), "Gold transmutation failed");
        h.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 60)
    public static void fuelMenuUsesLiveInventoryAndControlsUseServerButtons(GameTestHelper h) {
        var rod = (RBMKRodBlockEntity) column(h, new BlockPos(2, 2, 2), ModBlocks.RBMK_ROD.get());
        var control = (RBMKControlManualBlockEntity) column(h, new BlockPos(3, 2, 2), ModBlocks.RBMK_CONTROL.get());
        var player = CompatibilityGameTests.makeHeadlessPlayer(h, rod.getBlockPos().above(5));
        try {
            rod.load(new ItemStack(ModItems.RBMK_FUEL_LEU235.get()));
            var menu = new RBMKRodMenu(1, player.getInventory(), rod);
            h.assertTrue(menu.slots.size() == 37, "No usable player inventory in fuel GUI");
            tick(rod);
            h.assertTrue(menu.getSlot(0).getItem() == rod.fuelSlot, "Fuel GUI uses stale copy");
            double remaining = RBMKRodItem.getYield(rod.fuelSlot);
            menu.getSlot(0).setChanged();
            h.assertTrue(RBMKRodItem.getYield(rod.fuelSlot) == remaining, "Opening menu reset fuel burnup");
            var controls = new RBMKControlMenu(2, player.getInventory(), control);
            h.assertTrue(controls.slots.isEmpty(), "Manual controls must not expose inventory slots");
            h.assertTrue(controls.clickMenuButton(player, 2) && control.targetLevel == 1, "Control button ignored server");
            control.level = 1;
            h.setBlock(new BlockPos(3, 2, 1), Blocks.REDSTONE_BLOCK); tick(control);
            h.assertTrue(control.level == 0 && control.targetLevel == 0, "Redstone SCRAM failed");
        } finally { player.discard(); }
        h.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 60)
    public static void operatingFuelAndBoilerSurviveSerialization(GameTestHelper h) {
        var rod = (RBMKRodBlockEntity) column(h, new BlockPos(2, 2, 2), ModBlocks.RBMK_ROD_MOD.get());
        rod.load(new ItemStack(ModItems.RBMK_FUEL_LEU235.get()));
        tick(rod); rod.heat = 350; rod.fluxQuantity = 22; rod.fluxFastRatio = 0.25;
        double yield = RBMKRodItem.getYield(rod.fuelSlot);
        CompoundTag saved = rod.saveWithoutMetadata();
        var restored = new RBMKRodBlockEntity(rod.getBlockPos(), rod.getBlockState()); restored.setLevel(h.getLevel()); restored.load(saved);
        h.assertTrue(restored.isModerated() && restored.heat == 350 && restored.fluxQuantity == 22 && restored.fluxFastRatio == 0.25 && RBMKRodItem.getYield(restored.fuelSlot) == yield, "Operating fuel state lost on reload");
        var boiler = (RBMKBoilerBlockEntity) column(h, new BlockPos(5, 2, 2), ModBlocks.RBMK_BOILER.get());
        boiler.cycleCompressor(); fluids(boiler).fill(new FluidStack(net.minecraft.world.level.material.Fluids.WATER, 1000), EXECUTE);
        boiler.heat = 350; tick(boiler); CompoundTag water = boiler.saveWithoutMetadata();
        var restoredBoiler = new RBMKBoilerBlockEntity(boiler.getBlockPos(), boiler.getBlockState()); restoredBoiler.load(water);
        h.assertTrue(restoredBoiler.steamTank.getFill() == boiler.steamTank.getFill() && restoredBoiler.steamTank.getTankType() == ModFluids.HOTSTEAM.getSource(), "Steam grade or contents lost on reload");
        h.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 60)
    public static void meltdownIsLocalAndRemovesLiveFuel(GameTestHelper h) {
        var rod = (RBMKRodBlockEntity) column(h, new BlockPos(2, 2, 2), ModBlocks.RBMK_ROD.get());
        rod.load(new ItemStack(ModItems.RBMK_FUEL_HEU235.get())); rod.heat = 10000;
        h.setBlock(new BlockPos(2, 6, 2), Blocks.DIAMOND_BLOCK);
        tick(rod);
        h.assertBlockPresent(ModBlocks.RBMK_DEBRIS_RADIATING.get(), new BlockPos(2, 2, 2));
        h.assertTrue(rod.isRemoved() && rod.fuelSlot.isEmpty(), "Melted reactor retained fuel");
        h.assertBlockPresent(Blocks.DIAMOND_BLOCK, new BlockPos(2, 6, 2));
        h.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 60)
    public static void irradiationRecipeNetworkRoundTrip(GameTestHelper h) {
        var recipes = h.getLevel().getRecipeManager().getAllRecipesFor(RBMKIrradiationRecipe.Type.INSTANCE);
        h.assertTrue(recipes.size() >= 4, "Irradiation recipe family absent");
        for (var r : recipes) {
            var buf = new net.minecraft.network.FriendlyByteBuf(io.netty.buffer.Unpooled.buffer());
            try {
                r.getSerializer(); RBMKIrradiationRecipe.Serializer.INSTANCE.toNetwork(buf, r);
                var restored = RBMKIrradiationRecipe.Serializer.INSTANCE.fromNetwork(r.id(), buf);
                h.assertTrue(java.util.Arrays.stream(r.input().getItems()).allMatch(restored.input()::test) && restored.neutronCost() == r.neutronCost()
                        && ItemStack.matches(restored.output(), r.output()) && (restored.fluid().isEmpty() && r.fluid().isEmpty()
                        || restored.fluid().isFluidStackIdentical(r.fluid())), "Recipe sync mismatch: " + r.id());
            } finally { buf.release(); }
        }
        h.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 60)
    public static void screwdriverLinksAUsableConsoleAndAz5StopsControls(GameTestHelper h) {
        var fuel = (RBMKRodBlockEntity) column(h, new BlockPos(2, 2, 2), ModBlocks.RBMK_ROD_MOD.get());
        var rod = (RBMKControlManualBlockEntity) column(h, new BlockPos(3, 2, 2), ModBlocks.RBMK_CONTROL_MOD.get());
        h.setBlock(new BlockPos(2, 2, 6), ModBlocks.RBMK_CONSOLE.get());
        var console = (com.hbm_m.blockentity.machines.MachineRbmkConsoleBlockEntity) h.getBlockEntity(new BlockPos(2, 2, 6));
        var player = CompatibilityGameTests.makeHeadlessPlayer(h, fuel.getBlockPos().above(5));
        try {
            player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(ModItems.SCREWDRIVER.get()));
            player.setShiftKeyDown(true);
            var hit = new net.minecraft.world.phys.BlockHitResult(fuel.getBlockPos().getCenter(), Direction.UP, fuel.getBlockPos(), false);
            fuel.getBlockState().use(h.getLevel(), player, net.minecraft.world.InteractionHand.MAIN_HAND, hit);
            player.setShiftKeyDown(false);
            console.getBlockState().use(h.getLevel(), player, net.minecraft.world.InteractionHand.MAIN_HAND,
                    new net.minecraft.world.phys.BlockHitResult(console.getBlockPos().getCenter(), Direction.UP, console.getBlockPos(), false));
            h.assertTrue(fuel.getBlockPos().equals(console.reactorOrigin), "Screwdriver did not link console");
            console.handleControl(h.getLevel(), 0, 0.1, 0, new int[]{1});
            h.assertTrue(rod.targetLevel == 0.1, "Console cannot set the starter's 10% withdrawal");
            rod.level = 0.1; console.handleControl(h.getLevel(), 1, 0, 0, new int[0]);
            h.assertTrue(rod.level == 0 && rod.targetLevel == 0, "AZ-5 did not insert the linked control");
            var restored = new RBMKControlManualBlockEntity(rod.getBlockPos(), rod.getBlockState());
            restored.load(rod.saveWithoutMetadata());
            h.assertTrue(restored.isModerated(), "Moderated control lost its identity on reload");
        } finally { player.discard(); }
        h.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 60)
    public static void turbineRejectsMixedGradesAndCondenserAcceptsExhaust(GameTestHelper h) {
        h.setBlock(new BlockPos(2, 2, 2), ModBlocks.STEAM_TURBINE.get());
        var turbine = (MachineSteamTurbineBlockEntity) h.getBlockEntity(new BlockPos(2, 2, 2));
        h.assertTrue(fluids(turbine).fill(new FluidStack(ModFluids.STEAM.getSource(), 100), EXECUTE) == 100, "Turbine rejected steam");
        h.assertTrue(fluids(turbine).fill(new FluidStack(ModFluids.HOTSTEAM.getSource(), 100), EXECUTE) == 0, "Turbine mixed steam grades");
        MachineSteamTurbineBlockEntity.tick(h.getLevel(), turbine.getBlockPos(), turbine.getBlockState(), turbine);
        FluidStack exhaust = fluids(turbine).drain(100, EXECUTE);
        h.assertTrue(exhaust.getAmount() == 1 && turbine.getTanks()[0].isEmpty() && turbine.getEnergyStored() == 200,
                "Normal steam must pay one whole100mB operation and return exactly1mB spent steam/200HE");
        h.setBlock(new BlockPos(5, 2, 2), ModBlocks.STEAM_CONDENSER.get());
        var condenser = (com.hbm_m.blockentity.machines.MachineSteamCondenserBlockEntity) h.getBlockEntity(new BlockPos(5, 2, 2));
        h.assertTrue(fluids(condenser).fill(exhaust, EXECUTE) == 1, "Condenser rejects turbine exhaust");
        for (int i = 0; i < 2; i++) com.hbm_m.blockentity.machines.MachineSteamCondenserBlockEntity.tick(h.getLevel(), condenser.getBlockPos(), condenser.getBlockState(), condenser);
        var water = fluids(condenser).drain(100, EXECUTE);
        h.assertTrue(water.getFluid() == net.minecraft.world.level.material.Fluids.WATER && water.getAmount() == 1,
                "Condenser did not return exactly1mB vanilla water without multiplying the100mB steam input");
        h.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 60)
    public static void namedFuelStartsFreshAndDepletedFuelStaysDepleted(GameTestHelper h) {
        ItemStack stack = new ItemStack(ModItems.RBMK_FUEL_LEU235.get());
        stack.setHoverName(net.minecraft.network.chat.Component.literal("Test fuel"));
        h.assertTrue(RBMKRodItem.getEnrichment(stack) == 1, "Named fresh fuel became depleted");
        RBMKRodItem.setYield(stack, 0);
        var rod = (RBMKRodItem) stack.getItem();
        h.assertTrue(rod.burn(h.getLevel(), stack, 100) == 0 && RBMKRodItem.getYield(stack) == 0, "Spent fuel regenerated or emitted neutrons");
        h.assertTrue(new com.hbm_m.hazard.modifier.HazardModifierRBMKRadiation(100, false).modify(stack, null, 5) == 100, "Spent fuel missing radiation scaling");
        h.succeed();
    }
}
