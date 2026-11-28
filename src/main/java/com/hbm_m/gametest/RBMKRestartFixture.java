package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.rbmk.RBMKColumnBlock;
import com.hbm_m.blockentity.machines.rbmk.*;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.rbmk.RBMKRodItem;
import com.hbm_m.main.MainRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

/** Additional fixture in the opt-in, disposable two-JVM restart smoke world. */
final class RBMKRestartFixture {
    private static final BlockPos ORIGIN = new BlockPos(-256, 200, 0);
    static void prepare(ServerLevel level) {
        level.getChunkAt(ORIGIN);
        Block[] blocks = {ModBlocks.RBMK_ROD_MOD.get(), ModBlocks.RBMK_CONTROL.get(), ModBlocks.RBMK_BOILER.get()};
        for (int i = 0; i < blocks.length; i++) {
            BlockPos pos = ORIGIN.east(i);
            var block = (RBMKColumnBlock) blocks[i];
            level.setBlockAndUpdate(pos, block.defaultBlockState());
            block.setPlacedBy(level, pos, block.defaultBlockState(), null, new ItemStack(block));
        }
        var rod = (RBMKRodBlockEntity) level.getBlockEntity(ORIGIN);
        rod.load(new ItemStack(ModItems.RBMK_FUEL_LEU235.get()));
        RBMKRodItem.setYield(rod.fuelSlot, 125000); RBMKRodItem.setCoreHeat(rod.fuelSlot, 420);
        RBMKRodItem.setHullHeat(rod.fuelSlot, 380); RBMKRodItem.setPoison(rod.fuelSlot, 12);
        rod.heat = 350; rod.fluxQuantity = 22; rod.fluxFastRatio = 0.25; rod.setLidState(1); rod.setChanged();
        var control = (RBMKControlManualBlockEntity) level.getBlockEntity(ORIGIN.east());
        control.level = 0.2; control.setTarget(0.1);
        var boiler = (RBMKBoilerBlockEntity) level.getBlockEntity(ORIGIN.east(2));
        boiler.cycleCompressor(); boiler.waterTank.fillMb(net.minecraft.world.level.material.Fluids.WATER, 1000);
        boiler.steamTank.fillMb(ModFluids.HOTSTEAM.getSource(), 500); boiler.setChanged();
    }
    static void recover(ServerLevel level) {
        level.getChunkAt(ORIGIN);
        if (!(level.getBlockEntity(ORIGIN) instanceof RBMKRodBlockEntity rod)
                || RBMKRodItem.getYield(rod.fuelSlot) != 125000 || rod.heat != 350
                || rod.fluxQuantity != 22 || rod.fluxFastRatio != 0.25 || rod.getLidState() != 1
                || RBMKRodItem.getPoison(rod.fuelSlot) != 12 || !rod.isModerated())
            throw new AssertionError("RBMK operating fuel state did not survive an actual server restart");
        var control = (RBMKControlManualBlockEntity) level.getBlockEntity(ORIGIN.east());
        var boiler = (RBMKBoilerBlockEntity) level.getBlockEntity(ORIGIN.east(2));
        if (control.targetLevel != 0.1 || control.level != 0.2 || boiler.waterTank.getFill() != 1000
                || boiler.steamTank.getFill() != 500 || boiler.steamGrade != 1)
            throw new AssertionError("RBMK control/coolant state did not survive restart");
        RBMKRodBlockEntity.tick(level, ORIGIN, rod.getBlockState(), rod);
        if (RBMKRodItem.getYield(rod.fuelSlot) >= 125000) throw new AssertionError("RBMK fuel did not resume burning after restart");
        MainRegistry.LOGGER.info("HBM_RBMK_RESTART_PASS fuel=true heat=true flux=true control=true fluids=true resumed=true");
    }
}
