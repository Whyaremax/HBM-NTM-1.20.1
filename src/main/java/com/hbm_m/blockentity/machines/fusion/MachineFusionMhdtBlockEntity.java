package com.hbm_m.blockentity.machines.fusion;

import com.hbm_m.blockentity.ModBlockEntities;
import com.hbm_m.config.ModClothConfig;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.inventory.fluid.tank.FluidTank;
import com.hbm_m.sound.ClientSoundBootstrap;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/** Converts plasma pulses into buffered, exportable electricity. */
public final class MachineFusionMhdtBlockEntity extends FusionMachineBlockEntity {
    public static final int COOLANT_USE=50,TANK_CAPACITY=4000;
    public static final long ENERGY_CAPACITY = 2 * FusionMhdtPower.MAX_OUTPUT;
    private final FluidTank[] tanks,inputs,outputs;
    private int stateVersion=1,packetTicks;
    private boolean recoveryPaused,connectedDisplay;
    private long plasmaEnergySync,lastGeneratedPower,receivedEpoch=Long.MIN_VALUE;
    private float rotor,previousRotor,rotorSpeed;

    public MachineFusionMhdtBlockEntity(BlockPos pos,BlockState state){
        super(ModBlockEntities.MHDT_BE.get(),pos,state,0,ENERGY_CAPACITY,0,FusionMhdtPower.MAX_OUTPUT);
        tanks=new FluidTank[]{makeTank(ModFluids.PERFLUOROMETHYL_COLD.getSource(),TANK_CAPACITY),makeTank(ModFluids.PERFLUOROMETHYL.getSource(),TANK_CAPACITY)};
        inputs=new FluidTank[]{tanks[0]};outputs=new FluidTank[]{tanks[1]};
    }
    @Override protected boolean acceptsFusionEnergy(){return false;}
    @Override protected boolean providesFusionEnergy(){return true;}
    @Override protected long getFusionEnergyProvideSpeed(){return FusionMhdtPower.MAX_OUTPUT;}
    @Override public boolean isFacilityReady(){return tanks!=null&&checkUniversalStructure();}
    @Override public boolean receivesFusionPower(){return true;}
    @Override public List<FusionPort> getFusionPorts(){var facing=getBlockState().getValue(HorizontalDirectionalBlock.FACING);return List.of(new FusionPort(worldPosition.relative(facing,-6).above(2),facing.getOpposite(),FusionPort.Kind.PLASMA_INPUT));}
    private boolean validState(){return stateVersion==1&&tanks[0].getPressure()==0&&tanks[1].getPressure()==0&&tanks[0].getTankType()==ModFluids.PERFLUOROMETHYL_COLD.getSource()&&tanks[1].getTankType()==ModFluids.PERFLUOROMETHYL.getSource()&&tanks[0].getFill()<=TANK_CAPACITY&&tanks[1].getFill()<=TANK_CAPACITY;}
    public boolean isCool(){return validState()&&tanks[0].getFill()>=COOLANT_USE&&TANK_CAPACITY-tanks[1].getFill()>=COOLANT_USE;}
    public static long configuredMinimumPlasma(){return Math.max(1,Math.min(FusionMhdtPower.MAX_PLASMA,ModClothConfig.get().fusionMhdtMinimumPlasma));}
    public long getMinimumPlasma(){return configuredMinimumPlasma();}
    public boolean hasMinimumPlasma(){return plasmaEnergySync>=getMinimumPlasma();}
    public boolean isActive(){return lastGeneratedPower>0;}
    public boolean isConnected(){return level!=null&&(level.isClientSide?connectedDisplay:FusionNetworkCoordinator.isConnected(this));}
    @Override public void beginFusionTick(long time){
        if(plasmaEnergySync!=0||lastGeneratedPower!=0){plasmaEnergySync=lastGeneratedPower=0;markFusionChanged();}
        boolean connected=FusionNetworkCoordinator.isConnected(this);if(connected!=connectedDisplay){connectedDisplay=connected;markFusionChanged();}
    }
    @Override public void receiveFusionPower(long plasma,double flux,float r,float g,float b){
        convertPlasma(plasma, FusionMhdtPower.MAX_OUTPUT);
    }
    @Override public void receiveFusionPulse(FusionPlasmaPulse pulse) {
        convertPlasma(pulse.plasma(), pulse.electricalLimit());
    }
    private void convertPlasma(long plasma, long electricalLimit) {
        if(level==null||level.isClientSide||!isFacilityReady()||getLastFusionTick()!=level.getGameTime()||receivedEpoch==getLastFusionTick())return;
        // An attempted delivery belongs to this epoch even when cooling/storage blocks it.
        receivedEpoch=getLastFusionTick();plasmaEnergySync=Math.max(0,Math.min(FusionMhdtPower.MAX_PLASMA,plasma));markFusionChanged();
        long generated=FusionMhdtPower.energyForPulse(plasma,getMinimumPlasma(),electricalLimit);
        if(generated<=0||recoveryPaused||!isCool()||generated>capacity-energy)return;
        int accepted=tanks[1].fillNativeMb(ModFluids.PERFLUOROMETHYL.getSource(),0,COOLANT_USE);
        if(accepted!=COOLANT_USE)throw new IllegalStateException("MHD coolant transaction changed after validation");
        tanks[0].drainMb(COOLANT_USE);setEnergyStored(energy+generated);lastGeneratedPower=generated;markFusionChanged();
    }
    public static void tick(Level level,BlockPos pos,BlockState state,MachineFusionMhdtBlockEntity be){
        if(level.isClientSide){be.clientTick();return;}if(!be.isLoaded())return;
        FusionNetworkCoordinator.register(be);be.ensureNetworkInitialized();
        if(be.isFacilityReady()){
            var facing=state.getValue(HorizontalDirectionalBlock.FACING);var right=facing.getClockWise();
            BlockPos[] adjacent={pos.relative(facing,4).relative(right,4),pos.relative(facing,4).relative(right,-4),pos.relative(facing,8).above()};
            var sides=new net.minecraft.core.Direction[]{right,right.getOpposite(),facing};
            for(int i=0;i<adjacent.length;i++){
                if(!be.recoveryPaused&&be.validState())be.trySubscribe(ModFluids.PERFLUOROMETHYL_COLD.getSource(),level,adjacent[i],sides[i]);
                for(var tank:be.getSendingTanks())if(!tank.isEmpty())be.tryProvide(tank,level,adjacent[i],sides[i]);
            }
        }
        if(++be.packetTicks>=5){be.packetTicks=0;if(be.networkDirty){be.networkDirty=false;be.sendUpdateToClient();}}
    }
    public boolean isRecoveryPaused(){return recoveryPaused;}
    public boolean setRecoveryPaused(boolean paused){
        if(level==null||level.isClientSide||!paused&&stateVersion!=1)return false;
        if(!paused){if(tanks[0].isEmpty())tanks[0].withPressure(0).conform(ModFluids.PERFLUOROMETHYL_COLD.getSource());if(tanks[1].isEmpty())tanks[1].withPressure(0).conform(ModFluids.PERFLUOROMETHYL.getSource());}
        recoveryPaused=paused;lastGeneratedPower=0;markFusionChanged();sendUpdateToClient();return true;
    }
    public FluidTank[] getTanks(){return tanks;}
    @Override public FluidTank[] getAllTanks(){return tanks;}
    @Override public FluidTank[] getReceivingTanks(){return !recoveryPaused&&validState()?inputs:FluidTank.EMPTY_ARRAY;}
    @Override public FluidTank[] getSendingTanks(){return recoveryPaused?tanks:outputs;}
    public long getPlasmaEnergySync(){return plasmaEnergySync;}
    public long getLastGeneratedPower(){return lastGeneratedPower;}
    public long getGeneratedPower(){return lastGeneratedPower;}
    public float getRotor(float partial){return previousRotor+(rotor-previousRotor)*partial;}
    public float getRotorSpeed(){return rotorSpeed;}
    private void clientTick(){
        previousRotor=rotor;rotorSpeed=Math.max(0,Math.min(hasMinimumPlasma()?15:10,rotorSpeed+(isActive()?.125F:-.125F)));rotor+=rotorSpeed;if(rotor>=360){rotor-=360;previousRotor-=360;}
        boolean audible=false;try{audible=rotorSpeed>0&&(Boolean)Class.forName("com.hbm_m.sound.FusionMhdtSoundInstance").getMethod("listenerInRange",BlockPos.class).invoke(null,worldPosition);}catch(ReflectiveOperationException e){throw new IllegalStateException(e);}
        ClientSoundBootstrap.updateSound(this,audible,()->{try{return Class.forName("com.hbm_m.sound.FusionMhdtSoundInstance").getConstructor(BlockPos.class).newInstance(worldPosition);}catch(ReflectiveOperationException e){throw new IllegalStateException(e);}});
    }
    @Override public void invalidateCaps(){lastGeneratedPower=plasmaEnergySync=0;super.invalidateCaps();}
    @Override public void onChunkUnloaded(){lastGeneratedPower=plasmaEnergySync=0;if(level!=null&&level.isClientSide)ClientSoundBootstrap.updateSound(this,false,null);super.onChunkUnloaded();}
    @Override public void setRemoved(){if(level!=null&&level.isClientSide)ClientSoundBootstrap.updateSound(this,false,null);super.setRemoved();}
    @Override protected boolean isItemValidForSlot(int slot,ItemStack stack){return false;}
    @Override protected Component getDefaultName(){return getBlockState().getBlock().getName();}
    @Override public Component getDisplayName(){return getDefaultName();}
    @Override public AbstractContainerMenu createMenu(int id,Inventory inventory,Player player){return null;}
    @Override public AABB getRenderBoundingBox(){return new AABB(worldPosition.offset(-9,0,-9),worldPosition.offset(10,6,10));}
    @Override public void saveAdditional(CompoundTag tag){super.saveAdditional(tag);tag.putInt("fusionMhdtVersion",stateVersion);tag.putBoolean("recoveryPaused",recoveryPaused);tag.putLong("mhdtReceivedEpoch",receivedEpoch);tag.putBoolean("fusionConnectedDisplay",connectedDisplay);tanks[0].writeToNBT(tag,"cold");tanks[1].writeToNBT(tag,"warm");}
    @Override public void load(CompoundTag source){loading=true;try{var tag=source.copy();super.load(tag);stateVersion=tag.contains("fusionMhdtVersion")?tag.getInt("fusionMhdtVersion"):1;capacity=ENERGY_CAPACITY;energy=Math.max(0,Math.min(ENERGY_CAPACITY,energy));for(int i=0;i<2;i++){String prefix=i==0?"cold":"warm";if(tag.contains(prefix+"_amount"))tag.putInt(prefix+"_max",TANK_CAPACITY);tanks[i].readFromNBT(tag,prefix);}recoveryPaused=tag.getBoolean("recoveryPaused")||!validState();receivedEpoch=tag.contains("mhdtReceivedEpoch")?tag.getLong("mhdtReceivedEpoch"):Long.MIN_VALUE;plasmaEnergySync=lastGeneratedPower=0;connectedDisplay=tag.getBoolean("fusionConnectedDisplay");}finally{loading=false;}}
    public CompoundTag portableState(){var tag=saveWithoutMetadata();tag.remove("fusionLastTick");tag.remove("mhdtReceivedEpoch");tag.remove("inventory");return tag;}
    @Override public CompoundTag getUpdateTag(){var tag=super.getUpdateTag();tag.putLong("mhdtPlasmaDisplay",plasmaEnergySync);tag.putLong("mhdtGeneratedDisplay",lastGeneratedPower);return tag;}
    @Override public void handleUpdateTag(CompoundTag tag){super.handleUpdateTag(tag);plasmaEnergySync=Math.max(0,tag.getLong("mhdtPlasmaDisplay"));lastGeneratedPower=Math.max(0,tag.getLong("mhdtGeneratedDisplay"));}
    /** Ordinary BE packets must restore client visuals just like initial chunk tags. Disk load still discards pulses. */
    @Override public void onDataPacket(net.minecraft.network.Connection connection,net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket packet){
        if(level!=null&&level.isClientSide){var tag=com.hbm_m.platform.PlatformHooks.getItemTag(packet);if(tag!=null)handleUpdateTag(tag);}
    }
}
