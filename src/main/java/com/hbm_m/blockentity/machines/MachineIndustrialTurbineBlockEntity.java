package com.hbm_m.blockentity.machines;

import com.hbm_m.advancement.ReactorPowerCredit;
import com.hbm_m.api.energy.LongEnergyWrapper;
import com.hbm_m.api.fluids.IFluidStandardTransceiverMK2;
import com.hbm_m.api.fluids.VanillaFluidEquivalence;
import com.hbm_m.block.machines.MachineIndustrialTurbineBlock;
import com.hbm_m.blockentity.BaseMachineBlockEntity;
import com.hbm_m.blockentity.ModBlockEntities;
import com.hbm_m.capability.ModCapabilities;
import com.hbm_m.interfaces.IEnergyModeHolder;
import com.hbm_m.interfaces.IEnergyProvider;
import com.hbm_m.interfaces.IEnergyReceiver;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.inventory.fluid.tank.FluidTank;
import com.hbm_m.recipe.SteamTurbineProcess;
import com.hbm_m.sound.ClientSoundBootstrap;
import com.hbm_m.sound.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import org.jetbrains.annotations.Nullable;

/** Original trait-driven industrial turbine, with persistent lossless electrical and flywheel buffers. */
public class MachineIndustrialTurbineBlockEntity extends BaseMachineBlockEntity implements IEnergyModeHolder,IFluidStandardTransceiverMK2 {
    public static final double LOOP_SOUND_RANGE = 35.0;
    public static final int INPUT_CAPACITY=750_000,OUTPUT_CAPACITY=3_000_000;
    public static final double INDUSTRIAL_EFFICIENCY=1D,CONSUMPTION_PERCENT=.2D;
    public static final long FLYWHEEL_MAX_ENERGY=50_000_000L,BUFFER_CAPACITY=50_000_000L;
    private final FluidTank steamTank,spentSteamTank;
    private final FluidTank[] allTanks,inputs,outputs;
    private long flywheelEnergy,maxPower,lastPowerTarget;
    private double spin;
    private float anim,prevAnim;
    private boolean active,operational,loading,dirty,capsLive=true;
    private int capGeneration,packetTicks;
    private LazyOptional<EnergyPort> nativeEnergy=LazyOptional.empty();
    private LazyOptional<IEnergyStorage> forgeEnergy=LazyOptional.empty();
    private LazyOptional<IFluidHandler> fluids=LazyOptional.empty();
    public MachineIndustrialTurbineBlockEntity(BlockPos pos,BlockState state){
        super(ModBlockEntities.INDUSTRIAL_TURBINE_BE.get(),pos,state,0,BUFFER_CAPACITY,0,BUFFER_CAPACITY);
        steamTank=tank(ModFluids.STEAM.getSource(),INPUT_CAPACITY);spentSteamTank=tank(ModFluids.SPENTSTEAM.getSource(),OUTPUT_CAPACITY);
        allTanks=new FluidTank[]{steamTank,spentSteamTank};inputs=new FluidTank[]{steamTank};outputs=new FluidTank[]{spentSteamTank};rebuildCaps();
    }
    private FluidTank tank(Fluid fluid,int capacity){return new FluidTank(fluid,capacity){@Override public void onContentsChanged(){if(!loading){dirty=true;setChanged();}}};}
    public static void tick(Level level,BlockPos pos,BlockState state,MachineIndustrialTurbineBlockEntity be){
        be.prevAnim=be.anim;
        if(level.isClientSide){float speed=be.spin>=.5?30:(float)(Math.sqrt(Math.max(0,be.spin*2))*30);be.anim+=speed;if(be.anim>=360){be.anim-=360;be.prevAnim-=360;}ClientSoundBootstrap.updateTurbineSound(be, be.spin>0, LOOP_SOUND_RANGE,()->be.createLoopingSoundReflect(ModSounds.LARGE_TURBINE.get()));return;}
        if(be.isRemoved()||!level.hasChunkAt(pos))return;be.ensureNetworkInitialized();be.processTurbine();
        if(++be.packetTicks>=5){be.packetTicks=0;if(be.dirty)be.sendUpdateToClient();be.dirty=false;}
    }
    private final ReactorPowerCredit.Buffer flywheelCredits = new ReactorPowerCredit.Buffer();

    private void processTurbine(){
        var definition=SteamTurbineProcess.resolve(steamTank.getTankType(),INDUSTRIAL_EFFICIENCY);
        if(definition!=null&&steamTank.isEmpty()&&spentSteamTank.isEmpty())configure(definition);
        long room=Math.max(0,FLYWHEEL_MAX_ENERGY-flywheelEnergy);
        var credit = steamTank.reactorPowerCredit();
        var result=SteamTurbineProcess.process(steamTank,spentSteamTank,CONSUMPTION_PERCENT,INDUSTRIAL_EFFICIENCY,room);
        operational=result.operations()>0;
        if(operational){flywheelCredits.added(flywheelEnergy,result.energyGenerated(),credit);flywheelEnergy+=result.energyGenerated();maxPower=definition.energyForOperations((long)Math.ceil((steamTank.getCapacityMb()*CONSUMPTION_PERCENT)/definition.inputAmount()));dirty=true;}
        // Like the original, the 50MHE flywheel determines spool-up and the
        // nominal output target. Unlike the old per-tick powerBuffer, already
        // generated electricity remains available when cables cannot accept it.
        double previousSpin=spin;spin=(double)flywheelEnergy/FLYWHEEL_MAX_ENERGY;
        long target=flywheelEnergy<=0?0:Math.max(1,SteamTurbineProcess.saturatedFloor(Math.max(spin,.05)*Math.max(1,maxPower)));
        lastPowerTarget=Math.min(Math.min(target,flywheelEnergy),Math.max(0,capacity-energy));
        if(lastPowerTarget>0){
            var outputCredit = flywheelCredits.source(flywheelEnergy);
            flywheelEnergy-=lastPowerTarget;
            setEnergyStored(energy+lastPowerTarget);
            if (outputCredit != null) outputCredit.generated(level, lastPowerTarget);
            dirty=true;
        }
        boolean previousActive=active;active=operational||flywheelEnergy>0||lastPowerTarget>0;dirty|=previousActive!=active||previousSpin!=spin;
        if(dirty)setChanged();
    }
    private boolean canConfigure(SteamTurbineProcess.Definition definition){return definition!=null&&(steamTank.isEmpty()||VanillaFluidEquivalence.sameSubstance(steamTank.getStoredFluid(),definition.input()))&&(spentSteamTank.isEmpty()||VanillaFluidEquivalence.sameSubstance(spentSteamTank.getStoredFluid(),definition.output()));}
    private void configure(SteamTurbineProcess.Definition definition){
        if(!canConfigure(definition))return;
        if(steamTank.isEmpty()&&!VanillaFluidEquivalence.sameSubstance(steamTank.getTankType(),definition.input()))steamTank.conform(definition.input());
        if(spentSteamTank.isEmpty()&&!VanillaFluidEquivalence.sameSubstance(spentSteamTank.getTankType(),definition.output()))spentSteamTank.conform(definition.output());
        if(steamTank.isEmpty()&&spentSteamTank.isEmpty()){
            int divisor=definition.input()==ModFluids.HOTSTEAM.getSource()?10:definition.input()==ModFluids.SUPERHOTSTEAM.getSource()?100:definition.input()==ModFluids.ULTRAHOTSTEAM.getSource()?1000:1;
            int in=INPUT_CAPACITY/divisor,out=OUTPUT_CAPACITY/divisor;
            if(steamTank.getCapacityMb()!=in)steamTank.changeTankSize(in);if(spentSteamTank.getCapacityMb()!=out)spentSteamTank.changeTankSize(out);
        }
    }
    public boolean trySetSteamType(Fluid fluid){
        if(level==null||level.isClientSide)return false;var definition=SteamTurbineProcess.resolve(fluid,INDUSTRIAL_EFFICIENCY);
        if(definition==null||!steamTank.isEmpty()||!spentSteamTank.isEmpty())return false;
        configure(definition);dirty=true;setChanged();sendUpdateToClient();return true;
    }
    public boolean cycleSteamType(){var fluid=steamTank.getTankType();return trySetSteamType(fluid==ModFluids.STEAM.getSource()?ModFluids.HOTSTEAM.getSource():fluid==ModFluids.HOTSTEAM.getSource()?ModFluids.SUPERHOTSTEAM.getSource():fluid==ModFluids.SUPERHOTSTEAM.getSource()?ModFluids.ULTRAHOTSTEAM.getSource():ModFluids.STEAM.getSource());}
    private boolean canAccept(Fluid fluid,int pressure){var definition=SteamTurbineProcess.resolve(fluid,INDUSTRIAL_EFFICIENCY);return isLoaded()&&pressure==0&&steamTank.getPressure()==0&&spentSteamTank.getPressure()==0&&canConfigure(definition);}
    private int inputSpaceFor(Fluid fluid){
        if(steamTank.isEmpty()&&spentSteamTank.isEmpty()){int divisor=fluid==ModFluids.HOTSTEAM.getSource()?10:fluid==ModFluids.SUPERHOTSTEAM.getSource()?100:fluid==ModFluids.ULTRAHOTSTEAM.getSource()?1000:1;return INPUT_CAPACITY/divisor;}
        return Math.max(0,steamTank.getCapacityMb()-steamTank.getFill());
    }
    @Override public long getDemand(Fluid fluid,int pressure){return canAccept(fluid,pressure)?inputSpaceFor(fluid):0;}
    @Override public long transferFluid(Fluid fluid,int pressure,long amount){if(amount<=0||!canAccept(fluid,pressure))return amount;var definition=SteamTurbineProcess.resolve(fluid,INDUSTRIAL_EFFICIENCY);configure(definition);return amount-steamTank.fillMb(fluid,(int)Math.min(Integer.MAX_VALUE,amount));}
    @Override public long getFluidAvailable(Fluid fluid,int pressure){return isLoaded()?IFluidStandardTransceiverMK2.super.getFluidAvailable(fluid,pressure):0;}
    @Override public void useUpFluid(Fluid fluid,int pressure,long amount){if(isLoaded()&&amount>0)IFluidStandardTransceiverMK2.super.useUpFluid(fluid,pressure,amount);}
    @Override public boolean canConnect(Fluid fluid,Direction side){return fluidSide(side)&&(SteamTurbineProcess.resolve(fluid,INDUSTRIAL_EFFICIENCY)!=null||VanillaFluidEquivalence.sameSubstance(fluid,spentSteamTank.getTankType()));}
    @Override public boolean canConnectEnergy(Direction side){return side==null||side==getBlockState().getValue(MachineIndustrialTurbineBlock.FACING).getOpposite();}
    private boolean fluidSide(Direction side){return side==null||side.getAxis()!=getBlockState().getValue(MachineIndustrialTurbineBlock.FACING).getAxis();}
    @Override public boolean isLoaded(){return capsLive&&!isRemoved()&&level!=null&&level.hasChunkAt(worldPosition);}
    @Override public int getCurrentMode(){return 2;}
    @Override public FluidTank[] getAllTanks(){return allTanks;}
    @Override public FluidTank[] getReceivingTanks(){return inputs;}
    @Override public FluidTank[] getSendingTanks(){return outputs;}
    public FluidTank[] getInputTanks(){return inputs;}
    public FluidTank[] getOutputTanks(){return outputs;}
    public FluidTank getSteamTank(){return steamTank;}
    public FluidTank getSpentSteamTank(){return spentSteamTank;}
    public Fluid getSelectedFluid(){return steamTank.getTankType();}
    public boolean isActive(){return active;}
    @Override public void setEnergyStored(long energy){super.setEnergyStored(energy);if(!loading)dirty=true;}
    public boolean isOperational(){return operational;}
    public double getSpin(){return spin;}
    public long getFlywheelEnergy(){return flywheelEnergy;}
    public long getFlywheelMaxEnergy(){return FLYWHEEL_MAX_ENERGY;}
    public long getLastPowerTarget(){return lastPowerTarget;}
    public long getMaxPower(){return maxPower;}
    public float getAnim(float partial){return prevAnim+(anim-prevAnim)*partial;}
    public void drops(){}
    private Object createLoopingSoundReflect(SoundEvent sound){try{return Class.forName("com.hbm_m.client.sound.TurbineLoopSoundFactory").getMethod("create",MachineIndustrialTurbineBlockEntity.class,SoundEvent.class).invoke(null,this,sound);}catch(ReflectiveOperationException error){throw new IllegalStateException(error);}}
    private final class EnergyPort implements IEnergyProvider,IEnergyReceiver {
        final int generation=capGeneration;boolean live(){return generation==capGeneration&&isLoaded();}
        @Override public boolean canConnectEnergy(Direction side){return live()&&MachineIndustrialTurbineBlockEntity.this.canConnectEnergy(side);}@Override public long getEnergyStored(){return live()?energy:0;}@Override public long getMaxEnergyStored(){return live()?capacity:0;}@Override public void setEnergyStored(long value){if(live())MachineIndustrialTurbineBlockEntity.this.setEnergyStored(value);}@Override public long getProvideSpeed(){return live()?maxExtract:0;}@Override public long extractEnergy(long amount,boolean simulate){return live()?MachineIndustrialTurbineBlockEntity.this.extractEnergy(amount,simulate):0;}@Override public boolean canExtract(){return live()&&MachineIndustrialTurbineBlockEntity.this.canExtract();}@Override public long getReceiveSpeed(){return 0;}@Override public Priority getPriority(){return Priority.NORMAL;}@Override public long receiveEnergy(long amount,boolean simulate){return 0;}@Override public boolean canReceive(){return false;}
    }
    private final class FluidPort implements IFluidHandler {
        final int generation=capGeneration;boolean live(){return generation==capGeneration&&isLoaded();}
        @Override public int getTanks(){return 2;}@Override public FluidStack getFluidInTank(int index){return live()&&!allTanks[index].isEmpty()?new FluidStack(allTanks[index].getStoredFluid(),allTanks[index].getFill()):FluidStack.EMPTY;}@Override public int getTankCapacity(int index){return allTanks[index].getCapacityMb();}
        @Override public boolean isFluidValid(int index,FluidStack stack){return live()&&index==0&&!stack.isEmpty()&&canAccept(stack.getFluid(),0);}
        @Override public int fill(FluidStack stack,FluidAction action){if(!live()||stack.isEmpty()||!canAccept(stack.getFluid(),0))return 0;int count=Math.min(stack.getAmount(),inputSpaceFor(stack.getFluid()));return action.execute()?count-(int)transferFluid(stack.getFluid(),0,count):count;}
        @Override public FluidStack drain(FluidStack stack,FluidAction action){return stack.isEmpty()||!VanillaFluidEquivalence.sameSubstance(stack.getFluid(),spentSteamTank.getStoredFluid())?FluidStack.EMPTY:drain(stack.getAmount(),action);}
        @Override public FluidStack drain(int amount,FluidAction action){if(!live()||amount<=0||spentSteamTank.isEmpty())return FluidStack.EMPTY;Fluid fluid=spentSteamTank.getStoredFluid();int count=Math.min(amount,spentSteamTank.getFill());return new FluidStack(VanillaFluidEquivalence.forVanillaContainerFill(fluid),action.execute()?spentSteamTank.drainMb(count):count);}
    }
    private void rebuildCaps(){capsLive=true;capGeneration++;var port=new EnergyPort();nativeEnergy=LazyOptional.of(()->port);forgeEnergy=LazyOptional.of(()->new LongEnergyWrapper(port,null));fluids=LazyOptional.of(FluidPort::new);}
    @Override public <T> LazyOptional<T> getMachineCapability(Capability<T> cap,@Nullable Direction side){if(cap==ForgeCapabilities.FLUID_HANDLER)return fluidSide(side)?fluids.cast():LazyOptional.empty();if(cap==ForgeCapabilities.ENERGY)return canConnectEnergy(side)?forgeEnergy.cast():LazyOptional.empty();if(cap==ModCapabilities.HBM_ENERGY_PROVIDER||cap==ModCapabilities.HBM_ENERGY_CONNECTOR)return canConnectEnergy(side)?nativeEnergy.cast():LazyOptional.empty();if(cap==ModCapabilities.HBM_ENERGY_RECEIVER||cap==ForgeCapabilities.ITEM_HANDLER)return LazyOptional.empty();return super.getMachineCapability(cap,side);}
    @Override public void invalidateCaps(){capsLive=false;capGeneration++;nativeEnergy.invalidate();forgeEnergy.invalidate();fluids.invalidate();super.invalidateCaps();}
    @Override public void reviveCaps(){super.reviveCaps();super.onLoad();rebuildCaps();}
    @Override public void setRemoved(){if(level!=null&&level.isClientSide)ClientSoundBootstrap.updateSound(this,false,null);super.setRemoved();}
    @Override public AABB getRenderBoundingBox(){return new AABB(worldPosition.offset(-4,0,-4),worldPosition.offset(5,4,5));}
    @Override protected void saveAdditional(CompoundTag tag){super.saveAdditional(tag);tag.putInt("industrialTurbineVersion",1);steamTank.writeToNBT(tag,"steam");spentSteamTank.writeToNBT(tag,"spent");tag.putBoolean("active",active);tag.putBoolean("operational",operational);tag.putLong("flywheelEnergy",flywheelEnergy);tag.putLong("maxPower",maxPower);tag.putLong("lastPowerTarget",lastPowerTarget);tag.putDouble("spin",spin);}
    @Override public void load(CompoundTag tag){loading=true;try{
        super.load(tag);flywheelCredits.clear();energy=Math.max(0,energy);capacity=Math.max(BUFFER_CAPACITY,Math.max(capacity,energy));steamTank.readFromNBT(tag,"steam");spentSteamTank.readFromNBT(tag,"spent");
        // In particular, never shrink/retype a filled pre-upgrade tank or erase
        // already-stored flywheel/electrical energy during a restart.
        flywheelEnergy=Math.max(0,tag.getLong("flywheelEnergy"));maxPower=Math.max(0,tag.getLong("maxPower"));lastPowerTarget=Math.max(0,tag.getLong("lastPowerTarget"));spin=tag.getDouble("spin");if(!Double.isFinite(spin)||spin<0)spin=(double)flywheelEnergy/FLYWHEEL_MAX_ENERGY;active=tag.getBoolean("active");operational=tag.getBoolean("operational");
    }finally{loading=false;}}
    @Override protected Component getDefaultName(){return Component.translatable("container.hbm_m.industrial_turbine");}
    @Override public Component getDisplayName(){return getDefaultName();}
    @Override protected boolean isItemValidForSlot(int slot,ItemStack stack){return false;}
    @Override public @Nullable AbstractContainerMenu createMenu(int id,Inventory inv,Player player){return null;}
}
