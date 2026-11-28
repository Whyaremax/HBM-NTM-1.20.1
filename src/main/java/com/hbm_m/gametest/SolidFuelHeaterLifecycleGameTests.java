package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.SolidFuelHeaterBlock;
import com.hbm_m.blockentity.machines.SolidFuelHeaterBlockEntity;
import com.hbm_m.blockentity.machines.UniversalMachinePartBlockEntity;
import com.hbm_m.item.ModItems;
import com.hbm_m.main.MainRegistry;
import com.mojang.authlib.GameProfile;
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
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class SolidFuelHeaterLifecycleGameTests {
    @GameTest(template="chimney_facility", batch="solid_fuel_heater_lifecycle", timeoutTicks=200)
    public static void heatingOvenActuallyPullsHalfOfCommittedFiniteFireboxHeatWithoutFuelOrElectricity(GameTestHelper h) {
        var firebox = SolidFuelHeaterGameTests.place(h, new BlockPos(12, 2, 12), false, Direction.NORTH);
        var oven = SolidFuelHeaterGameTests.place(h, new BlockPos(12, 3, 12), true, Direction.NORTH);
        SolidFuelHeaterGameTests.feed(h, firebox, new ItemStack(Items.STICK));
        long[] seen = {Long.MIN_VALUE}, raw = {0}, loss = {0};
        CombinationThermalTestDriver.observe(h, () -> {
            SolidFuelHeaterGameTests.ledger(h, firebox); SolidFuelHeaterGameTests.ledger(h, oven);
            if (oven.getLastProcessEpoch() > seen[0]) { seen[0] = oven.getLastProcessEpoch(); long n = oven.getLastPulledTU(); raw[0] += n; loss[0] += n - n / 2; }
            h.assertTrue(oven.getPulledTU() == raw[0] && oven.getPullLossTU() == loss[0] && firebox.getExportedTU() == oven.getPulledTU(), "Oven credited advertised rather than actual committed donor TU");
        });
        CombinationThermalTestDriver.when(h, () -> firebox.getConsumedFuelItems() == 1 && firebox.getBurnTime() == 0 && !firebox.isOn(), () -> {
            h.assertTrue(firebox.getGeneratedTU() == 10100 && firebox.getFuelSpentTU() == 10100 && firebox.getWastedTU() == 0
                    && oven.getConsumedFuelItems() == 0 && oven.getGeneratedTU() == 0 && oven.getPulledTU() > 0 && oven.getHeatStored() > 0
                    && !oven.isOn() && !oven.getCapability(ForgeCapabilities.ENERGY).isPresent(), "Actual finite stick did not pay source101epochs or Oven invented electrical/fuel heating");
            MainRegistry.LOGGER.info("HBM_SOLID_HEATER_DONOR_PASS actualFiniteStickFirebox=true twoFullNineCellBodies=true actualFiftyPercentCommittedOnly=true explicitTransferAndIdleLoss=true ovenFuelZero=true noFEOrHeatInjection=true"); h.succeed();
        });
    }
    @GameTest(template="chimney_facility", batch="solid_fuel_heater_lifecycle", timeoutTicks=100)
    public static void oldOneSlotOvenRetainsEarnedHeatRemainingBurnAndStockWhileRebuildCannotOverwriteNeighbors(GameTestHelper h) {
        var be = SolidFuelHeaterGameTests.place(h, new BlockPos(12, 2, 12), true, Direction.NORTH);
        SolidFuelHeaterGameTests.feed(h, be, new ItemStack(Items.OAK_PLANKS, 2));
        CombinationThermalTestDriver.after(h, 3, () -> {
            h.assertTrue(be.getConsumedFuelItems() == 1 && be.getHeatStored() > 0 && be.getBurnTime() > 0 && be.getBurnHeat() == 500, "Legacy migration fixture never earned actual source-compatible500TU work");
            long heat = be.getHeatStored(); int remaining = be.getBurnTime(); var stock = be.getInventory().getStackInSlot(0).copy();
            var legacy = new CompoundTag(); legacy.putLong("energy", heat); legacy.putLong("capacity", 20000); legacy.putInt("burnTime", remaining);
            var oldInventory = be.getInventory().serializeNBT().copy(); oldInventory.putInt("Size", 1); legacy.put("inventory", oldInventory);
            var block = (SolidFuelHeaterBlock) be.getBlockState().getBlock(); block.getStructureHelper().destroyStructure(h.getLevel(), be.getBlockPos(), Direction.NORTH); be.load(legacy);
            var neighbor = be.getBlockPos().east(); h.getLevel().setBlockAndUpdate(neighbor, Blocks.STONE.defaultBlockState());
            var player = FakePlayerFactory.get(h.getLevel(), new GameProfile(UUID.fromString("94a95fbb-3cf1-49b8-bb8d-64fb291bf217"), "[hbm-solid-rebuild]"));
            var position = player.position(); var hand = player.getMainHandItem().copy();
            try {
                player.setPos(be.getBlockPos().getX() + .5, be.getBlockPos().getY(), be.getBlockPos().getZ() - 3); player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                h.assertTrue(be.canPlayerAccess(player) && be.isLegacyRecoveryMode() && !be.tryRebuildFacility(player), "Old one-slot Oven grew through an adjacent build");
            } finally { player.setPos(position.x, position.y, position.z); player.setItemInHand(InteractionHand.MAIN_HAND, hand); }
            var checkpoint = be.saveWithoutMetadata();
            CombinationThermalTestDriver.after(h, 3, () -> {
                h.assertTrue(checkpoint.equals(be.saveWithoutMetadata()) && be.getHeatStored() == heat && be.getBurnTime() == remaining && ItemStack.matches(be.getInventory().getStackInSlot(0), stock)
                        && h.getLevel().getBlockState(neighbor).is(Blocks.STONE), "Fresh recovery epochs lost imported actual heat/remaining burn/stock or changed a neighbor");
                var before = player.position(); var held = player.getMainHandItem().copy();
                try {
                    player.setPos(be.getBlockPos().getX() + .5, be.getBlockPos().getY(), be.getBlockPos().getZ() - 3); player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                    h.getLevel().setBlockAndUpdate(neighbor, Blocks.AIR.defaultBlockState());
                    h.assertTrue(be.tryRebuildFacility(player) && be.isFacilityReady() && be.getHeatStored() == heat && be.getBurnTime() == remaining
                            && be.getInventory().getSlots() == 2 && ItemStack.matches(be.getInventory().getStackInSlot(0), stock), "Explicit rebuild reset imported finite legacy resources");
                } finally { player.setPos(before.x, before.y, before.z); player.setItemInHand(InteractionHand.MAIN_HAND, held); }
                SolidFuelHeaterGameTests.ledger(h, be); MainRegistry.LOGGER.info("HBM_SOLID_HEATER_LEGACY_PASS actualEarnedHeatAndRemainingBurn=true oldOneSlotAndEnergySchema=true rawLegacyBackup=true threeFreshPausedEpochs=true neighborPreserved=true explicitClearRebuild=true noFE=true"); h.succeed();
            });
        });
    }
    @GameTest(template="chimney_facility", batch="solid_fuel_heater_lifecycle", timeoutTicks=100)
    public static void futureMalformedAndNonBooleanBurnSchemasStayRawAndCannotAcceptFreshFuelOrHeal(GameTestHelper h) {
        var heaters = new SolidFuelHeaterBlockEntity[3];
        for (int i = 0; i < 3; i++) { heaters[i] = SolidFuelHeaterGameTests.place(h, new BlockPos(8 + i * 10, 2, 12), i == 1, Direction.NORTH); SolidFuelHeaterGameTests.feed(h, heaters[i], new ItemStack(Items.COAL, 2)); }
        CombinationThermalTestDriver.after(h, 3, () -> {
            var raw = new net.minecraft.nbt.Tag[3];
            for (int i = 0; i < 3; i++) {
                var be = heaters[i]; h.assertTrue(be.getConsumedFuelItems() == 1 && be.getHeatStored() > 0, "Quarantine did not have positive genuinely earned state");
                var saved = be.saveWithoutMetadata(); if (i == 0) saved.getCompound(SolidFuelHeaterBlockEntity.STATE_TAG).putInt("version", 99);
                else if (i == 1) saved.put(SolidFuelHeaterBlockEntity.STATE_TAG, StringTag.valueOf("future-format"));
                else saved.getCompound(SolidFuelHeaterBlockEntity.STATE_TAG).putByte("assembled", (byte) 2);
                raw[i] = saved.get(SolidFuelHeaterBlockEntity.STATE_TAG).copy(); be.load(saved);
            }
            CombinationThermalTestDriver.after(h, 3, () -> {
                var player = FakePlayerFactory.get(h.getLevel(), new GameProfile(UUID.fromString("215a614a-a25d-47f2-a648-445d1f6d6c4c"), "[hbm-solid-quarantine]"));
                var position = player.position(); var hand = player.getMainHandItem().copy();
                try {
                    player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                    for (int i = 0; i < 3; i++) {
                        var be = heaters[i]; player.setPos(be.getBlockPos().getX() + .5, be.getBlockPos().getY(), be.getBlockPos().getZ() - 3);
                        var items = be.getCapability(ForgeCapabilities.ITEM_HANDLER).orElseThrow(AssertionError::new);
                        h.assertTrue(be.canPlayerAccess(player) && !be.isProcessingStateValid() && !be.tryRebuildFacility(player)
                                && items.insertItem(0, new ItemStack(Items.COAL), false).getCount() == 1 && items.extractItem(0, 1, false).isEmpty()
                                && be.extractHeat(1, false) == 0 && raw[i].equals(be.saveWithoutMetadata().get(SolidFuelHeaterBlockEntity.STATE_TAG)), "Unknown raw resource state was normalized/healed or admitted unpaid work");
                    }
                } finally { player.setPos(position.x, position.y, position.z); player.setItemInHand(InteractionHand.MAIN_HAND, hand); }
                MainRegistry.LOGGER.info("HBM_SOLID_HEATER_QUARANTINE_PASS genuinelyEarnedBalances=true futureVersionAndWrongTypeAndNonBoolean=true exactRawStateRetained=true threeFreshEpochs=true noFreshFuelHeatOrHealing=true"); h.succeed();
            });
        });
    }
    @GameTest(template="chimney_facility", batch="solid_fuel_heater_lifecycle", timeoutTicks=100)
    public static void actualLavaContainerPortableFuelAndPaidEpochsSurviveOnceWhileOldRawViewsNeverRevive(GameTestHelper h) {
        var be = SolidFuelHeaterGameTests.place(h, new BlockPos(8, 2, 12), true, Direction.NORTH);
        SolidFuelHeaterGameTests.feed(h, be, new ItemStack(Items.LAVA_BUCKET));
        h.assertTrue(be.getCapability(ForgeCapabilities.ITEM_HANDLER).orElseThrow(AssertionError::new).insertItem(1, new ItemStack(Items.COAL, 3), false).isEmpty(), "Second real fuel slot unavailable");
        CombinationThermalTestDriver.after(h, 3, () -> {
            SolidFuelHeaterGameTests.ledger(h, be);
            h.assertTrue(be.getConsumedFuelItems() == 1 && be.getHeatStored() > 0 && be.getBurnTime() > 0 && be.getInventory().getStackInSlot(0).is(Items.BUCKET)
                    && be.getInventory().getStackInSlot(1).getCount() == 3, "Actual fuel ignition lost its lava bucket container or prematurely consumed queued fuel");
            var snapshot = be.saveWithoutMetadata(); SolidFuelHeaterBlockEntity.tick(h.getLevel(), be.getBlockPos(), be.getBlockState(), be);
            h.assertTrue(snapshot.equals(be.saveWithoutMetadata()), "Duplicate source epoch replayed fuel/heat/ash/smoke");
            var part = (UniversalMachinePartBlockEntity) h.getLevel().getBlockEntity(be.getBlockPos().north());
            var stale = part.getCapability(ForgeCapabilities.ITEM_HANDLER).orElseThrow(AssertionError::new); var owner = be.getBlockPos();
            part.setControllerPos(owner.east(20)); h.assertTrue(stale.extractItem(1, 1, false).isEmpty(), "Reparented proxy retained old inventory access"); part.setControllerPos(owner);
            h.assertTrue(stale.extractItem(1, 1, false).isEmpty(), "Restored owner resurrected a raw old inventory view");
            var bounds = new AABB(be.getBlockPos()).inflate(4); var baseline = h.getLevel().getEntitiesOfClass(ItemEntity.class, bounds).stream().map(ItemEntity::getUUID).collect(java.util.stream.Collectors.toSet());
            h.getLevel().destroyBlock(be.getBlockPos(), true);
            var drops = h.getLevel().getEntitiesOfClass(ItemEntity.class, bounds).stream().filter(entity -> !baseline.contains(entity.getUUID())).toList();
            h.assertTrue(drops.size() == 1 && drops.get(0).getItem().is(ModBlocks.HEATING_OVEN.get().asItem()) && stale.extractItem(1, 1, false).isEmpty(), "Actual break loose-dropped or duplicated container/fuel ownership");
            var portable = drops.get(0).getItem().copy(); drops.get(0).discard();
            var player = FakePlayerFactory.get(h.getLevel(), new GameProfile(UUID.fromString("362f7e69-357b-4da7-8ff8-2a515f25e66f"), "[hbm-solid-portable]"));
            var position = player.position(); var hand = player.getMainHandItem().copy(); var mode = player.gameMode.getGameModeForPlayer(); float yaw = player.getYRot();
            try {
                var core = h.absolutePos(new BlockPos(26, 2, 12)); var facade = core.north(); h.getLevel().setBlockAndUpdate(facade.below(), Blocks.STONE.defaultBlockState());
                player.setGameMode(GameType.SURVIVAL); player.setYRot(0); player.setPos(facade.getX() + .5, facade.getY(), facade.getZ() - 3); player.setItemInHand(InteractionHand.MAIN_HAND, portable);
                var result = portable.getItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(facade.below()).add(0, .5, 0), Direction.UP, facade.below(), false)));
                h.assertTrue(result.consumesAction() && player.getMainHandItem().isEmpty() && h.getLevel().getBlockEntity(core) instanceof SolidFuelHeaterBlockEntity, "Actual Survival facade-offset placement failed to consume the exclusive controller item");
                var restored = (SolidFuelHeaterBlockEntity) h.getLevel().getBlockEntity(core); SolidFuelHeaterGameTests.ledger(h, restored);
                h.assertTrue(restored.isFacilityReady() && restored.getHeatStored() == be.getHeatStored() && restored.getBurnTime() == be.getBurnTime()
                        && restored.getFuelSpentTU() == be.getFuelSpentTU() && restored.getLastProcessEpoch() == be.getLastProcessEpoch()
                        && restored.getInventory().getStackInSlot(0).is(Items.BUCKET) && restored.getInventory().getStackInSlot(1).getCount() == 3, "Portable re-placement reset paid state or lost/duplicated a real remainder or second fuel stack");
            } finally { player.setPos(position.x, position.y, position.z); player.setItemInHand(InteractionHand.MAIN_HAND, hand); player.setGameMode(mode); player.setYRot(yaw); }
            MainRegistry.LOGGER.info("HBM_SOLID_HEATER_PORTABLE_PASS actualLavaBucketRemainder=true queuedSecondFuelStack=true duplicateEpochNoop=true staleReparentedHandleDead=true oneExclusiveDrop=true actualSurvivalOffsetPlacement=true finiteHeatBurnAndLedgerPreserved=true"); h.succeed();
        });
    }
}
