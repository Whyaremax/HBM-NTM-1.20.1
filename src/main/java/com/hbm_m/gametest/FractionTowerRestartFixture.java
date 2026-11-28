package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.MachineFractionTowerBlockEntity;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.main.MainRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.capabilities.ForgeCapabilities;

/** Two real tower segments retain feed, half-finished passive phase and downward coproduct flow on disk. */
final class FractionTowerRestartFixture {
    private static final BlockPos BASE = new BlockPos(-656, 200, 8), TOP = BASE.above(3);
    static void prepare(ServerLevel level) {
        level.getChunkAt(BASE);
        for (var pos : java.util.List.of(BASE, TOP)) {
            level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
            level.setBlockAndUpdate(pos, ModBlocks.FRACTION_TOWER.get().defaultBlockState());
        }
        var base = (MachineFractionTowerBlockEntity) level.getBlockEntity(BASE);
        var top = (MachineFractionTowerBlockEntity) level.getBlockEntity(TOP);
        if (!base.setSelectedFluid(ModFluids.LIGHTOIL.getSource())) throw new AssertionError("Restart tower cannot select light oil");
        top.getInputTanks()[0].fillMb(ModFluids.LIGHTOIL.getSource(), 300);
        for (int i = 0; i < 5; i++) MachineFractionTowerBlockEntity.tick(level, TOP, top.getBlockState(), top);
        if (top.getProgress() != 5 || top.getInputTanks()[0].getFill() != 300 || !top.getOutputTanks()[0].isEmpty())
            throw new AssertionError("Restart tower did not retain its half-finished ten-tick batch");
        top.setChanged(); base.setChanged();
    }
    static void recover(ServerLevel level) {
        level.getChunkAt(BASE);
        if (!(level.getBlockEntity(BASE) instanceof MachineFractionTowerBlockEntity base)
                || !(level.getBlockEntity(TOP) instanceof MachineFractionTowerBlockEntity top)
                || top.getProgress() != 5 || top.getInputTanks()[0].getFill() != 300
                || top.getSelectedFluid() != ModFluids.LIGHTOIL.getSource() || base.getSelectedFluid() != top.getSelectedFluid()
                || top.getCapability(ForgeCapabilities.ENERGY).isPresent())
            throw new AssertionError("Tower stack lost its actual fluid, phase or passive contract across disk restart");
        for (int i = 0; i < 5; i++) MachineFractionTowerBlockEntity.tick(level, TOP, top.getBlockState(), top);
        MachineFractionTowerBlockEntity.tick(level, BASE, base.getBlockState(), base);
        if (top.getInputTanks()[0].getFill() != 200 || base.getOutputTanks()[0].getFill() != 40 || base.getOutputTanks()[1].getFill() != 60
                || base.getOutputTanks()[0].getStoredFluid() != ModFluids.DIESEL.getSource()
                || base.getOutputTanks()[1].getStoredFluid() != ModFluids.KEROSENE.getSource()
                || !top.getOutputTanks()[0].isEmpty() || !top.getOutputTanks()[1].isEmpty())
            throw new AssertionError("Restarted tower duplicated a phase, lost a coproduct or failed to move fractions down");
        if (!base.setRecoveryPaused(true) || !top.isRecoveryPaused()) throw new AssertionError("Tower pause did not cover the recovered stack");
        MainRegistry.LOGGER.info("HBM_FRACTION_TOWER_RESTART_PASS segments=2 phase=5 resumed=true passive=true feedPreserved=true coproducts=40plus60 downward=true pause=true");
    }
}
