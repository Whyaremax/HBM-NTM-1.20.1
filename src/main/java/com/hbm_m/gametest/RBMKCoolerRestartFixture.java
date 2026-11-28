package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.rbmk.RBMKColumnBlock;
import com.hbm_m.blockentity.machines.rbmk.RBMKCoolerBlockEntity;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.main.MainRegistry;
import dev.architectury.event.events.common.LifecycleEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;

/** Natural paid80-epoch operation, full-output checkpoint, then two fresh paid epochs after disk reload. */
final class RBMKCoolerRestartFixture {
    private static final BlockPos POS = new BlockPos(-6200, 200, 8), MARKER = POS.north(4);
    private static final IFluidHandler.FluidAction EXECUTE = IFluidHandler.FluidAction.EXECUTE;
    private static boolean initialized, prepared, verified, hook, ownedTicket;
    private static int observedEpochs, resumedEpochs;
    private static long lastObserved = Long.MIN_VALUE;
    private static void require(boolean condition, String message) { if (!condition) throw new AssertionError(message); }
    private static void load(ServerLevel level) {
        level.getChunkAt(POS);
        long chunk = new net.minecraft.world.level.ChunkPos(POS).toLong();
        if (!level.getForcedChunks().contains(chunk)) { level.setChunkForced(POS.getX() >> 4, POS.getZ() >> 4, true); ownedTicket = true; }
        if (!hook) { hook = true; LifecycleEvent.SERVER_STOPPING.register(server -> release(server.overworld())); }
    }
    private static void release(ServerLevel level) {
        if (ownedTicket) { level.setChunkForced(POS.getX() >> 4, POS.getZ() >> 4, false); ownedTicket = false; }
    }
    private static RBMKCoolerBlockEntity cooler(ServerLevel level) {
        require(level.getBlockEntity(POS) instanceof RBMKCoolerBlockEntity, "Restart cooler column is missing");
        return (RBMKCoolerBlockEntity) level.getBlockEntity(POS);
    }
    private static IFluidHandler fluids(ServerLevel level) {
        return cooler(level).getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.DOWN).orElseThrow(AssertionError::new);
    }
    static boolean prepareUntilReady(ServerLevel level) {
        if (prepared) return true;
        if (!initialized) {
            initialized = true; load(level);
            for (int y = 0; y < 5; y++) level.setBlock(POS.above(y), Blocks.AIR.defaultBlockState(), 3);
            level.setBlock(MARKER, Blocks.BARREL.defaultBlockState(), 3);
            var block = (RBMKColumnBlock) ModBlocks.RBMK_COOLER.get();
            level.setBlock(POS, block.defaultBlockState(), 3);
            block.setPlacedBy(level, POS, block.defaultBlockState(), null, new ItemStack(block));
            require(fluids(level).fill(new FluidStack(ModFluids.PERFLUOROMETHYL_COLD.getSource(), 4000), EXECUTE) == 4000,
                    "Restart cooler did not accept finite cold coolant");
            lastObserved = cooler(level).saveWithoutMetadata().getLong("coolerEpoch");
            return false;
        }
        var be = cooler(level);
        long epoch = be.saveWithoutMetadata().getLong("coolerEpoch");
        if (epoch != lastObserved) { observedEpochs++; lastObserved = epoch; }
        require(be.coldTank.getFill() + be.hotTank.getFill() == 4000, "Restart cooler lost paid coolant");
        if (be.hotTank.getFill() < 4000) return false;
        require(observedEpochs == 80 && be.coldTank.isEmpty(), "Restart cooler did not earn exactly80 distinct world epochs");
        require(fluids(level).fill(new FluidStack(ModFluids.PERFLUOROMETHYL_COLD.getSource(), 100), EXECUTE) == 100,
                "Cannot queue real cold coolant behind full warm output");
        prepared = true; return true;
    }
    static void freezeCheckpoint(ServerLevel level) {
        var be = cooler(level);
        require(prepared && be.coldTank.getFill() == 100 && be.hotTank.getFill() == 4000, "Full-output cooler checkpoint changed");
        var barrel = (BarrelBlockEntity) level.getBlockEntity(MARKER);
        barrel.getPersistentData().put("coolerCheckpoint", be.saveWithoutMetadata()); barrel.setChanged(); be.setChanged();
        release(level);
    }
    static void recover(ServerLevel level) {
        load(level);
        var be = cooler(level);
        var barrel = (BarrelBlockEntity) level.getBlockEntity(MARKER);
        CompoundTag expected = barrel.getPersistentData().getCompound("coolerCheckpoint");
        require(!expected.isEmpty() && expected.equals(be.saveWithoutMetadata()) && !be.isStateQuarantined(),
                "Cooler paid fluid, heat or epoch changed across two JVMs");
        require(be.coldTank.getFill() == 100 && be.hotTank.getFill() == 4000, "Cooler disk mass mismatch");
        require(fluids(level).drain(new FluidStack(ModFluids.PERFLUOROMETHYL.getSource(), 4000), EXECUTE).getAmount() == 4000,
                "Paid warm output could not be recovered through actual port");
        lastObserved = be.saveWithoutMetadata().getLong("coolerEpoch");
    }
    static boolean verifyUntilReady(ServerLevel level) {
        if (verified) return true;
        var be = cooler(level);
        long epoch = be.saveWithoutMetadata().getLong("coolerEpoch");
        if (epoch != lastObserved) { resumedEpochs++; lastObserved = epoch; }
        require(be.coldTank.getFill() + be.hotTank.getFill() == 100, "Resumed cooler lost finite queued coolant");
        if (!be.coldTank.isEmpty()) return false;
        require(resumedEpochs == 2 && be.hotTank.getFill() == 100, "Cooler did not resume exactly two distinct paid epochs");
        require(fluids(level).drain(4000, EXECUTE).getAmount() == 100, "Resumed warm output was not extractable");
        verified = true; release(level);
        MainRegistry.LOGGER.info("HBM_RBMK_COOLER_RESTART_PASS twoJvms=true actual80PaidWorldEpochs=true exact4000Warm=true queued100Cold=true fullOutputPersisted=true exactRawCheckpointAndEpoch=true twoFreshPaidEpochs=true actualWarmRecovery4100=true qaOwnedTicketReleased=true");
        return true;
    }
    static boolean isVerified() { return verified; }
}
