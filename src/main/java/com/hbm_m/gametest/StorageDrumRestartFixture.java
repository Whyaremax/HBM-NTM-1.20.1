package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.MachineStorageDrumBlockEntity;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.industrial.TypedNuclearWaste;
import com.hbm_m.main.MainRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;

/** Real disk restart must preserve isotope identity, age, inventory and both coproducts. */
final class StorageDrumRestartFixture {
    private static final BlockPos POS = new BlockPos(-800, 200, 8);
    private static final int PAID_TICKS = 75;

    static void prepare(ServerLevel level) {
        level.getChunkAt(POS);
        level.setBlockAndUpdate(POS, Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(POS, ModBlocks.MACHINE_STORAGE_DRUM.get().defaultBlockState());
        var drum = (MachineStorageDrumBlockEntity) level.getBlockEntity(POS);
        drum.getInventory().setStackInSlot(0, waste(false));
        drum.getInventory().setStackInSlot(1, new ItemStack(ModItems.NUGGET_PB209.get()));
        drum.getAllTanks()[0].fillMb(ModFluids.WASTEFLUID.getSource(), 125);
        drum.getAllTanks()[1].fillMb(ModFluids.WASTEGAS.getSource(), 250);
        for (int tick = 0; tick < PAID_TICKS; tick++) tick(level, drum);
        if (drum.getProgress(0) != PAID_TICKS || drum.getProgress(1) != PAID_TICKS)
            throw new AssertionError("Storage drum restart fixture did not accumulate exactly seventy-five loaded aging ticks");
        drum.setChanged();
    }

    static void recover(ServerLevel level) {
        level.getChunkAt(POS);
        if (!(level.getBlockEntity(POS) instanceof MachineStorageDrumBlockEntity drum)
                || drum.getProgress(0) != PAID_TICKS || drum.getProgress(1) != PAID_TICKS
                || !ItemStack.matches(drum.getInventory().getStackInSlot(0), waste(false))
                || !drum.getInventory().getStackInSlot(1).is(ModItems.NUGGET_PB209.get())
                || drum.getAllTanks()[0].getFill() != 125 || drum.getAllTanks()[1].getFill() != 250)
            throw new AssertionError("Storage drum lost isotope, loaded age, retained fluids or inventory across real disk restart");
        int remaining = Math.max(drum.getDuration(0), drum.getDuration(1)) - PAID_TICKS;
        for (int tick = 0; tick < remaining; tick++) tick(level, drum);
        if (!ItemStack.matches(drum.getInventory().getStackInSlot(0), waste(true))
                || !drum.getInventory().getStackInSlot(1).is(ModItems.NUGGET_BISMUTH.get())
                || drum.getAllTanks()[0].getFill() != 175 || drum.getAllTanks()[1].getFill() != 350)
            throw new AssertionError("Restarted storage drum failed to finish exact Pu241-tiny and Pb209 aging transactions");
        tick(level, drum);
        if (drum.getAllTanks()[0].getFill() != 175 || drum.getAllTanks()[1].getFill() != 350)
            throw new AssertionError("Restarted storage drum repeated an already completed decay");
        MainRegistry.LOGGER.info("HBM_STORAGE_DRUM_RESTART_PASS age75=true typedPu241=true bismuth=true liquid175=true gas350=true noReplay=true");
    }

    private static ItemStack waste(boolean depleted) {
        return TypedNuclearWaste.stack(TypedNuclearWaste.Family.SHORT, TypedNuclearWaste.Isotope.PU241, depleted, true, 1);
    }
    private static void tick(ServerLevel level, MachineStorageDrumBlockEntity drum) {
        MachineStorageDrumBlockEntity.tick(level, POS, drum.getBlockState(), drum);
    }
}
