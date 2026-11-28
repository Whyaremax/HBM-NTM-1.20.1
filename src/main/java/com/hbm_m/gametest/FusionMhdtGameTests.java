package com.hbm_m.gametest;

import com.hbm_m.api.energy.EnergyNetworkManager;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.fusion.MachineFusionMhdtBlock;
import com.hbm_m.blockentity.machines.MachineBatteryBlockEntity;
import com.hbm_m.blockentity.machines.UniversalMachinePartBlockEntity;
import com.hbm_m.blockentity.machines.fusion.*;
import com.hbm_m.capability.ModCapabilities;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.multiblock.PartRole;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class FusionMhdtGameTests {
    private static final BlockPos POS=new BlockPos(24,1,24);
    private static final long RATED_OUTPUT = 20_000_000_000_000L;
    private static final IFluidHandler.FluidAction EXECUTE=IFluidHandler.FluidAction.EXECUTE,SIMULATE=IFluidHandler.FluidAction.SIMULATE;
    public static MachineFusionMhdtBlockEntity build(GameTestHelper h,BlockPos relative,Direction face){h.setBlock(relative,ModBlocks.MHDT.get().defaultBlockState().setValue(MachineFusionMhdtBlock.FACING,face));var be=(MachineFusionMhdtBlockEntity)h.getBlockEntity(relative);h.assertTrue(be.isFacilityReady(),"Original275cell MHDT failed assembly");return be;}
    private static IFluidHandler fluids(MachineFusionMhdtBlockEntity be){return be.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);}
    private static void cold(GameTestHelper h,MachineFusionMhdtBlockEntity be,int amount){h.assertTrue(fluids(be).fill(new FluidStack(ModFluids.PERFLUOROMETHYL_COLD.getSource(),amount),EXECUTE)==amount,"MHD rejected actual coldPFC");}
    private static void pulse(MachineFusionMhdtBlockEntity be,long plasma){be.claimFusionTick(be.getLevel().getGameTime());be.receiveFusionPower(plasma,50,1,1,1);}

    @GameTest(template="fusion_facility",batch="fusion_mhdt")
    public static void sourceConversionConsumesExactlyFiftyAndCannotReplayAfterReload(GameTestHelper h){
        var be=build(h,POS,Direction.NORTH);cold(h,be,100);var fluid=fluids(be);var before=be.saveWithoutMetadata();
        h.assertTrue(fluid.fill(new FluidStack(ModFluids.PERFLUOROMETHYL_COLD.getSource(),1),SIMULATE)==1&&before.equals(be.saveWithoutMetadata()),"Simulated coolant fill changed paid material");
        pulse(be,1250000);h.assertTrue(be.getEnergyStored()==RATED_OUTPUT&&be.getLastGeneratedPower()==RATED_OUTPUT&&be.getTanks()[0].getFill()==50&&be.getTanks()[1].getFill()==50,"MHD did not generate its rated output at the expected coolant cost");
        var displayPacket=net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(be);var liveSnapshot=be.saveWithoutMetadata();be.onDataPacket(null,displayPacket);
        h.assertTrue(liveSnapshot.equals(be.saveWithoutMetadata())&&be.getLastGeneratedPower()==RATED_OUTPUT,"Client-only visual packet reset or reloaded authoritative server state");
        be.receiveFusionPower(6250000,50,1,1,1);h.assertTrue(be.getEnergyStored()==RATED_OUTPUT&&be.getTanks()[0].getFill()==50,"Second sameepoch delivery generated freepower");
        var saved=be.saveWithoutMetadata();be.load(saved);be.receiveFusionPower(1250000,50,1,1,1);h.assertTrue(be.getEnergyStored()==RATED_OUTPUT&&be.getTanks()[0].getFill()==50&&be.getLastGeneratedPower()==0,"Serialized pulse replayed or paid output vanished");
        var fe=be.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);h.assertTrue(fe.canExtract()&&!fe.canReceive()&&fe.receiveEnergy(1,false)==0&&!be.getCapability(ModCapabilities.HBM_ENERGY_RECEIVER).isPresent(),"MHD became an invented electrical input");
        long exported = 0;
        while (exported < RATED_OUTPUT) {
            int extracted = fe.extractEnergy(Integer.MAX_VALUE, false);
            h.assertTrue(extracted > 0, "Generated power cannot export through FE");
            exported += extracted;
        }
        h.assertTrue(be.getEnergyStored()==0&&exported==RATED_OUTPUT,"FE output lost or duplicated stored power");
        var nativePower=be.getCapability(ModCapabilities.HBM_ENERGY_PROVIDER).orElseThrow(AssertionError::new);be.onChunkUnloaded();be.reviveCaps();be.onLoad();
        h.assertTrue(be.isFacilityReady()&&fluid.fill(new FluidStack(ModFluids.PERFLUOROMETHYL_COLD.getSource(),1),EXECUTE)==0&&fe.extractEnergy(1,false)==0&&nativePower.extractEnergy(1,false)==0,"Same-instance unload revived captured raw MHD views");
        h.assertTrue(fluids(be).fill(new FluidStack(ModFluids.PERFLUOROMETHYL_COLD.getSource(),1),EXECUTE)==1,"Actual revived MHD lost physicalfluid operation");h.succeed();
    }

    @GameTest(template="fusion_facility",batch="fusion_mhdt")
    public static void fullStorageAndWrongCoolantPauseWithoutVoidingAndRecoveryDoesNotReplayBlockedPulse(GameTestHelper h){
        var be=build(h,POS,Direction.NORTH);cold(h,be,100);be.setEnergyStored(MachineFusionMhdtBlockEntity.ENERGY_CAPACITY);pulse(be,6250000);
        h.assertTrue(be.getEnergyStored()==MachineFusionMhdtBlockEntity.ENERGY_CAPACITY&&be.getLastGeneratedPower()==0&&be.getTanks()[0].getFill()==100&&be.getTanks()[1].isEmpty(),"Full buffer overwrote energy or consumed coolant");
        be.extractEnergy(RATED_OUTPUT,false);be.receiveFusionPower(6250000,0,1,1,1);h.assertTrue(be.getEnergyStored()==MachineFusionMhdtBlockEntity.ENERGY_CAPACITY-RATED_OUTPUT&&be.getTanks()[0].getFill()==100,"Blocked pulse was banked for sameepoch laterconversion");
        var saved=be.saveWithoutMetadata();saved.putString("warm_type","minecraft:lava");saved.putInt("warm_amount",200);saved.putInt("warm_max",Integer.MAX_VALUE);saved.putInt("fusionMhdtVersion",99);be.load(saved);h.assertTrue(be.isRecoveryPaused()&&!be.setRecoveryPaused(false)&&be.getTanks()[1].getFill()==200&&be.getTanks()[1].getCapacityMb()==4000,"Unknown schema/wrongfluid was normalized destructively");
        var recovered=fluids(be).drain(new FluidStack(Fluids.LAVA,200),EXECUTE);h.assertTrue(recovered.getFluid()==Fluids.LAVA&&recovered.getAmount()==200,"Wrong retained fluid cannot be explicitly recovered");h.succeed();
    }

    @GameTest(template="fusion_facility",batch="fusion_mhdt")
    public static void allFourOrientationsKeepActual275CellsThreePortsAndDeadRawHandlers(GameTestHelper h){
        int i=0;for(var face:Direction.Plane.HORIZONTAL){var be=build(h,new BlockPos(12+(i%2)*25,1,12+(i/2)*25),face);i++;var block=(MachineFusionMhdtBlock)be.getBlockState().getBlock();int ports=0;
            h.assertTrue(block.getStructureHelper().getStructureMap().size()==274,"Source MHDT union must contain275cells includingcore");
            h.assertTrue(be.getCapability(ModCapabilities.HBM_ENERGY_PROVIDER).orElseThrow(AssertionError::new).energyStorageIdentity()==be,"Root MHD provider must identify its actual owning store");
            for(var local:block.getStructureHelper().getStructureMap().keySet()){var at=block.getStructureHelper().getRotatedPos(be.getBlockPos(),local,face);var part=(UniversalMachinePartBlockEntity)h.getLevel().getBlockEntity(at);if(part.getPartRole()!=PartRole.UNIVERSAL_CONNECTOR)continue;ports++;var side=part.getAllowedEnergySides().iterator().next();var fe=part.getCapability(ForgeCapabilities.ENERGY,side).orElseThrow(AssertionError::new);var fluid=part.getCapability(ForgeCapabilities.FLUID_HANDLER,side).orElseThrow(AssertionError::new);h.assertTrue(!part.getCapability(ForgeCapabilities.ENERGY,side.getOpposite()).isPresent()&&!part.getCapability(ForgeCapabilities.FLUID_HANDLER,Direction.UP).isPresent(),"Rotated physicalport acceptswrongside");part.invalidateCaps();part.reviveCaps();h.assertTrue(fe.extractEnergy(1,false)==0&&fluid.fill(new FluidStack(ModFluids.PERFLUOROMETHYL_COLD.getSource(),1),EXECUTE)==0,"Invalidated physical rawadapter revived");}
            for(var local:block.getStructureHelper().getStructureMap().keySet()){var at=block.getStructureHelper().getRotatedPos(be.getBlockPos(),local,face);var part=(UniversalMachinePartBlockEntity)h.getLevel().getBlockEntity(at);if(part.getPartRole()==PartRole.UNIVERSAL_CONNECTOR)h.assertTrue(part.getCapability(ModCapabilities.HBM_ENERGY_PROVIDER).orElseThrow(AssertionError::new).energyStorageIdentity()==be,"Rotated native physicalport advertised a second backing store");}
            var nozzle=be.getFusionPorts().get(0);h.assertTrue(ports==3&&nozzle.position().equals(be.getBlockPos().relative(face,-6).above(2))&&nozzle.outward()==face.getOpposite(),"Original threeports/rearplasma nozzle changed");
        }h.succeed();
    }

    @GameTest(template="fusion_facility",batch="fusion_mhdt",timeoutTicks=120)
    public static void realCryogenicFusionPulseBecomesExportablePowerRatherThanArtificialInternalLaser(GameTestHelper h){
        var core = FusionFacilityGameTests.CORE;
        var torus = FusionFacilityGameTests.buildTorus(h, core);
        var kly = FusionFacilityGameTests.buildKlystron(h, FusionFacilityGameTests.KLY, Direction.NORTH);
        FusionFacilityGameTests.cool(h, torus);
        var mhd = build(h, core.east(14), Direction.EAST);
        cold(h, mhd, 150);
        var input = torus.getCapability(ForgeCapabilities.ENERGY, Direction.DOWN).orElseThrow(AssertionError::new);
        var output = mhd.getCapability(ModCapabilities.HBM_ENERGY_PROVIDER).orElseThrow(AssertionError::new);
        int[] stage = {0};
        long[] seen = {Long.MIN_VALUE};
        h.runAfterDelay(37, () -> {
            FusionFacilityGameTests.fuel(h, torus, "do", 1_999_999);
            FusionFacilityGameTests.ignite(h, kly, 250_000, 25_000_000, 150_000);
            seen[0] = torus.getLastFusionTick();
            stage[0] = 1;
        });
        h.onEachTick(() -> {
            if (stage[0] == 0 || seen[0] == torus.getLastFusionTick()) return;
            seen[0] = torus.getLastFusionTick();
            if (stage[0] == 1) {
                h.assertTrue(torus.getKlystronEnergy() == 250_000 && !torus.isActive()
                                && torus.getEnergyStored() == 1_999_999 && torus.getProcessTanks()[0].getFill() == 4000
                                && mhd.getEnergyStored() == 0,
                        "Undercharged Torus started or spent fuel");
                h.assertTrue(input.receiveEnergy(1, false) == 1, "Torus rejected the last FE of its startup charge");
            } else if (stage[0] == 2) {
                h.assertTrue(torus.isActive() && torus.getEnergyStored() == 0 && mhd.getLastGeneratedPower() == 8_000_000_000_000L,
                        "Torus did not spend exactly 2 million FE at ignition");
                h.assertTrue(output.extractEnergy(8_000_000_000_000L, false) == 8_000_000_000_000L, "Could not extract startup output");
                h.assertTrue(input.receiveEnergy(10_000_000, false) == 10_000_000, "Torus rejected its running supply");
            } else {
                long expectedSolenoidEnergy = 10_000_000 - (stage[0] - 2) * 25_000;
                h.assertTrue(mhd.isConnected() && torus.isActive() && torus.getEnergyStored() == expectedSolenoidEnergy
                                && mhd.getPlasmaEnergySync() == 1_250_000 && mhd.getLastGeneratedPower() == RATED_OUTPUT
                                && mhd.getEnergyStored() == RATED_OUTPUT,
                        "Running Torus failed to produce exactly 20 trillion FE in one tick");
                h.assertTrue(output.extractEnergy(RATED_OUTPUT, false) == RATED_OUTPUT && mhd.getEnergyStored() == 0,
                        "Native output could not deliver the full rating");
                if (stage[0] == 4) {
                    h.assertTrue(mhd.getTanks()[0].isEmpty() && mhd.getTanks()[1].getFill() == 150, "MHD coolant was lost or duplicated");
                    torus.setRecoveryPaused(true);
                    kly.setOutputTarget(0);
                    stage[0] = 0;
                    h.succeed();
                    return;
                }
            }
            stage[0]++;
        });
    }

    @GameTest(template="fusion_facility",batch="fusion_mhdt",timeoutTicks=100)
    public static void threeRealPhysicalCablePortsShareOneStorageOwnerAndConserveNativeElectricity(GameTestHelper h){
        var be=build(h,POS,Direction.NORTH);cold(h,be,50);pulse(be,1250000);long earned=be.getEnergyStored();
        // One cable network joins all three outward faces. The batteries together can hold a rated pulse.
        for(int x:new int[]{20,28})for(int z=15;z<=20;z++)h.setBlock(new BlockPos(x,1,z),ModBlocks.WIRE_COATED.get());
        for(int x=20;x<=28;x++)h.setBlock(new BlockPos(x,1,15),ModBlocks.WIRE_COATED.get());
        h.setBlock(new BlockPos(24,2,15),ModBlocks.WIRE_COATED.get());h.setBlock(new BlockPos(24,2,16),ModBlocks.WIRE_COATED.get());
        h.setBlock(new BlockPos(24,0,15),ModBlocks.WIRE_COATED.get());
        var sinks = new java.util.ArrayList<MachineBatteryBlockEntity>();
        for (int x = 20; x < 30; x++) {
            for (int z = 13; z <= 14; z++) {
                var sinkPos = new BlockPos(x, 1, z);
                h.setBlock(sinkPos.below(), ModBlocks.WIRE_COATED.get());
                h.setBlock(sinkPos, ModBlocks.MACHINE_BATTERY_DINEUTRONIUM.get());
                var sink = (MachineBatteryBlockEntity) h.getBlockEntity(sinkPos);
                sink.modeOnNoSignal = 1;
                sinks.add(sink);
            }
        }
        var manager=EnergyNetworkManager.get(h.getLevel());manager.rebuildAllNetworks();
        h.runAfterDelay(30, () -> {
            long retained = be.getEnergyStored();
            long received = sinks.stream().mapToLong(MachineBatteryBlockEntity::getEnergyStored).sum();
            h.assertTrue(received == earned && retained == 0,
                    "Three ports did not deliver the full shared pulse: earned=" + earned + ", MHD=" + retained + ", batteries=" + received);
            h.succeed();
        });
    }
}
