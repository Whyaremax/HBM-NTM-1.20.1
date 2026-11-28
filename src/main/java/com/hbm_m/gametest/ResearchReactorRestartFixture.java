package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.ResearchReactorBlockEntity;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.industrial.ResearchFuelPlateItem;
import com.hbm_m.main.MainRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

/** Actual disk persistence fixture, outside ticking spawn/player chunks. */
final class ResearchReactorRestartFixture {
    private static final BlockPos POS = new BlockPos(-320, 200, 0);
    static void prepare(ServerLevel level) {
        level.getChunkAt(POS); level.setBlockAndUpdate(POS, ModBlocks.REACTOR_SMALL.get().defaultBlockState());
        for (Direction side : Direction.Plane.HORIZONTAL) for (int y = 0; y < 3; y++)
            level.setBlockAndUpdate(POS.relative(side).above(y), Blocks.WATER.defaultBlockState());
        level.setBlockAndUpdate(POS.below(), Blocks.WATER.defaultBlockState());
        level.setBlockAndUpdate(POS.above(3), Blocks.WATER.defaultBlockState());
        var be = (ResearchReactorBlockEntity) level.getBlockEntity(POS);
        be.inventory.setItem(0, new ItemStack(ModItems.PLATE_FUEL_RA226BE.get()));
        be.inventory.setItem(1, new ItemStack(ModItems.PLATE_FUEL_U235.get()));
        be.inventory.setItem(12, new ItemStack(Items.GOLD_INGOT)); be.setTarget(0.5);
        for (int i = 0; i < 40; i++) ResearchReactorBlockEntity.tick(level, POS, be.getBlockState(), be);
        be.heat = 1500; be.progress = 500; be.setTarget(0.75);
        be.inventory.getItem(1).getOrCreateTag().putInt("hbm_m:research_burnup", 123);
        be.gas.fillMb(ModFluids.TRITIUM.getSource(), 2000); be.setChanged();
    }
    static void recover(ServerLevel level) {
        level.getChunkAt(POS);
        if (!(level.getBlockEntity(POS) instanceof ResearchReactorBlockEntity be)
                || be.heat != 1500 || be.rodLevel != 0.5 || be.targetLevel != 0.75 || be.progress != 500
                || be.gas.getFill() != 2000 || ResearchFuelPlateItem.burnup(be.inventory.getItem(1)) != 123
                || !level.getBlockState(POS.above(2)).is(ModBlocks.UNIVERSAL_MACHINE_PART.get()))
            throw new AssertionError("Research reactor lost operating state across a real server restart");
        ResearchReactorBlockEntity.tick(level, POS, be.getBlockState(), be);
        if (be.totalFlux <= 0 || be.progress <= 500 || ResearchFuelPlateItem.burnup(be.inventory.getItem(1)) <= 123)
            throw new AssertionError("Research reactor did not resume neutron processing after restart");
        MainRegistry.LOGGER.info("HBM_RESEARCH_RESTART_PASS heat=true rods=true burnup=true irradiation=true gas=true resumed=true");
    }
}
