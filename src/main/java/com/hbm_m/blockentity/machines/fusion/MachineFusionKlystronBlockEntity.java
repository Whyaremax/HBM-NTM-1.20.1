package com.hbm_m.blockentity.machines.fusion;

import com.hbm_m.block.machines.fusion.MachineFusionKlystronBlock;
import com.hbm_m.blockentity.ModBlockEntities;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.inventory.fluid.tank.FluidTank;
import com.hbm_m.inventory.menu.FusionKlystronMenu;
import com.hbm_m.sound.ClientSoundBootstrap;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/** Original electrically-paid air-driven ignition source, not a plasma generator. */
public final class MachineFusionKlystronBlockEntity extends FusionMachineBlockEntity {
    public static final long MAX_OUTPUT=1_000_000,MIN_CAPACITY=1_000_000,MAX_CAPACITY=100_000_000;
    public static final int AIR_CONSUMPTION=2500,AIR_CAPACITY=150000,DATA_COUNT=16;
    private final FluidTank air;
    private final FluidTank[] tanks;
    private long outputTarget,output,availableIgnition;
    private boolean recoveryPaused;
    private int packetTicks;
    private int stateVersion=1;
    private float fan,previousFan,fanSpeed;
    private final ContainerData data=new ContainerData(){@Override public int getCount(){return DATA_COUNT;}@Override public int get(int i){if(i<0||i>=16)return 0;long value=i<4?energy:i<8?capacity:i<12?outputTarget:output;return(int)(value>>>(16*(i%4)))&65535;}@Override public void set(int i,int value){}};
    public MachineFusionKlystronBlockEntity(BlockPos pos,BlockState state){super(ModBlockEntities.KLYSTRON_BE.get(),pos,state,1,MIN_CAPACITY);air=makeTank(ModFluids.AIR.getSource(),AIR_CAPACITY);tanks=new FluidTank[]{air};}
    public static void tick(Level level,BlockPos pos,BlockState state,MachineFusionKlystronBlockEntity be){if(level.isClientSide){be.clientTick();return;}if(!be.isLoaded())return;FusionNetworkCoordinator.register(be);if(++be.packetTicks>=5){be.packetTicks=0;if(be.networkDirty){be.sendUpdateToClient();be.networkDirty=false;}}}
    @Override public boolean isFacilityReady(){return checkUniversalStructure();}
    @Override public List<FusionPort> getFusionPorts(){var behind=getBlockState().getValue(MachineFusionKlystronBlock.FACING).getOpposite();return List.of(new FusionPort(worldPosition.relative(behind,4).above(2),behind,FusionPort.Kind.IGNITION_OUTPUT));}
    @Override public void beginFusionTick(long time){long previous=output;capacity=Math.max(Math.max(MIN_CAPACITY,outputTarget*100),energy);chargeFromBatterySlot(0);output=availableIgnition=0;
        if(stateVersion==1&&!recoveryPaused&&outputTarget>0&&air.getFill()<=AIR_CAPACITY&&air.getPressure()==0&&air.getStoredFluid()==ModFluids.AIR.getSource()){
            double factor=Math.min(MachineFusionTorusBlockEntity.getSpeedScaled(capacity,energy),MachineFusionTorusBlockEntity.getSpeedScaled(AIR_CAPACITY,air.getFill()));long power=(long)Math.ceil(outputTarget*factor);int amount=(int)Math.ceil(AIR_CONSUMPTION*factor);
            if(power>0&&amount>0&&energy>=power&&air.getFill()>=amount){setEnergyStored(energy-power);air.drainMb(amount);output=power;if(output<outputTarget/50)output=0;availableIgnition=output;}
        }
        if(previous!=output)markFusionChanged();
    }
    @Override public long drainIgnitionOutput(){long value=availableIgnition;availableIgnition=0;return value;}
    public boolean setOutputTarget(long value){if(level==null||level.isClientSide||value<0||value>MAX_OUTPUT)return false;outputTarget=value;capacity=Math.max(Math.max(MIN_CAPACITY,value*100),energy);markFusionChanged();sendUpdateToClient();return true;}
    public long getOutputTarget(){return outputTarget;}public long getOutput(){return output;}public boolean isActive(){return output>0;}public ContainerData getData(){return data;}public FluidTank getAirTank(){return air;}public FluidTank[] getTanks(){return tanks;}@Override public FluidTank[] getAllTanks(){return tanks;}@Override public FluidTank[] getReceivingTanks(){return recoveryPaused?FluidTank.EMPTY_ARRAY:tanks;}@Override public FluidTank[] getSendingTanks(){return recoveryPaused?tanks:FluidTank.EMPTY_ARRAY;}
    public boolean setRecoveryPaused(boolean value){if(level==null||level.isClientSide||!value&&stateVersion!=1)return false;recoveryPaused=value;output=availableIgnition=0;markFusionChanged();sendUpdateToClient();return true;}public boolean isRecoveryPaused(){return recoveryPaused;}
    public float getFan(float partial){return previousFan+(fan-previousFan)*partial;}public float getFanSpeed(){return fanSpeed;}
    private void clientTick(){previousFan=fan;double mult=MachineFusionTorusBlockEntity.getSpeedScaled(outputTarget,output);fanSpeed=Math.max(0,Math.min(5*(float)mult,fanSpeed+(output>0?.125F*(float)mult:-.125F)));fan+=fanSpeed;if(fan>=360){fan-=360;previousFan-=360;}ClientSoundBootstrap.updateTurbineSound(this,fanSpeed>0,30,()->{try{return Class.forName("com.hbm_m.sound.FusionKlystronSoundInstance").getConstructor(BlockPos.class).newInstance(worldPosition);}catch(ReflectiveOperationException e){throw new IllegalStateException(e);}});}
    @Override protected boolean isItemValidForSlot(int slot,ItemStack stack){return slot==0&&isEnergyProviderItem(stack);}@Override protected boolean canInsertFusionItem(int slot,ItemStack stack){return false;}@Override protected boolean canExtractFusionItem(int slot){return false;}@Override protected int fusionSlotLimit(int slot){return 1;}
    @Override protected Component getDefaultName(){return Component.translatable("container.hbm_m.fusion_klystron");}@Override public Component getDisplayName(){return getDefaultName();}@Override public AbstractContainerMenu createMenu(int id,Inventory inventory,Player player){sendUpdateToClient();return new FusionKlystronMenu(id,inventory,this);}@Override public AABB getRenderBoundingBox(){return new AABB(worldPosition.offset(-5,0,-5),worldPosition.offset(6,5,6));}
    @Override public void saveAdditional(CompoundTag tag){super.saveAdditional(tag);tag.putInt("fusionKlystronVersion",stateVersion);air.writeToNBT(tag,"air");tag.putLong("outputTarget",outputTarget);tag.putLong("output",output);tag.putBoolean("recoveryPaused",recoveryPaused);}
    @Override public void load(CompoundTag source){loading=true;try{var tag=source.copy();super.load(tag);stateVersion=tag.contains("fusionKlystronVersion")?tag.getInt("fusionKlystronVersion"):1;outputTarget=Math.max(0,Math.min(MAX_OUTPUT,tag.getLong("outputTarget")));energy=Math.max(0,Math.min(MAX_CAPACITY,energy));capacity=Math.max(Math.max(MIN_CAPACITY,outputTarget*100),energy);if(tag.contains("air_amount"))tag.putInt("air_max",AIR_CAPACITY);air.readFromNBT(tag,"air");output=Math.max(0,Math.min(MAX_OUTPUT,tag.getLong("output")));availableIgnition=0;recoveryPaused=tag.getBoolean("recoveryPaused")||stateVersion!=1;refreshStructure();}finally{loading=false;}}
    public CompoundTag portableState(){var tag=saveWithoutMetadata();tag.remove("inventory");tag.remove("fusionLastTick");tag.putLong("output",0);return tag;}
}
