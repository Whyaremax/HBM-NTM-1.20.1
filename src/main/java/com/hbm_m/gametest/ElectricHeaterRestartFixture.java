package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.HeaterElectricBlock;
import com.hbm_m.block.machines.MachineCombinationOvenBlock;
import com.hbm_m.block.machines.MachineCokerBlock;
import com.hbm_m.blockentity.machines.HeaterElectricBlockEntity;
import com.hbm_m.blockentity.machines.MachineBatteryBlockEntity;
import com.hbm_m.blockentity.machines.MachineCombinationOvenBlockEntity;
import com.hbm_m.blockentity.machines.MachineCokerBlockEntity;
import com.hbm_m.blockentity.machines.UniversalMachinePartBlockEntity;
import com.hbm_m.capability.ModCapabilities;
import com.hbm_m.interfaces.IMultiblockController;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.item.ModItems;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.recipe.CokerRecipes;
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
import net.minecraftforge.items.IItemHandler;

/** Two real native-powered thermal production lines, naturally earned and persisted across two JVMs. */
final class ElectricHeaterRestartFixture {
    private static final BlockPos[] HEATERS = {new BlockPos(-5200, 199, 8), new BlockPos(-5328, 199, 8)};
    private static final BlockPos MARKER = HEATERS[0].east(8);
    private static final int FINITE_HE = 400000;
    private static final Set<Long> ownedTickets = new HashSet<>();
    private static final IFluidHandler.FluidAction EXECUTE = IFluidHandler.FluidAction.EXECUTE, SIMULATE = IFluidHandler.FluidAction.SIMULATE;
    private static boolean initialized, ready, recovered, verified, stopRegistered, comboPaused, cokerPaused;
    private static int prepareTicks, verifyTicks;
    private static long startedAt, paidCombo, seenCombo = Long.MIN_VALUE, drainedAt = Long.MIN_VALUE, idleCokerWork;
    private static BlockPos consumerPos(int i) { return HEATERS[i].above(); }
    private static BlockPos batteryPos(int i) { return HEATERS[i].north(4); }
    private static HeaterElectricBlockEntity heater(ServerLevel level, int i) {
        if (!(level.getBlockEntity(HEATERS[i]) instanceof HeaterElectricBlockEntity be)) throw new AssertionError("Actual restart Electric Heater missing profile=" + i);
        return be;
    }
    private static MachineBatteryBlockEntity battery(ServerLevel level, int i) {
        if (!(level.getBlockEntity(batteryPos(i)) instanceof MachineBatteryBlockEntity be)) throw new AssertionError("Actual restart native battery missing profile=" + i);
        return be;
    }
    private static MachineCombinationOvenBlockEntity combo(ServerLevel level) {
        if (!(level.getBlockEntity(consumerPos(0)) instanceof MachineCombinationOvenBlockEntity be)) throw new AssertionError("Actual above-core Combination missing"); return be;
    }
    private static MachineCokerBlockEntity coker(ServerLevel level) {
        if (!(level.getBlockEntity(consumerPos(1)) instanceof MachineCokerBlockEntity be)) throw new AssertionError("Actual above-core Coker missing"); return be;
    }
    private static CompoundTag marker(ServerLevel level) {
        var be = level.getBlockEntity(MARKER); if (be == null) throw new AssertionError("Actual restart Electric Heater invoice marker missing"); return be.getPersistentData();
    }
    private static Set<BlockPos> footprint(IMultiblockController block, BlockPos core) {
        var result = new HashSet<BlockPos>(); result.add(core);
        for (var local : block.getStructureHelper().getStructureMap().keySet()) result.add(block.getStructureHelper().getRotatedPos(core, local, Direction.NORTH));
        return result;
    }
    private static void hold(ServerLevel level) {
        var required = new HashSet<Long>(); required.add(new ChunkPos(MARKER).toLong());
        for (int i = 0; i < 2; i++) {
            for (var at : footprint((IMultiblockController) ModBlocks.ELECTRIC_HEATER.get(), HEATERS[i])) required.add(new ChunkPos(at).toLong());
            for (var at : footprint((IMultiblockController) (i == 0 ? ModBlocks.COMBINATION_OVEN.get() : ModBlocks.COKER.get()), consumerPos(i))) required.add(new ChunkPos(at).toLong());
            required.add(new ChunkPos(batteryPos(i)).toLong()); required.add(new ChunkPos(HEATERS[i].north(3)).toLong());
        }
        if (required.size() > 6) throw new AssertionError("Electric Heater restart QA exceeded six exact production-footprint chunks");
        for (long id : required) {
            var chunk = new ChunkPos(id);
            if (!level.getForcedChunks().contains(id)) { level.setChunkForced(chunk.x, chunk.z, true); ownedTickets.add(id); }
            level.getChunkAt(new BlockPos(chunk.x << 4, 199, chunk.z << 4));
        }
        if (!stopRegistered) { stopRegistered = true; LifecycleEvent.SERVER_STOPPING.register(server -> { if (server == level.getServer()) release(level); }); }
    }
    private static void release(ServerLevel level) {
        for (long id : ownedTickets) { var chunk = new ChunkPos(id); level.setChunkForced(chunk.x, chunk.z, false); }
        if (!ownedTickets.isEmpty()) MainRegistry.LOGGER.info("HBM_ELECTRIC_HEATER_QA_TICKETS_RELEASED owned={} priorForcedStatePreserved=true", ownedTickets.size());
        ownedTickets.clear();
    }
    private static CokerRecipes.Entry row() {
        var row = CokerRecipes.resolve(ModFluids.DIESEL.getSource());
        if (row == null || !row.output().is(ModItems.PETROLEUM_COKE.get()) || row.output().getCount() != 1
                || row.byproduct() != ModFluids.NAPHTHA_COKER.getSource() || row.inputAmount() * 2 > 16000 || row.byproductAmount() * 2 > 8000)
            throw new AssertionError("Source diesel Coker paired-output invoice unavailable");
        return row;
    }
    private static IFluidHandler cokerFluids(ServerLevel level) {
        var connection = coker(level).getConnectionPositions().get(0);
        return level.getBlockEntity(connection.position()).getCapability(ForgeCapabilities.FLUID_HANDLER, connection.side()).orElseThrow(AssertionError::new);
    }
    private static IItemHandler cokerItems(ServerLevel level) {
        var connection = coker(level).getConnectionPositions().get(0);
        return level.getBlockEntity(connection.position()).getCapability(ForgeCapabilities.ITEM_HANDLER, connection.side()).orElseThrow(AssertionError::new);
    }
    private static void assertFacilities(ServerLevel level) {
        for (int i = 0; i < 2; i++) {
            var be = heater(level, i); var block = (HeaterElectricBlock) ModBlocks.ELECTRIC_HEATER.get();
            if (!be.isFacilityReady() || block.getOffset() != 2 || block.getStructureHelper().getStructureMap().size() != 11
                    || be.getCapability(ForgeCapabilities.ENERGY).isPresent() || !level.getBlockState(HEATERS[i].north(3)).is(ModBlocks.WIRE_COATED.get()))
                throw new AssertionError("Heater twelve-cell/physical native wire/no-core-power contract changed profile=" + i);
            for (var local : block.getStructureHelper().getStructureMap().keySet()) {
                var at = block.getStructureHelper().getRotatedPos(HEATERS[i], local, Direction.NORTH);
                if (!level.hasChunkAt(at) || !(level.getBlockEntity(at) instanceof UniversalMachinePartBlockEntity part) || !HEATERS[i].equals(part.getControllerPos())) throw new AssertionError("Heater lost an actual owned source cell");
                for (var side : Direction.values()) if (part.getCapability(ForgeCapabilities.ENERGY, side).isPresent() != (at.equals(be.getPowerConnection().position()) && side == Direction.NORTH)) throw new AssertionError("Restart exposed power outside the source facade");
            }
            var part = (UniversalMachinePartBlockEntity) level.getBlockEntity(be.getPowerConnection().position());
            var endpoint = part.getCapability(ModCapabilities.HBM_ENERGY_RECEIVER, Direction.NORTH).orElseThrow(AssertionError::new);
            if (endpoint.energyStorageIdentity() != be || part.getCapability(ModCapabilities.HBM_ENERGY_PROVIDER).isPresent()) throw new AssertionError("Native power lost canonical receiver-only ownership");
        }
        if (!combo(level).isFacilityReady() || combo(level).getConnections().size() != 33 || combo(level).getInventory().getSlots() != 4
                || ((IMultiblockController) ModBlocks.COMBINATION_OVEN.get()).getStructureHelper().getStructureMap().size() != 17
                || !coker(level).isFacilityReady() || coker(level).getConnections().size() != 8
                || ((IMultiblockController) ModBlocks.COKER.get()).getStructureHelper().getStructureMap().size() != 306
                || combo(level).getCapability(ForgeCapabilities.ENERGY).isPresent() || coker(level).getCapability(ForgeCapabilities.ENERGY).isPresent())
            throw new AssertionError("Above-core consumers lost actual18/307cell bodies/source ports or gained FE");
        if (!ItemStack.matches(combo(level).getInventory().getStackInSlot(2), new ItemStack(Items.BUCKET))
                || !ItemStack.matches(combo(level).getInventory().getStackInSlot(3), new ItemStack(Items.PAPER)))
            throw new AssertionError("Explicit non-earned Combination container baselines changed");
    }
    private static void sample(ServerLevel level) {
        var be = combo(level); long epoch = be.getLastProcessEpoch();
        if (epoch >= 0 && epoch > seenCombo) { seenCombo = epoch; paidCombo += be.getLastHeatConsumed(); }
    }
    private static void invoices(ServerLevel level) {
        sample(level); assertFacilities(level);
        for (int i = 0; i < 2; i++) {
            var be = heater(level, i);
            if (battery(level, i).getEnergyStored() + be.getPower() + be.getConsumedHE() != FINITE_HE
                    || be.getReceivedHE() != be.getPower() + be.getConsumedHE()
                    || be.getGeneratedTU() != be.getHeatStored() + be.getLostTU() + be.getExportedTU()
                    || be.getPulledTU() != 0 || be.getPullLossTU() != 0)
                throw new AssertionError("Finite native battery/HE/TU restart invoice changed profile=" + i);
        }
        long elapsed = Math.max(0, level.getGameTime() - startedAt) + 2;
        long comboLoss = heater(level, 0).getExportedTU() - combo(level).getHeat() - paidCombo;
        if (comboLoss < 0 || comboLoss > elapsed * 100) throw new AssertionError("Combination exported heater TU exceeded bounded explicit idle decay");
        var be = coker(level); int remaining = be.getAllTanks()[0].getFill();
        int initial = row().inputAmount() * 2;
        if (remaining < 0 || remaining > initial || (initial - remaining) % row().inputAmount() != 0) throw new AssertionError("Coker source feed disappeared outside exact source batches");
        int completed = (initial - remaining) / row().inputAmount();
        if (be.getPulledHeat() != heater(level, 1).getExportedTU() || be.getPulledHeat() != be.getHeat() + be.getConsumedHeat() + be.getLostHeat()
                || be.getConsumedHeat() != completed * 20000L + be.getProgress()) throw new AssertionError("Coker lost exact20k per batch or its genuine retained residual paid work");
    }
    private static void setBatteryMode(ServerLevel level, int i, int mode) {
        var be = battery(level, i); be.modeOnNoSignal = be.modeOnSignal = mode; be.setChanged();
    }
    private static void pauseSupply(ServerLevel level, int i) {
        if (!heater(level, i).setSetting(0) || heater(level, i).getPower() <= 0) throw new AssertionError("Real off control did not retain already-paid electrical storage");
        setBatteryMode(level, i, 3);
    }

    static boolean prepareUntilReady(ServerLevel level) {
        try {
            if (ready) return true;
            if (++prepareTicks > 200) throw new AssertionError("Electric Heater native lines never earned actual partial consumer work");
            if (!initialized) {
                hold(level); initialized = true; startedAt = level.getGameTime();
                level.setBlock(MARKER, Blocks.BARREL.defaultBlockState(), 3);
                for (int i = 0; i < 2; i++) {
                    level.removeBlock(consumerPos(i), false); level.removeBlock(HEATERS[i], false);
                    for (var at : footprint((IMultiblockController) (i == 0 ? ModBlocks.COMBINATION_OVEN.get() : ModBlocks.COKER.get()), consumerPos(i))) level.setBlock(at, Blocks.AIR.defaultBlockState(), 3);
                    for (var at : footprint((IMultiblockController) ModBlocks.ELECTRIC_HEATER.get(), HEATERS[i])) level.setBlock(at, Blocks.AIR.defaultBlockState(), 3);
                    level.setBlock(HEATERS[i], ModBlocks.ELECTRIC_HEATER.get().defaultBlockState().setValue(HeaterElectricBlock.FACING, Direction.NORTH), 3);
                    level.setBlock(consumerPos(i), i == 0 ? ModBlocks.COMBINATION_OVEN.get().defaultBlockState().setValue(MachineCombinationOvenBlock.FACING, Direction.NORTH)
                            : ModBlocks.COKER.get().defaultBlockState().setValue(MachineCokerBlock.FACING, Direction.NORTH), 3);
                    level.setBlock(batteryPos(i), ModBlocks.MACHINE_BATTERY.get().defaultBlockState(), 3);
                    setBatteryMode(level, i, 1);
                    if (battery(level, i).getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new).receiveEnergy(FINITE_HE, false) != FINITE_HE
                            || !heater(level, i).setSetting(10)) throw new AssertionError("Actual source battery refused finite400kHE or source setting10");
                    setBatteryMode(level, i, 2);
                    level.setBlock(HEATERS[i].north(3), ModBlocks.WIRE_COATED.get().defaultBlockState(), 3);
                }
                var oven = combo(level);
                if (!oven.getCapability(ForgeCapabilities.ITEM_HANDLER).orElseThrow(AssertionError::new).insertItem(0, new ItemStack(ModItems.CRUDE_TAR.get()), false).isEmpty()) throw new AssertionError("Actual Combination source input rejected finite crude tar");
                // Fixture baselines, never asserted as earned products.
                oven.getInventory().setStackInSlot(2, new ItemStack(Items.BUCKET)); oven.getInventory().setStackInSlot(3, new ItemStack(Items.PAPER));
                if (!coker(level).setSelectedFluid(row().input()) || cokerFluids(level).fill(new FluidStack(row().input(), row().inputAmount() * 2), EXECUTE) != row().inputAmount() * 2) throw new AssertionError("Actual Coker source port rejected its finite two-batch diesel bill");
                assertFacilities(level); return false;
            }
            sample(level);
            if (!comboPaused && combo(level).getProgress() >= 5000) {
                if (paidCombo != combo(level).getProgress() || paidCombo >= 20000 || !combo(level).getInventory().getStackInSlot(1).isEmpty()) throw new AssertionError("Combination checkpoint skipped partial paid work");
                combo(level).getInventory().setStackInSlot(1, new ItemStack(Items.DIRT, 64)); pauseSupply(level, 0); comboPaused = true;
            }
            if (!cokerPaused && coker(level).getProgress() >= 5000) {
                if (coker(level).getProgress() >= 20000 || !coker(level).getInventory().getStackInSlot(1).isEmpty() || !coker(level).setRecoveryPaused(true)) throw new AssertionError("Coker checkpoint skipped genuine partial paid work");
                pauseSupply(level, 1); cokerPaused = true;
            }
            invoices(level); ready = comboPaused && cokerPaused; return ready;
        } catch (RuntimeException | Error failure) { release(level); throw failure; }
    }
    static void freezeCheckpoint(ServerLevel level) {
        if (!ready) throw new AssertionError("Electric Heater checkpoint not ready");
        invoices(level); var tag = marker(level);
        tag.putInt("version", 1); tag.putInt("finiteHEPerProfile", FINITE_HE); tag.putBoolean("explicitNonEarnedDirtAndContainerBaselines", true);
        tag.putLong("startedAt", startedAt); tag.putLong("paidCombo", paidCombo);
        for (int i = 0; i < 2; i++) {
            var be = heater(level, i);
            if (be.getSetting() != 0 || be.getPower() <= 0 || be.getHeatStored() <= 0 || be.getConsumedHE() <= 0 || battery(level, i).getCurrentMode() != 3) throw new AssertionError("Real off/disabled checkpoint lost retained paid HE/TU/control state");
            tag.put("heater" + i, be.saveWithoutMetadata()); tag.put("battery" + i, battery(level, i).saveWithoutMetadata()); be.setChanged(); battery(level, i).setChanged();
        }
        if (!combo(level).getInventory().getStackInSlot(1).is(Items.DIRT) || combo(level).getInventory().getStackInSlot(1).getCount() != 64
                || !combo(level).getInventory().getStackInSlot(0).is(ModItems.CRUDE_TAR.get()) || !coker(level).isRecoveryPaused()
                || coker(level).getAllTanks()[0].getFill() != row().inputAmount() * 2 || !coker(level).getAllTanks()[1].isEmpty()) throw new AssertionError("Partial checkpoint lost explicit backpressure or finite source feed");
        tag.put("combo", combo(level).saveWithoutMetadata()); tag.put("coker", coker(level).saveWithoutMetadata());
        combo(level).setChanged(); coker(level).setChanged(); level.getBlockEntity(MARKER).setChanged();
    }
    static void recover(ServerLevel level) {
        try {
            hold(level); var tag = marker(level);
            if (tag.getInt("version") != 1 || tag.getInt("finiteHEPerProfile") != FINITE_HE || !tag.getBoolean("explicitNonEarnedDirtAndContainerBaselines")) throw new AssertionError("Persisted Electric Heater restart invoice/baseline version missing");
            startedAt = tag.getLong("startedAt"); paidCombo = tag.getLong("paidCombo"); seenCombo = combo(level).getLastProcessEpoch();
            assertFacilities(level);
            for (int i = 0; i < 2; i++) if (!tag.getCompound("heater" + i).equals(heater(level, i).saveWithoutMetadata()) || !tag.getCompound("battery" + i).equals(battery(level, i).saveWithoutMetadata())) throw new AssertionError("Actual two-JVM reload changed exact heater power/heat/setting/epoch/ledger or finite source battery profile=" + i);
            if (!tag.getCompound("combo").equals(combo(level).saveWithoutMetadata()) || !tag.getCompound("coker").equals(coker(level).saveWithoutMetadata())
                    || paidCombo < 5000 || paidCombo >= 20000 || combo(level).getProgress() != paidCombo
                    || !coker(level).isRecoveryPaused() || coker(level).getProgress() < 5000 || coker(level).getProgress() >= 20000) throw new AssertionError("Actual two-JVM consumers lost their exact partial paid work/fingerprint/epoch/materials");
            invoices(level);
            // At the saved world epoch, callbacks must be pure no-ops before any real controls are changed.
            for (int i = 0; i < 2; i++) {
                var before = heater(level, i).saveWithoutMetadata(); HeaterElectricBlockEntity.tick(level, HEATERS[i], heater(level, i).getBlockState(), heater(level, i));
                if (!before.equals(heater(level, i).saveWithoutMetadata())) throw new AssertionError("Disk-restored heater replayed its saved loss/draw/HE epoch");
            }
            combo(level).getInventory().setStackInSlot(1, ItemStack.EMPTY);
            if (!coker(level).setRecoveryPaused(false)) throw new AssertionError("Recovered real Coker cannot resume");
            for (int i = 0; i < 2; i++) { if (!heater(level, i).setSetting(10)) throw new AssertionError("Recovered real heater cannot resume source setting10"); setBatteryMode(level, i, 2); }
            recovered = true;
        } catch (RuntimeException | Error failure) { release(level); throw failure; }
    }
    static boolean verifyUntilReady(ServerLevel level) {
        if (verified) return true; if (!recovered) return false;
        try {
            if (++verifyTicks > 400) throw new AssertionError("Recovered native Electric Heater production lines did not complete finite invoices");
            invoices(level);
            if (drainedAt == Long.MIN_VALUE) {
                if (!combo(level).getInventory().getStackInSlot(0).isEmpty() || !coker(level).getAllTanks()[0].isEmpty()) return false;
                for (int i = 0; i < 2; i++) if (battery(level, i).getEnergyStored() != 0 || heater(level, i).getPower() >= heater(level, i).getConsumption()) return false;
                if (paidCombo != 20000 || combo(level).getProgress() != 0 || !combo(level).getInventory().getStackInSlot(1).is(ModItems.PETROLEUM_COKE.get())
                        || combo(level).getInventory().getStackInSlot(1).getCount() != 1 || !combo(level).getTank().isEmpty()
                        || !coker(level).getInventory().getStackInSlot(1).is(ModItems.PETROLEUM_COKE.get()) || coker(level).getInventory().getStackInSlot(1).getCount() != 2
                        || coker(level).getAllTanks()[1].getStoredFluid() != row().byproduct() || coker(level).getAllTanks()[1].getFill() != row().byproductAmount() * 2)
                    throw new AssertionError("Finite native powered lines lost exact source coke/coproduced naphtha outputs");
                for (int i = 0; i < 2; i++) {
                    long paidEpochs = FINITE_HE / heater(level, i).getConsumption();
                    if (heater(level, i).getConsumedHE() != paidEpochs * heater(level, i).getConsumption() || heater(level, i).getPower() != FINITE_HE % heater(level, i).getConsumption()
                            || heater(level, i).getGeneratedTU() != paidEpochs * 1000) throw new AssertionError("Finite400kHE bill lost source setting10 generation or unspendable retained HE remainder");
                }
                var comboItems = combo(level).getCapability(ForgeCapabilities.ITEM_HANDLER).orElseThrow(AssertionError::new); var beforeCombo = combo(level).saveWithoutMetadata();
                if (comboItems.extractItem(1, 1, true).getCount() != 1 || !beforeCombo.equals(combo(level).saveWithoutMetadata()) || comboItems.extractItem(1, 1, false).getCount() != 1) throw new AssertionError("Actual Combination output recovery/simulation lost earned coke");
                var fluids = cokerFluids(level); var items = cokerItems(level); var expected = new FluidStack(row().byproduct(), row().byproductAmount() * 2); var beforeCoker = coker(level).saveWithoutMetadata();
                if (items.getSlots() != 1 || items.extractItem(0, 2, true).getCount() != 2 || fluids.drain(expected, SIMULATE).getAmount() != expected.getAmount()
                        || !beforeCoker.equals(coker(level).saveWithoutMetadata()) || items.extractItem(0, 2, false).getCount() != 2 || fluids.drain(expected, EXECUTE).getAmount() != expected.getAmount()) throw new AssertionError("Actual source Coker output-only ports failed paired item/fluid recovery");
                idleCokerWork = coker(level).getConsumedHeat(); drainedAt = level.getGameTime(); return false;
            }
            if (!combo(level).getInventory().getStackInSlot(0).isEmpty() || !combo(level).getInventory().getStackInSlot(1).isEmpty() || !combo(level).getTank().isEmpty()
                    || !coker(level).getAllTanks()[0].isEmpty() || !coker(level).getAllTanks()[1].isEmpty() || !coker(level).getInventory().getStackInSlot(1).isEmpty()
                    || paidCombo != 20000 || coker(level).getConsumedHeat() != idleCokerWork) throw new AssertionError("Idle native-powered line replayed a completed material/thermal invoice");
            for (int i = 0; i < 2; i++) if (heater(level, i).isActive() || battery(level, i).getEnergyStored() != 0) throw new AssertionError("Exhausted finite electrical source resumed without payment");
            if (level.getGameTime() - drainedAt < 10) return false;
            verified = true;
            MainRegistry.LOGGER.info("HBM_ELECTRIC_HEATER_RESTART_PASS twoJvms=true twoSourceTwelveCellHeaters=true actualNativeBatteryAndWire=true finite400kHEEach=true sourceSettingTenToOffToTen=true retainedPositiveCheckpointHEAndTU=true exactPersistedEpochsAndLedgers=true actual18CellCombinationAnd307CellCoker=true partialEarnedWork=true noHeatTimeOrProgressInjection=true sourceTwentyKPerBatchWithRetainedCokerResidual=true exactThreePetroleumCokeAndPairedNaphtha=true actualPortRecovery=true finiteRemainder3183HEEach=true noReplayTenFreshEpochs=true qaOwnedTicketsReleased=true");
            release(level); return true;
        } catch (RuntimeException | Error failure) { release(level); throw failure; }
    }
    static boolean isVerified() { return verified; }
}
