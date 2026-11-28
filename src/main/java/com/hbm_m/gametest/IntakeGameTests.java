package com.hbm_m.gametest;

import com.hbm_m.api.fluids.ForgeFluidHandlerAdapter;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.FluidDuctBlock;
import com.hbm_m.block.machines.MachineIntakeBlock;
import com.hbm_m.blockentity.machines.FluidDuctBlockEntity;
import com.hbm_m.blockentity.machines.MachineIntakeBlockEntity;
import com.hbm_m.inventory.fluid.ModFluids;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraftforge.fluids.capability.templates.FluidTank;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import org.jetbrains.annotations.Nullable;

@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class IntakeGameTests {
    private static final BlockPos POS=new BlockPos(3,1,3);
    private static MachineIntakeBlockEntity place(GameTestHelper h,Direction facing){h.setBlock(POS,Blocks.AIR);h.setBlock(POS,ModBlocks.INTAKE.get().defaultBlockState().setValue(MachineIntakeBlock.FACING,facing));return (MachineIntakeBlockEntity)h.getBlockEntity(POS);}
    private static void tick(MachineIntakeBlockEntity be){MachineIntakeBlockEntity.tick(be.getLevel(),be.getBlockPos(),be.getBlockState(),be);}
    @GameTest(template="pwr_vessel",batch="intake") public static void finiteForgePowerProducesExactlyTwentyCompleteAirBatches(GameTestHelper h){
        var be=place(h,Direction.NORTH);var energy=be.getCapability(ForgeCapabilities.ENERGY,Direction.WEST).orElseThrow(AssertionError::new);var fluid=be.getCapability(ForgeCapabilities.FLUID_HANDLER,Direction.WEST).orElseThrow(AssertionError::new);
        h.assertTrue(energy.receiveEnergy(2000,true)==2000&&be.getEnergyStored()==0&&energy.receiveEnergy(2000,false)==2000,"Intake power simulation/finite input failed");int produced=0;
        for(int batch=0;batch<20;batch++){tick(be);h.assertTrue(be.isActive()&&be.getTank().getFill()==1000,"Intake did not create an atomic1000mB batch");produced+=fluid.drain(1000,FluidAction.EXECUTE).getAmount();}
        tick(be);h.assertTrue(produced==20_000&&be.getEnergyStored()==0&&be.getTank().isEmpty()&&!be.isActive()&&!energy.canExtract()&&energy.extractEnergy(100,false)==0,"Finite2000HE did not produce exactly20000AIR without invented export");h.succeed();
    }
    @GameTest(template="pwr_vessel",batch="intake") public static void fullAndPartiallyDrainedTankNeverSpendPowerOrOverwriteAir(GameTestHelper h){
        var be=place(h,Direction.NORTH);be.setEnergyStored(2000);tick(be);long remaining=be.getEnergyStored();
        for(int i=0;i<20;i++)tick(be);h.assertTrue(be.getTank().getFill()==1000&&be.getEnergyStored()==remaining&&!be.isActive(),"Full air buffer wasted power");
        be.getTank().drainMb(300);tick(be);h.assertTrue(be.getTank().getFill()==700&&be.getEnergyStored()==remaining,"Partial tank was overwritten or silently refilled");
        be.getTank().drainMb(700);tick(be);h.assertTrue(be.getTank().getFill()==1000&&be.getEnergyStored()==remaining-100&&be.isActive(),"Empty tank did not restart exactly one paid batch");h.succeed();
    }
    @GameTest(template="pwr_vessel",batch="intake") public static void everyOrientationHasEightExteriorHorizontalPortsAndNoVerticalAccess(GameTestHelper h){
        for(var facing:Direction.Plane.HORIZONTAL){
            var be=place(h,facing);var origin=be.getBlockPos();var right=facing.getClockWise();var behind=facing.getOpposite();var footprint=java.util.Set.of(origin,origin.relative(right),origin.relative(behind),origin.relative(right).relative(behind));int exterior=0;
            for(var pos:footprint){var part=h.getLevel().getBlockEntity(pos);h.assertTrue(part!=null,"Intake footprint lacks a real part");for(var vertical:new Direction[]{Direction.UP,Direction.DOWN})h.assertTrue(!part.getCapability(ForgeCapabilities.ENERGY,vertical).isPresent()&&!part.getCapability(ForgeCapabilities.FLUID_HANDLER,vertical).isPresent(),"Intake exposes prohibited vertical automation");
                for(var side:Direction.Plane.HORIZONTAL)if(!footprint.contains(pos.relative(side))){h.assertTrue(part.getCapability(ForgeCapabilities.ENERGY,side).isPresent()&&part.getCapability(ForgeCapabilities.FLUID_HANDLER,side).isPresent(),"Missing rotated exterior energy/fluid port");exterior++;}
            }h.assertTrue(exterior==8,"Intake footprint is not original2x2x1");
        }h.succeed();
    }
    @GameTest(template="pwr_vessel",batch="intake") public static void forgeAndNativeExtractionCannotFillOrLoseTheFinalAirBatch(GameTestHelper h){
        var be=place(h,Direction.NORTH);be.setEnergyStored(100);tick(be);var fluid=be.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);
        h.assertTrue(fluid.fill(new FluidStack(Fluids.WATER,1000),FluidAction.EXECUTE)==0&&fluid.fill(new FluidStack(ModFluids.AIR.getSource(),1000),FluidAction.EXECUTE)==0,"Intake accepts external fluid input");
        h.assertTrue(fluid.drain(1000,FluidAction.SIMULATE).getAmount()==1000&&be.getTank().getFill()==1000,"Simulated air drain mutated the buffer");
        var bridge=new ForgeFluidHandlerAdapter(h.getLevel(),be.getBlockPos(),Direction.WEST,ModFluids.AIR.getSource());h.assertTrue(bridge.getFluidAvailable(ModFluids.AIR.getSource(),0)==1000,"Forge/native bridge cannot see intake air");bridge.useUpFluid(ModFluids.AIR.getSource(),0,1000);
        h.assertTrue(be.getTank().isEmpty()&&be.getFluidAvailable(ModFluids.AIR.getSource(),0)==0&&be.getEnergyStored()==0,"Full bridge extraction lost identity or replayed air");h.succeed();
    }
    @GameTest(template="pwr_vessel",batch="intake") public static void savedAirEnergyAndGenerationGuardedCapabilitiesRemainConservative(GameTestHelper h){
        var be=place(h,Direction.NORTH);be.setEnergyStored(300);tick(be);be.getTank().drainMb(250);var snapshot=be.saveWithFullMetadata();
        var restored=new MachineIntakeBlockEntity(be.getBlockPos(),be.getBlockState());restored.setLevel(h.getLevel());restored.load(snapshot);tick(restored);
        h.assertTrue(restored.getEnergyStored()==200&&restored.getTank().getFill()==750&&!restored.isActive(),"Restored partial air/energy was overwritten or charged again");
        var energyOptional=be.getCapability(ForgeCapabilities.ENERGY);var fluidOptional=be.getCapability(ForgeCapabilities.FLUID_HANDLER);var energy=energyOptional.orElseThrow(AssertionError::new);var fluid=fluidOptional.orElseThrow(AssertionError::new);
        be.invalidateCaps();be.reviveCaps();h.assertTrue(!energyOptional.isPresent()&&!fluidOptional.isPresent()&&energy.receiveEnergy(100,false)==0&&fluid.drain(1000,FluidAction.EXECUTE).isEmpty(),"Stale raw intake capabilities revived and mutated stored resources");h.succeed();
    }
    private static final class ExternalSink extends BlockEntity {
        final FluidTank tank;
        final LazyOptional<IFluidHandler> fluid;
        ExternalSink(BlockPos pos,boolean bidirectional){
            super(BlockEntityType.CHEST,pos,Blocks.CHEST.defaultBlockState());
            tank=new FluidTank(20_000,stack->stack.getFluid()==ModFluids.AIR.getSource()){
                @Override public FluidStack drain(FluidStack resource,FluidAction action){return bidirectional?super.drain(resource,action):FluidStack.EMPTY;}
                @Override public FluidStack drain(int amount,FluidAction action){return bidirectional?super.drain(amount,action):FluidStack.EMPTY;}
            };
            fluid=LazyOptional.of(()->tank);
        }
        @Override public <T> LazyOptional<T> getCapability(Capability<T> cap,@Nullable Direction side){return cap==ForgeCapabilities.FLUID_HANDLER?fluid.cast():super.getCapability(cap,side);}
        @Override public void invalidateCaps(){fluid.invalidate();super.invalidateCaps();}
    }
    @GameTest(template="pwr_vessel",batch="intake",timeoutTicks=120) public static void actualNativeDuctDeliversFiniteAirIntoAForgeOnlyExternalTank(GameTestHelper h){
        // A tank face configured for input cannot re-export its own contents.
        // This is the ordinary high-throughput production arrangement.
        nativeDuctFixture(h,false,70);
    }
    @GameTest(template="pwr_vessel",batch="intake",timeoutTicks=1400) public static void bidirectionalExternalBufferEquilibratesWithoutLosingAnyPaidAir(GameTestHelper h){
        // The legacy shared-provider/receiver balancer also moves the buffer's
        // own stored air. It proportionally drains the source more slowly as
        // this bidirectional buffer fills; this is redistribution, not loss.
        // Keep that distinct, slower configuration covered without changing
        // the global balancer or weakening the exact final material contract.
        nativeDuctFixture(h,true,1200);
    }
    private static void nativeDuctFixture(GameTestHelper h,boolean bidirectional,int delay){
        var be=place(h,Direction.NORTH);var sinkRelative=POS.west(2);h.setBlock(sinkRelative,Blocks.CHEST);var sink=new ExternalSink(h.absolutePos(sinkRelative),bidirectional);h.getLevel().setBlockEntity(sink);
        var pipeRelative=POS.west();h.setBlock(pipeRelative,ModBlocks.FLUID_DUCT.get());var pipe=(FluidDuctBlockEntity)h.getBlockEntity(pipeRelative);pipe.setFluidType(ModFluids.AIR.getSource());var pipeBlock=(FluidDuctBlock)ModBlocks.FLUID_DUCT.get();h.getLevel().setBlockAndUpdate(pipe.getBlockPos(),pipeBlock.getConnectionState(h.getLevel(),pipe.getBlockPos()));
        var power=be.getCapability(ForgeCapabilities.ENERGY,Direction.NORTH).orElseThrow(AssertionError::new);h.assertTrue(power.receiveEnergy(2000,false)==2000,"Actual intake network lacks finite input power");
        if(bidirectional)h.runAfterDelay(70,()->{
            long accounted=be.getEnergyStored()*10+be.getTank().getFill()+sink.tank.getFluidAmount();
            h.assertTrue(accounted==20_000&&sink.tank.getFluidAmount()>0,"Bidirectional buffer lost material while equilibrating: accounted="+accounted+", sink="+sink.tank.getFluidAmount()+", sourceAir="+be.getTank().getFill()+", energy="+be.getEnergyStored());
        });
        h.runAfterDelay(delay,()->{h.assertTrue(sink.tank.getFluidAmount()==20_000&&be.getEnergyStored()==0&&be.getTank().isEmpty(),"Actual native duct did not preserve2000HE→20000AIR into a Forge-only external tank: bidirectional="+bidirectional+", sink="+sink.tank.getFluidAmount()+", sourceAir="+be.getTank().getFill()+", energy="+be.getEnergyStored()+", nativeAvailable="+be.getFluidAvailable(ModFluids.AIR.getSource(),0)+", pipe="+pipe.getBlockState());h.succeed();});
    }
    @GameTest(template="pwr_vessel",batch="intake") public static void obstructionAndDetachedTicksNeverOverwriteBlocksOrForceChunks(GameTestHelper h){
        h.setBlock(POS.east(),Blocks.STONE);var state=ModBlocks.INTAKE.get().defaultBlockState();h.assertTrue(!state.canSurvive(h.getLevel(),h.absolutePos(POS)),"Intake placement overwrites a solid footprint neighbor");
        var pos=new BlockPos(24_000_000,200,-24_000_000);h.assertTrue(!h.getLevel().hasChunkAt(pos),"No-force intake fixture is loaded");var detached=new MachineIntakeBlockEntity(pos,state);detached.setEnergyStored(100);detached.setLevel(h.getLevel());MachineIntakeBlockEntity.tick(h.getLevel(),pos,state,detached);h.assertTrue(!h.getLevel().hasChunkAt(pos)&&detached.getTank().isEmpty(),"Detached intake tick loaded terrain or fabricated an untracked air batch");h.succeed();
    }
}
