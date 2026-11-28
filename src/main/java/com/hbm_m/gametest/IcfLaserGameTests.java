package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.icf.IcfLaserComponentBlock.Kind;
import com.hbm_m.block.machines.icf.MachineIcfControllerBlock;
import com.hbm_m.blockentity.machines.icf.IcfLaserPartBlockEntity;
import com.hbm_m.blockentity.machines.icf.MachineIcfControllerBlockEntity;
import com.hbm_m.blockentity.machines.icf.IcfSimulationManager;
import com.hbm_m.capability.ModCapabilities;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.item.industrial.IcfPelletItem;
import com.hbm_m.recipe.IcfFuel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class IcfLaserGameTests {
    @GameTest(template="fusion_facility",batch="icf_laser")
    public static void allRotationsCountOnlyConnectedComponentsAndShareOneGuardedActualPortStore(GameTestHelper h){
        int index=0;
        for(var facing:Direction.Plane.HORIZONTAL){
            var core=h.absolutePos(new BlockPos(12+(index%2)*28,2,12+(index/2)*28));index++;
            var laser=IcfLaserFixtures.build(h.getLevel(),core,facing);var port=(IcfLaserPartBlockEntity)h.getLevel().getBlockEntity(IcfLaserFixtures.port(laser));
            h.assertTrue(laser.getLaserCapacity()==15_000_000&&laser.getMaxEnergyStored()==15_000_000,"Default source square-root laser capacity changed");
            h.assertTrue(!laser.getCapability(ForgeCapabilities.ENERGY).isPresent(),"Controller exposed a fake one-block energy bypass");
            var fe=port.getCapability(ForgeCapabilities.ENERGY,Direction.DOWN).orElseThrow(AssertionError::new);
            var nativeView=port.getCapability(ModCapabilities.HBM_ENERGY_RECEIVER).orElseThrow(AssertionError::new);
            h.assertTrue(fe.receiveEnergy(7_000_000,true)==7_000_000&&laser.getEnergyStored()==0,"Simulating a real source port spent power");
            h.assertTrue(fe.receiveEnergy(7_000_000,false)==7_000_000&&nativeView.receiveEnergy(8_000_000,false)==8_000_000
                    &&nativeView.energyStorageIdentity()==laser&&laser.getEnergyStored()==15_000_000&&!fe.canExtract(),"Native and FE views did not share one exact input-only15MHE buffer");
            laser.onChunkUnloaded();laser.reviveCaps();laser.onLoad();
            h.assertTrue(fe.receiveEnergy(1,false)==0&&nativeView.receiveEnergy(1,false)==0,"Captured raw port revived with an old controller generation");
            var fresh=port.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
            h.assertTrue(fresh.getEnergyStored()==15_000_000,"A new query did not bind to the revived controller generation");
            laser.setRecoveryPaused(true);
            var broken=laser.members().entrySet().stream().filter(e->e.getValue()==Kind.CAPACITOR).findFirst().orElseThrow();
            h.getLevel().setBlock(broken.getKey(),Blocks.AIR.defaultBlockState(),3);
            h.assertTrue(!laser.isAssembled()&&laser.getEnergyStored()==15_000_000&&fresh.receiveEnergy(1,false)==0,"Dismantling erased paid HE or left old physical capability views alive");
            h.assertTrue(laser.members().isEmpty(),"Dismantled controller retained an active member map");
        }h.succeed();
    }
    @GameTest(template="fusion_facility",batch="icf_laser")
    public static void airLeakCannotBecomeAFreeLaserAndCommitKeepsOriginalParts(GameTestHelper h){
        var core=h.absolutePos(new BlockPos(24,2,24));var raw=IcfLaserFixtures.simpleLayout(core,Direction.SOUTH);
        h.getLevel().setBlock(core,ModBlocks.ICF_CONTROLLER.get().defaultBlockState().setValue(MachineIcfControllerBlock.FACING,Direction.SOUTH),3);
        var missing=raw.entrySet().stream().filter(e->e.getValue()==Kind.CASING).findFirst().orElseThrow();
        for(var entry:raw.entrySet())if(!entry.getKey().equals(missing.getKey()))h.getLevel().setBlock(entry.getKey(),com.hbm_m.block.machines.icf.IcfLaserComponentBlock.block(entry.getValue()).defaultBlockState(),3);
        var laser=(MachineIcfControllerBlockEntity)h.getLevel().getBlockEntity(core);
        h.assertTrue(!laser.assemble()&&!laser.isAssembled()&&laser.receiveEnergy(15_000_000,false)==0,"Unsealed assembly accepted actual electricity");
        for(var entry:raw.entrySet())if(!entry.getKey().equals(missing.getKey()))h.assertTrue(h.getLevel().getBlockState(entry.getKey()).is(com.hbm_m.block.machines.icf.IcfLaserComponentBlock.block(entry.getValue())),"Failed source validation consumed or converted a component");
        h.getLevel().setBlock(missing.getKey(),ModBlocks.ICF_LASER_CASING.get().defaultBlockState(),3);
        h.assertTrue(laser.assemble()&&laser.isFacilityReady(),"Closed real source casing did not permit assembly");
        laser.disassemble(null);
        for(var entry:raw.entrySet())h.assertTrue(h.getLevel().getBlockState(entry.getKey()).is(com.hbm_m.block.machines.icf.IcfLaserComponentBlock.block(entry.getValue())),"Disassembly lost or substituted an original component");
        h.succeed();
    }
    @GameTest(template="fusion_facility",batch="icf_laser_paid",timeoutTicks=120)
    public static void twoActualPaidOpticalPathsAggregateBeforeOneReactionWithoutSpendingAgainInTheEpoch(GameTestHelper h){
        var vessel=IcfVesselGameTests.build(h,new BlockPos(24,1,28),Direction.NORTH);
        vessel.getInventory().setStackInSlot(0,IcfPelletItem.create(IcfFuel.DEUTERIUM,IcfFuel.TRITIUM,false));
        var coolant=vessel.getCapability(ForgeCapabilities.FLUID_HANDLER,Direction.DOWN).orElseThrow(AssertionError::new);
        h.assertTrue(coolant.fill(new FluidStack(ModFluids.SODIUM.getSource(),5000),IFluidHandler.FluidAction.EXECUTE)==5000,"Actual ICF rejected finite cooling supply");
        var north=IcfLaserFixtures.build(h.getLevel(),vessel.getBlockPos().north(13).above(3),Direction.SOUTH);
        var south=IcfLaserFixtures.build(h.getLevel(),vessel.getBlockPos().south(13).above(3),Direction.NORTH);
        for(var laser:new MachineIcfControllerBlockEntity[]{north,south}){
            var power=h.getLevel().getBlockEntity(IcfLaserFixtures.port(laser)).getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
            h.assertTrue(power.receiveEnergy(15_000_000,false)==15_000_000,"Real physical laser port could not receive its exact15MHE payment");
        }
        h.onEachTick(()->{
            if(IcfPelletItem.getDepletion(vessel.getInventory().getStackInSlot(5))==0)return;
            h.assertTrue(north.getEnergyStored()==0&&south.getEnergyStored()==0&&north.getBeamPower()==15_000_000&&south.getBeamPower()==15_000_000
                    &&north.getLaserLength()>0&&north.getLaserLength()<49&&south.getLaserLength()>0&&vessel.getLaser()==30_000_000&&vessel.getMaxLaser()==30_000_000,
                    "Actual source optics did not spend two finite stores and aggregate both beams before work");
            h.assertTrue(vessel.getHeatup()==56_250_000&&vessel.getHeat()==54_195_750&&vessel.getTanks()[0].isEmpty()
                    &&vessel.getTanks()[1].getFill()==5000&&vessel.getTanks()[2].getFill()==1
                    &&IcfPelletItem.getDepletion(vessel.getInventory().getStackInSlot(5))==30_000_000,"Live source beam/pellet/cooling/stellar transaction changed its exact bill");
            var saved=vessel.saveWithoutMetadata();long epoch=h.getLevel().getGameTime();
            north.fireIcfLaser(epoch);south.fireIcfLaser(epoch);vessel.finishIcfTick(epoch);IcfSimulationManager.tick(h.getLevel());
            h.assertTrue(saved.equals(vessel.saveWithoutMetadata())&&north.getEnergyStored()==0&&south.getEnergyStored()==0,"Re-entering the real manager replayed optical power or fuel work");h.succeed();
        });
    }
    @GameTest(template="fusion_facility",batch="icf_laser_blocked",timeoutTicks=120)
    public static void bedrockObstructionStopsVisibleBeamAndStillSpendsItsRealLaserPayment(GameTestHelper h){
        var vessel=IcfVesselGameTests.build(h,new BlockPos(24,1,28),Direction.NORTH);vessel.getInventory().setStackInSlot(0,IcfPelletItem.create(IcfFuel.DEUTERIUM,IcfFuel.TRITIUM,false));
        var laser=IcfLaserFixtures.build(h.getLevel(),vessel.getBlockPos().north(13).above(3),Direction.SOUTH);var wall=laser.getBlockPos().south(3);
        h.getLevel().setBlock(wall,Blocks.BEDROCK.defaultBlockState(),3);
        var power=h.getLevel().getBlockEntity(IcfLaserFixtures.port(laser)).getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);power.receiveEnergy(15_000_000,false);
        h.onEachTick(()->{if(laser.getEnergyStored()!=0)return;
            h.assertTrue(laser.getBeamPower()==15_000_000&&laser.getLaserLength()==3&&h.getLevel().getBlockState(wall).is(Blocks.BEDROCK)
                    &&vessel.getLaser()==0&&vessel.getHeat()==0&&vessel.getTanks()[2].isEmpty()
                    &&IcfPelletItem.getDepletion(vessel.getInventory().getStackInSlot(5))==0,"Blocked source optics bypassed bedrock or delivered a free remote pulse");h.succeed();});
    }
}
