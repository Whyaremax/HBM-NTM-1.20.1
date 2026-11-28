package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.rbmk.RBMKColumnBlock;
import com.hbm_m.blockentity.machines.rbmk.RBMKControlAutoBlockEntity;
import com.hbm_m.blockentity.machines.rbmk.RBMKControlAutoBlockEntity.RBMKFunction;
import com.hbm_m.main.MainRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;

/** Actual disk persistence for both active automation and a latched shutdown. */
final class RBMKAutoRestartFixture {
    private static final BlockPos POS = new BlockPos(-384, 200, 0);

    private static RBMKControlAutoBlockEntity place(ServerLevel level, BlockPos pos) {
        level.getChunkAt(pos);
        var block = (RBMKColumnBlock) ModBlocks.RBMK_CONTROL_AUTO.get();
        level.setBlockAndUpdate(pos, block.defaultBlockState());
        block.setPlacedBy(level, pos, block.defaultBlockState(), null, new ItemStack(block));
        return (RBMKControlAutoBlockEntity) level.getBlockEntity(pos);
    }

    static void prepare(ServerLevel level) {
        var active = place(level, POS);
        active.configure(RBMKFunction.QUAD_UP, 60, 5, 100, 1250);
        active.heat = 150; active.level = 0.2; active.targetLevel = 0.55; active.setChanged();
        var stopped = place(level, POS.east(4));
        stopped.configure(RBMKFunction.QUAD_DOWN, 80, 0, 125, 1300);
        stopped.scram();
    }

    static void recover(ServerLevel level) {
        level.getChunkAt(POS);
        if (!(level.getBlockEntity(POS) instanceof RBMKControlAutoBlockEntity active)
                || !active.isAutomaticEnabled() || active.function != RBMKFunction.QUAD_UP
                || active.levelLower != 60 || active.levelUpper != 5 || active.heatLower != 100 || active.heatUpper != 1250
                || active.heat != 150 || active.level != 0.2 || active.targetLevel != 0.55)
            throw new AssertionError("Active automatic RBMK settings/rod state were lost across server restart");
        var stopped = (RBMKControlAutoBlockEntity) level.getBlockEntity(POS.east(4));
        if (stopped == null || stopped.isAutomaticEnabled() || stopped.level != 0 || stopped.targetLevel != 0
                || stopped.function != RBMKFunction.QUAD_DOWN || stopped.levelLower != 80)
            throw new AssertionError("SCRAM latch or configured curve was lost across server restart");
        RBMKControlAutoBlockEntity.tick(level, POS, active.getBlockState(), active);
        RBMKControlAutoBlockEntity.tick(level, stopped.getBlockPos(), stopped.getBlockState(), stopped);
        if (active.level <= 0.2 || Math.abs(active.targetLevel - active.targetForHeat(active.heat)) > 1.0e-9
                || stopped.level != 0 || stopped.targetLevel != 0 || stopped.isAutomaticEnabled())
            throw new AssertionError("Automatic adjustment did not resume, or a shut-down rod reopened after restart");
        MainRegistry.LOGGER.info("HBM_RBMK_AUTO_RESTART_PASS settings=true active=true scramLatch=true resumed=true");
    }
}
