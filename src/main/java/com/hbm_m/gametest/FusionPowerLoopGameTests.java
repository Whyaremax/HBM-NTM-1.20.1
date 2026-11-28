package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.fusion.FusionAttachmentBlock;
import com.hbm_m.blockentity.machines.MachineSteamCondenserBlockEntity;
import com.hbm_m.blockentity.machines.MachineSteamTurbineBlockEntity;
import com.hbm_m.blockentity.machines.fusion.MachineFusionBoilerBlockEntity;
import com.hbm_m.inventory.fluid.ModFluids;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Genuine cryogenic Torus -> Boiler -> all three steam stages -> exported FE and recovered water. */
@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class FusionPowerLoopGameTests {
    private static final IFluidHandler.FluidAction EXECUTE=IFluidHandler.FluidAction.EXECUTE;
    @GameTest(template="fusion_facility",batch="fusion_power_loop")
    public static void boilerRecoveryRetainsWrongFluidAndFixedCapacityWithoutGrantingFreeHeat(GameTestHelper h){
        var pos=FusionFacilityGameTests.CORE;
        h.setBlock(pos,ModBlocks.BOILER_FUSION.get());
        var boiler=(MachineFusionBoilerBlockEntity)h.getBlockEntity(pos);
        var state=boiler.saveWithoutMetadata();state.putString("water_type","minecraft:lava");state.putInt("water_amount",1000);state.putInt("water_max",Integer.MAX_VALUE);
        boiler.load(state);
        var fluid=boiler.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);
        h.assertTrue(boiler.isFacilityReady()&&boiler.isRecoveryPaused()&&fluid.getTankCapacity(0)==32000&&boiler.getTanks()[0].getStoredFluid()==Fluids.LAVA,"Boiler erased wrong retained fluid or expanded its physical capacity");
        boiler.claimFusionTick(h.getLevel().getGameTime());boiler.receiveFusionPower(1250000,50,1,1,1);
        h.assertTrue(boiler.getTanks()[0].getFill()==1000&&boiler.getTanks()[1].isEmpty(),"Recovery processed unsupported fluid or banked free heat");
        h.assertTrue(fluid.drain(new FluidStack(Fluids.LAVA,1000),EXECUTE).getAmount()==1000,"Retained wrong fluid cannot be recovered safely");
        boiler.setRecoveryPaused(false);
        h.assertTrue(fluid.fill(new FluidStack(Fluids.WATER,8),EXECUTE)==8,"Recovered boiler cannot accept source water again");
        state=boiler.saveWithoutMetadata();state.putInt("fusion_boiler_version",2);boiler.load(state);boiler.setRecoveryPaused(false);
        boiler.claimFusionTick(h.getLevel().getGameTime()+1);boiler.receiveFusionPower(1250000,50,1,1,1);
        h.assertTrue(boiler.getTanks()[0].getFill()==8&&boiler.getTanks()[1].isEmpty(),"Future boiler schema was processed after UI unpause");
        h.succeed();
    }
    @GameTest(template="fusion_facility",batch="fusion_power_loop",timeoutTicks=140)
    public static void actualFusionSteamPowersRealTurbineAndRecoversEveryWaterMillibucket(GameTestHelper h){
        var core=FusionFacilityGameTests.CORE;
        var torus=FusionFacilityGameTests.buildTorus(h,core);
        var kly=FusionFacilityGameTests.buildKlystron(h,FusionFacilityGameTests.KLY,Direction.NORTH);
        FusionFacilityGameTests.cool(h,torus);
        var boilerPos=core.east(12);
        h.setBlock(boilerPos,ModBlocks.BOILER_FUSION.get().defaultBlockState().setValue(FusionAttachmentBlock.FACING,Direction.EAST));
        var boiler=(MachineFusionBoilerBlockEntity)h.getBlockEntity(boilerPos);
        var boilerFluid=boiler.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);
        h.assertTrue(boilerFluid.fill(new FluidStack(Fluids.WATER,8),EXECUTE)==8,"Boiler rejected vanilla water");
        var turbinePos=new BlockPos(48,1,12);h.setBlock(turbinePos,ModBlocks.STEAM_TURBINE.get());
        var turbine=(MachineSteamTurbineBlockEntity)h.getBlockEntity(turbinePos);
        var turbineFluid=turbine.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);
        var condenserPos=turbinePos.south(10);h.setBlock(condenserPos,ModBlocks.STEAM_CONDENSER.get());
        var condenser=(MachineSteamCondenserBlockEntity)h.getBlockEntity(condenserPos);
        var condenserFluid=condenser.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);
        boolean[] started={false};
        h.runAfterDelay(37,()->{FusionFacilityGameTests.fuel(h,torus,"do");FusionFacilityGameTests.ignite(h,kly,250000,25000000,150000);started[0]=true;});
        h.onEachTick(()->{
            if(!started[0]||boiler.getTanks()[1].getFill()!=8)return;
            started[0]=false;torus.setRecoveryPaused(true);kly.setOutputTarget(0);
            h.assertTrue(boiler.getTanks()[0].isEmpty()&&boiler.getEnergyStored()==0,"Boiler minted HE or failed its1:1 water bill");
            var steam=boilerFluid.drain(new FluidStack(ModFluids.SUPERHOTSTEAM.getSource(),8),EXECUTE);
            for(int stage=0;stage<3;stage++){
                h.assertTrue(turbineFluid.fill(steam,EXECUTE)==steam.getAmount(),"Actual turbine rejected fusion steam stage"+stage);
                for(int tick=0;tick<128&&!turbine.getTanks()[0].isEmpty();tick++)MachineSteamTurbineBlockEntity.tick(h.getLevel(),h.absolutePos(turbinePos),turbine.getBlockState(),turbine);
                h.assertTrue(turbine.getTanks()[0].isEmpty(),"Fusion steam stalled in actual turbine");
                steam=turbineFluid.drain(Integer.MAX_VALUE,EXECUTE);
            }
            h.assertTrue(steam.getFluid()==ModFluids.SPENTSTEAM.getSource()&&steam.getAmount()==8&&turbine.getEnergyStored()==1904,"Fusion steam did not conserve all3stages/238HE per source water mB");
            var energy=turbine.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
            int exported=0;for(int i=0;i<16;i++)exported+=energy.extractEnergy(1904-exported,false);
            h.assertTrue(exported==1904&&turbine.getEnergyStored()==0,"Generated fusion power cannot leave through ordinary FE");
            h.assertTrue(condenserFluid.fill(steam,EXECUTE)==8,"Actual condenser rejected spent fusion steam");
            MachineSteamCondenserBlockEntity.tick(h.getLevel(),h.absolutePos(condenserPos),condenser.getBlockState(),condenser);
            var water=condenserFluid.drain(8,EXECUTE);
            h.assertTrue(water.getFluid()==Fluids.WATER&&water.getAmount()==8,"Actual fusion steam loop lost source water");
            h.succeed();
        });
    }
}
