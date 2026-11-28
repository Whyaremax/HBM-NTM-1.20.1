package com.hbm_m.blockentity.machines;

import com.hbm_m.api.energy.LongEnergyWrapper;
import com.hbm_m.api.fluids.IFluidConnectorMK2;
import com.hbm_m.api.fluids.IFluidStandardSenderMK2;
import com.hbm_m.api.fluids.VanillaFluidEquivalence;
import com.hbm_m.block.machines.MachineIntakeBlock;
import com.hbm_m.blockentity.BaseMachineBlockEntity;
import com.hbm_m.blockentity.ModBlockEntities;
import com.hbm_m.capability.ModCapabilities;
import com.hbm_m.interfaces.IEnergyProvider;
import com.hbm_m.interfaces.IEnergyReceiver;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.inventory.fluid.tank.FluidTank;
import com.hbm_m.sound.ClientSoundBootstrap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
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

/** Atomic100HE→1000mB AIR only while empty; no legacy full-tank power waste or partial overwrite. */
public final class MachineIntakeBlockEntity extends BaseMachineBlockEntity implements IFluidStandardSenderMK2 {
    public static final int AIR_CAPACITY=1000;
    public static final long MAX_POWER=2000,BATCH_POWER=100;
    private final FluidTank air;
    private final FluidTank[] tanks;
    private boolean active,dirty,loading,capsLive=true;
    private int capGeneration,packetTicks;
    private float fan,previousFan;
    private LazyOptional<EnergyPort> energyCap=LazyOptional.empty();
    private LazyOptional<IEnergyStorage> forgeCap=LazyOptional.empty();
    private LazyOptional<IFluidHandler> fluidCap=LazyOptional.empty();
    public MachineIntakeBlockEntity(BlockPos pos,BlockState state){super(ModBlockEntities.INTAKE_BE.get(),pos,state,0,MAX_POWER,MAX_POWER);air=new FluidTank(ModFluids.AIR.getSource(),AIR_CAPACITY){@Override public void onContentsChanged(){if(!loading){dirty=true;setChanged();}}};tanks=new FluidTank[]{air};rebuildCaps();}
    public static void tick(Level level,BlockPos pos,BlockState state,MachineIntakeBlockEntity be){
        be.previousFan=be.fan;
        if(level.isClientSide){if(be.active){be.fan+=45;if(be.fan>=360){be.fan-=360;be.previousFan-=360;}}ClientSoundBootstrap.updateSound(be,be.active,be::newLoopSound);return;}
        if(be.isRemoved()||!level.hasChunkAt(pos))return;be.ensureNetworkInitialized();boolean wasActive=be.active;be.active=false;
        if(be.energy>=BATCH_POWER&&be.air.isEmpty()&&VanillaFluidEquivalence.sameSubstance(be.air.getTankType(),ModFluids.AIR.getSource())){
            int produced=be.air.fillMb(ModFluids.AIR.getSource(),AIR_CAPACITY);if(produced==AIR_CAPACITY){be.setEnergyStored(be.energy-BATCH_POWER);be.active=true;}
        }
        Direction forward=state.getValue(MachineIntakeBlock.FACING);
        for(var side:new Direction[]{forward,forward.getCounterClockWise()}){
            var neighbor=pos.relative(side);if(!level.hasChunkAt(neighbor))continue;
            if(level.getBlockEntity(neighbor) instanceof IFluidConnectorMK2)be.tryProvide(be.air,level,neighbor,side);
        }
        be.dirty|=wasActive!=be.active;if(be.dirty)be.setChanged();
        if(wasActive!=be.active){be.sendUpdateToClient();be.dirty=false;}
        if(++be.packetTicks>=5){be.packetTicks=0;if(be.dirty)be.sendUpdateToClient();be.dirty=false;}
    }
    public boolean isActive(){return active;}
    public float getFanRotation(float partial){return previousFan+(fan-previousFan)*partial;}
    public FluidTank getTank(){return air;}
    public FluidTank getAirTank(){return air;}
    @Override public FluidTank[] getAllTanks(){return tanks;}
    @Override public FluidTank[] getSendingTanks(){return tanks;}
    @Override public boolean isLoaded(){return capsLive&&!isRemoved()&&level!=null&&level.hasChunkAt(worldPosition);}
    @Override public boolean canConnect(Fluid fluid,Direction side){return horizontal(side)&&VanillaFluidEquivalence.sameSubstance(fluid,ModFluids.AIR.getSource());}
    @Override public boolean canConnectEnergy(Direction side){return horizontal(side);}
    private static boolean horizontal(Direction side){return side==null||side.getAxis().isHorizontal();}
    @Override public long getFluidAvailable(Fluid fluid,int pressure){return isLoaded()&&pressure==0&&VanillaFluidEquivalence.sameSubstance(fluid,ModFluids.AIR.getSource())?air.getFill():0;}
    @Override public void useUpFluid(Fluid fluid,int pressure,long amount){if(amount>0&&getFluidAvailable(fluid,pressure)>0)air.drainMb((int)Math.min(amount,Integer.MAX_VALUE));}
    private final class EnergyPort implements IEnergyReceiver,IEnergyProvider {
        final int generation=capGeneration;boolean live(){return generation==capGeneration&&isLoaded();}
        @Override public boolean canConnectEnergy(Direction side){return live()&&horizontal(side);}@Override public long getEnergyStored(){return live()?energy:0;}@Override public long getMaxEnergyStored(){return live()?capacity:0;}@Override public void setEnergyStored(long value){if(live())MachineIntakeBlockEntity.this.setEnergyStored(value);}@Override public long getReceiveSpeed(){return live()?maxReceive:0;}@Override public Priority getPriority(){return Priority.NORMAL;}@Override public long receiveEnergy(long amount,boolean simulate){return live()?MachineIntakeBlockEntity.this.receiveEnergy(amount,simulate):0;}@Override public boolean canReceive(){return live()&&MachineIntakeBlockEntity.this.canReceive();}@Override public long getProvideSpeed(){return 0;}@Override public long extractEnergy(long amount,boolean simulate){return 0;}@Override public boolean canExtract(){return false;}
    }
    private final class FluidPort implements IFluidHandler {
        final int generation=capGeneration;boolean live(){return generation==capGeneration&&isLoaded();}
        @Override public int getTanks(){return 1;}@Override public FluidStack getFluidInTank(int index){return air.isEmpty()?FluidStack.EMPTY:new FluidStack(air.getStoredFluid(),air.getFill());}@Override public int getTankCapacity(int index){return AIR_CAPACITY;}@Override public boolean isFluidValid(int index,FluidStack stack){return false;}@Override public int fill(FluidStack stack,FluidAction action){return 0;}
        @Override public FluidStack drain(FluidStack stack,FluidAction action){return stack.isEmpty()||!VanillaFluidEquivalence.sameSubstance(stack.getFluid(),ModFluids.AIR.getSource())?FluidStack.EMPTY:drain(stack.getAmount(),action);}
        @Override public FluidStack drain(int amount,FluidAction action){if(!live()||amount<=0||air.isEmpty())return FluidStack.EMPTY;int count=Math.min(amount,air.getFill());return new FluidStack(ModFluids.AIR.getSource(),action.execute()?air.drainMb(count):count);}
    }
    private void rebuildCaps(){capsLive=true;capGeneration++;var energyPort=new EnergyPort();energyCap=LazyOptional.of(()->energyPort);forgeCap=LazyOptional.of(()->new LongEnergyWrapper(energyPort,null));fluidCap=LazyOptional.of(FluidPort::new);}
    @Override public <T> LazyOptional<T> getMachineCapability(Capability<T> cap,@Nullable Direction side){if(!horizontal(side)&&(cap==ForgeCapabilities.ENERGY||cap==ForgeCapabilities.FLUID_HANDLER||cap==ModCapabilities.HBM_ENERGY_CONNECTOR||cap==ModCapabilities.HBM_ENERGY_RECEIVER||cap==ModCapabilities.HBM_ENERGY_PROVIDER))return LazyOptional.empty();if(cap==ForgeCapabilities.ENERGY)return forgeCap.cast();if(cap==ForgeCapabilities.FLUID_HANDLER)return fluidCap.cast();if(cap==ModCapabilities.HBM_ENERGY_CONNECTOR||cap==ModCapabilities.HBM_ENERGY_RECEIVER||cap==ModCapabilities.HBM_ENERGY_PROVIDER)return energyCap.cast();if(cap==ForgeCapabilities.ITEM_HANDLER)return LazyOptional.empty();return super.getMachineCapability(cap,side);}
    @Override public void invalidateCaps(){capsLive=false;capGeneration++;energyCap.invalidate();forgeCap.invalidate();fluidCap.invalidate();super.invalidateCaps();}
    @Override public void reviveCaps(){super.reviveCaps();super.onLoad();rebuildCaps();}
    @Override public void setRemoved(){if(level!=null&&level.isClientSide)ClientSoundBootstrap.updateSound(this,false,null);super.setRemoved();}
    private Object newLoopSound(){try{return Class.forName("com.hbm_m.sound.IntakeSoundInstance").getConstructor(BlockPos.class).newInstance(worldPosition);}catch(ReflectiveOperationException error){throw new IllegalStateException(error);}}
    @Override public AABB getRenderBoundingBox(){return new AABB(worldPosition.offset(-1,0,-1),worldPosition.offset(3,1,3));}
    @Override public void saveAdditional(CompoundTag tag){super.saveAdditional(tag);tag.putInt("intake_version",1);tag.put("airTank",air.writeNBT(new CompoundTag()));tag.putBoolean("active",active);}
    @Override public void load(CompoundTag tag){loading=true;try{super.load(tag);capacity=MAX_POWER;energy=Math.max(0,Math.min(MAX_POWER,energy));if(tag.contains("airTank"))air.readNBT(tag.getCompound("airTank"));active=tag.getBoolean("active");}finally{loading=false;}}
    @Override protected Component getDefaultName(){return Component.translatable("block.hbm_m.intake");}
    @Override public Component getDisplayName(){return getDefaultName();}
    @Override protected boolean isItemValidForSlot(int slot,ItemStack stack){return false;}
    @Override public @Nullable AbstractContainerMenu createMenu(int id,Inventory inv,Player player){return null;}
}
