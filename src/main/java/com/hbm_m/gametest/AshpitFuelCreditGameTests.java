package com.hbm_m.gametest;

import com.hbm_m.blockentity.machines.MachineAshpitBlockEntity;
import com.hbm_m.item.ModItems;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.recipe.SolidFuelHeaterFuel.AshKind;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Only actual finite Rocket Fuel ignition creates the tested fuel-ash credit. */
@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class AshpitFuelCreditGameTests {
    private static int mixed(MachineAshpitBlockEntity ash) {
        int count = 0;
        for (int slot = 0; slot < 5; slot++) if (ash.getInventory().getStackInSlot(slot).is(ModItems.MISC_ASH_POWDER.get())) count += ash.getInventory().getStackInSlot(slot).getCount();
        return count;
    }
    private static MachineAshpitBlockEntity replace(GameTestHelper h, MachineAshpitBlockEntity old, CompoundTag saved) {
        var pos = old.getBlockPos(); var state = old.getBlockState();
        h.getLevel().removeBlockEntity(pos);
        var next = new MachineAshpitBlockEntity(pos, state); next.load(saved); h.getLevel().setBlockEntity(next);
        h.assertTrue(next.isFacilityReady(), "Saved drawer replacement lost its actual owned nine-cell body");
        return next;
    }

    @GameTest(template="chimney_facility", batch="solid_fuel_heater_ashpit", timeoutTicks=100)
    public static void realRocketCreditsSnapshotWithoutAliasingAndRecoverOnceThroughActualDrawerReplacement(GameTestHelper h) {
        var local = new BlockPos(12, 2, 12); var ash = ChimneyAshpitGameTests.ashpit(h, local.below());
        // Explicit non-earned obstruction baseline, not finished ash: hold earned credit until the snapshot.
        for (int slot = 0; slot < 5; slot++) ash.getInventory().setStackInSlot(slot, new ItemStack(Items.DIRT, 64));
        var heater = SolidFuelHeaterGameTests.place(h, local, true, Direction.NORTH);
        SolidFuelHeaterGameTests.feed(h, heater, new ItemStack(ModItems.ROCKET_FUEL.get()));
        CombinationThermalTestDriver.when(h, () -> ash.getFuelAshReceived(AshKind.MISC) == 9600, () -> {
            h.assertTrue(heater.getConsumedFuelItems() == 1 && heater.getDeliveredAsh(AshKind.MISC) == 9600
                    && ash.getFuelAshItems(AshKind.MISC) == 0 && ash.getFuelAshRemainder(AshKind.MISC) == 9600,
                    "Actual Rocket ignition did not bank its entire original9600-unit ash invoice behind backpressure");
            var snapshot = ash.saveWithoutMetadata(); var frozen = snapshot.copy();
            var items = ash.getCapability(ForgeCapabilities.ITEM_HANDLER).orElseThrow(AssertionError::new);
            for (int slot = 0; slot < 5; slot++) h.assertTrue(items.extractItem(slot, 64, false).getCount() == 64, "Actual drawer could not recover explicit Dirt obstruction");
            CombinationThermalTestDriver.after(h, 3, () -> {
                h.assertTrue(snapshot.equals(frozen) && ash.getFuelAshReceived(AshKind.MISC) == 9600
                        && ash.getFuelAshItems(AshKind.MISC) == 3 && ash.getFuelAshRemainder(AshKind.MISC) == 3600 && mixed(ash) == 3,
                        "Three natural output epochs mutated an already saved long-array snapshot or lost paid ash");
                var saved = ash.saveWithoutMetadata(); var next = replace(h, ash, saved);
                h.assertTrue(saved.equals(next.saveWithoutMetadata()) && items.extractItem(0, 1, false).isEmpty(), "Actual replacement reset saved fuel credits or revived the removed drawer view");
                CombinationThermalTestDriver.after(h, 4, () -> {
                    h.assertTrue(snapshot.equals(frozen) && next.isFuelAshStateValid() && next.getFuelAshReceived(AshKind.MISC) == 9600
                            && next.getFuelAshItems(AshKind.MISC) == 4 && next.getFuelAshRemainder(AshKind.MISC) == 1600 && mixed(next) == 4
                            && heater.getConsumedFuelItems() == 1 && heater.getDeliveredAsh(AshKind.MISC) == 9600,
                            "Recovered drawer replayed the ignition invoice or created a fifth ash item from its1600-unit remainder");
                    MainRegistry.LOGGER.info("HBM_ASHPIT_FUEL_SNAPSHOT_PASS actualRocketIgnition=true credit9600=true naturalOutputsFour=true remainder1600=true savedArraysImmutableAcrossThreeOutputEpochs=true actualBEReplacement=true noDuplicateCreditOrOutput=true"); h.succeed();
                });
            });
        });
    }

    @GameTest(template="chimney_facility", batch="solid_fuel_heater_ashpit", timeoutTicks=140)
    public static void futureAndWrongTypedEarnedFuelAshStayRawWhileActualSmokeResiduesAndDrawerStockRemainRecoverable(GameTestHelper h) {
        var ash = new MachineAshpitBlockEntity[2];
        var heaters = new com.hbm_m.blockentity.machines.SolidFuelHeaterBlockEntity[2];
        for (int i = 0; i < 2; i++) {
            var local = new BlockPos(10 + i * 12, 2, 12); ash[i] = ChimneyAshpitGameTests.ashpit(h, local.below());
            heaters[i] = SolidFuelHeaterGameTests.place(h, local, true, Direction.NORTH);
            SolidFuelHeaterGameTests.feed(h, heaters[i], new ItemStack(ModItems.ROCKET_FUEL.get()));
        }
        CombinationThermalTestDriver.when(h, () -> mixed(ash[0]) == 4 && mixed(ash[1]) == 4
                && heaters[0].getSmokeTank().getFill() >= 24 && heaters[1].getSmokeTank().getFill() >= 24, () -> {
            var raw = new net.minecraft.nbt.Tag[2];
            for (int i = 0; i < 2; i++) {
                // Transfer genuinely generated/removed smoke; no injected capture credit or fabricated gas.
                var smoke = heaters[i].getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.UP).orElseThrow(AssertionError::new).drain(24, FluidAction.EXECUTE);
                h.assertTrue(smoke.getAmount() == 24 && ash[i].captureSmoke(12, false) == 12, "Finite Rocket smoke did not pay genuine old fly/soot residues");
                var saved = ash[i].saveWithoutMetadata();
                if (i == 0) saved.getCompound("fuelAsh").putInt("version", 99);
                else saved.getCompound("fuelAsh").putString("received", "wrong-array-type");
                raw[i] = saved.get("fuelAsh").copy(); ash[i] = replace(h, ash[i], saved);
                h.assertTrue(!ash[i].isFuelAshStateValid() && ash[i].isCaptureStateValid()
                        && raw[i].equals(ash[i].saveWithoutMetadata().get("fuelAsh"))
                        && ash[i].acceptFuelAsh(AshKind.MISC, 1, true) == 0 && ash[i].acceptFuelAsh(AshKind.MISC, 1, false) == 0,
                        "Future/wrong-typed raw fuel-ash was healed or accepted fresh fuel credit");
                h.assertTrue(ash[i].getFlyRemainder() == 12 && ash[i].getSootRemainder() == 12 && mixed(ash[i]) == 4
                        && ash[i].captureSmoke(smoke.getAmount() - 12, false) == 12, "Fuel-ash quarantine destroyed paid stock or blocked independent real smoke recovery");
                var items = ash[i].getCapability(ForgeCapabilities.ITEM_HANDLER).orElseThrow(AssertionError::new); int recovered = 0;
                for (int slot = 0; slot < 5; slot++) { var stack = items.extractItem(slot, 64, false); h.assertTrue(stack.isEmpty() || stack.is(ModItems.MISC_ASH_POWDER.get()), "Drawer recovered an invented output"); recovered += stack.getCount(); }
                h.assertTrue(recovered == 4 && mixed(ash[i]) == 0, "Quarantined fuel-ash locked away or duplicated four genuinely produced Mixed Ash");
            }
            CombinationThermalTestDriver.after(h, 3, () -> {
                for (int i = 0; i < 2; i++) {
                    h.assertTrue(!ash[i].isFuelAshStateValid() && raw[i].equals(ash[i].saveWithoutMetadata().get("fuelAsh"))
                            && mixed(ash[i]) == 0 && ash[i].getCapturedSmoke() == 24 && ash[i].getFlyRemainder() == 24 && ash[i].getSootRemainder() == 24,
                            "Natural quarantine epochs healed fuel records, replayed outputs or lost independent smoke residues");
                    ash[i] = replace(h, ash[i], ash[i].saveWithoutMetadata());
                    h.assertTrue(!ash[i].isFuelAshStateValid() && raw[i].equals(ash[i].saveWithoutMetadata().get("fuelAsh"))
                            && mixed(ash[i]) == 0 && ash[i].getCapturedSmoke() == 24, "Second raw-state replacement healed/erased quarantine or duplicated recovered stock");
                    SolidFuelHeaterGameTests.ledger(h, heaters[i]);
                }
                MainRegistry.LOGGER.info("HBM_ASHPIT_FUEL_QUARANTINE_PASS earnedRocketRecords=true futureVersionAndWrongTypedV1=true exactRawRoundTrip=true noFreshCreditsOrHealing=true threeNaturalEpochs=true actualPaidSmokeResiduesRecoverable=true fourRealMixedAshRecoverableOnce=true"); h.succeed();
            });
        });
    }
}
