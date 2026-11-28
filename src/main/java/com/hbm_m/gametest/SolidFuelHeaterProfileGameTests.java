package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.HeaterFireboxBlockEntity;
import com.hbm_m.blockentity.machines.MachineCombinationOvenBlockEntity;
import com.hbm_m.blockentity.machines.SolidFuelHeaterBlockEntity;
import com.hbm_m.config.ModClothConfig;
import com.hbm_m.config.schema.ConfigSchema;
import com.hbm_m.config.schema.ConfigSide;
import com.hbm_m.item.ModItems;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.recipe.SolidFuelHeaterFuel.AshKind;
import com.hbm_m.recipe.SolidFuelHeaterProfiles;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Isolated batch: only finite real fuels and natural world epochs create productive balances. */
@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class SolidFuelHeaterProfileGameTests {
    private static Map<String, String> original;
    private static Map<String, String> heaterKeys(ModClothConfig cfg) {
        var selected = new LinkedHashMap<String, String>();
        ConfigSchema.snapshot(cfg, ConfigSide.SERVER).forEach((key, value) -> { if (key.startsWith("firebox.") || key.startsWith("heatingOven.")) selected.put(key, value); });
        return selected;
    }
    static void edit(Map<String, String> values) { ConfigSchema.applyAll(ModClothConfig.get(), ConfigSide.SERVER, values); }
    @AfterBatch(batch="solid_heater_config")
    public static void restoreProfilesEvenAfterTimeout(ServerLevel level) { if (original != null) { edit(original); original = null; } }
    private static Runnable guarded(Runnable action) { return () -> { try { action.run(); } catch (RuntimeException | Error failure) { restoreProfilesEvenAfterTimeout(null); throw failure; } }; }
    private static SolidFuelHeaterBlockEntity replace(GameTestHelper h, SolidFuelHeaterBlockEntity old, CompoundTag saved) {
        var pos = old.getBlockPos(); var state = old.getBlockState(); h.getLevel().removeBlockEntity(pos);
        var next = new HeaterFireboxBlockEntity(pos, state); next.load(saved); h.getLevel().setBlockEntity(next);
        h.assertTrue(next.isFacilityReady(), "Actual changed-profile reload lost its physical heater body"); return next;
    }

    @GameTest(template="chimney_facility", batch="solid_heater_config", timeoutTicks=190)
    public static void paidQuotesSurviveLiveCapsSchemasAndRealConsumerWhileDonorEfficiencyUsesCommittedHeat(GameTestHelper h) {
        original = heaterKeys(ModClothConfig.get());
        try {
            edit(heaterKeys(new ModClothConfig()));
            var local = new BlockPos(10, 2, 10); var ash = ChimneyAshpitGameTests.ashpit(h, local.below());
            var active = new SolidFuelHeaterBlockEntity[]{SolidFuelHeaterGameTests.place(h, local, false, Direction.NORTH)};
            SolidFuelHeaterGameTests.feed(h, active[0], new ItemStack(Items.COAL, 2));
            CombinationThermalTestDriver.observe(h, guarded(() -> SolidFuelHeaterGameTests.ledger(h, active[0])));
            CombinationThermalTestDriver.when(h, () -> active[0].getHeatStored() >= 1000, guarded(() -> {
                var be = active[0]; var v1 = be.saveWithoutMetadata(); v1.getCompound(SolidFuelHeaterBlockEntity.STATE_TAG).putInt("version", 1);
                long epoch = be.getLastProcessEpoch(), heat = be.getHeatStored(), potential = be.getFuelPotentialTU(), spent = be.getFuelSpentTU(), smoke = be.getGeneratedSmoke();
                int remaining = be.getBurnTime(); be.load(v1);
                var upgraded = v1.copy(); upgraded.getCompound(SolidFuelHeaterBlockEntity.STATE_TAG).putInt("version", 2);
                h.assertTrue(be.isProcessingStateValid() && upgraded.equals(be.saveWithoutMetadata()) && be.getLastProcessEpoch() == epoch,
                        "Known v1 default record migration reset a paid field or epoch instead of changing only its schema version");
                edit(Map.of("firebox.heatCap", "1", "firebox.baseHeat", "300", "firebox.burnTimeMultiplier", "0.5", "firebox.timeCoal", "2", "firebox.heatCoal", "3"));
                h.assertTrue(be.getHeatCap() == 1 && be.getHeatStored() == heat && be.isProcessingStateValid(), "Live lower cap confiscated or quarantined actual paid heat");
                active[0] = replace(h, be, be.saveWithoutMetadata()); be = active[0];
                h.assertTrue(upgraded.equals(be.saveWithoutMetadata()), "V2 reload under a lower cap rewrote the paid quote, invoice or epoch");
                var paid = be.saveWithoutMetadata();
                // Malformed copies are rejection probes only, never productive heat/fuel fixtures.
                var malformed = paid.copy(); malformed.getCompound(SolidFuelHeaterBlockEntity.STATE_TAG).putInt("heat", SolidFuelHeaterProfiles.MAX_HEAT + 1);
                be.load(malformed); h.assertTrue(!be.isProcessingStateValid() && malformed.get(SolidFuelHeaterBlockEntity.STATE_TAG).equals(be.saveWithoutMetadata().get(SolidFuelHeaterBlockEntity.STATE_TAG)), "Malformed v2 absolute-overflow record healed or lost its raw data"); be.load(paid);
                malformed = paid.copy(); malformed.getCompound(SolidFuelHeaterBlockEntity.STATE_TAG).putInt("version", 1); malformed.getCompound(SolidFuelHeaterBlockEntity.STATE_TAG).putInt("heat", 100001);
                be.load(malformed); h.assertTrue(!be.isProcessingStateValid(), "V1 migration accepted heat above its original100k bound merely because v2 allows larger balances"); be.load(paid);
                var newLocal = local.east(12); var newAsh = ChimneyAshpitGameTests.ashpit(h, newLocal.below());
                var future = SolidFuelHeaterGameTests.place(h, newLocal, false, Direction.NORTH); SolidFuelHeaterGameTests.feed(h, future, new ItemStack(Items.COAL));
                CombinationThermalTestDriver.after(h, 3, guarded(() -> {
                    var current = active[0]; SolidFuelHeaterGameTests.ledger(h, current); SolidFuelHeaterGameTests.ledger(h, future);
                    h.assertTrue(current.getHeatStored() == heat && current.getBurnTime() == remaining && current.getBurnHeat() == 200 && current.getMaxBurnTime() == 2000
                            && current.getFuelPotentialTU() == potential && current.getFuelSpentTU() == spent && current.getGeneratedSmoke() == smoke
                            && current.getConsumedFuelItems() == 1 && current.getInventory().getStackInSlot(0).getCount() == 1 && current.getDeliveredAsh(AshKind.COAL) == 2000
                            && ash.getFuelAshReceived(AshKind.COAL) == 2000, "Over-cap natural epochs spent old fuel/smoke or retroactively repriced its original ash/quote");
                    h.assertTrue(future.getConsumedFuelItems() == 1 && future.getBurnHeat() == 900 && future.getMaxBurnTime() == 1600
                            && future.getFuelPotentialTU() == 1601L * 900 && future.getDeliveredAsh(AshKind.COAL) == 3200 && newAsh.getFuelAshReceived(AshKind.COAL) == 3200,
                            "A genuine later ignition ignored the independently changed rate, duration or unshortened ash quote");
                    h.setBlock(local.above(), ModBlocks.COMBINATION_OVEN.get()); var consumer = (MachineCombinationOvenBlockEntity) h.getBlockEntity(local.above());
                    h.assertTrue(consumer.isFacilityReady(), "Changed-cap consumer did not form its genuine eighteen-cell body");
                    CombinationThermalTestDriver.when(h, () -> current.getExportedTU() > 0, guarded(() -> {
                        h.assertTrue(consumer.getHeat() > 0 && current.isProcessingStateValid() && current.getHeatStored() < heat && current.getFuelSpentTU() == spent,
                                "Actual above-core consumer could not recover excess paid heat while the reduced-cap burn remained held");
                        MainRegistry.LOGGER.info("HBM_SOLID_HEATER_CONFIG_QUOTE_CAP_PASS earnedOldQuotePinned=true futureIgnitionChanged=true oldAsh2000NewAsh3200=true naturalOverCapHeld=true actualConsumerExtractsExcess=true v1MigrationOnlyVersion=true v2LowerCapReload=true malformedRawQuarantine=true");
                        donorPhases(h);
                    }));
                }));
            }));
            CombinationThermalTestDriver.after(h, 180, guarded(() -> { restoreProfilesEvenAfterTimeout(null); h.fail("Changed-profile lifecycle stages exceeded their bounded natural-epoch allowance"); }));
        } catch (RuntimeException | Error failure) { restoreProfilesEvenAfterTimeout(null); throw failure; }
    }
    private static void donorPhases(GameTestHelper h) {
        edit(Map.of("firebox.heatCap", "100000", "firebox.baseHeat", "100", "firebox.burnTimeMultiplier", "1", "firebox.timeCoal", "1.25", "firebox.heatCoal", "2", "heatingOven.heatPullEfficiency", "0.37"));
        var local = new BlockPos(12, 2, 28); var donor = SolidFuelHeaterGameTests.place(h, local, false, Direction.NORTH);
        var receiver = SolidFuelHeaterGameTests.place(h, local.above(), true, Direction.NORTH); SolidFuelHeaterGameTests.feed(h, donor, new ItemStack(Items.STICK));
        long[] seen = {receiver.getLastProcessEpoch()}, priorPulled = {0}, priorLoss = {0}; double[] efficiency = {.37}; int[] samples = {0};
        CombinationThermalTestDriver.observe(h, guarded(() -> {
            SolidFuelHeaterGameTests.ledger(h, donor); SolidFuelHeaterGameTests.ledger(h, receiver);
            if (receiver.getLastProcessEpoch() > seen[0]) {
                seen[0] = receiver.getLastProcessEpoch(); long committed = receiver.getPulledTU() - priorPulled[0], loss = receiver.getPullLossTU() - priorLoss[0];
                h.assertTrue(loss == committed - (long) Math.floor(committed * efficiency[0]), "Changed donor efficiency credited advertised rather than actually committed finite TU");
                if (committed > 0) samples[0]++; priorPulled[0] = receiver.getPulledTU(); priorLoss[0] = receiver.getPullLossTU();
            }
        }));
        CombinationThermalTestDriver.after(h, 5, guarded(() -> {
            h.assertTrue(samples[0] > 0 && receiver.getPullLossTU() > 0 && receiver.getHeatStored() > 0, "Fractional donor fixture never naturally received finite heat");
            efficiency[0] = 0; edit(Map.of("heatingOven.heatPullEfficiency", "0")); int baseline = samples[0];
            CombinationThermalTestDriver.after(h, 3, guarded(() -> {
                h.assertTrue(samples[0] > baseline, "Efficiency-zero phase did not commit and account genuine source loss");
                efficiency[0] = 1; edit(Map.of("heatingOven.heatPullEfficiency", "1")); int next = samples[0];
                CombinationThermalTestDriver.after(h, 3, guarded(() -> {
                    h.assertTrue(samples[0] > next && donor.getConsumedFuelItems() == 1 && receiver.getConsumedFuelItems() == 0, "Efficiency-one phase lacked a finite actual donor or admitted free receiver fuel");
                    nearMaximumRejection(h, donor, receiver, () -> {
                        try { MainRegistry.LOGGER.info("HBM_SOLID_HEATER_CONFIG_DONOR_PASS naturalFiniteDonor=true actualCommittedFraction037=true zeroEfficiencyExplicitLoss=true efficiencyOneNoTransferLoss=true conservedLedgers=true nearMaximumNoDrain=true"); }
                        finally { restoreProfilesEvenAfterTimeout(null); }
                        h.succeed();
                    });
                }));
            }));
        }));
    }
    private static void nearMaximumRejection(GameTestHelper h, SolidFuelHeaterBlockEntity donor, SolidFuelHeaterBlockEntity receiver, Runnable completed) {
        var earned = receiver.saveWithoutMetadata(); var synthetic = earned.copy(); var state = synthetic.getCompound(SolidFuelHeaterBlockEntity.STATE_TAG);
        // Explicit artificial, balanced near-limit rejection probe; none of this balance earns products.
        state.putLong("initialHeatTU", Long.MAX_VALUE - receiver.getPulledTU());
        state.putLong("exportedTU", Long.MAX_VALUE - receiver.getHeatStored() - receiver.getLostTU() - receiver.getPullLossTU());
        receiver.load(synthetic);
        h.assertTrue(receiver.isProcessingStateValid(), "Artificial near-maximum rejection probe was not balanced");
        long exported = donor.getExportedTU(), sourceSpent = donor.getFuelSpentTU(), sourceLost = donor.getLostTU(), before = donor.getHeatStored();
        CombinationThermalTestDriver.when(h, () -> receiver.getLastProcessEpoch() > earned.getCompound(SolidFuelHeaterBlockEntity.STATE_TAG).getLong("lastEpoch"), guarded(() -> {
            h.assertTrue(receiver.isProcessingStateValid() && donor.getExportedTU() == exported && receiver.getLastPulledTU() == 0
                    && receiver.getConsumedFuelItems() == 0 && receiver.getGeneratedTU() == 0
                    && donor.getHeatStored() == before + donor.getFuelSpentTU() - sourceSpent - (donor.getLostTU() - sourceLost),
                    "No-headroom receiver drained a real donor or generated productive heat before rejecting long-ledger overflow");
            receiver.load(earned); completed.run();
        }));
    }
}
