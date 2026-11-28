package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.MachineIndustrialTurbineBlock;
import com.hbm_m.blockentity.machines.MachineIndustrialTurbineBlockEntity;
import com.hbm_m.inventory.fluid.FluidType;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.inventory.fluid.tank.FluidTank;
import com.hbm_m.inventory.fluid.trait.FT_Coolable;
import com.hbm_m.inventory.fluid.trait.FT_Coolable.CoolingType;
import com.hbm_m.recipe.SteamTurbineProcess;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Shared thermodynamic quanta and real industrial flywheel/port/backpressure contracts. */
@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class SteamTurbineGameTests {
    private static final BlockPos POS=new BlockPos(3,1,3);
    private static MachineIndustrialTurbineBlockEntity place(GameTestHelper h,Direction facing){h.setBlock(POS,Blocks.AIR);h.setBlock(POS,ModBlocks.INDUSTRIAL_TURBINE.get().defaultBlockState().setValue(MachineIndustrialTurbineBlock.FACING,facing));return (MachineIndustrialTurbineBlockEntity)h.getBlockEntity(POS);}
    private static void tick(MachineIndustrialTurbineBlockEntity be){MachineIndustrialTurbineBlockEntity.tick(be.getLevel(),be.getBlockPos(),be.getBlockState(),be);}
    private static long stored(MachineIndustrialTurbineBlockEntity be){return be.getEnergyStored()+be.getFlywheelEnergy();}
    @GameTest(template="pwr_vessel",batch="steam_turbine") public static void fourTraitStagesExposeOriginalRatiosAndConservativeCascadeLiabilities(GameTestHelper h){
        Fluid[] in={ModFluids.STEAM.getSource(),ModFluids.HOTSTEAM.getSource(),ModFluids.SUPERHOTSTEAM.getSource(),ModFluids.ULTRAHOTSTEAM.getSource()};
        Fluid[] out={ModFluids.SPENTSTEAM.getSource(),in[0],in[1],in[2]};int[] consumed={100,1,1,1},produced={1,10,10,10},power={200,2,18,120};double[] liability={2,22,238,2500};
        h.assertTrue(SteamTurbineProcess.all().size()==4,"Missing original turbine stages");
        for(int i=0;i<4;i++){var rule=SteamTurbineProcess.resolve(in[i],1);h.assertTrue(rule!=null&&rule.output()==out[i]&&rule.inputAmount()==consumed[i]&&rule.outputAmount()==produced[i]&&rule.energyForOperations(1)==power[i]&&SteamTurbineProcess.recoverableEnergyPerMb(in[i],1)==liability[i],"Trait-driven turbine ratio or fungible heat liability differs from source stage "+i);}
        h.assertTrue(SteamTurbineProcess.resolve(ModFluids.COOLANT_HOT.getSource(),1)==null&&SteamTurbineProcess.resolve(ModFluids.SPENTSTEAM.getSource(),1)==null&&SteamTurbineProcess.recoverableEnergy(ModFluids.STEAM.getSource(),99,1)==0&&SteamTurbineProcess.recoverableEnergy(ModFluids.HOTSTEAM.getSource(),10,1)==220,"HEATEXCHANGER-only fluids generated turbine power or residuals were rounded into free operations");h.succeed();
    }
    @GameTest(template="pwr_vessel",batch="steam_turbine") public static void helperNeverRetypesFilledOutputsOrConsumesUnpaidThermalOperations(GameTestHelper h){
        var input=new FluidTank(ModFluids.STEAM.getSource(),1000);var output=new FluidTank(Fluids.LAVA,1000);input.fillMb(ModFluids.STEAM.getSource(),199);output.fillMb(Fluids.LAVA,10);
        h.assertTrue(SteamTurbineProcess.process(input,output,10,1,1000).operations()==0&&input.getFill()==199&&output.getStoredFluid()==Fluids.LAVA&&output.getFill()==10,"Turbine helper erased an incompatible retained fluid");
        output.drainMb(10);h.assertTrue(SteamTurbineProcess.process(input,output,10,1,199).operations()==0&&input.getFill()==199&&output.isEmpty(),"Insufficient energy storage consumed steam anyway");
        var result=SteamTurbineProcess.process(input,output,10,1,200);h.assertTrue(result.operations()==1&&result.inputConsumed()==100&&result.outputProduced()==1&&result.energyGenerated()==200&&input.getFill()==99&&output.getStoredFluid()==ModFluids.SPENTSTEAM.getSource()&&output.getFill()==1,"Whole-operation processing lost mass or generated fictitious residual energy");h.succeed();
    }
    @GameTest(template="pwr_vessel",batch="steam_turbine") public static void invalidOrCyclicTraitCascadesFailClosedForBoilerPricing(GameTestHelper h){
        var steam=ModFluids.STEAM.getSource();var hot=ModFluids.HOTSTEAM.getSource();var oldSteam=FluidType.getTrait(steam,FT_Coolable.class);var oldHot=FluidType.getTrait(hot,FT_Coolable.class);
        try{
            FluidType.addTrait(steam,new FT_Coolable(hot,1,1,1).setEff(CoolingType.TURBINE,1));FluidType.addTrait(hot,new FT_Coolable(steam,1,1,1).setEff(CoolingType.TURBINE,1));
            h.assertTrue(SteamTurbineProcess.recoverableEnergy(steam,100,1)==Long.MAX_VALUE&&Double.isInfinite(SteamTurbineProcess.recoverableEnergyPerMb(steam,1)),"Cyclic energy-producing cascade was priced as a finite boiler liability");
            FluidType.addTrait(steam,new FT_Coolable(hot,0,1,1).setEff(CoolingType.TURBINE,1));h.assertTrue(SteamTurbineProcess.resolve(steam,1)==null&&Double.isInfinite(SteamTurbineProcess.recoverableEnergyPerMb(steam,1)),"Invalid operation amounts produced a usable thermal definition");
        }finally{FluidType.addTrait(steam,oldSteam);FluidType.addTrait(hot,oldHot);}h.succeed();
    }
    @GameTest(template="pwr_vessel",batch="steam_turbine") public static void industrialConsumesAllFourCorrectStagesWithoutInventedHundredsPerMillibucket(GameTestHelper h){
        var be=place(h,Direction.NORTH);var port=be.getCapability(ForgeCapabilities.FLUID_HANDLER,Direction.WEST).orElseThrow(AssertionError::new);
        Fluid[] inputs={ModFluids.STEAM.getSource(),ModFluids.HOTSTEAM.getSource(),ModFluids.SUPERHOTSTEAM.getSource(),ModFluids.ULTRAHOTSTEAM.getSource()};int[] amount={100,1,1,1},output={1,10,10,10},energy={200,2,18,120};long total=0;
        for(int i=0;i<4;i++){
            h.assertTrue(be.trySetSteamType(inputs[i])&&port.fill(new FluidStack(inputs[i],amount[i]),FluidAction.SIMULATE)==amount[i]&&be.getSteamTank().isEmpty()&&port.fill(new FluidStack(inputs[i],amount[i]),FluidAction.EXECUTE)==amount[i],"Compression selection or external fill failed");tick(be);total+=energy[i];
            h.assertTrue(be.getSteamTank().isEmpty()&&be.getSpentSteamTank().getFill()==output[i]&&stored(be)==total,"Industrial trait transaction manufactured power or used incorrect output ratio at stage "+i);
            h.assertTrue(port.drain(output[i],FluidAction.EXECUTE).getAmount()==output[i],"Cannot recover the complete output stage");
        }h.succeed();
    }
    @GameTest(template="pwr_vessel",batch="steam_turbine") public static void finiteNormalTailsMakeProgressAndRetainOnlySubOperationResiduals(GameTestHelper h){
        var be=place(h,Direction.NORTH);long prior=0;
        for(int amount:new int[]{100,200,495}){
            be.getSteamTank().fillMb(ModFluids.STEAM.getSource(),amount);for(int i=0;i<20;i++)tick(be);int operations=amount/100;
            h.assertTrue(be.getSteamTank().getFill()==amount%100&&be.getSpentSteamTank().getFill()==operations&&stored(be)==prior+operations*200L,"Finite100..495mB tail stalled, lost its remainder or generated fractional free power");prior=stored(be);be.getSteamTank().drainMb(amount%100);be.getSpentSteamTank().drainMb(operations);
        }h.succeed();
    }
    @GameTest(template="pwr_vessel",batch="steam_turbine") public static void fullElectricalAndFlywheelBuffersApplyBackpressureWithoutWastingSteam(GameTestHelper h){
        var be=place(h,Direction.NORTH);be.getSteamTank().fillMb(ModFluids.STEAM.getSource(),1000);be.setEnergyStored(MachineIndustrialTurbineBlockEntity.BUFFER_CAPACITY);var state=be.saveWithFullMetadata();state.putLong("flywheelEnergy",MachineIndustrialTurbineBlockEntity.FLYWHEEL_MAX_ENERGY);state.putLong("maxPower",300_000);be.load(state);
        for(int i=0;i<20;i++)tick(be);h.assertTrue(be.getSteamTank().getFill()==1000&&be.getSpentSteamTank().isEmpty()&&stored(be)==100_000_000,"Backpressured turbine consumed steam or discarded already-generated energy");
        var rear=be.getCapability(ForgeCapabilities.ENERGY,Direction.SOUTH).orElseThrow(AssertionError::new);h.assertTrue(rear.extractEnergy(300_000,false)==300_000,"Rear power export cannot release backpressure");tick(be);tick(be);
        h.assertTrue(be.getSteamTank().getFill()==800&&be.getSpentSteamTank().getFill()==2&&stored(be)==99_700_400,"Resumed turbine lost stored flywheel/FE or failed to conserve its newly converted400HE");h.succeed();
    }
    @GameTest(template="pwr_vessel",batch="steam_turbine") public static void preUpgradeSavedFluidsCapacitiesAndOverfullFlywheelRemainRecoverable(GameTestHelper h){
        var be=place(h,Direction.NORTH);var state=be.saveWithFullMetadata();state.putInt("steam_max",64_000);state.putInt("steam_amount",60_000);state.putString("steam_type","hbm_m:hotsteam");state.putInt("spent_max",64_000);state.putInt("spent_amount",32_100);state.putString("spent_type","hbm_m:steam");state.putLong("energy",98_765);state.putLong("capacity",500_000);state.putLong("flywheelEnergy",75_000_000);state.putLong("maxPower",12_345);state.putDouble("spin",1.5);
        var restored=new MachineIndustrialTurbineBlockEntity(be.getBlockPos(),be.getBlockState());restored.setLevel(h.getLevel());restored.load(state);
        h.assertTrue(restored.getSteamTank().getFill()==60_000&&restored.getSpentSteamTank().getFill()==32_100&&restored.getSteamTank().getCapacityMb()==64_000&&restored.getSpentSteamTank().getCapacityMb()==64_000&&restored.getEnergyStored()==98_765&&restored.getFlywheelEnergy()==75_000_000,"Upgrade load clamped, retyped or erased stored resources");long total=stored(restored);tick(restored);
        h.assertTrue(stored(restored)==total&&restored.getSteamTank().getFill()==60_000&&restored.getSpentSteamTank().getFill()==32_100&&!restored.trySetSteamType(ModFluids.STEAM.getSource()),"Overfull legacy flywheel lost energy, generated more beyond capacity, or filled compression retarget voided material");h.succeed();
    }
    @GameTest(template="pwr_vessel",batch="steam_turbine") public static void originalRotatedFootprintHasSixFluidPortsAndOnlyTheRearExportsPower(GameTestHelper h){
        for(var facing:Direction.Plane.HORIZONTAL){var be=place(h,facing);var origin=be.getBlockPos();var right=facing.getClockWise();int parts=0;
            for(int forward=-3;forward<=3;forward++)for(int x=-1;x<=1;x++)for(int y=0;y<3;y++){if(forward==0&&x==0&&y==0)continue;var p=origin.relative(facing,forward).relative(right,x).above(y);h.assertTrue(h.getLevel().getBlockEntity(p)!=null,"Missing original3x7x3 structural cell");parts++;}
            h.assertTrue(parts==62,"Industrial footprint is not the original3x7x3");var powerPart=h.getLevel().getBlockEntity(origin.relative(facing,-3).above());h.assertTrue(powerPart.getCapability(ForgeCapabilities.ENERGY,facing.getOpposite()).isPresent()&&!powerPart.getCapability(ForgeCapabilities.ENERGY,Direction.UP).isPresent(),"Rear power port orientation is invalid");
            for(int forward:new int[]{3,-1}){for(int side:new int[]{-1,1}){var part=h.getLevel().getBlockEntity(origin.relative(facing,forward).relative(right,side));h.assertTrue(part.getCapability(ForgeCapabilities.FLUID_HANDLER,side<0?right.getOpposite():right).isPresent()&&!part.getCapability(ForgeCapabilities.ENERGY,right).isPresent(),"Lateral port leaks power or lacks fluids");}var top=h.getLevel().getBlockEntity(origin.relative(facing,forward).above(2));h.assertTrue(top.getCapability(ForgeCapabilities.FLUID_HANDLER,Direction.UP).isPresent(),"Missing original top fluid port");}
        }h.succeed();
    }
    @GameTest(template="pwr_vessel",batch="steam_turbine") public static void strictFluidSimulationAndGenerationGuardedViewsCannotMutateAfterRevival(GameTestHelper h){
        var be=place(h,Direction.NORTH);be.setEnergyStored(1000);var energyOptional=be.getCapability(ForgeCapabilities.ENERGY,Direction.SOUTH);var fluidOptional=be.getCapability(ForgeCapabilities.FLUID_HANDLER,Direction.WEST);var energy=energyOptional.orElseThrow(AssertionError::new);var fluid=fluidOptional.orElseThrow(AssertionError::new);
        h.assertTrue(energy.extractEnergy(500,true)==500&&be.getEnergyStored()==1000&&energy.receiveEnergy(500,false)==0,"Generator simulation changed power or allowed input");h.assertTrue(!be.getCapability(ForgeCapabilities.ENERGY,Direction.NORTH).isPresent()&&!be.getCapability(ForgeCapabilities.FLUID_HANDLER,Direction.SOUTH).isPresent(),"Front/rear roles leaked their prohibited capability");
        h.assertTrue(fluid.fill(new FluidStack(ModFluids.STEAM.getSource(),100),FluidAction.SIMULATE)==100&&be.getSteamTank().isEmpty()&&fluid.fill(new FluidStack(ModFluids.STEAM.getSource(),100),FluidAction.EXECUTE)==100&&fluid.fill(new FluidStack(ModFluids.HOTSTEAM.getSource(),1),FluidAction.EXECUTE)==0&&be.getSteamTank().getFill()==100,"Simulated fill changed fluid or incoming compression retyped a nonempty tank");
        be.invalidateCaps();be.reviveCaps();h.assertTrue(!energyOptional.isPresent()&&!fluidOptional.isPresent()&&energy.extractEnergy(500,false)==0&&fluid.fill(new FluidStack(ModFluids.STEAM.getSource(),100),FluidAction.EXECUTE)==0&&be.getEnergyStored()==1000&&be.getSteamTank().getFill()==100,"Captured raw capability revived and mutated turbine resources");h.succeed();
    }
    @GameTest(template="pwr_vessel",batch="steam_turbine",timeoutTicks=80) public static void actualWorldTickersConvertFiniteSteamIntoPersistentRecoverablePower(GameTestHelper h){
        var be=place(h,Direction.NORTH);h.assertTrue(be.transferFluid(ModFluids.STEAM.getSource(),0,1000)==0,"Native input cannot supply the full finite batch");h.runAfterDelay(25,()->{h.assertTrue(be.getSteamTank().isEmpty()&&be.getSpentSteamTank().getFill()==10&&stored(be)==2000,"Actual world ticks failed finite1000STEAM→10SPENT/2000HE conservation");h.succeed();});
    }
    @GameTest(template="pwr_vessel",batch="steam_turbine") public static void footprintObstructionsAndDetachedTicksNeverOverwriteOrLoadTerrain(GameTestHelper h){
        h.setBlock(POS.north(3),Blocks.STONE);var state=ModBlocks.INDUSTRIAL_TURBINE.get().defaultBlockState();h.assertTrue(!state.canSurvive(h.getLevel(),h.absolutePos(POS)),"Industrial placement missed a negative-offset obstruction");var pos=new BlockPos(22_000_000,200,-22_000_000);h.assertTrue(!h.getLevel().hasChunkAt(pos),"No-force turbine fixture is loaded");var detached=new MachineIndustrialTurbineBlockEntity(pos,state);detached.setLevel(h.getLevel());MachineIndustrialTurbineBlockEntity.tick(h.getLevel(),pos,state,detached);h.assertTrue(!h.getLevel().hasChunkAt(pos),"Industrial topology/network discovery loaded absent chunks");h.succeed();
    }
}
