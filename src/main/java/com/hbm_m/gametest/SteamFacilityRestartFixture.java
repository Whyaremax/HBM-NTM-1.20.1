package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.MachineIndustrialTurbineBlockEntity;
import com.hbm_m.blockentity.machines.MachinePoweredCondenserBlockEntity;
import com.hbm_m.blockentity.machines.MachineSteamCondenserBlockEntity;
import com.hbm_m.blockentity.machines.MachineSteamTurbineBlockEntity;
import com.hbm_m.blockentity.machines.MachineTurbineBlockEntity;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.main.MainRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;

/** Two actual JVMs retain paid turbine work, stored stages and a partially funded condenser. */
final class SteamFacilityRestartFixture {
    private static final BlockPos INDUSTRIAL = new BlockPos(-896, 200, 8), CONDENSER = INDUSTRIAL.west(32),
            MINI = CONDENSER.west(32), REGULAR = MINI.west(32), PASSIVE = REGULAR.west(32);
    private static void load(ServerLevel level, BlockPos center) {
        for (int x : new int[]{-7, 0, 7}) for (int z : new int[]{-7, 0, 7}) level.getChunkAt(center.offset(x, 0, z));
    }
    private static void clear(ServerLevel level, BlockPos center) {
        load(level, center);
        level.setBlockAndUpdate(center, Blocks.AIR.defaultBlockState());
        for (int x = -7; x <= 7; x++) for (int z = -7; z <= 7; z++) for (int y = 0; y <= 3; y++) level.setBlockAndUpdate(center.offset(x, y, z), Blocks.AIR.defaultBlockState());
    }
    static void prepare(ServerLevel level) {
        for (var at : new BlockPos[]{INDUSTRIAL, CONDENSER, MINI, REGULAR, PASSIVE}) clear(level, at);
        level.setBlockAndUpdate(INDUSTRIAL, ModBlocks.INDUSTRIAL_TURBINE.get().defaultBlockState());
        var industrial = (MachineIndustrialTurbineBlockEntity) level.getBlockEntity(INDUSTRIAL);
        industrial.getSteamTank().fillMb(ModFluids.STEAM.getSource(), 300_000);
        MachineIndustrialTurbineBlockEntity.tick(level, INDUSTRIAL, industrial.getBlockState(), industrial);
        if (industrial.getSteamTank().getFill() != 240_000 || industrial.getSpentSteamTank().getFill() != 600
                || industrial.getEnergyStored() != 15_000 || industrial.getFlywheelEnergy() != 105_000)
            throw new AssertionError("Industrial restart fixture did not create real paid flywheel and retained stage work");
        industrial.setChanged();
        level.setBlockAndUpdate(CONDENSER, ModBlocks.CONDENSER_POWERED.get().defaultBlockState());
        var condenser = (MachinePoweredCondenserBlockEntity) level.getBlockEntity(CONDENSER);
        condenser.getTanks()[0].fillMb(ModFluids.SPENTSTEAM.getSource(), 1000); condenser.setEnergyStored(9999);
        MachineSteamCondenserBlockEntity.tick(level, CONDENSER, condenser.getBlockState(), condenser);
        if (condenser.getTanks()[0].getFill() != 1 || condenser.getTanks()[1].getFill() != 999 || condenser.getEnergyStored() != 9)
            throw new AssertionError("Powered condenser restart fixture did not retain its exact sub-operation power/input remainder");
        condenser.setChanged();
        level.setBlockAndUpdate(MINI, ModBlocks.STEAM_TURBINE.get().defaultBlockState());
        var mini = (MachineSteamTurbineBlockEntity) level.getBlockEntity(MINI);
        mini.getTanks()[0].fillMb(ModFluids.STEAM.getSource(), 1000);
        MachineSteamTurbineBlockEntity.tick(level, MINI, mini.getBlockState(), mini);
        if (mini.getTanks()[0].getFill() != 200 || mini.getTanks()[1].getFill() != 8 || mini.getEnergyStored() != 1600)
            throw new AssertionError("Mini turbine did not prepare a whole-operation saved transaction");
        mini.setChanged();
        level.setBlockAndUpdate(REGULAR, ModBlocks.TURBINE.get().defaultBlockState());
        var regular = (MachineTurbineBlockEntity) level.getBlockEntity(REGULAR);
        regular.getTanks()[0].fillMb(ModFluids.STEAM.getSource(), 10_000);
        MachineSteamTurbineBlockEntity.tick(level, REGULAR, regular.getBlockState(), regular);
        if (regular.getTanks()[0].getFill() != 4000 || regular.getTanks()[1].getFill() != 60 || regular.getEnergyStored() != 10_200)
            throw new AssertionError("Regular turbine did not prepare its original6000mB/85% transaction");
        regular.setChanged();
        level.setBlockAndUpdate(PASSIVE, ModBlocks.STEAM_CONDENSER.get().defaultBlockState());
        var passive = (MachineSteamCondenserBlockEntity) level.getBlockEntity(PASSIVE);
        passive.getTanks()[0].fillMb(ModFluids.SPENTSTEAM.getSource(), 123); passive.getTanks()[1].fillMb(Fluids.WATER, 100); passive.setChanged();
    }
    static void recover(ServerLevel level) {
        for (var at : new BlockPos[]{INDUSTRIAL, CONDENSER, MINI, REGULAR, PASSIVE}) load(level, at);
        var industrial = (MachineIndustrialTurbineBlockEntity) level.getBlockEntity(INDUSTRIAL);
        if (industrial == null || industrial.getSteamTank().getFill() != 240_000 || industrial.getSpentSteamTank().getFill() != 600
                || industrial.getEnergyStored() != 15_000 || industrial.getFlywheelEnergy() != 105_000)
            throw new AssertionError("Industrial turbine lost flywheel/FE or either stage buffer across disk restart");
        for (int tick = 0; tick < 1000 && (industrial.getSteamTank().getFill() > 0 || industrial.getFlywheelEnergy() > 0); tick++)
            MachineIndustrialTurbineBlockEntity.tick(level, INDUSTRIAL, industrial.getBlockState(), industrial);
        if (!industrial.getSteamTank().isEmpty() || industrial.getSpentSteamTank().getFill() != 3000
                || industrial.getEnergyStored() != 600_000 || industrial.getFlywheelEnergy() != 0)
            throw new AssertionError("Restarted industrial turbine lost or repeated paid300kSTEAM→3000SPENT/600kHE work");
        var condenser = (MachinePoweredCondenserBlockEntity) level.getBlockEntity(CONDENSER);
        if (condenser == null || !condenser.isFacilityReady() || condenser.getTanks()[0].getFill() != 1 || condenser.getTanks()[1].getFill() != 999 || condenser.getEnergyStored() != 9)
            throw new AssertionError("Powered condenser lost input/output or partially funded power across disk restart");
        MachineSteamCondenserBlockEntity.tick(level, CONDENSER, condenser.getBlockState(), condenser);
        if (condenser.getTanks()[0].getFill() != 1 || condenser.getEnergyStored() != 9) throw new AssertionError("Restarted condenser granted an unpaid last operation");
        condenser.setEnergyStored(condenser.getEnergyStored() + 1);
        MachineSteamCondenserBlockEntity.tick(level, CONDENSER, condenser.getBlockState(), condenser);
        if (!condenser.getTanks()[0].isEmpty() || condenser.getTanks()[1].getFill() != 1000 || condenser.getEnergyStored() != 0)
            throw new AssertionError("Restarted condenser failed exact final10HE/mB transaction");
        var mini = (MachineSteamTurbineBlockEntity) level.getBlockEntity(MINI);
        if (mini == null || mini.getTanks()[0].getFill() != 200 || mini.getTanks()[1].getFill() != 8 || mini.getEnergyStored() != 1600)
            throw new AssertionError("Mini turbine lost whole-operation stage buffers or energy across restart");
        MachineSteamTurbineBlockEntity.tick(level, MINI, mini.getBlockState(), mini);
        if (!mini.getTanks()[0].isEmpty() || mini.getTanks()[1].getFill() != 10 || mini.getEnergyStored() != 2000)
            throw new AssertionError("Restarted mini turbine duplicated or voided its final normal-steam quanta");
        var regular = (MachineTurbineBlockEntity) level.getBlockEntity(REGULAR);
        if (regular == null || regular.getTanks()[0].getFill() != 4000 || regular.getTanks()[1].getFill() != 60 || regular.getEnergyStored() != 10_200)
            throw new AssertionError("Regular turbine lost persisted stage buffers or energy");
        MachineSteamTurbineBlockEntity.tick(level, REGULAR, regular.getBlockState(), regular);
        if (!regular.getTanks()[0].isEmpty() || regular.getTanks()[1].getFill() != 100 || regular.getEnergyStored() != 17_000)
            throw new AssertionError("Restarted regular turbine did not preserve its original85% operation cost");
        var passive = (MachineSteamCondenserBlockEntity) level.getBlockEntity(PASSIVE);
        if (passive == null || passive.getTanks()[0].getFill() != 123 || passive.getTanks()[1].getFill() != 100)
            throw new AssertionError("Passive condenser lost either flattened-NBT fluid buffer");
        MachineSteamCondenserBlockEntity.tick(level, PASSIVE, passive.getBlockState(), passive);
        if (!passive.getTanks()[0].isEmpty() || passive.getTanks()[1].getFill() != 223)
            throw new AssertionError("Passive condenser failed conserved restart recovery");
        MachineIndustrialTurbineBlockEntity.tick(level, INDUSTRIAL, industrial.getBlockState(), industrial);
        MachineSteamTurbineBlockEntity.tick(level, MINI, mini.getBlockState(), mini);
        MachineSteamTurbineBlockEntity.tick(level, REGULAR, regular.getBlockState(), regular);
        MachineSteamCondenserBlockEntity.tick(level, CONDENSER, condenser.getBlockState(), condenser);
        if (industrial.getEnergyStored() != 600_000 || mini.getEnergyStored() != 2000 || regular.getEnergyStored() != 17_000
                || condenser.getTanks()[1].getFill() != 1000 || condenser.getEnergyStored() != 0)
            throw new AssertionError("Completed steam processing replayed on the following world tick");
        MainRegistry.LOGGER.info("HBM_STEAM_FACILITY_RESTART_PASS industrialFlywheel105k=true final600kHE=true mini2000HE=true regular17000HE=true poweredRemainder9plus1=true vanillaWater=true exactStages=true noReplay=true");
    }
}
