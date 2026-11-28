package com.hbm_m.gametest;

import com.hbm_m.advancement.Milestones;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.MachineBatteryBlockEntity;
import com.hbm_m.blockentity.machines.MachineCentrifugeBlockEntity;
import com.hbm_m.blockentity.machines.MachineIndustrialTurbineBlockEntity;
import com.hbm_m.blockentity.machines.MachineSteamTurbineBlockEntity;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.lib.RefStrings;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("hbm_m_industry")
@PrefixGameTestTemplate(false)
public final class IndustryConnectionGameTests {
    @GameTest(template = "empty", batch = "milestones")
    public static void hopperTransferCreditsItsInstallerAfterCommit(GameTestHelper helper) {
        var pos = new BlockPos(2, 1, 1);
        var at = helper.absolutePos(pos);
        helper.setBlock(pos, ModBlocks.CENTRIFUGE.get());
        var machine = (MachineCentrifugeBlockEntity) helper.getBlockEntity(pos);
        var owner = CompatibilityGameTests.makeHeadlessPlayer(helper, at.south(2));
        var installer = CompatibilityGameTests.makeHeadlessPlayer(helper, at.south(3));
        try {
            Milestones.rememberOperator(machine, owner);
            helper.setBlock(pos.west(), ModBlocks.MACHINE_BATTERY.get());
            var internal = machine.getCapability(ForgeCapabilities.ITEM_HANDLER, Direction.WEST).orElseThrow(AssertionError::new);
            helper.assertTrue(internal.insertItem(1, new ItemStack(Items.COBBLESTONE), false).isEmpty()
                    && !done(helper, owner, "auto_translated"), "An HBM-to-HBM connection unlocked the advancement");
            internal.extractItem(1, 1, false);
            helper.setBlock(pos.west(), Blocks.AIR);
            var stack = new ItemStack(Items.HOPPER);
            installer.setItemInHand(InteractionHand.MAIN_HAND, stack);
            var hit = new BlockHitResult(Vec3.atCenterOf(at).add(-.5, 0, 0), Direction.WEST, at, false);
            helper.assertTrue(stack.useOn(new UseOnContext(installer, InteractionHand.MAIN_HAND, hit)).consumesAction(),
                    "Could not attach the hopper to the machine's west face");
            var hopper = (HopperBlockEntity) helper.getBlockEntity(pos.west());
            var view = machine.getCapability(ForgeCapabilities.ITEM_HANDLER, Direction.WEST);
            var handler = view.resolve().orElseThrow();
            helper.assertTrue(view == machine.getCapability(ForgeCapabilities.ITEM_HANDLER, Direction.WEST),
                    "Repeated capability lookup replaced the transfer view");
            helper.assertTrue(handler.insertItem(1, new ItemStack(Items.COBBLESTONE), true).isEmpty()
                    && !done(helper, installer, "auto_translated"), "Simulating a hopper transfer unlocked the advancement");
            hopper.setItem(0, new ItemStack(Items.COBBLESTONE));
            HopperBlockEntity.pushItemsTick(helper.getLevel(), hopper.getBlockPos(), hopper.getBlockState(), hopper);
            helper.assertTrue(machine.getInventory().getStackInSlot(1).is(Items.COBBLESTONE)
                    && done(helper, installer, "auto_translated") && !done(helper, owner, "auto_translated"),
                    "Real hopper transfer did not credit only the installer");
            helper.setBlock(pos, Blocks.AIR);
            helper.assertTrue(!view.isPresent(), "The external view survived invalidation of the machine capability");
            helper.succeed();
        } finally {
            owner.discard();
            installer.discard();
        }
    }

    @GameTest(template = "empty", batch = "milestones_mekanism", timeoutTicks = 200)
    public static void mekanismPipeAndCableAwardAfterSeparateTransfers(GameTestHelper helper) {
        if (!ModList.get().isLoaded("mekanism")) { helper.succeed(); return; }
        var sourcePos = new BlockPos(0, 1, 0);
        var cablePos = sourcePos.east();
        var targetPos = cablePos.east();
        var turbinePos = new BlockPos(2, 1, 3);
        var pipePos = turbinePos.west();
        var steamSourcePos = pipePos.west();
        helper.setBlock(sourcePos, ModBlocks.MACHINE_BATTERY.get());
        helper.setBlock(targetPos, ModBlocks.MACHINE_BATTERY.get());
        helper.setBlock(turbinePos, ModBlocks.STEAM_TURBINE.get());
        var source = (MachineBatteryBlockEntity) helper.getBlockEntity(sourcePos);
        var target = (MachineBatteryBlockEntity) helper.getBlockEntity(targetPos);
        var turbine = (MachineSteamTurbineBlockEntity) helper.getBlockEntity(turbinePos);
        var powerOperator = CompatibilityGameTests.makeHeadlessPlayer(helper, helper.absolutePos(sourcePos.above(2)));
        var steamOperator = CompatibilityGameTests.makeHeadlessPlayer(helper, helper.absolutePos(turbinePos.above(2)));
        Milestones.rememberOperator(target, powerOperator);
        Milestones.rememberOperator(turbine, steamOperator);
        source.modeOnNoSignal = 2;
        target.modeOnNoSignal = 1;
        source.setEnergyStored(100_000L);
        helper.setBlock(cablePos, BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath("mekanism", "basic_universal_cable")));
        CompatibilityGameTests.configureMekanismCableToPull(helper, cablePos, Direction.WEST);
        helper.setBlock(steamSourcePos, ModBlocks.STEAM_TURBINE.get());
        var steamSource = helper.getBlockEntity(steamSourcePos);
        helper.assertTrue(steamSource.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new)
                .fill(new FluidStack(ModFluids.HOTSTEAM.getSource(), 50), FluidAction.EXECUTE) == 50,
                "Could not charge the upstream turbine with hot steam");
        helper.setBlock(pipePos, BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath("mekanism", "basic_mechanical_pipe")));
        CompatibilityGameTests.configureMekanismCableToPull(helper, pipePos, Direction.WEST);
        helper.assertTrue(!done(helper, powerOperator, "auto_translated") && !done(helper, steamOperator, "auto_translated"),
                "A connection unlocked the advancement before transferring anything to HBM");
        helper.succeedWhen(() -> {
            helper.assertTrue(target.getEnergyStored() > 0 && turbine.getEnergyStored() > 0, "Mekanism did not deliver both resources");
            helper.assertTrue(done(helper, powerOperator, "auto_translated") && done(helper, steamOperator, "auto_translated"),
                    "Mekanism's energy and fluid transfers did not each award the advancement");
            powerOperator.discard();
            steamOperator.discard();
        });
    }

    @GameTest(template = "empty", batch = "milestones")
    public static void mekanismPipeFeedsIndustrialTurbinePlacedAfterIt(GameTestHelper helper) {
        if (!ModList.get().isLoaded("mekanism")) { helper.succeed(); return; }
        var core = new BlockPos(3, 8, 3);
        var portPos = core.offset(1, 0, -3);
        var pipePos = portPos.east();
        var sourcePos = pipePos.east();
        var pipe = BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath("mekanism", "basic_mechanical_pipe"));
        helper.setBlock(sourcePos, ModBlocks.STEAM_TURBINE.get());
        helper.setBlock(pipePos, pipe);
        CompatibilityGameTests.configureMekanismCableToPull(helper, pipePos, Direction.EAST);
        helper.setBlock(core, ModBlocks.INDUSTRIAL_TURBINE.get());
        var turbine = (MachineIndustrialTurbineBlockEntity) helper.getBlockEntity(core);
        var source = helper.getBlockEntity(sourcePos).getCapability(ForgeCapabilities.FLUID_HANDLER)
                .orElseThrow(AssertionError::new);
        var hotSteam = new FluidStack(ModFluids.HOTSTEAM.getSource(), 500);
        var port = helper.getBlockEntity(portPos).getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.EAST)
                .orElseThrow(() -> new AssertionError("The connected turbine casing did not advertise a fluid capability"));
        helper.assertTrue(port.fill(hotSteam, FluidAction.SIMULATE) == hotSteam.getAmount(),
                "The turbine's advertised fluid port rejected hot steam");
        helper.assertTrue(source.fill(new FluidStack(ModFluids.SUPERHOTSTEAM.getSource(), 50), FluidAction.EXECUTE) == 50,
                "Could not charge the upstream source");
        helper.succeedWhen(() -> helper.assertTrue(turbine.getSpentSteamTank().getFill() == 5_000
                        && turbine.getEnergyStored() > 0,
                "Pipe-first layout failed to deliver all 500 mB of hot steam and generate power"));
    }

    @GameTest(template = "empty", batch = "milestones")
    public static void newEnergyRequiresACompletedFissionReactor(GameTestHelper helper) {
        var placeAt = helper.absolutePos(new BlockPos(2, 2, 2));
        var player = CompatibilityGameTests.makeHeadlessPlayer(helper, placeAt.south(2));
        try {
            place(helper, player, new ItemStack(ModBlocks.PWR_CONTROLLER.get()), placeAt.west(2));
            helper.assertTrue(!done(helper, player, "new_energy"), "An unassembled PWR controller awarded New energy");
            place(helper, player, new ItemStack(ModBlocks.REACTOR_SMALL.get()), placeAt.east(2));
        } catch (RuntimeException | Error failure) {
            player.discard();
            throw failure;
        }
        helper.succeedWhen(() -> {
            helper.assertTrue(done(helper, player, "new_energy"), "The completed research reactor did not award New energy");
            player.discard();
        });
    }

    private static void place(GameTestHelper helper, ServerPlayer player, ItemStack item, BlockPos at) {
        helper.getLevel().setBlockAndUpdate(at.below(), Blocks.STONE.defaultBlockState());
        player.setItemInHand(InteractionHand.MAIN_HAND, item);
        var hit = new BlockHitResult(Vec3.atCenterOf(at.below()).add(0, .5, 0), Direction.UP, at.below(), false);
        helper.assertTrue(item.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit)).consumesAction(),
                "Could not place the reactor fixture");
    }

    private static boolean done(GameTestHelper helper, ServerPlayer player, String name) {
        var task = helper.getLevel().getServer().getAdvancements().getAdvancement(RefStrings.resourceLocation("industry/" + name));
        return player.getAdvancements().getOrStartProgress(task).isDone();
    }
}
