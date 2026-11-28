package com.hbm_m.blockentity.machines.fusion;
import com.hbm_m.blockentity.ModBlockEntities;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
public final class MachineFusionCouplerBlockEntity extends FusionAttachmentBlockEntity {
    private long pending,receivedEpoch=Long.MIN_VALUE,drainedEpoch=Long.MIN_VALUE;
    public MachineFusionCouplerBlockEntity(BlockPos pos,BlockState state){super(ModBlockEntities.COUPLER_BE.get(),pos,state);}
    @Override public List<FusionPort> getFusionPorts(){
        var side=getBlockState().getValue(HorizontalDirectionalBlock.FACING).getCounterClockWise();
        return List.of(new FusionPort(worldPosition.relative(side).above(2),side,FusionPort.Kind.IGNITION_OUTPUT),new FusionPort(worldPosition.relative(side,-1).above(2),side.getOpposite(),FusionPort.Kind.PLASMA_INPUT));
    }
    @Override public boolean receivesFusionPower(){return true;}
    @Override public void receiveFusionPower(long plasma,double flux,float r,float g,float b){if(plasma>0&&isFacilityReady()&&getLastFusionTick()!=Long.MIN_VALUE&&receivedEpoch!=getLastFusionTick()){receivedEpoch=getLastFusionTick();pending=plasma;}}
    @Override public long drainIgnitionOutput(){if(!isFacilityReady()||drainedEpoch==getLastFusionTick()||receivedEpoch>=getLastFusionTick())return 0;drainedEpoch=getLastFusionTick();long result=pending;pending=0;return result;}
    @Override public void load(CompoundTag tag){super.load(tag);pending=0;receivedEpoch=drainedEpoch=Long.MIN_VALUE;}
    @Override public void setRemoved(){pending=0;super.setRemoved();}
    @Override public void invalidateCaps(){pending=0;super.invalidateCaps();}
    @Override public void onChunkUnloaded(){pending=0;super.onChunkUnloaded();}
}
