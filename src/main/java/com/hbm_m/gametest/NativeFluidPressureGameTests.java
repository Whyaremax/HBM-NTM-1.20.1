package com.hbm_m.gametest;

import com.hbm_m.api.fluids.FluidNet;
import com.hbm_m.api.fluids.IFluidStandardTransceiverMK2;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.inventory.fluid.tank.FluidTank;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Pressure is conserved by native transport, never inferred from ordinary Forge fluid. */
@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class NativeFluidPressureGameTests {
    private static class Endpoint implements IFluidStandardTransceiverMK2 {
        private final FluidTank[] input,output;
        Endpoint(FluidTank[] input,FluidTank[] output){this.input=input;this.output=output;}
        @Override public FluidTank[] getReceivingTanks(){return input;}
        @Override public FluidTank[] getSendingTanks(){return output;}
        @Override public FluidTank[] getAllTanks(){return java.util.stream.Stream.concat(java.util.Arrays.stream(input),java.util.Arrays.stream(output)).toArray(FluidTank[]::new);}
        @Override public boolean isLoaded(){return true;}
    }
    @GameTest(template="empty",batch="native_pressure")
    public static void nativePressureTankRetainsStateWhileEveryForgePathRejectsLaundering(GameTestHelper h){
        var fluid=ModFluids.PERFLUOROMETHYL.getSource();var tank=new FluidTank(fluid,16000).withPressure(1);
        var initial=new CompoundTag();tank.writeToNBT(initial,"test");
        h.assertTrue(tank.fillNativeMb(fluid,0,1000)==0&&tank.fillNativeMb(ModFluids.KEROSENE.getSource(),1,1000)==0,"Native fill guessed pressure or changed substance");
        var unchanged=new CompoundTag();tank.writeToNBT(unchanged,"test");h.assertTrue(initial.equals(unchanged),"Rejected native input mutated configuration/state");
        h.assertTrue(tank.fillNativeMb(fluid,1,1000)==1000&&tank.getFill()==1000&&tank.getPressure()==1,"Native pressure-one fluid cannot enter a matching tank");
        var forge=tank.getCapability().orElseThrow(AssertionError::new);var ordinary=new FluidStack(fluid,1000);
        for(var action:IFluidHandler.FluidAction.values()){
            h.assertTrue(forge.getFluidInTank(0).isEmpty()&&!forge.isFluidValid(0,ordinary)&&forge.fill(ordinary,action)==0
                    &&forge.drain(1000,action).isEmpty()&&forge.drain(ordinary,action).isEmpty(),"Forge fluid view silently discarded native pressure");
        }
        h.assertTrue(tank.getFill()==1000&&tank.drainMb(250)==250&&tank.getFill()==750&&tank.getPressure()==1,"Native extraction lost volume or pressure");
        var saved=new CompoundTag();tank.writeToNBT(saved,"test");var restored=new FluidTank(16000);restored.readFromNBT(saved,"test");
        h.assertTrue(restored.getStoredFluid()==fluid&&restored.getFill()==750&&restored.getPressure()==1
                &&restored.getCapability().orElseThrow(AssertionError::new).drain(750,IFluidHandler.FluidAction.EXECUTE).isEmpty(),"Fresh tank reload downgraded compressed fluid");
        h.assertTrue(restored.drainMb(750)==750&&restored.fillInternal(fluid,1000)==1000&&restored.getPressure()==1,"Actual native drain/refill cannot retain its real pressure coordinate");h.succeed();
    }
    @GameTest(template="empty",batch="native_pressure")
    public static void oneFluidNetworkKeepsPressureChannelsSeparateAndConservesEveryTransfer(GameTestHelper h){
        var fluid=ModFluids.PERFLUOROMETHYL.getSource();var source=new FluidTank(fluid,16000).withPressure(1);source.fillNativeMb(fluid,1,1000);
        var normal=new FluidTank(fluid,16000);var compressed=new FluidTank(fluid,16000).withPressure(1);
        var net=new FluidNet(fluid);net.addProvider(new Endpoint(FluidTank.EMPTY_ARRAY,new FluidTank[]{source}));
        net.addReceiver(new Endpoint(new FluidTank[]{normal},FluidTank.EMPTY_ARRAY));net.addReceiver(new Endpoint(new FluidTank[]{compressed},FluidTank.EMPTY_ARRAY));net.update();
        h.assertTrue(source.isEmpty()&&normal.isEmpty()&&compressed.getFill()==1000&&net.fluidTracker==1000,"Native network mixed pressure-one fluid into pressure-zero demand or minted/lost volume");
        var plainSource=new FluidTank(fluid,16000);plainSource.fillMb(fluid,1000);net.addProvider(new Endpoint(FluidTank.EMPTY_ARRAY,new FluidTank[]{plainSource}));net.update();
        h.assertTrue(plainSource.isEmpty()&&normal.getFill()==1000&&compressed.getFill()==1000&&net.fluidTracker==2000,"Second pressure channel stole or transmuted compressed contents");h.succeed();
    }
    @GameTest(template="empty",batch="native_pressure")
    public static void malformedEndpointRangesCannotCrashThePressureNetworkOrEraseRetainedFluid(GameTestHelper h){
        var fluid=ModFluids.PERFLUOROMETHYL.getSource();var source=new FluidTank(fluid,16000).withPressure(1);source.fillNativeMb(fluid,1,1000);
        var target=new FluidTank(fluid,16000).withPressure(1);var net=new FluidNet(fluid);
        net.addProvider(new Endpoint(FluidTank.EMPTY_ARRAY,new FluidTank[]{source}){@Override public int[] getProvidingPressureRange(Fluid type){return new int[]{Integer.MIN_VALUE,Integer.MAX_VALUE};}});
        net.addReceiver(new Endpoint(new FluidTank[]{target},FluidTank.EMPTY_ARRAY){@Override public int[] getReceivingPressureRange(Fluid type){return null;}});net.update();
        h.assertTrue(source.getFill()==1000&&target.isEmpty(),"Invalid receiver range destroyed or bypassed actual pressure");
        net.addReceiver(new Endpoint(new FluidTank[]{target},FluidTank.EMPTY_ARRAY){@Override public int[] getReceivingPressureRange(Fluid type){return new int[]{-1,Integer.MAX_VALUE};}});net.update();
        h.assertTrue(source.isEmpty()&&target.getFill()==1000&&target.getPressure()==1,"Bounded pressure ranges did not preserve a valid native transfer");
        h.assertTrue(target.fillNativeMb(fluid,-1,1)==0&&target.fillNativeMb(fluid,6,1)==0,"Unsupported pressure accepted as a valid input coordinate");h.succeed();
    }
}
