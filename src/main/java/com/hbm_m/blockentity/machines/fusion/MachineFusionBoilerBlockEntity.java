package com.hbm_m.blockentity.machines.fusion;

import com.hbm_m.api.fluids.VanillaFluidEquivalence;
import com.hbm_m.blockentity.ModBlockEntities;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.inventory.fluid.tank.FluidTank;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Source water -> superhot steam, 200TU per mB; an unaccepted pulse is never banked. */
public final class MachineFusionBoilerBlockEntity extends FusionAttachmentBlockEntity {
    public static final int CAPACITY=32_000;
    public static final int HEAT_PER_MB=200;
    private final FluidTank[] tanks;
    private long plasmaEnergySync,receivedEpoch=Long.MIN_VALUE;
    private int stateVersion=1;
    private boolean recoveryPaused;
    public MachineFusionBoilerBlockEntity(BlockPos pos,BlockState state){
        super(ModBlockEntities.FUSION_BOILER_BE.get(),pos,state);
        tanks=new FluidTank[]{makeTank(net.minecraft.world.level.material.Fluids.WATER,CAPACITY),makeTank(ModFluids.SUPERHOTSTEAM.getSource(),CAPACITY)};
    }
    private boolean validState(){return stateVersion==1&&tanks[0].getPressure()==0&&tanks[1].getPressure()==0
            &&VanillaFluidEquivalence.sameSubstance(tanks[0].getTankType(),net.minecraft.world.level.material.Fluids.WATER)
            &&tanks[1].getTankType()==ModFluids.SUPERHOTSTEAM.getSource()&&tanks[0].getFill()<=CAPACITY&&tanks[1].getFill()<=CAPACITY;}
    @Override public boolean isFacilityReady(){return tanks!=null&&super.isFacilityReady();}
    public boolean isRecoveryPaused(){return recoveryPaused;}
    public void setRecoveryPaused(boolean paused){
        if(!paused&&stateVersion!=1)return;
        if(!paused){
            if(tanks[0].isEmpty())tanks[0].withPressure(0).conform(net.minecraft.world.level.material.Fluids.WATER);
            if(tanks[1].isEmpty())tanks[1].withPressure(0).conform(ModFluids.SUPERHOTSTEAM.getSource());
        }
        recoveryPaused=paused;markFusionChanged();
    }
    @Override public List<FusionPort> getFusionPorts(){var facing=getBlockState().getValue(HorizontalDirectionalBlock.FACING);return List.of(new FusionPort(worldPosition.relative(facing,-4).above(2),facing.getOpposite(),FusionPort.Kind.PLASMA_INPUT));}
    @Override public boolean receivesFusionPower(){return true;}
    @Override public void beginFusionTick(long time){super.beginFusionTick(time);if(plasmaEnergySync!=0){plasmaEnergySync=0;markFusionChanged();}}
    @Override public void receiveFusionPower(long plasma,double flux,float r,float g,float b){
        if(plasma<=0||recoveryPaused||!validState()||!isFacilityReady()||getLastFusionTick()==Long.MIN_VALUE||receivedEpoch==getLastFusionTick())return;
        receivedEpoch=getLastFusionTick();plasmaEnergySync=plasma;
        int amount=(int)Math.min(plasma/HEAT_PER_MB,Math.min(tanks[0].getFill(),Math.max(0,CAPACITY-tanks[1].getFill())));
        if(amount>0){
            int accepted=tanks[1].fillNativeMb(ModFluids.SUPERHOTSTEAM.getSource(),0,amount);tanks[0].drainMb(accepted);
            if(accepted>0&&level.random.nextInt(200)==0)level.playSound(null,worldPosition.above(2),com.hbm_m.sound.ModSounds.BOILER_GROAN.get(),net.minecraft.sounds.SoundSource.BLOCKS,2.5F,1);
        }
        markFusionChanged();
    }
    public static void tick(Level level,BlockPos pos,BlockState state,MachineFusionBoilerBlockEntity be){
        if(level.isClientSide)return;
        if(be.isFacilityReady()){
            var front=state.getValue(HorizontalDirectionalBlock.FACING);var side=front.getClockWise();
            for(int longitudinal:new int[]{-1,2})for(int sign:new int[]{-1,1}){
                var outward=sign==1?side:side.getOpposite();var adjacent=pos.relative(front,longitudinal).relative(outward,2);
                if(!be.recoveryPaused&&be.validState())be.trySubscribe(net.minecraft.world.level.material.Fluids.WATER,level,adjacent,outward);
                for(var tank:be.getSendingTanks())if(tank.getFill()>0)be.tryProvide(tank,level,adjacent,outward);
            }
        }
        if(be.networkDirty&&level.getGameTime()%5==0){be.networkDirty=false;be.sendUpdateToClient();}
    }
    public FluidTank[] getTanks(){return tanks;}
    @Override public FluidTank[] getAllTanks(){return tanks;}
    @Override public FluidTank[] getReceivingTanks(){return !recoveryPaused&&validState()?new FluidTank[]{tanks[0]}:new FluidTank[0];}
    @Override public FluidTank[] getSendingTanks(){return recoveryPaused?new FluidTank[]{tanks[0],tanks[1]}:new FluidTank[]{tanks[1]};}
    public long getPlasmaEnergySync(){return plasmaEnergySync;}
    @Override public void saveAdditional(CompoundTag tag){super.saveAdditional(tag);tag.putInt("fusion_boiler_version",stateVersion);tag.putBoolean("recoveryPaused",recoveryPaused);tanks[0].writeToNBT(tag,"water");tanks[1].writeToNBT(tag,"steam");}
    @Override public void load(CompoundTag tag){loading=true;try{super.load(tag);stateVersion=tag.contains("fusion_boiler_version")?tag.getInt("fusion_boiler_version"):1;readTank(tag,"water",tanks[0]);readTank(tag,"steam",tanks[1]);recoveryPaused=tag.getBoolean("recoveryPaused")||!validState();receivedEpoch=Long.MIN_VALUE;plasmaEnergySync=0;}finally{loading=false;}}
    private static void readTank(CompoundTag tag,String prefix,FluidTank tank){var normalized=tag.copy();normalized.putInt(prefix+"_max",CAPACITY);tank.readFromNBT(normalized,prefix);}
    public CompoundTag portableState(){var tag=saveWithoutMetadata();tag.remove("fusionLastTick");return tag;}
    @Override public CompoundTag getUpdateTag(){var tag=super.getUpdateTag();tag.putLong("plasma_display",plasmaEnergySync);return tag;}
    @Override public void handleUpdateTag(CompoundTag tag){super.handleUpdateTag(tag);plasmaEnergySync=Math.max(0,tag.getLong("plasma_display"));}
}
