package com.hbm_m.gametest;

import com.hbm_m.api.fluids.FluidNetProvider;
import com.hbm_m.api.fluids.ForgeFluidHandlerAdapter;
import com.hbm_m.api.network.UniNodespace;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.FluidDuctBlock;
import com.hbm_m.block.machines.MachineZirnoxBlock;
import com.hbm_m.blockentity.machines.BarrelSteelBlockEntity;
import com.hbm_m.blockentity.machines.FluidDuctBlockEntity;
import com.hbm_m.blockentity.machines.MachineSteamTurbineBlockEntity;
import com.hbm_m.blockentity.machines.MachineZirnoxBlockEntity;
import com.hbm_m.blockentity.machines.UniversalMachinePartBlockEntity;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.inventory.menu.MachineZirnoxMenu;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.industrial.ZirnoxRodItem;
import com.hbm_m.item.liquids.FluidBarrelItem;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.network.ZirnoxControlPacket;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Cold, finite-fuel vessels; no injected heat, steam, FE, burnup, or world-clock edits. */
@GameTestHolder("hbm_m")
@PrefixGameTestTemplate(false)
public final class ZirnoxPowerGameTests {
    private static final BlockPos CORE = new BlockPos(4, 1, 4), PORT = CORE.offset(2, 1, 0);
    private static final BlockPos TURBINE = CORE.offset(5, 1, 0), BARREL = CORE.offset(8, 1, 0);
    private static final int[] PULSES = {3,4,3,3,4,4,3,4,5,4,4,5,5,4,4,5,4,3,4,4,3,3,4,3};
    private static final IFluidHandler.FluidAction EXECUTE = IFluidHandler.FluidAction.EXECUTE, SIMULATE = IFluidHandler.FluidAction.SIMULATE;

    static MachineZirnoxBlockEntity place(ServerLevel level, BlockPos core) {
        level.setBlockAndUpdate(core, Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(core, ModBlocks.ZIRNOX.get().defaultBlockState());
        if (!(level.getBlockEntity(core) instanceof MachineZirnoxBlockEntity be) || !be.isFacilityReady())
            throw new AssertionError("Actual ZIRNOX vessel failed its published 83-cell ownership footprint");
        if (((MachineZirnoxBlock) be.getBlockState().getBlock()).getStructureHelper().getStructureMap().size() + 1 != 83)
            throw new AssertionError("Published ZIRNOX source footprint changed");
        return be;
    }

    static void fuel(MachineZirnoxBlockEntity be) {
        if (be.heat != 0 || be.pressure != 0 || be.waterTank.getFill() != 0 || be.co2Tank.getFill() != 0 || be.steamTank.getFill() != 0)
            throw new AssertionError("Cold ZIRNOX fixture inherited useful heat or material");
        for (int slot = 0; slot < 24; slot++) {
            if (!be.getInventory().insertItem(slot, new ItemStack(ModItems.ROD_ZIRNOX_NATURAL_URANIUM_FUEL.get()), false).isEmpty())
                throw new AssertionError("Real fresh natural-uranium rod rejected slot=" + slot);
        }
        var fluid = be.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);
        if (fluid.fill(new FluidStack(Fluids.WATER, 64_000), EXECUTE) != 64_000
                || fluid.fill(new FluidStack(ModFluids.CARBONDIOXIDE.getSource(), 15_000), EXECUTE) != 15_000)
            throw new AssertionError("Live ZIRNOX rejected finite cold water/CO2 supply");
        be.handleButtonPress(0);
    }

    static long fuelLife(MachineZirnoxBlockEntity be) {
        long sum = 0;
        for (int slot = 0; slot < 24; slot++) {
            var stack = be.getInventory().getStackInSlot(slot);
            if (!stack.is(ModItems.ROD_ZIRNOX_NATURAL_URANIUM_FUEL.get()) || stack.getCount() != 1)
                throw new AssertionError("Finite source rod identity/count changed slot=" + slot);
            sum += ZirnoxRodItem.getLifeTime(stack);
        }
        return sum;
    }

    private static void assertFuelInvoice(GameTestHelper h, MachineZirnoxBlockEntity be) {
        int first = ZirnoxRodItem.getLifeTime(be.getInventory().getStackInSlot(0));
        h.assertTrue(first % PULSES[0] == 0, "A partial/unpaid first fuel pulse appeared");
        int epochs = first / PULSES[0];
        for (int slot = 0; slot < 24; slot++)
            h.assertTrue(ZirnoxRodItem.getLifeTime(be.getInventory().getStackInSlot(slot)) == epochs * PULSES[slot],
                    "Natural ZIRNOX fuel-neighbor invoice differs slot=" + slot + " epochs=" + epochs);
        h.assertTrue(fuelLife(be) == 92L * epochs && be.isFacilityReady() && be.isProcessingStateValid(),
                "Finite source fuel ledger or formed vessel was lost");
    }

    private record Facility(MachineZirnoxBlockEntity reactor, MachineSteamTurbineBlockEntity turbine, BarrelSteelBlockEntity barrel) {}

    private static Facility facility(GameTestHelper h, boolean holdOutput) {
        var be = place(h.getLevel(), h.absolutePos(CORE));
        h.setBlock(TURBINE, Blocks.AIR); h.setBlock(TURBINE, ModBlocks.STEAM_TURBINE.get());
        var turbine = (MachineSteamTurbineBlockEntity) h.getBlockEntity(TURBINE);
        h.assertTrue(turbine.configureInput(ModFluids.SUPERHOTSTEAM.getSource()) && turbine.getEnergyStored() == 0
                && turbine.getTanks()[0].isEmpty() && turbine.getTanks()[1].isEmpty(), "Cold turbine fixture inherited energy or stages");
        h.setBlock(BARREL, Blocks.AIR); h.setBlock(BARREL, ModBlocks.BARREL_STEEL.get());
        var barrel = (BarrelSteelBlockEntity) h.getBlockEntity(BARREL);
        barrel.getFluidTank().setTankType(ModFluids.HOTSTEAM.getSource());
        while (barrel.getMode() != (holdOutput ? 0 : 2)) barrel.handleModeButton();
        ducts(h, List.of(CORE.offset(3,1,0), CORE.offset(4,1,0)), ModFluids.SUPERHOTSTEAM.getSource());
        ducts(h, List.of(CORE.offset(6,1,0), CORE.offset(7,1,0)), ModFluids.HOTSTEAM.getSource());
        fuel(be);
        return new Facility(be, turbine, barrel);
    }

    private static void ducts(GameTestHelper h, List<BlockPos> positions, Fluid fluid) {
        for (var at : positions) {
            h.setBlock(at, Blocks.AIR); h.setBlock(at, ModBlocks.FLUID_DUCT.get());
            ((FluidDuctBlockEntity) h.getBlockEntity(at)).setFluidType(fluid);
        }
        for (var at : positions) {
            var absolute = h.absolutePos(at);
            h.getLevel().setBlockAndUpdate(absolute, ((FluidDuctBlock) ModBlocks.FLUID_DUCT.get()).getConnectionState(h.getLevel(), absolute));
        }
    }

    private static void ledger(GameTestHelper h, Facility f, long exportedFE) {
        long hot = (long) f.turbine().getTanks()[1].getFill() + f.barrel().getFluidTank().getFill();
        long mass = 10L * (f.reactor().waterTank.getFill() + f.reactor().steamTank.getFill() + f.turbine().getTanks()[0].getFill()) + hot;
        h.assertTrue(mass == 640_000 && hot % 10 == 0 && f.reactor().co2Tank.getFill() == 15_000,
                "Natural ZIRNOX -> actual ducts/turbine/barrel water/steam/CO2 invoice lost or duplicated material: mass=" + mass);
        h.assertTrue(f.turbine().getEnergyStored() + exportedFE == hot / 10 * 18,
                "Turbine created/voided FE beyond its actual earned SUPERHOT -> HOT conversion");
        assertFuelInvoice(h, f.reactor());
    }

    @GameTest(template = "pwr_facility", batch = "zirnox_power", timeoutTicks = 150)
    public static void naturalColdStartExportsActualEarnedSteamThroughRemotePortAndDuctsIntoTurbineFEAndBarrel(GameTestHelper h) {
        var f = facility(h, false); long[] exported = {0}, stoppedLife = {-1}; boolean[] sawNative = {false};
        CombinationThermalTestDriver.observe(h, () -> {
            ledger(h, f, exported[0]);
            var node = UniNodespace.getNode(h.getLevel(), h.absolutePos(CORE.offset(3,1,0)), FluidNetProvider.forFluid(ModFluids.SUPERHOTSTEAM.getSource()));
            sawNative[0] |= node != null && node.net != null && node.net.isProvider(f.reactor());
            if (stoppedLife[0] >= 0) h.assertTrue(fuelLife(f.reactor()) == stoppedLife[0], "Manual shutdown consumed another fuel pulse");
            if (f.reactor().getLastProcessEpoch() == h.getLevel().getGameTime()) {
                var before = f.reactor().saveWithoutMetadata();
                MachineZirnoxBlockEntity.tick(h.getLevel(), f.reactor().getBlockPos(), f.reactor().getBlockState(), f.reactor());
                h.assertTrue(before.equals(f.reactor().saveWithoutMetadata()), "Repeated same-world-epoch call duplicated fuel, heat, cooling or steam");
            }
        });
        CombinationThermalTestDriver.after(h, 65, () -> {
            h.assertTrue(sawNative[0] && f.reactor().heat > 10_256 && f.turbine().getEnergyStored() > 0 && f.barrel().getFluidTank().getFill() > 0,
                    "Real cold fuel/water/CO2 did not power the actual remote-port/duct/turbine/barrel route within 65 natural epochs");
            var adapter = new ForgeFluidHandlerAdapter(h.getLevel(), h.absolutePos(PORT), Direction.EAST, ModFluids.SUPERHOTSTEAM.getSource());
            h.assertTrue(adapter.fluidStorageIdentity() == f.reactor(), "Native and Forge ZIRNOX aliases disagree on backing storage");
            var energy = f.turbine().getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
            long before = f.turbine().getEnergyStored(); int preview = energy.extractEnergy(1000, true);
            h.assertTrue(preview > 0 && f.turbine().getEnergyStored() == before, "External FE simulation mutated earned reactor power");
            exported[0] = energy.extractEnergy(1000, false);
            h.assertTrue(exported[0] == preview && before - f.turbine().getEnergyStored() == exported[0], "External FE export was not exactly paid");
            f.reactor().handleButtonPress(0); stoppedLife[0] = fuelLife(f.reactor());
            CombinationThermalTestDriver.after(h, 25, () -> {
                ledger(h, f, exported[0]);
                h.assertTrue(!f.reactor().isOn && fuelLife(f.reactor()) == stoppedLife[0] && exported[0] > 0, "Stopped vessel resumed fuel use or lost exported FE");
                MainRegistry.LOGGER.info("HBM_ZIRNOX_POWER_PASS cold83CellVessel=true finite24FreshNaturalRods=true actual90NaturalEpochs=true noInjectedHeatSteamOrFE=true nativeRemotePortAndFourDucts=true realHotBarrel={} exact64000Water15000Co2=true exact18HEPerConvertedMb=true exportedFE={} stoppedFuelLife={} noEpochReplay=true", f.barrel().getFluidTank().getFill(), exported[0], stoppedLife[0]);
                h.succeed();
            });
        });
    }

    @GameTest(template = "pwr_facility", batch = "zirnox_power", timeoutTicks = 450)
    public static void naturallyEarnedFullTurbineOutputHoldsPaidWorkUntilActualBarrelAcceptsIt(GameTestHelper h) {
        var f = facility(h, true); long[] heldEnergy = {-1}, heldLife = {-1};
        CombinationThermalTestDriver.observe(h, () -> ledger(h, f, 0));
        CombinationThermalTestDriver.when(h, () -> f.turbine().getTanks()[1].getFill() == f.turbine().getTanks()[1].getMaxFill(), () -> {
            heldEnergy[0] = f.turbine().getEnergyStored(); f.reactor().handleButtonPress(0); heldLife[0] = fuelLife(f.reactor());
            h.assertTrue(heldEnergy[0] == 43_200 && f.barrel().getFluidTank().isEmpty(), "Held output was not actually earned from finite reactor fuel and water");
            CombinationThermalTestDriver.after(h, 15, () -> {
                h.assertTrue(f.turbine().getEnergyStored() == heldEnergy[0] && f.turbine().getTanks()[1].getFill() == 24_000
                        && fuelLife(f.reactor()) == heldLife[0], "Backpressure consumed unpaid turbine work or resumed stopped fuel");
                while (f.barrel().getMode() != 2) f.barrel().handleModeButton();
                CombinationThermalTestDriver.after(h, 25, () -> {
                    ledger(h, f, 0);
                    h.assertTrue(f.barrel().getFluidTank().getFill() > 0 && f.turbine().getEnergyStored() > heldEnergy[0],
                            "Actual output barrel did not release fluid backpressure and resume paid FE generation");
                    MainRegistry.LOGGER.info("HBM_ZIRNOX_BACKPRESSURE_PASS actualNaturalColdStart=true actualEarned24000Hot=true held43200HE=true actual15HeldEpochs=true actualBarrelModeResume=true exactResourceLedger=true shutdownHeld=true");
                    h.succeed();
                });
            });
        });
    }

    @GameTest(template = "pwr_facility", batch = "zirnox_power")
    public static void realPlayerWaterBucketAndFluidBarrelsShiftIntoCorrectMenuInputs(GameTestHelper h) {
        var be = place(h.getLevel(), h.absolutePos(CORE));
        var player = CompatibilityGameTests.makeHeadlessPlayer(h, be.getBlockPos().above());
        try {
            var menu = new MachineZirnoxMenu(17, player.getInventory(), be);
            h.assertTrue(menu.slots.size() == 64 && menu.slots.get(25).getContainerSlot() == MachineZirnoxBlockEntity.SLOT_WATER_IN
                    && menu.slots.get(26).getContainerSlot() == MachineZirnoxBlockEntity.SLOT_CO2_OUT, "Menu and inventory input/output indices disagree");
            player.getInventory().setItem(9, new ItemStack(Items.WATER_BUCKET));
            var co2 = new ItemStack(ModItems.FLUID_BARREL.get());
            FluidBarrelItem.setFluid(co2, dev.architectury.fluid.FluidStack.create(ModFluids.CARBONDIOXIDE.getSource(), 4000));
            player.getInventory().setItem(10, co2);
            h.assertTrue(menu.quickMoveStack(player, 28).is(Items.WATER_BUCKET)
                    && menu.quickMoveStack(player, 29).is(ModItems.FLUID_BARREL.get())
                    && be.getInventory().getStackInSlot(25).is(Items.WATER_BUCKET)
                    && be.getInventory().getStackInSlot(24).is(ModItems.FLUID_BARREL.get()), "Actual player shift-click did not route water/CO2 to real input slots");
            MachineZirnoxBlockEntity.tick(h.getLevel(), be.getBlockPos(), be.getBlockState(), be);
            h.assertTrue(be.waterTank.getFill() == 1000 && be.co2Tank.getFill() == 4000 && be.heat == 0
                    && be.getInventory().getStackInSlot(27).is(Items.BUCKET)
                    && be.getInventory().getStackInSlot(26).is(ModItems.FLUID_BARREL.get())
                    && FluidBarrelItem.getFluid(be.getInventory().getStackInSlot(26)).isEmpty(), "Actual menu inputs did not empty into tanks and return their real bucket/barrel outputs");
            h.assertTrue(!menu.quickMoveStack(player, 27).isEmpty() && !menu.quickMoveStack(player, 26).isEmpty(), "Player could not recover empty containers");
            var water = new ItemStack(ModItems.FLUID_BARREL.get());
            FluidBarrelItem.setFluid(water, dev.architectury.fluid.FluidStack.create(Fluids.WATER, 2000));
            player.getInventory().setItem(9, water);
            h.assertTrue(!menu.quickMoveStack(player, 28).isEmpty() && be.getInventory().getStackInSlot(25).is(ModItems.FLUID_BARREL.get()), "Water barrel shift-click targeted the CO2 take-only output");
            h.assertTrue(menu.quickMoveStack(player, -1).isEmpty() && menu.quickMoveStack(player, 64).isEmpty(), "Untrusted menu index accepted");
            player.setPos(be.getBlockPos().getX() + 100, be.getBlockPos().getY(), be.getBlockPos().getZ());
            h.assertTrue(!menu.stillValid(player) && menu.quickMoveStack(player, 25).isEmpty(), "Remote menu mutated reactor inventory");
            MainRegistry.LOGGER.info("HBM_ZIRNOX_MENU_PASS actualPlayerShiftClick=true realWaterBucket1000=true realCo2Barrel4000=true correctWaterBarrelInput=true recoveredEmptyContainers=true noHeatInjected=true boundsAndDistance=true");
        } finally { player.discard(); }
        h.succeed();
    }

    @GameTest(template = "pwr_facility", batch = "zirnox_power")
    public static void retainedRootAndPhysicalPortFluidViewsStayDeadAfterUnloadLoadAndReplacement(GameTestHelper h) {
        var be = place(h.getLevel(), h.absolutePos(CORE));
        var root = be.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);
        var part = (UniversalMachinePartBlockEntity) h.getBlockEntity(PORT);
        var remote = part.getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.EAST).orElseThrow(AssertionError::new);
        h.assertTrue(root.fill(new FluidStack(Fluids.WATER, 100), SIMULATE) == 100 && be.waterTank.isEmpty()
                && remote.fill(new FluidStack(Fluids.WATER, 100), EXECUTE) == 100, "Strict live port simulation/fill failed");
        part.onChunkUnloaded();
        h.assertTrue(remote.fill(new FluidStack(Fluids.WATER, 1), EXECUTE) == 0, "Unloaded physical port left a live raw handle");
        var freshPart = part.getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.EAST).orElseThrow(AssertionError::new);
        be.onChunkUnloaded();
        h.assertTrue(root.fill(new FluidStack(Fluids.WATER, 1), EXECUTE) == 0 && freshPart.fill(new FluidStack(Fluids.WATER, 1), EXECUTE) == 0,
                "Unloaded reactor left executable root/remote handles");
        be.reviveCaps(); var revived = be.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);
        h.assertTrue(revived.fill(new FluidStack(Fluids.WATER, 100), EXECUTE) == 100 && root.fill(new FluidStack(Fluids.WATER, 1), EXECUTE) == 0,
                "Revival reanimated old fluid handles or failed to expose a new live generation");
        var saved = be.saveWithoutMetadata(); be.load(saved);
        h.assertTrue(revived.fill(new FluidStack(Fluids.WATER, 1), EXECUTE) == 0 && be.waterTank.getFill() == 200,
                "Same-object load retargeted an old handler or changed retained water");
        var latestPart = part.getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.EAST).orElseThrow(AssertionError::new);
        h.setBlock(PORT, Blocks.AIR);
        h.assertTrue(latestPart.fill(new FluidStack(Fluids.WATER, 1), EXECUTE) == 0 && !be.isFacilityReady()
                && be.transferFluid(Fluids.WATER, 0, 1) == 1, "Broken real vessel retained a live input or native route");
        h.assertTrue(be.waterTank.getFill() == 200, "Lifecycle fences deleted or duplicated existing stock");
        MainRegistry.LOGGER.info("HBM_ZIRNOX_LIFECYCLE_PASS retainedRawRootAndRemoteViews=true unloadRevive=true sameObjectLoad=true physicalPortRemoval=true exact200Water=true nativeAndForgeFenced=true");
        h.succeed();
    }

    @GameTest(template = "pwr_facility", batch = "zirnox_power", timeoutTicks = 60)
    public static void controllerOnlyAndDetachedCopiesNeverBurnFuelOrForceAbsentChunks(GameTestHelper h) {
        var be = place(h.getLevel(), h.absolutePos(CORE)); fuel(be);
        // Remove an interior body cell without invoking the controller's all-or-nothing removal.
        h.getLevel().removeBlockEntity(be.getBlockPos().above(2));
        var before = be.saveWithoutMetadata();
        MachineZirnoxBlockEntity.tick(h.getLevel(), be.getBlockPos(), be.getBlockState(), be);
        h.assertTrue(!be.isFacilityReady() && before.equals(be.saveWithoutMetadata()), "Incomplete vessel burned real fuel or created heat/steam");
        var detached = new MachineZirnoxBlockEntity(be.getBlockPos(), be.getBlockState()); detached.setLevel(h.getLevel()); detached.load(before);
        h.assertTrue(!detached.isLoaded() && detached.transferFluid(Fluids.WATER, 0, 1) == 1, "Deserialized unowned controller accessed a live world vessel");
        var absent = new BlockPos(22_000_000, 180, -22_000_000);
        h.assertTrue(!h.getLevel().hasChunkAt(absent), "No-force ZIRNOX fixture is already loaded");
        var remote = new MachineZirnoxBlockEntity(absent, ModBlocks.ZIRNOX.get().defaultBlockState()); remote.setLevel(h.getLevel());
        MachineZirnoxBlockEntity.tick(h.getLevel(), absent, remote.getBlockState(), remote);
        h.assertTrue(!remote.isFacilityReady() && !h.getLevel().hasChunkAt(absent), "Detached topology discovery loaded absent terrain");
        MainRegistry.LOGGER.info("HBM_ZIRNOX_STRUCTURE_PASS actual83CellsRequired=true missingInteriorNoBurn=true detachedCopyDenied=true absentChunkNeverLoaded=true");
        h.succeed();
    }

    @GameTest(template = "pwr_facility", batch = "zirnox_power")
    public static void retainedFuelInventoryViewsCannotMutateAfterUnloadRevivalLoadOrPhysicalReplacement(GameTestHelper h) {
        var be = place(h.getLevel(), h.absolutePos(CORE));
        var first = be.getCapability(ForgeCapabilities.ITEM_HANDLER).orElseThrow(AssertionError::new);
        var rod = new ItemStack(ModItems.ROD_ZIRNOX_NATURAL_URANIUM_FUEL.get());
        h.assertTrue(first.insertItem(0,rod.copy(),true).isEmpty() && be.getInventory().getStackInSlot(0).isEmpty()
                && first.insertItem(0,rod.copy(),false).isEmpty(), "Live owned fuel simulation/insertion failed");
        var readCopy = first.getStackInSlot(0); ZirnoxRodItem.setLifeTime(readCopy,99_999); readCopy.shrink(1);
        h.assertTrue(be.getInventory().getStackInSlot(0).getCount()==1 && ZirnoxRodItem.getLifeTime(be.getInventory().getStackInSlot(0))==0,
                "Fuel capability getter exposed a mutable alias to paid inventory");
        var part=(UniversalMachinePartBlockEntity)h.getBlockEntity(PORT);
        h.assertTrue(!part.getCapability(ForgeCapabilities.ITEM_HANDLER).isPresent(), "A fluid-only ZIRNOX part invented a remote fuel port");
        be.onChunkUnloaded();
        h.assertTrue(first.extractItem(0,1,false).isEmpty() && first.insertItem(1,rod.copy(),false).getCount()==1,
                "Unloaded raw item handler changed retained nuclear fuel");
        be.reviveCaps(); var revived=be.getCapability(ForgeCapabilities.ITEM_HANDLER).orElseThrow(AssertionError::new);
        h.assertTrue(revived.insertItem(1,rod.copy(),false).isEmpty() && first.extractItem(0,1,false).isEmpty(),
                "Fuel inventory revival reanimated an old generation or lacked a fresh view");
        var state=be.saveWithoutMetadata(); be.load(state);
        h.assertTrue(revived.extractItem(0,1,false).isEmpty() && revived.insertItem(2,rod.copy(),false).getCount()==1,
                "Same-object load retargeted a captured fuel inventory view");
        var loaded=be.getCapability(ForgeCapabilities.ITEM_HANDLER).orElseThrow(AssertionError::new);
        var recovered0=loaded.extractItem(0,1,false); var recovered1=loaded.extractItem(1,1,false);
        h.assertTrue(recovered0.getCount()==1 && recovered1.getCount()==1 && be.getInventory().getStackInSlot(0).isEmpty()
                && be.getInventory().getStackInSlot(1).isEmpty(), "Fresh loaded view could not recover exactly two real rods");
        var replacement=place(h.getLevel(),h.absolutePos(CORE));
        h.assertTrue(loaded.insertItem(0,recovered0.copy(),false).getCount()==1 && loaded.extractItem(0,1,false).isEmpty(),
                "Physical reactor replacement left a writable old paid-fuel store");
        var current=replacement.getCapability(ForgeCapabilities.ITEM_HANDLER).orElseThrow(AssertionError::new);
        h.assertTrue(current.insertItem(0,recovered0,false).isEmpty() && current.insertItem(1,recovered1,false).isEmpty(),
                "Replacement's freshly owned fuel view was unusable");
        h.getLevel().removeBlockEntity(replacement.getBlockPos().above(2));
        h.assertTrue(!replacement.isFacilityReady() && current.insertItem(2,rod.copy(),false).getCount()==1
                && current.extractItem(0,1,false).getCount()==1 && current.extractItem(1,1,false).getCount()==1,
                "Incomplete vessel accepted fresh fuel or prevented safe recovery of existing paid rods");
        h.assertTrue(current.insertItem(-1,rod.copy(),false).getCount()==1 && current.extractItem(28,1,false).isEmpty(),
                "Untrusted inventory slot escaped bounds checks");
        MainRegistry.LOGGER.info("HBM_ZIRNOX_ITEM_LIFECYCLE_PASS twoActualFreshRods=true strictSimulation=true getterCopies=true retainedRawViewsDead=true unloadRevive=true sameObjectLoad=true physicalReplacement=true freshOwnedViewUsable=true damagedVesselRecovery=true noRemoteFluidOnlyFuelPorts=true");
        h.succeed();
    }

    @GameTest(template = "pwr_facility", batch = "zirnox_power")
    public static void mismatchedSavedTankIdentityIsRetainedButCannotCreateSteamOrAcceptFluid(GameTestHelper h) {
        var be = place(h.getLevel(), h.absolutePos(CORE)); fuel(be);
        var saved = be.saveWithoutMetadata();
        saved.getCompound("SteamTank").putString("steam_type", "minecraft:lava");
        saved.getCompound("SteamTank").putInt("steam_amount", 123);
        be.load(saved); var before = be.saveWithoutMetadata();
        MachineZirnoxBlockEntity.tick(h.getLevel(), be.getBlockPos(), be.getBlockState(), be);
        h.assertTrue(!be.isProcessingStateValid() && before.equals(be.saveWithoutMetadata()) && be.steamTank.getFill() == 123
                && be.steamTank.getStoredFluid() == Fluids.LAVA && be.heat == 0 && fuelLife(be) == 0
                && be.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new).fill(new FluidStack(Fluids.WATER,1), EXECUTE) == 0,
                "Malformed tank data was erased, transmuted or operated as valid reactor fluid");
        MainRegistry.LOGGER.info("HBM_ZIRNOX_INVALID_SAVE_PASS wrongStoredFluidRetained=true noFuelBurn=true noSteamTransmutation=true noFluidAcceptance=true");
        h.succeed();
    }

    @GameTest(template = "pwr_facility", batch = "zirnox_power")
    public static void controlPacketsRequireMatchingLiveNearbyMenuAndNeverLoadArbitraryTerrain(GameTestHelper h) {
        var be=place(h.getLevel(),h.absolutePos(CORE));
        var player=CompatibilityGameTests.makeHeadlessPlayer(h,be.getBlockPos().above());
        try {
            h.assertTrue(!ZirnoxControlPacket.apply(player,be.getBlockPos(),0) && !be.isOn,"Menu-less client toggled reactor");
            var menu=new MachineZirnoxMenu(23,player.getInventory(),be); player.containerMenu=menu;
            h.assertTrue(ZirnoxControlPacket.apply(player,be.getBlockPos(),0) && be.isOn,"Matching actual nearby menu could not start reactor");
            var fluid=be.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);
            h.assertTrue(fluid.fill(new FluidStack(ModFluids.CARBONDIOXIDE.getSource(),4000),EXECUTE)==4000
                    && ZirnoxControlPacket.apply(player,be.getBlockPos(),1) && be.co2Tank.getFill()==3000,"Authorized vent lost source bounded1000mB behavior");
            var held=be.saveWithoutMetadata();
            h.assertTrue(!ZirnoxControlPacket.apply(player,be.getBlockPos(),-1) && !ZirnoxControlPacket.apply(player,be.getBlockPos(),2)
                    && held.equals(be.saveWithoutMetadata()),"Untrusted control action mutated reactor");
            var absent=new BlockPos(22_000_000,180,-22_000_000);
            h.assertTrue(!h.getLevel().hasChunkAt(absent) && !ZirnoxControlPacket.apply(player,absent,0)
                    && !h.getLevel().hasChunkAt(absent),"Arbitrary control packet forced absent terrain");
            player.setPos(be.getBlockPos().getX()+100,be.getBlockPos().getY(),be.getBlockPos().getZ());
            h.assertTrue(!ZirnoxControlPacket.apply(player,be.getBlockPos(),0) && be.isOn,"Remote menu controlled reactor");
            player.setPos(be.getBlockPos().getX()+.5,be.getBlockPos().getY()+1,be.getBlockPos().getZ()+.5);
            player.setGameMode(GameType.SPECTATOR);
            h.assertTrue(!ZirnoxControlPacket.apply(player,be.getBlockPos(),0),"Spectator controlled reactor");
            player.setGameMode(GameType.SURVIVAL);
            player.setHealth(0);
            h.assertTrue(!ZirnoxControlPacket.apply(player,be.getBlockPos(),0),"Dead player controlled reactor");
            player.setHealth(player.getMaxHealth());
            var replacement=place(h.getLevel(),h.absolutePos(CORE));
            h.assertTrue(!ZirnoxControlPacket.apply(player,replacement.getBlockPos(),0) && !replacement.isOn,"Stale menu retargeted replacement reactor");
            player.containerMenu=new MachineZirnoxMenu(24,player.getInventory(),replacement);
            h.getLevel().removeBlockEntity(replacement.getBlockPos().above(2));
            h.assertTrue(!ZirnoxControlPacket.apply(player,replacement.getBlockPos(),0),"Incomplete vessel accepted operational control");
            MainRegistry.LOGGER.info("HBM_ZIRNOX_CONTROL_SECURITY_PASS exactHandlerApplyPath=true matchingLiveNearbyMenu=true actualToggleAnd1000Vent=true badActionDenied=true absentChunkNotLoaded=true remoteSpectatorDeadDenied=true staleReplacementDenied=true incompleteVesselDenied=true");
        } finally { player.containerMenu=player.inventoryMenu; player.discard(); }
        h.succeed();
    }
}
