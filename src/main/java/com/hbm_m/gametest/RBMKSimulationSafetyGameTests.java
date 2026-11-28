package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.rbmk.RBMKColumnBlock;
import com.hbm_m.blockentity.machines.rbmk.RBMKBlankBlockEntity;
import com.hbm_m.blockentity.machines.rbmk.RBMKColumnBlockEntity;
import com.hbm_m.blockentity.machines.rbmk.RBMKRodBlockEntity;
import com.hbm_m.blockentity.machines.rbmk.RBMKOutgasserBlockEntity;
import com.hbm_m.handler.rbmk.NeutronNodeWorld;
import com.hbm_m.handler.rbmk.RBMKNeutronHandler;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.rbmk.RBMKRodItem;
import com.hbm_m.main.MainRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Source thermal/neutron probes are explicit, finite fixtures, not injected fission-energy claims. */
@GameTestHolder("hbm_m")
@PrefixGameTestTemplate(false)
public final class RBMKSimulationSafetyGameTests {
    private static final BlockPos SOURCE = new BlockPos(2, 1, 3), TARGET = new BlockPos(3, 1, 3);
    private static RBMKColumnBlockEntity place(GameTestHelper h, BlockPos pos, Block block) {
        h.setBlock(pos, Blocks.AIR); h.setBlock(pos, block);
        ((RBMKColumnBlock) block).setPlacedBy(h.getLevel(), h.absolutePos(pos), block.defaultBlockState(), null, new ItemStack(block));
        return (RBMKColumnBlockEntity) h.getBlockEntity(pos);
    }
    private static RBMKRodBlockEntity targetRod(GameTestHelper h) {
        var rod = (RBMKRodBlockEntity) place(h, TARGET, ModBlocks.RBMK_ROD.get());
        rod.load(new ItemStack(ModItems.RBMK_FUEL_LEU235.get()));
        rod.hasRod = true; // Reception-path fixture, not a claim that fuel ran a world epoch.
        return rod;
    }
    private static RBMKNeutronHandler.RBMKNeutronNode node(RBMKColumnBlockEntity be) {
        return new RBMKNeutronHandler.RBMKNeutronNode(be, be.getRBMKType(), true);
    }
    private static void stream(GameTestHelper h, RBMKColumnBlockEntity origin, Vec3 vector, double quantity, double ratio) {
        var world = NeutronNodeWorld.getOrAddWorld(h.getLevel());
        world.addStream(new RBMKNeutronHandler.RBMKNeutronStream(node(origin), vector, quantity, ratio));
        NeutronNodeWorld.tick(h.getLevel());
    }

    @GameTest(template = "pwr_vessel", batch = "rbmk_simulation_safety", timeoutTicks = 40)
    public static void spentZeroFluxFuelStillConductsItsActualResidualColumnHeat(GameTestHelper h) {
        var rod = (RBMKRodBlockEntity) place(h, SOURCE, ModBlocks.RBMK_ROD.get());
        var neighbor = place(h, TARGET, ModBlocks.RBMK_BLANK.get());
        rod.load(new ItemStack(ModItems.RBMK_FUEL_LEU235.get()));
        RBMKRodItem.setYield(rod.fuelSlot, 0);
        RBMKRodItem.setCoreHeat(rod.fuelSlot, 20); RBMKRodItem.setHullHeat(rod.fuelSlot, 20);
        rod.heat = 800; neighbor.heat = 20; // Explicit existing residual-column heat, never claimed freshly generated.
        CombinationThermalTestDriver.after(h, 6, () -> {
            h.assertTrue(rod.heat < 800 && rod.heat > 20 && neighbor.heat > 20,
                    "Zero-flux rod lost its thermal registration and permanently trapped residual heat");
            h.assertTrue(RBMKRodItem.getYield(rod.fuelSlot) == 0 && RBMKRodItem.getCoreHeat(rod.fuelSlot) == 20
                    && RBMKRodItem.getHullHeat(rod.fuelSlot) == 20 && rod.lastFluxQuantity == 0,
                    "Residual-heat transfer regenerated spent fuel or invented fission");
            h.assertTrue(rod.heat + neighbor.heat <= 820 && rod.heat + neighbor.heat > 700,
                    "Two-column residual thermal route created heat or erased unrelated large heat credit");
            MainRegistry.LOGGER.info("HBM_RBMK_RESIDUAL_HEAT_PASS zeroYieldRod=true noIncomingFlux=true explicitInitial800ColumnHeat=true sixNaturalEpochs=true actualAdjacentColumnWarmed=true noFuelOrCoreHeatCreated=true neutronCacheRemovalKeepsThermalOwner=true");
            h.succeed();
        });
    }

    @GameTest(template = "pwr_vessel", batch = "rbmk_simulation_safety")
    public static void thermalCacheRejectsReplacedForeignUnloadedAndNonfiniteOwners(GameTestHelper h) {
        var old = (RBMKBlankBlockEntity) place(h, SOURCE, ModBlocks.RBMK_BLANK.get()); old.heat = 600;
        var actual = place(h, SOURCE, ModBlocks.RBMK_BLANK.get());
        old.clearRemoved(); // Reused/unloaded object can be non-removed without owning the current world position.
        var neighbor = place(h, TARGET, ModBlocks.RBMK_BLANK.get()); neighbor.heat = 20;
        var foreignPosition = new BlockPos(4, 1, 3);
        place(h, foreignPosition, ModBlocks.RBMK_BLANK.get());
        var foreign = new RBMKBlankBlockEntity(h.absolutePos(foreignPosition), ModBlocks.RBMK_BLANK.get().defaultBlockState());
        var otherLevel = h.getLevel().getServer().getLevel(Level.NETHER);
        h.assertTrue(otherLevel != null && otherLevel != h.getLevel(), "Foreign-level fixture missing");
        foreign.setLevel(otherLevel); foreign.heat = 900;
        var corrupt = place(h, new BlockPos(3, 1, 2), ModBlocks.RBMK_BLANK.get()); corrupt.heat = Double.NaN;
        var remote = new BlockPos(29_000_000, 200, 29_000_000);
        h.assertTrue(!h.getLevel().hasChunkAt(remote), "Remote fixture was already loaded");
        var unloaded = new RBMKBlankBlockEntity(remote, ModBlocks.RBMK_BLANK.get().defaultBlockState());
        unloaded.setLevel(h.getLevel()); unloaded.heat = 700;
        var world = NeutronNodeWorld.getOrAddWorld(h.getLevel());
        world.addThermalColumn(old); world.addThermalColumn(neighbor); world.addThermalColumn(foreign);
        world.addThermalColumn(corrupt); world.addThermalColumn(unloaded);
        NeutronNodeWorld.tick(h.getLevel());
        h.assertTrue(neighbor.heat == 20 && actual.heat == 20 && old.heat == 600 && foreign.heat == 900
                && unloaded.heat == 700 && Double.isNaN(corrupt.heat) && !h.getLevel().hasChunkAt(remote),
                "Cached ghost/foreign/unloaded/nonfinite heat leaked into a real adjacent column or forced a chunk");
        h.assertTrue(!NeutronNodeWorld.isLiveColumn(h.getLevel(), old.getBlockPos(), old)
                && NeutronNodeWorld.isLiveColumn(h.getLevel(), actual.getBlockPos(), actual), "World identity guard did not distinguish physical ownership");
        MainRegistry.LOGGER.info("HBM_RBMK_THERMAL_CACHE_PASS actualReplacedNonRemovedGhostRejected=true foreignLevelRejected=true absentChunkStillAbsent=true nonfiniteHeatCannotSpread=true explicitProbeBaselinesUnchanged=true actualWorldIdentity=true");
        h.succeed();
    }

    @GameTest(template = "pwr_vessel", batch = "rbmk_simulation_safety")
    public static void streamCacheRebuildsPhysicalTargetBeforeFluxAndRejectsGhostOrigins(GameTestHelper h) {
        var origin = place(h, SOURCE, ModBlocks.RBMK_BLANK.get());
        var target = targetRod(h);
        var ghost = new RBMKRodBlockEntity(target.getBlockPos(), target.getBlockState());
        ghost.setLevel(h.getLevel()); ghost.hasRod = true;
        var world = NeutronNodeWorld.getOrAddWorld(h.getLevel()); world.addNode(node(ghost));
        stream(h, origin, new Vec3(1, 0, 0), 40, 0);
        h.assertTrue(target.fluxQuantity == 40 && ghost.fluxQuantity == 0,
                "Stale cached receiver swallowed flux instead of resolving the actual replacement first");
        var replacement = place(h, SOURCE, ModBlocks.RBMK_BLANK.get());
        origin.clearRemoved();
        stream(h, origin, new Vec3(1, 0, 0), 60, 0);
        h.assertTrue(target.fluxQuantity == 40, "A non-removed orphan origin delivered ghost neutrons");
        var foreign = new RBMKBlankBlockEntity(replacement.getBlockPos(), replacement.getBlockState());
        foreign.setLevel(h.getLevel().getServer().getLevel(Level.NETHER));
        stream(h, foreign, new Vec3(1, 0, 0), 60, 0);
        h.assertTrue(target.fluxQuantity == 40, "Foreign-dimension origin delivered flux into another world's cache");
        var remote = new BlockPos(29_000_000, 200, 29_000_000);
        h.assertTrue(!h.getLevel().hasChunkAt(remote), "Unloaded stream origin fixture already present");
        var absent = new RBMKBlankBlockEntity(remote, ModBlocks.RBMK_BLANK.get().defaultBlockState()); absent.setLevel(h.getLevel());
        stream(h, absent, new Vec3(1, 0, 0), 60, 0);
        h.assertTrue(!h.getLevel().hasChunkAt(remote) && target.fluxQuantity == 40, "Unloaded source forced world chunks or contributed ghost flux");
        stream(h, replacement, new Vec3(1, 0, 0), 60, 0);
        h.assertTrue(target.fluxQuantity == 100 && target.fluxFastRatio == 0, "Actual replacement origin lost a valid finite neutron probe");
        MainRegistry.LOGGER.info("HBM_RBMK_NEUTRON_CACHE_PASS targetIdentityCheckedBeforeUse=true orphanNeverReceives=true replacedForeignAndUnloadedOriginsRejected=true absentChunkStillAbsent=true actual40Plus60ProbeConserved=true");
        h.succeed();
    }

    @GameTest(template = "pwr_vessel", batch = "rbmk_simulation_safety")
    public static void malformedFluxAndPendingStateCannotPoisonOrSpendARealRod(GameTestHelper h) {
        var origin = place(h, SOURCE, ModBlocks.RBMK_BLANK.get());
        var target = targetRod(h);
        var initialFuel = target.fuelSlot.copy();
        double[][] bad = {{Double.NaN, 0}, {Double.POSITIVE_INFINITY, 0}, {-1, 0}, {40, Double.NaN},
                {40, Double.POSITIVE_INFINITY}, {40, -0.1}, {40, 1.1}};
        for (var pair : bad) {
            stream(h, origin, new Vec3(1, 0, 0), pair[0], pair[1]);
            target.receiveFlux(new RBMKNeutronHandler.RBMKNeutronStream(node(origin), Vec3.ZERO, pair[0], pair[1]));
            h.assertTrue(target.fluxQuantity == 0 && target.fluxFastRatio == 0 && Double.isFinite(target.heat), "Invalid neutron quantity or ratio entered a real fuel column");
        }
        for (var vector : java.util.List.of(Vec3.ZERO, new Vec3(Double.NaN, 0, 0), new Vec3(0, 1, 0), new Vec3(1e100, 0, 0))) {
            stream(h, origin, vector, 40, 0);
            h.assertTrue(target.fluxQuantity == 0, "Malformed neutron direction reached physical fuel");
        }
        target.fluxQuantity = Double.NaN;
        RBMKRodBlockEntity.tick(h.getLevel(), target.getBlockPos(), target.getBlockState(), target);
        h.assertTrue(ItemStack.matches(initialFuel, target.fuelSlot) && Double.isNaN(target.fluxQuantity) && target.heat == 20,
                "Malformed pending flux was silently healed, spent fuel or poisoned column heat");
        target.fluxQuantity = 0; target.fluxFastRatio = Double.NaN;
        RBMKRodBlockEntity.tick(h.getLevel(), target.getBlockPos(), target.getBlockState(), target);
        h.assertTrue(ItemStack.matches(initialFuel, target.fuelSlot) && target.heat == 20, "Malformed pending ratio spent fuel or generated heat");
        target.fluxFastRatio = 0;
        RBMKRodItem.setHullHeat(target.fuelSlot, Double.NaN);
        var malformedFuel = target.fuelSlot.copy();
        RBMKRodBlockEntity.tick(h.getLevel(), target.getBlockPos(), target.getBlockState(), target);
        h.assertTrue(ItemStack.matches(malformedFuel, target.fuelSlot) && target.heat == 20, "Malformed fuel hull silently healed or spent fuel before propagating NaN");
        RBMKRodItem.setHullHeat(target.fuelSlot, 20); RBMKRodItem.setPoison(target.fuelSlot, Double.POSITIVE_INFINITY);
        malformedFuel = target.fuelSlot.copy();
        RBMKRodBlockEntity.tick(h.getLevel(), target.getBlockPos(), target.getBlockState(), target);
        h.assertTrue(ItemStack.matches(malformedFuel, target.fuelSlot) && target.heat == 20, "Malformed xenon was converted to paid fission");
        var irradiator = (RBMKOutgasserBlockEntity) place(h, new BlockPos(3, 1, 5), ModBlocks.RBMK_OUTGASSER.get());
        irradiator.rodSlot = new ItemStack(ModItems.LITHIUM_POWDER.get());
        for (double invalid : new double[]{Double.NaN, Double.POSITIVE_INFINITY}) {
            irradiator.fluxBuffer = invalid;
            RBMKOutgasserBlockEntity.tick(h.getLevel(), irradiator.getBlockPos(), irradiator.getBlockState(), irradiator);
            h.assertTrue(irradiator.rodSlot.getCount() == 1 && irradiator.gas.isEmpty() && irradiator.progress == 0,
                    "Nonfinite pending irradiation flux produced tritium or spent material");
        }
        origin.heat = Double.NaN;
        stream(h, origin, new Vec3(1, 0, 0), 40, 0);
        h.assertTrue(Double.isFinite(target.heat), "Nonfinite origin heat poisoned a real target");
        MainRegistry.LOGGER.info("HBM_RBMK_FLUX_SANITY_PASS sevenInvalidQuantityRatioProbes=true fourInvalidDirections=true directReceiverGuard=true malformedPendingFuelAndHeatUnchanged=true invalidFuelHullAndXenonPreserved=true nonfiniteIrradiationDoesNotProduce=true noNaNPropagation=true");
        h.succeed();
    }
}
