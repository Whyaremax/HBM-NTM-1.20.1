package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.HeatExBlock;
import com.hbm_m.blockentity.machines.HeatExBlockEntity;
import com.hbm_m.blockentity.machines.MachineIndustrialBoilerBlockEntity;
import com.hbm_m.blockentity.machines.MachineSteamTurbineBlockEntity;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.inventory.menu.HeatExMenu;
import com.hbm_m.item.ModItems;
import com.hbm_m.network.HeatExControlPacket;
import io.netty.buffer.Unpooled;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("hbm_m")
@PrefixGameTestTemplate(false)
public final class HeatExGameTests {
    private static final BlockPos POS = new BlockPos(3, 1, 3);
    private static final IFluidHandler.FluidAction EXECUTE = IFluidHandler.FluidAction.EXECUTE;
    private static final IFluidHandler.FluidAction SIMULATE = IFluidHandler.FluidAction.SIMULATE;
    private static HeatExBlockEntity place(GameTestHelper h) {
        h.setBlock(POS, ModBlocks.HEATEX.get()); return (HeatExBlockEntity) h.getBlockEntity(POS);
    }
    private static void tick(HeatExBlockEntity be) { HeatExBlockEntity.tick(be.getLevel(), be.getBlockPos(), be.getBlockState(), be); }
    private static IFluidHandler fluids(HeatExBlockEntity be) {
        return be.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(() -> new AssertionError("Missing heat exchanger fluid port"));
    }

    @GameTest(template = "empty", batch = "pwr_heatex")
    public static void realPrimaryCoolantConservesMaterialAndThermalEnergy(GameTestHelper h) {
        var be = place(h); var port = fluids(be);
        var before = be.saveWithoutMetadata();
        h.assertTrue(port.fill(new FluidStack(ModFluids.COOLANT_HOT.getSource(), 1000), SIMULATE) == 1000
                && before.equals(be.saveWithoutMetadata()), "Simulated exchanger fill changed saved state");
        h.assertTrue(port.fill(new FluidStack(ModFluids.COOLANT_HOT.getSource(), 1000), EXECUTE) == 1000, "Exchanger rejected hot PWR coolant");
        tick(be);
        h.assertTrue(be.getTanks()[0].isEmpty() && be.getTanks()[1].getFill() == 1000 && be.getHeatStored() == 300_000,
                "Exchanger did not preserve 1:1 coolant mass and 300 TU/mB heat");
        h.assertTrue(be.extractHeat(12_345, true) == 12_345 && be.getHeatStored() == 300_000, "Thermal simulation consumed heat");
        h.assertTrue(be.extractHeat(12_345, false) == 12_345 && be.getHeatStored() == 287_655, "Thermal extraction did not remove exact heat");
        h.assertTrue(be.extractHeat(Long.MAX_VALUE, false) == 287_655 && be.extractHeat(1, false) == 0, "Thermal extraction overdrew or duplicated heat");
        h.assertTrue(be.getEnergyStored() == 0 && !be.canExtract(), "Heat exchanger incorrectly creates direct electrical power");
        var cold = port.drain(1000, EXECUTE);
        h.assertTrue(cold.getFluid() == ModFluids.COOLANT.getSource() && cold.getAmount() == 1000, "Exchanger output was not reusable primary coolant");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "pwr_heatex")
    public static void outputBackpressureAndIncompatibleFluidsNeverVoidOrMix(GameTestHelper h) {
        var be = place(h); var port = fluids(be);
        be.getTanks()[1].fillMb(ModFluids.COOLANT.getSource(), 24_000);
        port.fill(new FluidStack(ModFluids.COOLANT_HOT.getSource(), 1000), EXECUTE); tick(be);
        h.assertTrue(be.getTanks()[0].getFill() == 1000 && be.getTanks()[1].getFill() == 24_000 && be.getHeatStored() == 0,
                "Blocked cold output consumed hot coolant");
        var saved = be.saveWithoutMetadata();
        h.assertTrue(!be.configureFluid(ModFluids.HEAVYWATER_HOT.getSource())
                && port.fill(new FluidStack(ModFluids.HEAVYWATER_HOT.getSource(), 1000), EXECUTE) == 0
                && saved.equals(be.saveWithoutMetadata()), "Changing a nonempty exchanger voided or mixed primary fluids");
        h.assertTrue(port.drain(new FluidStack(Fluids.LAVA, 1000), EXECUTE).isEmpty(), "Typed drain returned a different fluid");
        h.assertTrue(be.transferFluid(Fluids.WATER, 0, 1000) == 1000 && be.transferFluid(ModFluids.COOLANT_HOT.getSource(), 1, 1000) == 1000,
                "Exchanger accepted an unsupported native fluid or pressure");
        port.drain(24_000, EXECUTE); tick(be);
        h.assertTrue(be.getTanks()[0].isEmpty() && be.getTanks()[1].getFill() == 1000 && be.getHeatStored() == 300_000,
                "Exchanger failed to resume after output drain");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "pwr_heatex")
    public static void cycleRateDelayAndHeatCapacityBoundActualProcessing(GameTestHelper h) {
        var be = place(h); var port = fluids(be);
        h.assertTrue(be.configure(25, 3), "Valid full-range exchanger settings rejected");
        h.assertTrue(!be.configure(24_001, 1) && !be.configure(0, 1) && !be.configure(1, 1201), "Invalid exchanger settings accepted");
        port.fill(new FluidStack(ModFluids.COOLANT_HOT.getSource(), 100), EXECUTE);
        tick(be); tick(be);
        h.assertTrue(be.getTanks()[0].getFill() == 100 && be.getHeatStored() == 0, "Exchanger ignored its configured cycle delay");
        tick(be);
        h.assertTrue(be.getTanks()[0].getFill() == 75 && be.getTanks()[1].getFill() == 25 && be.getHeatStored() == 7500,
                "Exchanger ignored the per-cycle material cap");
        tick(be);
        h.assertTrue(be.getHeatStored() == 7492, "Exchanger lost its original 0.1 percent thermal decay");
        be.getTanks()[0].drainMb(24_000); be.getTanks()[1].drainMb(24_000);
        be.configure(24_000, 1); port.fill(new FluidStack(ModFluids.COOLANT_HOT.getSource(), 24_000), EXECUTE);
        var saved = be.saveWithoutMetadata(); saved.putLong("ThermalHeat", HeatExBlockEntity.MAX_HEAT); be.load(saved); tick(be);
        h.assertTrue(be.getHeatStored() == 1_999_999_800L && be.getTanks()[0].getFill() == 17_334 && be.getTanks()[1].getFill() == 6666,
                "Thermal buffer overflow voided heat or processed an unbounded coolant batch");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "pwr_heatex")
    public static void cornerProxyPortsShareOneControllerInEveryOrientation(GameTestHelper h) {
        for (Direction facing : List.of(Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST)) {
            h.setBlock(POS, Blocks.AIR);
            h.setBlock(POS, ModBlocks.HEATEX.get().defaultBlockState().setValue(HeatExBlock.FACING, facing));
            var be = (HeatExBlockEntity) h.getBlockEntity(POS);
            for (int x : new int[]{-1, 1}) for (int z : new int[]{-1, 1}) {
                var proxy = h.getBlockEntity(POS.offset(x, 0, z));
                h.assertTrue(proxy != null, "Exchanger corner collision/port part missing");
                var port = proxy.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(() -> new AssertionError("Missing proxy fluid endpoint"));
                h.assertTrue(port.fill(new FluidStack(ModFluids.COOLANT_HOT.getSource(), 100), EXECUTE) == 100, "Rotated exchanger corner did not route its fluid input");
            }
            h.assertTrue(be.getTanks()[0].getFill() == 400 && be.canConnect(ModFluids.COOLANT_HOT.getSource(), facing)
                    && !be.canConnect(ModFluids.COOLANT_HOT.getSource(), Direction.UP), "Exchanger ports do not share the real rotated controller");
            tick(be); h.assertTrue(be.getHeatStored() == 120_000, "Proxy-fed exchanger did not run its real thermal conversion");
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "pwr_heatex")
    public static void invalidatedFluidHandlesStayDeadAfterCapabilityRevival(GameTestHelper h) {
        var be = place(h); var cached = be.getCapability(ForgeCapabilities.FLUID_HANDLER); var old = cached.orElseThrow(AssertionError::new);
        be.invalidateCaps();
        h.assertTrue(!cached.isPresent() && old.fill(new FluidStack(ModFluids.COOLANT_HOT.getSource(), 100), EXECUTE) == 0, "Invalidated exchanger fluid cap remained usable");
        be.reviveCaps();
        h.assertTrue(old.fill(new FluidStack(ModFluids.COOLANT_HOT.getSource(), 100), EXECUTE) == 0, "A stale exchanger handle resurrected with a new capability generation");
        h.assertTrue(fluids(be).fill(new FluidStack(ModFluids.COOLANT_HOT.getSource(), 100), EXECUTE) == 100, "Exchanger did not expose a fresh live cap");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "pwr_heatex")
    public static void savedHeatFluidsSettingsAndRealShortMenuTransportSurviveReload(GameTestHelper h) {
        var be = place(h); be.configure(12_345, 321);
        fluids(be).fill(new FluidStack(ModFluids.COOLANT_HOT.getSource(), 7654), EXECUTE);
        be.getTanks()[1].fillMb(ModFluids.COOLANT.getSource(), 4321);
        var saved = be.saveWithoutMetadata(); saved.putLong("ThermalHeat", 1_800_123_456L); be.load(saved);
        var clone = new HeatExBlockEntity(be.getBlockPos(), be.getBlockState()); clone.load(be.saveWithoutMetadata());
        h.assertTrue(clone.getHeatStored() == 1_800_123_456L && clone.getAmountToCool() == 12_345 && clone.getTickDelay() == 321
                && clone.getTanks()[0].getFill() == 7654 && clone.getTanks()[1].getFill() == 4321, "Heat exchanger NBT loses thermal state or configuration");
        var player = CompatibilityGameTests.makeHeadlessPlayer(h, be.getBlockPos().above(2));
        try {
            var wire = new SimpleContainerData(HeatExBlockEntity.DATA_COUNT);
            for (int i = 0; i < wire.getCount(); i++) wire.set(i, (short) be.getMenuData().get(i));
            var menu = new HeatExMenu(1, player.getInventory(), be, wire);
            h.assertTrue(menu.slots.size() == 37 && menu.getHeatStored() == 1_800_123_456L
                    && menu.getAmountToCool() == 12_345 && menu.getTickDelay() == 321, "Heat exchanger menu truncates actual container packets");
            for (var slot : menu.slots) h.assertTrue(slot.x >= 0 && slot.y >= 0 && slot.x + 16 <= 176 && slot.y + 16 <= 204, "Exchanger slot escapes the original panel");
            player.getInventory().setItem(9, new ItemStack(ModItems.FLUID_IDENTIFIER.get()));
            h.assertTrue(menu.getSlot(1).hasItem(), "Exchanger menu does not share the live player inventory");
        } finally { player.discard(); }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "pwr_heatex")
    public static void fullRangeSettingPacketAuthenticatesMenuAndDoesNotTruncateToAByte(GameTestHelper h) {
        var be = place(h); var player = CompatibilityGameTests.makeHeadlessPlayer(h, be.getBlockPos().above(2));
        var buffer = new FriendlyByteBuf(Unpooled.buffer());
        try {
            new HeatExControlPacket(be.getBlockPos(), HeatExMenu.AMOUNT_SETTING, 23_456).write(buffer);
            var packet = HeatExControlPacket.decode(buffer);
            h.assertTrue(packet.value() == 23_456 && !HeatExControlPacket.apply(player, packet.pos(), packet.setting(), packet.value()), "Exchanger packet truncates values or accepts a closed menu");
            player.containerMenu = be.createMenu(42, player.getInventory(), player);
            h.assertTrue(HeatExControlPacket.apply(player, packet.pos(), packet.setting(), packet.value()) && be.getAmountToCool() == 23_456, "Valid integer exchanger setting was rejected");
            h.assertTrue(!HeatExControlPacket.apply(player, packet.pos(), 99, 1) && !HeatExControlPacket.apply(player, packet.pos(), 0, 99_999)
                    && !HeatExControlPacket.apply(player, packet.pos().east(), 0, 1), "Exchanger packet accepted invalid setting/range/position");
            player.setPos(be.getBlockPos().getX() + 30, be.getBlockPos().getY(), be.getBlockPos().getZ());
            h.assertTrue(!HeatExControlPacket.apply(player, be.getBlockPos(), 0, 1), "Remote exchanger packet changed a machine");
        } finally { buffer.release(); player.discard(); }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "pwr_heatex")
    public static void actualStackedBoilerReceivesThermalHeatAndDrivesExportableTurbinePower(GameTestHelper h) {
        var exchanger = place(h);
        h.setBlock(POS.above(), ModBlocks.INDUSTRIAL_BOILER.get());
        var boiler = (MachineIndustrialBoilerBlockEntity) h.getBlockEntity(POS.above());
        boiler.setEnergyStored(10_000);
        h.setBlock(new BlockPos(6, 1, 3), ModBlocks.STEAM_TURBINE.get());
        var turbine = (MachineSteamTurbineBlockEntity) h.getBlockEntity(new BlockPos(6, 1, 3));
        fluids(exchanger).fill(new FluidStack(ModFluids.COOLANT_HOT.getSource(), 1000), EXECUTE);
        var water = boiler.getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.NORTH).orElseThrow(AssertionError::new);
        h.assertTrue(water.fill(new FluidStack(Fluids.WATER, 1000), EXECUTE) == 1000, "Secondary boiler rejected vanilla water");
        tick(exchanger); MachineIndustrialBoilerBlockEntity.tick(h.getLevel(), boiler.getBlockPos(), boiler.getBlockState(), boiler);
        h.assertTrue(exchanger.getHeatStored() == 270_000 && boiler.getSteamAmount() == 15_000 && boiler.getWaterAmount() == 850
                && boiler.getEnergyStored() == 10_000 && boiler.getThermalUnits() == 0, "Stacked boiler did not prioritize exactly 30,000 thermal TU into 150 water ->15,000 steam without consuming fallback FE");
        var steam = boiler.getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.UP).orElseThrow(AssertionError::new);
        var turbinePort = turbine.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);
        int accepted = turbinePort.fill(steam.drain(1000, SIMULATE), EXECUTE); steam.drain(accepted, EXECUTE);
        MachineSteamTurbineBlockEntity.tick(h.getLevel(), turbine.getBlockPos(), turbine.getBlockState(), turbine);
        int exported = turbine.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new).extractEnergy(50_000, false);
        h.assertTrue(accepted == 1000 && exported > 0 && exchanger.getTanks()[1].getFill() == 1000, "Real primary/secondary facility did not return coolant and export turbine FE");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "pwr_heatex")
    public static void boilerRejectsMixedInputTypedDrainAndDeadCapabilityGeneration(GameTestHelper h) {
        place(h); h.setBlock(POS.above(), ModBlocks.INDUSTRIAL_BOILER.get());
        var boiler = (MachineIndustrialBoilerBlockEntity) h.getBlockEntity(POS.above());
        var input = boiler.getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.NORTH).orElseThrow(AssertionError::new);
        input.fill(new FluidStack(Fluids.WATER, 1000), EXECUTE);
        h.assertTrue(input.fill(new FluidStack(ModFluids.HEAVYWATER.getSource(), 100), SIMULATE) == 0
                && input.fill(new FluidStack(ModFluids.HEAVYWATER.getSource(), 100), EXECUTE) == 0 && boiler.getWaterAmount() == 1000,
                "Boiler falsely accepted incompatible fluid into an existing water tank");
        boiler.getSteamTank().conform(ModFluids.STEAM.getSource()); boiler.getSteamTank().fillMb(ModFluids.STEAM.getSource(), 1000);
        var output = boiler.getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.UP).orElseThrow(AssertionError::new);
        h.assertTrue(output.drain(new FluidStack(Fluids.LAVA, 1000), EXECUTE).isEmpty() && boiler.getSteamAmount() == 1000, "Boiler typed drain extracted an unrelated steam fluid");
        boiler.invalidateCaps(); boiler.reviveCaps();
        h.assertTrue(input.fill(new FluidStack(Fluids.WATER, 100), EXECUTE) == 0 && output.drain(100, EXECUTE).isEmpty(), "Boiler resurrected stale fluid handles");
        h.assertTrue(boiler.getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.NORTH).orElseThrow(AssertionError::new)
                .fill(new FluidStack(Fluids.WATER, 100), EXECUTE) == 100, "Boiler failed to revive fresh fluid access");
        h.succeed();
    }

    @GameTest(template = "pwr_facility", batch = "pwr_heatex")
    public static void finiteElectricalHeatingCannotAmplifyThroughTheActualBoilerTurbineLoop(GameTestHelper h) {
        // Reserve every controller/part and all six adjacent fluid endpoints.
        // The3x2x1 "empty" template did not contain either machine and could
        // overlap neighboring fixtures or retain their loaded pipe providers.
        var turbinePos = new BlockPos(11, 1, 5);
        h.setBlock(POS, Blocks.AIR);
        h.setBlock(turbinePos, Blocks.AIR);
        h.setBlock(POS, ModBlocks.INDUSTRIAL_BOILER.get());
        var boiler = (MachineIndustrialBoilerBlockEntity) h.getBlockEntity(POS);
        h.setBlock(turbinePos, ModBlocks.STEAM_TURBINE.get());
        var turbine = (MachineSteamTurbineBlockEntity) h.getBlockEntity(turbinePos);
        h.assertTrue(boiler.getThermalUnits() == 0 && boiler.getSteamAmount() == 0 && boiler.getEnergyStored() == 0
                && boiler.getWaterAmount() == 0 && turbine.getEnergyStored() == 0 && turbine.getTanks()[0].isEmpty()
                && turbine.getTanks()[1].isEmpty(), "Electrical conservation fixture starts with artificial heat/steam/power or retained water/spent steam");
        var input = boiler.getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.NORTH).orElseThrow(AssertionError::new);
        input.fill(new FluidStack(Fluids.WATER, 1000), EXECUTE);
        var power = boiler.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
        h.assertTrue(power.receiveEnergy(10_000, false) == 10_000, "Boiler lost normal FE input support");
        h.assertTrue(MachineIndustrialBoilerBlockEntity.getElectricalHeatCostPerTU() == 2,
                "Original 100 steam→1 spent/200FE contract did not derive the conservative2FE/TU heating price");
        var steam = boiler.getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.UP).orElseThrow(AssertionError::new);
        var turbineInput = turbine.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);
        var turbinePower = turbine.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
        long exported = 0; int transferred = 0;
        for (int tick = 0; tick < 200; tick++) {
            MachineIndustrialBoilerBlockEntity.tick(h.getLevel(), boiler.getBlockPos(), boiler.getBlockState(), boiler);
            int accepted = turbineInput.fill(steam.drain(24_000, SIMULATE), EXECUTE);
            steam.drain(accepted, EXECUTE); transferred += accepted;
            MachineSteamTurbineBlockEntity.tick(h.getLevel(), turbine.getBlockPos(), turbine.getBlockState(), turbine);
            exported += turbinePower.extractEnergy(50_000, false);
        }
        long consumed = 10_000 - boiler.getEnergyStored();
        h.assertTrue(consumed == 10_000 && transferred == 2500 && exported == 5000 && exported * 5 <= consumed * 4
                && boiler.getWaterAmount() == 975 && turbine.getTanks()[1].getFill() == 25
                && boiler.getWaterTank().getStoredFluid() == Fluids.WATER
                && turbine.getTanks()[1].getStoredFluid() == ModFluids.SPENTSTEAM.getSource(),
                "Finite FE heating or retained water/steam accounting failed: input=" + consumed + ", steam=" + transferred + ", exported=" + exported
                        + ", water=" + boiler.getWaterAmount() + "@" + boiler.getWaterTank().getStoredFluid()
                        + ", spent=" + turbine.getTanks()[1].getFill() + "@" + turbine.getTanks()[1].getStoredFluid()
                        + ", boiler=" + boiler.getBlockPos() + ", turbine=" + turbine.getBlockPos());
        h.assertTrue(boiler.getThermalUnits() == 0 && boiler.getSteamAmount() == 0 && turbine.getTanks()[0].isEmpty()
                && turbine.getEnergyStored() == 0, "Electrical conservation fixture left hidden priming energy");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "pwr_heatex")
    public static void electricalHeatCostFollowsActualTunedTraitsRatherThanAFixedSteamAssumption(GameTestHelper h) {
        var original = com.hbm_m.inventory.fluid.FluidType.getTrait(Fluids.WATER, com.hbm_m.inventory.fluid.trait.FT_Heatable.class);
        try {
            com.hbm_m.inventory.fluid.FluidType.addTrait(Fluids.WATER, new com.hbm_m.inventory.fluid.trait.FT_Heatable()
                    .setEff(com.hbm_m.inventory.fluid.trait.FT_Heatable.HeatingType.BOILER, 2)
                    .addStep(100, 1, ModFluids.STEAM.getSource(), 1000));
            h.assertTrue(MachineIndustrialBoilerBlockEntity.getElectricalHeatCostPerTU() == 50,
                    "Electrical heat retained a fixed price after actual boiler efficiency/yield tuning");
        } finally { com.hbm_m.inventory.fluid.FluidType.addTrait(Fluids.WATER, original); }
        h.assertTrue(MachineIndustrialBoilerBlockEntity.getElectricalHeatCostPerTU() == 2, "Temporary trait tuning leaked outside its regression");
        h.succeed();
    }
}
