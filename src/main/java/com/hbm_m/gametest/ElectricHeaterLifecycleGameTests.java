package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.HeaterElectricBlock;
import com.hbm_m.blockentity.machines.HeatExBlockEntity;
import com.hbm_m.blockentity.machines.HeaterElectricBlockEntity;
import com.hbm_m.blockentity.machines.MachineBatteryBlockEntity;
import com.hbm_m.blockentity.machines.UniversalMachinePartBlockEntity;
import com.hbm_m.capability.ModCapabilities;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.multiblock.PartRole;
import com.mojang.authlib.GameProfile;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Ownership/recovery adversaries around real, finite, naturally earned electrical and thermal balances. */
@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class ElectricHeaterLifecycleGameTests {
    private static HeaterElectricBlock block() { return (HeaterElectricBlock) ModBlocks.ELECTRIC_HEATER.get(); }
    private static HeaterElectricBlockEntity place(GameTestHelper h, BlockPos local) {
        h.setBlock(local, block().defaultBlockState().setValue(HeaterElectricBlock.FACING, Direction.NORTH));
        var be = (HeaterElectricBlockEntity) h.getBlockEntity(local);
        h.assertTrue(be.isFacilityReady(), "Actual twelve-cell heater did not form"); return be;
    }
    private static UniversalMachinePartBlockEntity part(GameTestHelper h, HeaterElectricBlockEntity be) {
        return (UniversalMachinePartBlockEntity) h.getLevel().getBlockEntity(be.getPowerConnection().position());
    }
    private static IEnergyStorage power(GameTestHelper h, HeaterElectricBlockEntity be) {
        return part(h, be).getCapability(ForgeCapabilities.ENERGY, be.getPowerConnection().side()).orElseThrow(AssertionError::new);
    }
    private static void finitePower(GameTestHelper h, HeaterElectricBlockEntity be, int amount) {
        h.assertTrue(be.setSetting(1) && power(h, be).receiveEnergy(amount, false) == amount, "Physical facade refused finite electrical fixture input");
    }
    private static void ledger(GameTestHelper h, HeaterElectricBlockEntity be) {
        h.assertTrue(be.getReceivedHE() == be.getPower() + be.getConsumedHE(), "Lifecycle fixture created/lost electrical input");
        h.assertTrue(be.getGeneratedTU() + be.getPulledTU() == be.getHeatStored() + be.getPullLossTU() + be.getLostTU() + be.getExportedTU(), "Lifecycle fixture created/lost thermal input");
    }

    @GameTest(template="chimney_facility", batch="electric_heater_lifecycle", timeoutTicks=180)
    public static void nativeBatteryAndWireUseOnlyPhysicalFacadeAndReparentedViewsNeverResurrect(GameTestHelper h) {
        var be = place(h, new BlockPos(12, 2, 12));
        h.assertTrue(be.setSetting(1), "Source screwdriver setting could not be enabled");
        var batteryPos = be.getBlockPos().north(4);
        h.getLevel().setBlockAndUpdate(batteryPos, ModBlocks.MACHINE_BATTERY.get().defaultBlockState());
        var battery = (MachineBatteryBlockEntity) h.getLevel().getBlockEntity(batteryPos);
        battery.modeOnNoSignal = battery.modeOnSignal = 1;
        h.assertTrue(battery.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new).receiveEnergy(4000, false) == 4000, "Actual battery refused finite4000FE");
        battery.modeOnNoSignal = battery.modeOnSignal = 2;
        h.getLevel().setBlockAndUpdate(be.getBlockPos().north(3), ModBlocks.WIRE_COATED.get().defaultBlockState());
        var proxy = part(h, be);
        var oldFe = power(h, be);
        var oldNative = proxy.getCapability(ModCapabilities.HBM_ENERGY_RECEIVER, Direction.NORTH).orElseThrow(AssertionError::new);
        h.assertTrue(oldNative.energyStorageIdentity() == be && !proxy.getCapability(ModCapabilities.HBM_ENERGY_PROVIDER).isPresent(), "Physical native port lost canonical owner or became a provider");
        CombinationThermalTestDriver.observe(h, () -> {
            ledger(h, be);
            h.assertTrue(battery.getEnergyStored() + be.getPower() + be.getConsumedHE() == 4000, "Actual native wire lost/created finite battery energy");
        });
        CombinationThermalTestDriver.when(h, () -> be.getConsumedHE() >= 600, () -> {
            h.assertTrue(be.getReceivedHE() > 0 && be.getGeneratedTU() > 0, "Native cable never delivered real paid source heat");
            var owner = be.getBlockPos();
            int originalGeneration = proxy.getCapabilityGeneration();
            proxy.setControllerPos(owner.east(20));
            h.assertTrue(proxy.getCapabilityGeneration() > originalGeneration && oldFe.receiveEnergy(1, false) == 0 && oldNative.receiveEnergy(1, false) == 0, "Reparented physical proxy retained a raw electrical view");
            proxy.setControllerPos(owner);
            h.assertTrue(oldFe.receiveEnergy(1, false) == 0 && oldNative.receiveEnergy(1, false) == 0, "Temporary reparent/restore resurrected old raw native/FE handles");
            CombinationThermalTestDriver.after(h, 1, () -> {
                var fresh = power(h, be);
                var freshNative = be.getEnergyEndpointForPart(proxy);
                var beforeSimulation = be.saveWithoutMetadata();
                h.assertTrue(freshNative != null && freshNative != oldNative && freshNative.energyStorageIdentity() == be
                        && fresh.receiveEnergy(1, true) == 1 && freshNative.receiveEnergy(1, true) == 1
                        && beforeSimulation.equals(be.saveWithoutMetadata()), "Restored owner failed to expose a new working, read-only-simulated canonical native/FE view");
                proxy.setPartRole(PartRole.FLUID_CONNECTOR);
                h.assertTrue(!proxy.canConnect(ModFluids.WATER.getSource(), Direction.NORTH)
                        && !proxy.getCapability(ForgeCapabilities.FLUID_HANDLER).isPresent()
                        && fresh.receiveEnergy(1, false) == 0, "Forged fluid role advertised a nonexistent heater fluid network or kept power live");
                proxy.setPartRole(PartRole.ENERGY_CONNECTOR);
                h.assertTrue(fresh.receiveEnergy(1, false) == 0 && freshNative.receiveEnergy(1, false) == 0, "Temporary role/restore resurrected old raw electrical views");
                CombinationThermalTestDriver.when(h, () -> battery.getEnergyStored() == 0 && be.getPower() == 0 && be.getConsumedHE() == 4000, () -> {
                    ledger(h, be);
                    h.assertTrue(be.getGeneratedTU() == 2000, "Native finite4000HE source bill did not produce exactly20*100TU");
                    MainRegistry.LOGGER.info("HBM_ELECTRIC_HEATER_NATIVE_LIFECYCLE_PASS finiteBattery4000=true actualWire=true canonicalFacadeOwner=true temporaryReparentAndRoleRestoreNeverResurrect=true noNativeFluid=true generated2000TU=true"); h.succeed();
                });
            });
        });
    }

    @GameTest(template="chimney_facility", batch="electric_heater_lifecycle", timeoutTicks=120)
    public static void belowCoreRealHeatExCommitsEightyFivePercentAndRejectsForgedOrSelfDonorProxies(GameTestHelper h) {
        var be = place(h, new BlockPos(8, 2, 12));
        h.getLevel().setBlockAndUpdate(be.getBlockPos().below(), ModBlocks.HEATEX.get().defaultBlockState());
        var donor = (HeatExBlockEntity) h.getLevel().getBlockEntity(be.getBlockPos().below());
        h.assertTrue(donor.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new)
                .fill(new FluidStack(ModFluids.COOLANT_HOT.getSource(), 1000), IFluidHandler.FluidAction.EXECUTE) == 1000, "Actual finite donor refused hot coolant");
        var self = place(h, new BlockPos(20, 2, 12));
        var forged = place(h, new BlockPos(32, 2, 12));
        var unloaded = place(h, new BlockPos(44, 2, 12));
        var far = h.absolutePos(new BlockPos(100000, 2, 100000));
        h.assertTrue(!h.getLevel().hasChunkAt(far) && !block().getStructureHelper().checkPlacement(h.getLevel(), far, Direction.NORTH, null)
                && !h.getLevel().hasChunkAt(far), "Public placement preflight forced an unloaded chunk");
        for (var receiver : List.of(self, forged, unloaded)) {
            var below = receiver.getBlockPos().below();
            h.getLevel().setBlockAndUpdate(below, ModBlocks.UNIVERSAL_MACHINE_PART.get().defaultBlockState());
            var fake = (UniversalMachinePartBlockEntity) h.getLevel().getBlockEntity(below);
            fake.setControllerPos(receiver == self ? self.getBlockPos() : receiver == forged ? donor.getBlockPos() : far);
        }
        long started = h.getLevel().getGameTime();
        long[] seen = {Long.MIN_VALUE}, raw = {0}, loss = {0};
        CombinationThermalTestDriver.observe(h, () -> {
            ledger(h, be);
            if (be.getLastProcessEpoch() > seen[0]) {
                seen[0] = be.getLastProcessEpoch(); long paid = be.getLastPulledTU();
                raw[0] += paid; loss[0] += paid - (paid / 100 * 85 + (paid % 100 * 85) / 100);
            }
            h.assertTrue(raw[0] == be.getPulledTU() && loss[0] == be.getPullLossTU(), "Heater credited85percent of advertised rather than committed donor extraction");
        });
        CombinationThermalTestDriver.after(h, 8, () -> {
            ledger(h, be);
            long elapsed = h.getLevel().getGameTime() - started + 2;
            h.assertTrue(be.getPulledTU() > 0 && be.getPulledTU() <= 300000 && be.getPower() == 0 && be.getConsumedHE() == 0
                    && be.getGeneratedTU() == 0 && !be.isActive() && donor.getTanks()[0].isEmpty() && donor.getTanks()[1].getFill() == 1000
                    && donor.getHeatStored() + be.getPulledTU() <= 300000 && 300000 - donor.getHeatStored() - be.getPulledTU() <= elapsed * 300,
                    "Finite HeatEx source did not preserve coolant/committed TU and bounded donor decay");
            for (var receiver : List.of(self, forged, unloaded)) {
                h.assertTrue(receiver.getPulledTU() == 0 && receiver.getHeatStored() == 0, "Self/out-of-body/unloaded owner proxy redirected a thermal donor");
                // The generic world-cleanup path is not a donor operation. Detach
                // adversarial links so cleanup itself never follows a far owner.
                ((UniversalMachinePartBlockEntity) h.getLevel().getBlockEntity(receiver.getBlockPos().below())).setControllerPos(null);
            }
            h.assertTrue(!h.getLevel().hasChunkAt(far), "Donor lookup loaded its forged far owner chunk");
            MainRegistry.LOGGER.info("HBM_ELECTRIC_HEATER_DONOR_PASS actualFiniteHeatEx=true coolant1000=true eightyFivePercentOfCommittedOnly=true explicitPullLoss=true offReceivesNoHE=true selfAndForgedAndUnloadedOwnersRejected=true"); h.succeed();
        });
    }

    @GameTest(template="chimney_facility", batch="electric_heater_lifecycle", timeoutTicks=120)
    public static void oldPlainSchemaNeverExpandsAndExplicitRebuildPreservesActualRetainedBalances(GameTestHelper h) {
        var be = place(h, new BlockPos(12, 2, 12)); finitePower(h, be, 4000);
        CombinationThermalTestDriver.after(h, 3, () -> {
            h.assertTrue(be.getHeatStored() > 0 && be.getPower() > 0, "Legacy recovery fixture did not naturally earn positive retained resources");
            long power = be.getPower(), heat = be.getHeatStored(); int setting = be.getSetting();
            block().getStructureHelper().destroyStructure(h.getLevel(), be.getBlockPos(), Direction.NORTH);
            var legacy = new CompoundTag(); legacy.putLong("power", power); legacy.putLong("heatEnergy", heat); legacy.putInt("setting", setting);
            be.load(legacy);
            var protectedCell = be.getBlockPos().east(); h.getLevel().setBlockAndUpdate(protectedCell, Blocks.STONE.defaultBlockState());
            var player = FakePlayerFactory.get(h.getLevel(), new GameProfile(UUID.fromString("0046e23d-d75c-4988-b46a-a1b9da5e40b4"), "[hbm-heater-rebuild]"));
            var position = player.position(); var held = player.getMainHandItem().copy();
            try {
                player.setPos(be.getBlockPos().getX() + .5, be.getBlockPos().getY(), be.getBlockPos().getZ() - 3);
                player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                h.assertTrue(be.isLegacyRecoveryMode() && !be.isFacilityReady() && !be.tryRebuildFacility(player), "Legacy plain block automatically expanded through a neighbor");
            } finally { player.setPos(position.x, position.y, position.z); player.setItemInHand(InteractionHand.MAIN_HAND, held); }
            var checkpoint = be.saveWithoutMetadata().getCompound(HeaterElectricBlockEntity.STATE_TAG).copy();
            CombinationThermalTestDriver.after(h, 3, () -> {
                h.assertTrue(be.getPower() == power && be.getHeatStored() == heat && !be.isActive()
                        && be.saveWithoutMetadata().getCompound(HeaterElectricBlockEntity.STATE_TAG).equals(checkpoint)
                        && h.getLevel().getBlockState(protectedCell).is(Blocks.STONE), "Fresh natural epochs changed paused legacy balances or its protected neighbor");
                var before = player.position(); var hand = player.getMainHandItem().copy();
                try {
                    player.setPos(be.getBlockPos().getX() + .5, be.getBlockPos().getY(), be.getBlockPos().getZ() - 3);
                    player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                    h.getLevel().setBlockAndUpdate(protectedCell, Blocks.AIR.defaultBlockState());
                    h.assertTrue(be.tryRebuildFacility(player) && be.isFacilityReady() && !be.isLegacyRecoveryMode()
                            && be.getPower() == power && be.getHeatStored() == heat && be.getSetting() == setting,
                            "Explicit loaded/clear-footprint rebuild lost actual retained heat/electricity/settings");
                } finally { player.setPos(before.x, before.y, before.z); player.setItemInHand(InteractionHand.MAIN_HAND, hand); }
                MainRegistry.LOGGER.info("HBM_ELECTRIC_HEATER_LEGACY_REBUILD_PASS actualEarnedBalances=true oldPlainSchema=true threeFreshPausedEpochs=true neighborPreserved=true explicitClearFootprintRebuild=true sourceTwelveCells=true"); h.succeed();
            });
        });
    }

    @GameTest(template="chimney_facility", batch="electric_heater_lifecycle", timeoutTicks=120)
    public static void unknownMalformedAndNonBooleanSchemasKeepExactEarnedRawStateWithoutHealing(GameTestHelper h) {
        var heaters = new HeaterElectricBlockEntity[5];
        for (int i = 0; i < heaters.length; i++) { heaters[i] = place(h, new BlockPos(6 + i * 8, 2, 12)); finitePower(h, heaters[i], 4000); }
        CombinationThermalTestDriver.after(h, 3, () -> {
            var raw = new net.minecraft.nbt.Tag[heaters.length];
            var stale = new IEnergyStorage[heaters.length];
            for (int i = 0; i < heaters.length; i++) {
                var be = heaters[i]; h.assertTrue(be.getHeatStored() > 0 && be.getConsumedHE() > 0, "Quarantine never earned positive paid source heat");
                stale[i] = power(h, be); var saved = be.saveWithoutMetadata(); var state = saved.getCompound(HeaterElectricBlockEntity.STATE_TAG);
                switch (i) {
                    case 0 -> state.putInt("version", 99);
                    case 1 -> saved.put(HeaterElectricBlockEntity.STATE_TAG, StringTag.valueOf("future-format"));
                    case 2 -> state.putByte("active", (byte) 2);
                    case 3 -> state.putByte("assembled", (byte) -1);
                    case 4 -> state.putByte("recovery", (byte) 2);
                    default -> throw new AssertionError();
                }
                raw[i] = saved.get(HeaterElectricBlockEntity.STATE_TAG).copy(); be.load(saved);
                h.assertTrue(!be.isProcessingStateValid() && !be.isFacilityReady() && !be.setSetting(1)
                        && be.receiveEnergy(1, false) == 0 && be.extractHeat(1, false) == 0 && stale[i].receiveEnergy(1, false) == 0,
                        "Unknown/malformed schema accepted fresh power, heat export or control changes");
            }
            var player = FakePlayerFactory.get(h.getLevel(), new GameProfile(UUID.fromString("92d9692c-2292-4b05-8c48-6396cfc707ce"), "[hbm-heater-quarantine]"));
            CombinationThermalTestDriver.after(h, 3, () -> {
                var position = player.position(); var held = player.getMainHandItem().copy();
                try {
                    player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                    for (int i = 0; i < heaters.length; i++) {
                        var be = heaters[i]; var saved = be.saveWithoutMetadata();
                        player.setPos(be.getBlockPos().getX() + .5, be.getBlockPos().getY(), be.getBlockPos().getZ() - 3);
                        h.assertTrue(be.canPlayerAccess(player), "Quarantine rebuild probe must reach the actual server-authoritative access predicate");
                        h.assertTrue(saved.get(HeaterElectricBlockEntity.STATE_TAG).equals(raw[i]) && !be.isActive()
                                && !be.tryRebuildFacility(player) && stale[i].receiveEnergy(1, false) == 0,
                                "Fresh epochs/rebuild silently rewrote unknown raw paid state or revived an old electrical view");
                        be.load(saved); h.assertTrue(be.saveWithoutMetadata().get(HeaterElectricBlockEntity.STATE_TAG).equals(raw[i]), "Second serialization discarded raw quarantine");
                    }
                } finally { player.setPos(position.x, position.y, position.z); player.setItemInHand(InteractionHand.MAIN_HAND, held); }
                MainRegistry.LOGGER.info("HBM_ELECTRIC_HEATER_QUARANTINE_PASS earnedBalances=true futureVersion=true wrongTagType=true threeNonBooleanByteCases=true exactRawRoundTrip=true threeFreshEpochs=true noHealingOrFreshProduction=true"); h.succeed();
            });
        });
    }

    @GameTest(template="chimney_facility", batch="electric_heater_lifecycle", timeoutTicks=120)
    public static void paidEpochIsPureNoopAndActualPortableBreakOwnsBalancesOnceWithDeadOldViews(GameTestHelper h) {
        var be = place(h, new BlockPos(8, 2, 12)); finitePower(h, be, 4000);
        CombinationThermalTestDriver.when(h, () -> be.getConsumedHE() >= 600 && be.isActive(), () -> {
            var snapshot = be.saveWithoutMetadata();
            HeaterElectricBlockEntity.tick(h.getLevel(), be.getBlockPos(), be.getBlockState(), be);
            HeaterElectricBlockEntity.tick(h.getLevel(), be.getBlockPos(), be.getBlockState(), be);
            h.assertTrue(be.isActive() && snapshot.equals(be.saveWithoutMetadata()), "Repeated paid-epoch callback changed active state, invoices, heat or ledgers");
            var old = power(h, be); var oldNative = be.getEnergyEndpointForPart(part(h, be));
            be.onChunkUnloaded(); be.reviveCaps();
            h.assertTrue(old.receiveEnergy(1, false) == 0 && oldNative.receiveEnergy(1, false) == 0 && be.isFacilityReady(), "Unload/revive resurrected a captured raw electrical port");
            var fresh = power(h, be); be.load(snapshot);
            h.assertTrue(fresh.receiveEnergy(1, false) == 0 && snapshot.equals(be.saveWithoutMetadata()), "Same-object save reload changed paid source state or revived old views");
            long storedPower = be.getPower(), storedHeat = be.getHeatStored();
            h.assertTrue(storedPower > 0 && storedHeat > 0 && be.extractHeat(storedHeat, true) == storedHeat && snapshot.equals(be.saveWithoutMetadata()), "Portable proof lacked positive balances or thermal simulation mutated resources");
            var bounds = new AABB(be.getBlockPos()).inflate(4);
            var baseline = h.getLevel().getEntitiesOfClass(ItemEntity.class, bounds).stream().map(ItemEntity::getUUID).collect(java.util.stream.Collectors.toSet());
            var beforeBreak = power(h, be); h.getLevel().destroyBlock(be.getBlockPos(), true);
            var drops = h.getLevel().getEntitiesOfClass(ItemEntity.class, bounds).stream().filter(entity -> !baseline.contains(entity.getUUID())).toList();
            h.assertTrue(drops.size() == 1 && drops.get(0).getItem().is(ModBlocks.ELECTRIC_HEATER.get().asItem()) && drops.get(0).getItem().getCount() == 1
                    && beforeBreak.receiveEnergy(1, false) == 0 && be.extractHeat(1, false) == 0, "Actual break duplicated resources or left an old power/thermal owner live");
            var portable = drops.get(0).getItem().copy(); drops.get(0).discard();
            h.assertTrue(h.getLevel().getEntitiesOfClass(ItemEntity.class, bounds).stream().noneMatch(entity -> !baseline.contains(entity.getUUID()) && !entity.isRemoved()), "Picking up portable state left a second live copy");
            var player = FakePlayerFactory.get(h.getLevel(), new GameProfile(UUID.fromString("0b214ad8-e55f-4f9a-9ccf-1c69f93621a0"), "[hbm-heater-portable]"));
            var position = player.position(); var held = player.getMainHandItem().copy(); var mode = player.gameMode.getGameModeForPlayer(); float yaw = player.getYRot();
            try {
                var core = h.absolutePos(new BlockPos(26, 2, 12)); var facade = core.north(2);
                h.getLevel().setBlockAndUpdate(facade.below(), Blocks.STONE.defaultBlockState());
                player.setGameMode(GameType.SURVIVAL); player.setYRot(0); player.setPos(facade.getX() + .5, facade.getY(), facade.getZ() - 3);
                player.setItemInHand(InteractionHand.MAIN_HAND, portable);
                var hit = new BlockHitResult(Vec3.atCenterOf(facade.below()).add(0, .5, 0), Direction.UP, facade.below(), false);
                var result = portable.getItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
                h.assertTrue(result.consumesAction() && player.getMainHandItem().isEmpty()
                        && h.getLevel().getBlockEntity(core) instanceof HeaterElectricBlockEntity, "Actual Survival offset-two placement did not consume its exclusive controller item");
                var restored = (HeaterElectricBlockEntity) h.getLevel().getBlockEntity(core);
                h.assertTrue(restored.isFacilityReady() && restored.getPower() == storedPower && restored.getHeatStored() == storedHeat
                        && restored.getReceivedHE() == be.getReceivedHE() && restored.getConsumedHE() == be.getConsumedHE()
                        && restored.getGeneratedTU() == be.getGeneratedTU() && restored.getLostTU() == be.getLostTU()
                        && restored.getLastProcessEpoch() == be.getLastProcessEpoch(), "Portable facility lost/duplicated heat, electricity, paid epochs or ledgers");
                ledger(h, restored);
            } finally {
                player.setItemInHand(InteractionHand.MAIN_HAND, held); player.setGameMode(mode); player.setYRot(yaw); player.setPos(position.x, position.y, position.z);
            }
            MainRegistry.LOGGER.info("HBM_ELECTRIC_HEATER_PORTABLE_EPOCH_PASS actualPaidEpochNoop=true positiveHeatAndPower=true thermalSimulationReadOnly=true rawViewsDeadAcrossUnloadReload=true oneExclusiveActualDrop=true consumedFloorCopy=true actualSurvivalOffsetTwoPlacement=true exactBalancesAndLedgers=true"); h.succeed();
        });
    }
}
