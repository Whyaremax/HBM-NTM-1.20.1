package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.rbmk.RBMKColumnBlock;
import com.hbm_m.blockentity.machines.rbmk.RBMKBoilerBlockEntity;
import com.hbm_m.blockentity.machines.rbmk.RBMKOutgasserBlockEntity;
import com.hbm_m.handler.rbmk.RBMKNeutronHandler;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.item.ModItems;
import com.hbm_m.main.MainRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Finite-input and retained-reference regressions; no global config or world clock edits. */
@GameTestHolder("hbm_m")
@PrefixGameTestTemplate(false)
public final class RBMKPowerSafetyGameTests {
    private static final BlockPos POS = new BlockPos(3, 1, 3);
    private static final IFluidHandler.FluidAction EXECUTE = IFluidHandler.FluidAction.EXECUTE;
    private static final IFluidHandler.FluidAction SIMULATE = IFluidHandler.FluidAction.SIMULATE;
    private static <T> T place(GameTestHelper h, net.minecraft.world.level.block.Block block, Class<T> type) {
        h.setBlock(POS, Blocks.AIR); h.setBlock(POS, block);
        ((RBMKColumnBlock) block).setPlacedBy(h.getLevel(), h.absolutePos(POS), block.defaultBlockState(), null, new ItemStack(block));
        return type.cast(h.getBlockEntity(POS));
    }
    private static RBMKBoilerBlockEntity boiler(GameTestHelper h) { return place(h, ModBlocks.RBMK_BOILER.get(), RBMKBoilerBlockEntity.class); }
    private static RBMKOutgasserBlockEntity outgasser(GameTestHelper h) { return place(h, ModBlocks.RBMK_OUTGASSER.get(), RBMKOutgasserBlockEntity.class); }
    private static IFluidHandler port(net.minecraft.world.level.block.entity.BlockEntity be) {
        return be.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);
    }
    private static void tick(RBMKBoilerBlockEntity be) { RBMKBoilerBlockEntity.tick(be.getLevel(), be.getBlockPos(), be.getBlockState(), be); }
    private static void neutrons(RBMKOutgasserBlockEntity be, int quantity) {
        // Explicit neutron probe; these tests do not claim an operating fuel source generated it.
        var node = new RBMKNeutronHandler.RBMKNeutronNode(be, be.getRBMKType(), true);
        be.receiveFlux(new RBMKNeutronHandler.RBMKNeutronStream(node, Vec3.ZERO, quantity, 0));
        RBMKOutgasserBlockEntity.tick(be.getLevel(), be.getBlockPos(), be.getBlockState(), be);
    }
    private static void payWater(GameTestHelper h, RBMKBoilerBlockEntity be, int amount) {
        h.assertTrue(port(be).fill(new FluidStack(Fluids.WATER, amount), EXECUTE) == amount, "Finite source water rejected");
        be.heat = 800; // Explicit thermal probe, not claimed fission generation or an electrical invoice.
        tick(be);
    }

    @GameTest(template = "pwr_vessel", batch = "rbmk_power_safety")
    public static void retainedBoilerViewsCannotDrainSavedSteamAfterUnloadReviveLoadOrReplacement(GameTestHelper h) {
        var be = boiler(h); payWater(h, be, 100);
        h.assertTrue(be.waterTank.isEmpty() && be.steamTank.getFill() == 10_000, "Source100water did not pay exact10000normalsteam");
        var original = port(be);
        var optional = be.getCapability(ForgeCapabilities.FLUID_HANDLER);
        var saved = be.saveWithoutMetadata();
        be.onChunkUnloaded();
        h.assertTrue(!optional.isPresent() && original.drain(10_000, EXECUTE).isEmpty()
                && original.fill(new FluidStack(Fluids.WATER, 100), EXECUTE) == 0,
                "Retained unloaded boiler handler can duplicate the stock also present in its saved snapshot");
        be.reviveCaps();
        var revived = port(be);
        h.assertTrue(revived.drain(10_000, SIMULATE).getAmount() == 10_000 && original.drain(1, SIMULATE).isEmpty(), "Revive resurrected an old generation");
        var unowned = new RBMKBoilerBlockEntity(be.getBlockPos(), be.getBlockState());
        unowned.setLevel(h.getLevel()); unowned.load(saved);
        h.assertTrue(unowned.steamTank.getFill() == 10_000 && !unowned.getCapability(ForgeCapabilities.FLUID_HANDLER).isPresent(), "Copied saved BE exposed a second fluid owner");
        be.load(saved);
        h.assertTrue(revived.drain(1, EXECUTE).isEmpty() && port(be).drain(10_000, EXECUTE).getAmount() == 10_000
                && port(be).drain(1, EXECUTE).isEmpty(), "Owned reload did not fence the old view or duplicated paid steam");
        payWater(h, be, 100);
        var beforeReplacement = port(be);
        var replacement = boiler(h);
        h.assertTrue(be.steamTank.getFill() == 10_000 && beforeReplacement.drain(10_000, EXECUTE).isEmpty()
                && port(replacement).drain(1, SIMULATE).isEmpty(), "Physical replacement retained a usable orphaned steam reservoir");
        MainRegistry.LOGGER.info("HBM_RBMK_BOILER_CAPABILITY_PASS finiteWaterAndExplicitThermalProbe=true originalSteam10000=true unloadReviveLoadFences=true retainedViewsCannotDrain=true unownedCloneDenied=true ownedReloadOnce=true physicalReplacementDenied=true");
        h.succeed();
    }

    @GameTest(template = "pwr_vessel", batch = "rbmk_power_safety")
    public static void allFourBoilerGradesKeepPaidContentsAndMigrateOnlyEquivalentWaterAliases(GameTestHelper h) {
        var be = boiler(h);
        int[] quantities = {10_000, 1_000, 100, 10};
        var types = new net.minecraft.world.level.material.Fluid[]{ModFluids.STEAM.getSource(), ModFluids.HOTSTEAM.getSource(),
                ModFluids.SUPERHOTSTEAM.getSource(), ModFluids.ULTRAHOTSTEAM.getSource()};
        for (int grade = 0; grade < 4; grade++) {
            payWater(h, be, 100);
            h.assertTrue(port(be).fill(new FluidStack(Fluids.WATER, 73), EXECUTE) == 73, "Queued water rejected");
            var saved = be.saveWithoutMetadata(); saved.remove("rbmkBoilerVersion"); saved.putString("water_type", "hbm_m:water");
            var oldView = port(be); be.load(saved);
            h.assertTrue(!be.isStateQuarantined() && be.steamGrade == grade && be.waterTank.getFill() == 73
                    && be.waterTank.getTankType() == Fluids.WATER && be.steamTank.getFill() == quantities[grade]
                    && be.steamTank.getTankType() == types[grade] && be.heat == 790,
                    "Recognized legacy steam grade or paid material changed at grade=" + grade);
            h.assertTrue(oldView.drain(1, EXECUTE).isEmpty() && port(be).drain(Integer.MAX_VALUE, EXECUTE).getAmount() == quantities[grade], "Reload replayed/mutated source steam");
            be.waterTank.setFill(0); // Remove explicit queued probe baseline before the next independent grade.
            be.cycleCompressor();
        }
        MainRegistry.LOGGER.info("HBM_RBMK_BOILER_LEGACY_PASS actualFourSteamGrades=true finite100WaterEach=true sourceRatios10000_1000_100_10=true queued73WaterPreserved=true equivalentHbmWaterOnly=true heat790=true staleViewsDead=true");
        h.succeed();
    }

    @GameTest(template = "pwr_vessel", batch = "rbmk_power_safety")
    public static void malformedBoilerStateIsPreservedWithoutCapacityFluidOrGradeTransmutation(GameTestHelper h) {
        var be = boiler(h); payWater(h, be, 100);
        port(be).fill(new FluidStack(Fluids.WATER, 25), EXECUTE);
        var paid = be.saveWithoutMetadata();
        var old = port(be);
        for (int fault = 0; fault < 15; fault++) {
            CompoundTag malformed = paid.copy(); malformed.putString("unknownFuturePayload", "retained-" + fault);
            switch (fault) {
                case 0 -> malformed.putInt("rbmkBoilerVersion", 2);
                case 1 -> malformed.putString("rbmkBoilerVersion", "1");
                case 2 -> malformed.putInt("steamGrade", 4);
                case 3 -> malformed.putString("steamGrade", "1");
                case 4 -> malformed.putInt("water_max", 11_000);
                case 5 -> malformed.putInt("water_amount", 10_001);
                case 6 -> malformed.putString("water_type", "hbm_m:tritium");
                case 7 -> malformed.putString("steam_type", "minecraft:water");
                case 8 -> malformed.putShort("steam_p", (short) 1);
                case 9 -> malformed.putString("steam_amount", "10000");
                case 10 -> malformed.putDouble("heat", Double.NaN);
                case 11 -> malformed.remove("water_amount");
                case 12 -> malformed.putString("steam_type", "hbm_m:not_a_registered_fluid");
                case 13 -> malformed.putInt("steam_amount", 1_000_001);
                case 14 -> malformed.putString("steam_type", "hbm_m:hotsteam");
                default -> throw new AssertionError();
            }
            be.load(malformed); tick(be); be.cycleCompressor();
            h.assertTrue(be.isStateQuarantined() && !be.getCapability(ForgeCapabilities.FLUID_HANDLER).isPresent()
                    && old.drain(1, EXECUTE).isEmpty() && be.saveWithoutMetadata().equals(malformed),
                    "Malformed boiler record was active, retyped or lost raw data: fault=" + fault);
        }
        be.load(paid);
        h.assertTrue(!be.isStateQuarantined() && be.waterTank.getFill() == 25 && port(be).drain(10_000, EXECUTE).getAmount() == 10_000
                && old.drain(1, EXECUTE).isEmpty(), "Valid repair resurrected old views or lost its actual steam");
        MainRegistry.LOGGER.info("HBM_RBMK_BOILER_QUARANTINE_PASS malformedVariants15=true unknownRawPayloadPreserved=true noFluidCapacityGradeOrPressureLaundering=true noWorkOrIO=true validRecoveryNoStaleView=true");
        h.succeed();
    }

    @GameTest(template = "pwr_vessel", batch = "rbmk_power_safety")
    public static void irradiationMaterialAndGasRemainFiniteAcrossValidLoadAndCapabilityLifecycle(GameTestHelper h) {
        var be = outgasser(h);
        var items = be.getCapability(ForgeCapabilities.ITEM_HANDLER).orElseThrow(AssertionError::new);
        h.assertTrue(items.insertItem(0, new ItemStack(ModItems.LITHIUM_POWDER.get(), 2), false).isEmpty(), "Actual lithium input rejected");
        var original = port(be);
        neutrons(be, 5000); var half = be.saveWithoutMetadata(); be.load(half);
        h.assertTrue(be.progress == 5000 && items.getStackInSlot(0).getCount() == 2 && original.drain(1, EXECUTE).isEmpty(), "Valid half-work load lost inventory/progress or revived a fluid view");
        neutrons(be, 5000);
        h.assertTrue(be.gas.getFill() == 1000 && be.rodSlot.getCount() == 1, "Two real neutron probes did not consume one lithium for exactly1000tritium");
        var earned = port(be); var saved = be.saveWithoutMetadata();
        be.onChunkUnloaded();
        h.assertTrue(earned.drain(1000, EXECUTE).isEmpty() && items.extractItem(0, 1, false).isEmpty(), "Unloaded irradiation view can clone saved gas or material");
        be.reviveCaps(); var revived = port(be);
        h.assertTrue(revived.drain(1000, SIMULATE).getAmount() == 1000 && earned.drain(1, EXECUTE).isEmpty(), "Revive reanimated old gas ownership");
        be.load(saved);
        h.assertTrue(revived.drain(1, EXECUTE).isEmpty() && port(be).drain(1000, EXECUTE).getAmount() == 1000, "Gas load failed single actual recovery");
        neutrons(be, 10000); var beforeReplacement = port(be);
        var replacement = outgasser(h);
        h.assertTrue(be.gas.getFill() == 1000 && beforeReplacement.drain(1000, EXECUTE).isEmpty() && replacement.gas.isEmpty(), "Physical replacement left orphaned gas exportable");
        h.assertTrue(items.insertItem(0, new ItemStack(ModItems.LITHIUM_POWDER.get()), false).getCount() == 1,
                "Retained item handle writes into removed irradiation column");
        MainRegistry.LOGGER.info("HBM_RBMK_OUTGASSER_CAPABILITY_PASS actualLithiumMaterial=true explicitNeutronProbes=true paid5000Of10000Retained=true validInventoryLoadCompatibility=true exactTwo1000TritiumBatches=true unloadReviveLoadAndReplacementFenced=true noOrphanedGasOrItemIO=true");
        h.succeed();
    }

    @GameTest(template = "pwr_vessel", batch = "rbmk_power_safety")
    public static void malformedIrradiationFluidRecordsCannotDuplicateRawPreservedInventory(GameTestHelper h) {
        var be = outgasser(h);
        var items = be.getCapability(ForgeCapabilities.ITEM_HANDLER).orElseThrow(AssertionError::new);
        items.insertItem(0, new ItemStack(ModItems.LITHIUM_POWDER.get()), false); neutrons(be, 10000);
        items.insertItem(0, new ItemStack(Items.GOLD_INGOT), false); neutrons(be, 10000);
        items.insertItem(0, new ItemStack(ModItems.LITHIUM_POWDER.get(), 2), false); neutrons(be, 5000);
        h.assertTrue(be.gas.getFill() == 1000 && be.rodSlot.getCount() == 2 && !be.outputSlot.isEmpty() && be.progress == 5000, "Actual isotope/gas/material quarantine fixture not earned");
        var paid = be.saveWithoutMetadata(); var fluid = port(be);
        for (int fault = 0; fault < 12; fault++) {
            var malformed = paid.copy(); malformed.putString("unknownFuturePayload", "irradiation-" + fault);
            switch (fault) {
                case 0 -> malformed.putInt("rbmkOutgasserVersion", 2);
                case 1 -> malformed.putString("rbmkOutgasserVersion", "1");
                case 2 -> malformed.putInt("gas_max", 64001);
                case 3 -> malformed.putInt("gas_amount", -1);
                case 4 -> malformed.putString("gas_amount", "1000");
                case 5 -> malformed.putShort("gas_p", (short) 1);
                case 6 -> malformed.putString("gas_type", "hbm_m:missing_future_gas");
                case 7 -> malformed.putString("gas_type", "minecraft:empty");
                case 8 -> malformed.putDouble("progress", Double.NaN);
                case 9 -> malformed.putDouble("progress", -1);
                case 10 -> malformed.putString("progress", "5000");
                case 11 -> malformed.putDouble("fluxBuffer", Double.POSITIVE_INFINITY);
                default -> throw new AssertionError();
            }
            be.load(malformed);
            h.assertTrue(be.isStateQuarantined() && !be.getCapability(ForgeCapabilities.FLUID_HANDLER).isPresent()
                    && !be.getCapability(ForgeCapabilities.ITEM_HANDLER).isPresent(), "Quarantined material/gas still exposed");
            h.assertTrue(items.extractItem(0, 1, false).isEmpty() && items.extractItem(1, 1, false).isEmpty()
                    && be.inventory.removeItem(0, 1).isEmpty() && fluid.drain(1000, EXECUTE).isEmpty(), "Quarantine recovered material but preserved its original raw copy");
            neutrons(be, 10000);
            h.assertTrue(be.saveWithoutMetadata().equals(malformed), "Malformed irradiation raw state was changed or silently healed: fault=" + fault);
        }
        be.load(paid);
        var recovered = be.getCapability(ForgeCapabilities.ITEM_HANDLER).orElseThrow(AssertionError::new);
        h.assertTrue(!be.isStateQuarantined() && recovered.getStackInSlot(0).getCount() == 2 && recovered.getStackInSlot(1).getCount() == 1
                && be.progress == 5000 && port(be).drain(1000, EXECUTE).getAmount() == 1000 && fluid.drain(1, EXECUTE).isEmpty(),
                "Valid restored isotope/fluids were lost or old views reanimated");
        MainRegistry.LOGGER.info("HBM_RBMK_OUTGASSER_QUARANTINE_PASS malformedVariants12=true actualEarnedGoldAndTritium=true rawItemsAndPartialWorkPreserved=true staleCapAndMenuCannotExtract=true noProcessingOrIO=true validRecoveryOnce=true");
        h.succeed();
    }
}
