package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.SolidFuelHeaterBlock;
import com.hbm_m.blockentity.machines.MachineAshpitBlockEntity;
import com.hbm_m.blockentity.machines.MachineCombinationOvenBlockEntity;
import com.hbm_m.blockentity.machines.MachineCokerBlockEntity;
import com.hbm_m.blockentity.machines.SolidFuelHeaterBlockEntity;
import com.hbm_m.interfaces.IMultiblockController;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.item.ModItems;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.recipe.CokerRecipes;
import com.hbm_m.recipe.SolidFuelHeaterFuel;
import com.hbm_m.recipe.SolidFuelHeaterFuel.AshKind;
import dev.architectury.event.events.common.LifecycleEvent;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;

/** Actual finite rocket fuels, source cap-held burn credit and paid consumers across two server JVMs. */
final class SolidFuelHeaterRestartFixture {
    private static final BlockPos[] SOURCES = {new BlockPos(-5520, 199, 8), new BlockPos(-5648, 199, 8)};
    private static final BlockPos MARKER = SOURCES[0].east(8);
    private static final Set<Long> ownedTickets = new HashSet<>();
    private static final IFluidHandler.FluidAction EXECUTE = IFluidHandler.FluidAction.EXECUTE, SIMULATE = IFluidHandler.FluidAction.SIMULATE;
    private static boolean initialized, ready, recovered, verified, stopRegistered, comboPaused, cokerPaused;
    private static int prepareTicks, verifyTicks;
    private static final long[] seen = {Long.MIN_VALUE, Long.MIN_VALUE};
    private static final int[] sameBurnFrames = new int[2], heldBurn = {-1, -1};
    private static long paidCombo, seenCombo = Long.MIN_VALUE, startedAt, recoveredAt, drainedAt = Long.MIN_VALUE, cokerPaidAtRecovery;
    private static BlockPos consumerPos(int i) { return SOURCES[i].above(); }
    private static SolidFuelHeaterBlockEntity source(ServerLevel level, int i) {
        if (!(level.getBlockEntity(SOURCES[i]) instanceof SolidFuelHeaterBlockEntity be) || !be.isFacilityReady()) throw new AssertionError("Full nine-cell solid source missing profile=" + i); return be;
    }
    private static MachineAshpitBlockEntity ash(ServerLevel level, int i) {
        if (!(level.getBlockEntity(SOURCES[i].below()) instanceof MachineAshpitBlockEntity be) || !be.isFacilityReady()) throw new AssertionError("Actual below-source fuel ash drawer missing profile=" + i); return be;
    }
    private static MachineCombinationOvenBlockEntity combo(ServerLevel level) {
        if (!(level.getBlockEntity(consumerPos(0)) instanceof MachineCombinationOvenBlockEntity be) || !be.isFacilityReady()) throw new AssertionError("Full above-source Combination missing"); return be;
    }
    private static MachineCokerBlockEntity coker(ServerLevel level) {
        if (!(level.getBlockEntity(consumerPos(1)) instanceof MachineCokerBlockEntity be) || !be.isFacilityReady()) throw new AssertionError("Full above-source Coker missing"); return be;
    }
    private static CompoundTag marker(ServerLevel level) { var be = level.getBlockEntity(MARKER); if (be == null) throw new AssertionError("Solid heater checkpoint marker missing"); return be.getPersistentData(); }
    private static Set<BlockPos> footprint(IMultiblockController block, BlockPos core) {
        var result = new HashSet<BlockPos>(); result.add(core);
        for (var local : block.getStructureHelper().getStructureMap().keySet()) result.add(block.getStructureHelper().getRotatedPos(core, local, Direction.NORTH)); return result;
    }
    private static void hold(ServerLevel level) {
        var required = new HashSet<Long>(); required.add(new ChunkPos(MARKER).toLong());
        for (int i = 0; i < 2; i++) {
            var heater = (IMultiblockController) (i == 0 ? ModBlocks.FIREBOX.get() : ModBlocks.HEATING_OVEN.get());
            for (var at : footprint(heater, SOURCES[i])) required.add(new ChunkPos(at).toLong());
            for (var at : footprint((IMultiblockController) ModBlocks.ASHPIT.get(), SOURCES[i].below())) required.add(new ChunkPos(at).toLong());
            for (var at : footprint((IMultiblockController) (i == 0 ? ModBlocks.COMBINATION_OVEN.get() : ModBlocks.COKER.get()), consumerPos(i))) required.add(new ChunkPos(at).toLong());
        }
        if (required.size() > 6) throw new AssertionError("Solid source QA exceeded six exact footprint chunks");
        for (long id : required) { var chunk = new ChunkPos(id); if (!level.getForcedChunks().contains(id)) { level.setChunkForced(chunk.x, chunk.z, true); ownedTickets.add(id); } level.getChunkAt(new BlockPos(chunk.x << 4, 199, chunk.z << 4)); }
        if (!stopRegistered) { stopRegistered = true; LifecycleEvent.SERVER_STOPPING.register(server -> { if (server == level.getServer()) release(level); }); }
    }
    private static void release(ServerLevel level) {
        for (long id : ownedTickets) { var chunk = new ChunkPos(id); level.setChunkForced(chunk.x, chunk.z, false); }
        if (!ownedTickets.isEmpty()) MainRegistry.LOGGER.info("HBM_SOLID_HEATER_QA_TICKETS_RELEASED owned={} priorForcedStatePreserved=true", ownedTickets.size()); ownedTickets.clear();
    }
    private static CokerRecipes.Entry row() {
        var row = CokerRecipes.resolve(ModFluids.DIESEL.getSource());
        if (row == null || row.inputAmount() * 2 > 16000 || row.byproductAmount() * 2 > 8000 || !row.output().is(ModItems.PETROLEUM_COKE.get()) || row.output().getCount() != 1 || row.byproduct() != ModFluids.NAPHTHA_COKER.getSource()) throw new AssertionError("Source two-batch diesel Coker bill unavailable"); return row;
    }
    private static net.minecraft.world.level.block.entity.BlockEntity cokerPort(ServerLevel level) { return level.getBlockEntity(coker(level).getConnections().get(0).position()); }
    private static IFluidHandler cokerFluids(ServerLevel level) { return cokerPort(level).getCapability(ForgeCapabilities.FLUID_HANDLER, coker(level).getConnections().get(0).side()).orElseThrow(AssertionError::new); }
    private static void sample(ServerLevel level) { var be = combo(level); if (be.getLastProcessEpoch() > seenCombo) { seenCombo = be.getLastProcessEpoch(); paidCombo += be.getLastHeatConsumed(); } }
    private static void invoices(ServerLevel level) {
        sample(level);
        for (int i = 0; i < 2; i++) {
            var be = source(level, i); var fuel = SolidFuelHeaterFuel.resolve(new ItemStack(ModItems.ROCKET_FUEL.get()), i == 1);
            if (fuel == null || be.getConsumedFuelItems() != 1 || be.getFuelPotentialTU() != fuel.potentialTU() || be.getBurnHeat() != fuel.heatPerTick()
                    || be.getMaxBurnTime() != fuel.burnTicks() || be.getBurnTime() <= 0 || be.getFuelPotentialTU() != be.getFuelSpentTU() + (long) be.getBurnTime() * be.getBurnHeat()
                    || be.getFuelSpentTU() != be.getGeneratedTU() + be.getWastedTU() || be.getGeneratedTU() != be.getHeatStored() + be.getLostTU() + be.getExportedTU()
                    || be.getPulledTU() != 0 || be.getPullLossTU() != 0 || !be.getInventory().getStackInSlot(0).isEmpty()
                    || !ItemStack.matches(be.getInventory().getStackInSlot(1), new ItemStack(Items.COAL, 2)) || be.getCapability(ForgeCapabilities.ENERGY).isPresent()
                    || be.getGeneratedSmoke() != be.getExtractedSmoke() + be.getVentedSmoke() + be.getSmokeTank().getFill()) throw new AssertionError("Finite source fuel/TU/smoke/queued-stock invoice changed profile=" + i);
            if (be.getDeliveredAsh(AshKind.MISC) != 9600 || be.getVentedAsh(AshKind.MISC) != 0 || ash(level, i).getFuelAshReceived(AshKind.MISC) != 9600
                    || ash(level, i).getFuelAshRemainder(AshKind.MISC) + ash(level, i).getFuelAshItems(AshKind.MISC) * 2000 != 9600) throw new AssertionError("Actual unshortened rocket ash credit lost or duplicated");
        }
        long loss = source(level, 0).getExportedTU() - combo(level).getHeat() - paidCombo;
        if (loss < 0 || loss > (Math.max(0, level.getGameTime() - startedAt) + 2) * 100) throw new AssertionError("Actual Combination source heat escaped bounded loss/work accounting");
        int remaining = coker(level).getAllTanks()[0].getFill(), initial = row().inputAmount() * 2;
        if (remaining < 0 || remaining > initial || (initial - remaining) % row().inputAmount() != 0) throw new AssertionError("Coker source feed escaped exact batches");
        int completed = (initial - remaining) / row().inputAmount(); var coker = coker(level);
        if (coker.getPulledHeat() != source(level, 1).getExportedTU() || coker.getPulledHeat() != coker.getHeat() + coker.getConsumedHeat() + coker.getLostHeat()
                || coker.getConsumedHeat() != completed * 20000L + coker.getProgress()) throw new AssertionError("Actual Coker lost exact work or retained final-tick source credit");
    }
    static boolean prepareUntilReady(ServerLevel level) {
        try {
            if (ready) return true; if (++prepareTicks > 700) throw new AssertionError("Actual sources did not reach finite partial-work/full-cap hold checkpoint");
            if (!initialized) {
                hold(level); initialized = true; startedAt = level.getGameTime(); level.setBlock(MARKER, Blocks.BARREL.defaultBlockState(), 3);
                for (int i = 0; i < 2; i++) {
                    var sourceBlock = (SolidFuelHeaterBlock) (i == 0 ? ModBlocks.FIREBOX.get() : ModBlocks.HEATING_OVEN.get());
                    level.removeBlock(consumerPos(i), false); level.removeBlock(SOURCES[i], false); level.removeBlock(SOURCES[i].below(), false);
                    for (var at : footprint((IMultiblockController) (i == 0 ? ModBlocks.COMBINATION_OVEN.get() : ModBlocks.COKER.get()), consumerPos(i))) level.setBlock(at, Blocks.AIR.defaultBlockState(), 3);
                    for (var at : footprint(sourceBlock, SOURCES[i])) level.setBlock(at, Blocks.AIR.defaultBlockState(), 3);
                    for (var at : footprint((IMultiblockController) ModBlocks.ASHPIT.get(), SOURCES[i].below())) level.setBlock(at, Blocks.AIR.defaultBlockState(), 3);
                    level.setBlock(SOURCES[i].below(), ModBlocks.ASHPIT.get().defaultBlockState(), 3); level.setBlock(SOURCES[i], sourceBlock.defaultBlockState().setValue(SolidFuelHeaterBlock.FACING, Direction.NORTH), 3);
                    level.setBlock(consumerPos(i), (i == 0 ? ModBlocks.COMBINATION_OVEN.get() : ModBlocks.COKER.get()).defaultBlockState(), 3);
                    var items = source(level, i).getCapability(ForgeCapabilities.ITEM_HANDLER).orElseThrow(AssertionError::new);
                    if (!items.insertItem(1, new ItemStack(Items.COAL, 2), false).isEmpty() || !items.insertItem(0, new ItemStack(ModItems.ROCKET_FUEL.get()), false).isEmpty()) throw new AssertionError("Actual source fuel ports refused finite rocket/queued coal");
                }
                if (!combo(level).getCapability(ForgeCapabilities.ITEM_HANDLER).orElseThrow(AssertionError::new).insertItem(0, new ItemStack(ModItems.CRUDE_TAR.get()), false).isEmpty()
                        || !coker(level).setSelectedFluid(row().input()) || cokerFluids(level).fill(new FluidStack(row().input(), row().inputAmount() * 2), EXECUTE) != row().inputAmount() * 2) throw new AssertionError("Actual above-source consumers refused finite tar/diesel inputs");
                return false;
            }
            sample(level);
            if (!comboPaused && combo(level).getProgress() >= 5000) { if (paidCombo >= 20000 || !combo(level).getInventory().getStackInSlot(1).isEmpty()) throw new AssertionError("Combination skipped a real partial checkpoint"); combo(level).getInventory().setStackInSlot(1, new ItemStack(Items.DIRT, 64)); comboPaused = true; }
            if (!cokerPaused && coker(level).getProgress() >= 5000) { if (coker(level).getProgress() >= 20000 || !coker(level).setRecoveryPaused(true)) throw new AssertionError("Coker skipped partial source work"); cokerPaused = true; }
            // Forced chunk loading does not fabricate a ticking BE. Give cold
            // tickers natural epochs, while independently pausing the other
            // consumer if it has already earned its real partial checkpoint.
            boolean bothIgnited = true;
            for (int i = 0; i < 2; i++) {
                var be = source(level, i);
                if (be.getConsumedFuelItems() == 0) {
                    bothIgnited = false;
                    if (!ItemStack.matches(be.getInventory().getStackInSlot(0), new ItemStack(ModItems.ROCKET_FUEL.get()))
                            || !ItemStack.matches(be.getInventory().getStackInSlot(1), new ItemStack(Items.COAL, 2))
                            || be.getHeatStored() != 0 || be.getBurnTime() != 0 || be.getMaxBurnTime() != 0 || be.getBurnHeat() != 0
                            || be.getFuelPotentialTU() != 0 || be.getFuelSpentTU() != 0 || be.getGeneratedTU() != 0 || be.getWastedTU() != 0
                            || be.getLostTU() != 0 || be.getExportedTU() != 0 || be.getPulledTU() != 0 || be.getPullLossTU() != 0
                            || be.getGeneratedSmoke() != 0 || be.getExtractedSmoke() != 0 || be.getVentedSmoke() != 0 || !be.getSmokeTank().isEmpty()
                            || !be.isProcessingStateValid()) throw new AssertionError("Cold source changed untouched finite fuel/TU/smoke state before actual ignition");
                    for (var kind : AshKind.values()) if (be.getGeneratedAsh(kind) != 0 || be.getDeliveredAsh(kind) != 0 || be.getVentedAsh(kind) != 0
                            || ash(level, i).getFuelAshReceived(kind) != 0 || ash(level, i).getFuelAshItems(kind) != 0) throw new AssertionError("Cold source invented ash credit before fuel ignition");
                } else if (be.getConsumedFuelItems() != 1) throw new AssertionError("Source consumed queued fuel before its bounded partial checkpoint");
            }
            if (!bothIgnited) return false;
            invoices(level);
            if (comboPaused && cokerPaused) for (int i = 0; i < 2; i++) {
                var be = source(level, i); long epoch = be.getLastProcessEpoch();
                if (epoch != seen[i]) { seen[i] = epoch; sameBurnFrames[i] = be.getHeatStored() == be.getHeatCap() && be.getBurnTime() == heldBurn[i] ? sameBurnFrames[i] + 1 : 0; heldBurn[i] = be.getBurnTime(); }
            }
            ready = sameBurnFrames[0] >= 3 && sameBurnFrames[1] >= 3; return ready;
        } catch (RuntimeException | Error failure) { release(level); throw failure; }
    }
    static void freezeCheckpoint(ServerLevel level) {
        if (!ready) throw new AssertionError("Solid source checkpoint not ready"); invoices(level); var tag = marker(level);
        tag.putInt("version", 1); tag.putBoolean("explicitNonEarnedDirtBlockerAndQueuedCoal", true); tag.putLong("startedAt", startedAt); tag.putLong("paidCombo", paidCombo);
        for (int i = 0; i < 2; i++) { if (source(level, i).getHeatStored() != source(level, i).getHeatCap() || !source(level, i).isOn()) throw new AssertionError("Source lost full-cap held burn before freeze"); tag.put("source" + i, source(level, i).saveWithoutMetadata()); tag.put("ash" + i, ash(level, i).saveWithoutMetadata()); source(level, i).setChanged(); ash(level, i).setChanged(); }
        tag.put("combo", combo(level).saveWithoutMetadata()); tag.put("coker", coker(level).saveWithoutMetadata()); combo(level).setChanged(); coker(level).setChanged(); level.getBlockEntity(MARKER).setChanged();
    }
    static void recover(ServerLevel level) {
        try {
            hold(level); var tag = marker(level); if (tag.getInt("version") != 1 || !tag.getBoolean("explicitNonEarnedDirtBlockerAndQueuedCoal")) throw new AssertionError("Saved finite solid-source invoice missing");
            startedAt = tag.getLong("startedAt"); paidCombo = tag.getLong("paidCombo"); seenCombo = combo(level).getLastProcessEpoch();
            for (int i = 0; i < 2; i++) {
                var be = source(level, i); if (!tag.getCompound("source" + i).equals(be.saveWithoutMetadata()) || !tag.getCompound("ash" + i).equals(ash(level, i).saveWithoutMetadata())) throw new AssertionError("Two-JVM reload changed exact fuel/heat/cap hold/epoch/smoke/ash/queued stock profile=" + i);
                var before = be.saveWithoutMetadata(); SolidFuelHeaterBlockEntity.tick(level, SOURCES[i], be.getBlockState(), be); if (!before.equals(be.saveWithoutMetadata())) throw new AssertionError("Saved source epoch replayed fuel, heat, smoke or ash");
            }
            if (!tag.getCompound("combo").equals(combo(level).saveWithoutMetadata()) || !tag.getCompound("coker").equals(coker(level).saveWithoutMetadata())
                    || paidCombo < 5000 || paidCombo >= 20000 || combo(level).getProgress() != paidCombo || !combo(level).getInventory().getStackInSlot(1).is(Items.DIRT)
                    || !coker(level).isRecoveryPaused() || coker(level).getProgress() < 5000 || coker(level).getProgress() >= 20000) throw new AssertionError("Two-JVM reload changed exact partial paid consumer material/work/fingerprint/epoch");
            invoices(level); combo(level).getInventory().setStackInSlot(1, ItemStack.EMPTY); coker(level).setRecoveryPaused(false);
            cokerPaidAtRecovery = coker(level).getConsumedHeat(); recoveredAt = level.getGameTime(); recovered = true;
        } catch (RuntimeException | Error failure) { release(level); throw failure; }
    }
    static boolean verifyUntilReady(ServerLevel level) {
        if (verified) return true; if (!recovered) return false;
        try {
            if (++verifyTicks > 400) throw new AssertionError("Recovered finite solid-source consumers did not complete"); invoices(level);
            if (drainedAt == Long.MIN_VALUE) {
                if (!combo(level).getInventory().getStackInSlot(0).isEmpty() || !coker(level).getAllTanks()[0].isEmpty()) return false;
                if (paidCombo != 20000 || !combo(level).getInventory().getStackInSlot(1).is(ModItems.PETROLEUM_COKE.get()) || combo(level).getInventory().getStackInSlot(1).getCount() != 1
                        || !coker(level).getInventory().getStackInSlot(1).is(ModItems.PETROLEUM_COKE.get()) || coker(level).getInventory().getStackInSlot(1).getCount() != 2 || coker(level).getAllTanks()[1].getFill() != row().byproductAmount() * 2 || coker(level).getAllTanks()[1].getStoredFluid() != row().byproduct()
                        || coker(level).getConsumedHeat() <= cokerPaidAtRecovery) throw new AssertionError("Real resumed heat did not pay exact material/work invoices");
                var item = combo(level).getCapability(ForgeCapabilities.ITEM_HANDLER).orElseThrow(AssertionError::new); var before = combo(level).saveWithoutMetadata();
                if (item.extractItem(1, 1, true).getCount() != 1 || !before.equals(combo(level).saveWithoutMetadata()) || item.extractItem(1, 1, false).getCount() != 1) throw new AssertionError("Actual Combination earned-item recovery/simulation failed");
                var fluids = cokerFluids(level); var items = cokerPort(level).getCapability(ForgeCapabilities.ITEM_HANDLER, coker(level).getConnections().get(0).side()).orElseThrow(AssertionError::new); var expected = new FluidStack(row().byproduct(), row().byproductAmount() * 2); before = coker(level).saveWithoutMetadata();
                if (items.extractItem(0, 2, true).getCount() != 2 || fluids.drain(expected, SIMULATE).getAmount() != expected.getAmount() || !before.equals(coker(level).saveWithoutMetadata()) || items.extractItem(0, 2, false).getCount() != 2 || fluids.drain(expected, EXECUTE).getAmount() != expected.getAmount()) throw new AssertionError("Actual paired Coker output recovery failed");
                drainedAt = level.getGameTime(); return false;
            }
            if (paidCombo != 20000 || !combo(level).getInventory().getStackInSlot(0).isEmpty() || !combo(level).getInventory().getStackInSlot(1).isEmpty() || !combo(level).getTank().isEmpty()
                    || !coker(level).getAllTanks()[0].isEmpty() || !coker(level).getAllTanks()[1].isEmpty() || !coker(level).getInventory().getStackInSlot(1).isEmpty()) throw new AssertionError("Post-completion solid sources replayed consumer materials");
            if (level.getGameTime() - drainedAt < 10) return false;
            for (int i = 0; i < 2; i++) if (source(level, i).getLastProcessEpoch() <= recoveredAt || source(level, i).getConsumedFuelItems() != 1) throw new AssertionError("Fresh natural epochs did not preserve the finite source-fuel invoice");
            verified = true; MainRegistry.LOGGER.info("HBM_SOLID_HEATER_RESTART_PASS twoJvms=true sourceNineCellBodies=true oneFiniteRocketEach=true sourceIgnitionAndClippedHeatAndCapHeldCredit=true exactSavedFuelHeatSmokeAshEpochAndQueuedCoal=true actualBelowAshpits=true actual18CellCombinationAnd307CellCoker=true partialPaidWork=true actualItemAndPairedFluidRecovery=true tenFreshPostCompletionEpochsWithoutMaterialReplay=true continuingBurnNotClaimedIdle=true noHeatOrTimeOrProgressInjection=true qaOwnedTicketsReleased=true"); release(level); return true;
        } catch (RuntimeException | Error failure) { release(level); throw failure; }
    }
    static boolean isVerified() { return verified; }
}
