package com.hbm_m.blockentity.machines;

import com.hbm_m.advancement.Milestones;

import com.hbm_m.api.fluids.IFluidStandardTransceiverMK2;
import com.hbm_m.api.fluids.VanillaFluidEquivalence;
import com.hbm_m.blockentity.BaseMachineBlockEntity;
import com.hbm_m.blockentity.ModBlockEntities;
import com.hbm_m.blockentity.machines.watz.WatzAssembly;
import com.hbm_m.blockentity.machines.watz.WatzStackSimulation;
import com.hbm_m.capability.ModCapabilities;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.inventory.fluid.tank.FluidTank;
import com.hbm_m.inventory.menu.WatzMenu;
import com.hbm_m.item.industrial.WatzPelletItem;
import com.hbm_m.platform.ModItemStackHandler;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.IItemHandler;
import org.jetbrains.annotations.Nullable;

/** One original24-pellet segment. The cached stack manager alone owns reaction order and shared fluid work. */
public class MachineWatzPowerplantBlockEntity extends BaseMachineBlockEntity implements IFluidStandardTransceiverMK2 {
    public static final int INVENTORY_SIZE=24,DATA_COUNT=8,TANK_CAPACITY=64_000,SAFE_RECOVERY_HEAT=1000;
    private final FluidTank[] tanks,shared;
    private final ItemStack[] locks=new ItemStack[INVENTORY_SIZE];
    private int heat,generation,syncTicks;
    private double fluxBase,fluxReaction;
    private boolean assembled,on,locked,loading,dirty,capsLive=true,recoveryAllowed,failureConsumed;
    private @Nullable UUID failureId;
    private long pendingMud;
    private LazyOptional<IItemHandler> items=LazyOptional.empty();
    private LazyOptional<IFluidHandler> topFluids=LazyOptional.empty(),bottomFluids=LazyOptional.empty(),internalFluids=LazyOptional.empty();
    private final ContainerData data=new ContainerData(){
        @Override public int get(int index){if(index<2)return index<0?0:(heat>>>(index*16))&65535;if(index<6)return(int)((Double.doubleToLongBits(getFlux())>>>((index-2)*16))&65535);return index==6?(on?1:0):index==7?(locked?1:0):0;}
        @Override public void set(int index,int value){if(level==null||!level.isClientSide)return;if(index>=0&&index<2){int mask=65535<<(index*16);heat=(heat&~mask)|((value&65535)<<(index*16));}else if(index>=2&&index<6){long mask=65535L<<((index-2)*16);fluxBase=Double.longBitsToDouble((Double.doubleToLongBits(getFlux())&~mask)|(((long)value&65535)<<((index-2)*16)));fluxReaction=0;}else if(index==6)on=value!=0;else if(index==7)locked=value!=0;}
        @Override public int getCount(){return DATA_COUNT;}
    };
    public MachineWatzPowerplantBlockEntity(BlockPos pos,BlockState state){
        super(ModBlockEntities.WATZ_POWERPLANT_BE.get(),pos,state,INVENTORY_SIZE,0,0);
        Arrays.fill(locks,ItemStack.EMPTY);
        tanks=new FluidTank[]{tank(ModFluids.COOLANT.getSource()),tank(ModFluids.COOLANT_HOT.getSource()),tank(ModFluids.WATZ.getSource())};
        shared=new FluidTank[]{new FluidTank(ModFluids.COOLANT.getSource(),TANK_CAPACITY),new FluidTank(ModFluids.COOLANT_HOT.getSource(),TANK_CAPACITY),new FluidTank(ModFluids.WATZ.getSource(),TANK_CAPACITY)};
        rebuildCaps();
    }
    private FluidTank tank(Fluid fluid){return new FluidTank(fluid,TANK_CAPACITY){@Override public void onContentsChanged(){if(!loading){dirty=true;setChanged();}}};}
    @Override protected ModItemStackHandler createInventoryHandler(int size){return new ModItemStackHandler(size){
        @Override public int getSlotLimit(int slot){return 1;}
        @Override public boolean isItemValid(int slot,ItemStack stack){return isItemValidForSlot(slot,stack);}
        @Override protected void onContentsChanged(int slot){dirty=true;setChanged();}
    };}
    public static void tick(Level level,BlockPos pos,BlockState state,MachineWatzPowerplantBlockEntity be){
        if(level instanceof ServerLevel)WatzStackSimulation.tick(be);
    }
    public FluidTank[] getTanks(){return tanks;}
    public FluidTank[] getSharedTanks(){return shared;}
    @Override public FluidTank[] getAllTanks(){return tanks;}
    @Override public FluidTank[] getReceivingTanks(){return new FluidTank[]{tanks[0]};}
    @Override public FluidTank[] getSendingTanks(){return new FluidTank[]{tanks[1],tanks[2]};}
    public ContainerData getData(){return data;}
    public ContainerData getContainerData(){return data;}
    public int getHeat(){return heat;}
    public double getFlux(){return fluxBase+fluxReaction;}
    public double getLastReactionFlux(){return fluxReaction;}
    public double getLastBaseFlux(){return fluxBase;}
    public boolean isOn(){return on;}
    public boolean isLocked(){return locked;}
    public boolean isAssembled(){return assembled;}
    public void setAssembled(boolean value){assembled=value;dirty=true;setChanged();}
    public int getCapabilityGeneration(){return generation;}
    public @Nullable UUID getFailureId(){return failureId;}
    public boolean isFailureConsumed(){return failureConsumed;}
    public long getPendingMud(){return pendingMud;}
    public void setPendingMud(long amount){pendingMud=Math.max(0,amount);dirty=true;setChanged();}
    public List<BlockPos> getOwnedPositions(){return WatzAssembly.positions(worldPosition);}
    public void setSimulation(int nextHeat,double nextBase,double nextReaction,boolean running){
        int updatedHeat=Math.max(0,nextHeat);double updatedBase=finite(nextBase),updatedReaction=finite(nextReaction);boolean updatedOn=running&&failureId==null;
        if(heat==updatedHeat&&fluxBase==updatedBase&&fluxReaction==updatedReaction&&on==updatedOn)return;
        heat=updatedHeat;fluxBase=updatedBase;fluxReaction=updatedReaction;on=updatedOn;dirty=true;setChanged();
    }
    private static double finite(double value){return Double.isFinite(value)?Math.max(0,value):0;}
    public void updateSharedView(FluidTank[] snapshot){
        for(int i=0;i<3;i++){var source=snapshot[i];var view=shared[i];
            if(view.getCapacityMb()==source.getCapacityMb()&&view.getFill()==source.getFill()&&view.getTankType()==source.getTankType())continue;
            view.drainMb(view.getFill());view.changeTankSize(source.getCapacityMb());view.conform(source.getTankType());view.fillMb(source.getTankType(),source.getFill());dirty=true;
        }
    }
    public void setRecoveryAllowed(boolean value){if(recoveryAllowed!=value){recoveryAllowed=value;dirty=true;}}
    public void syncSimulation(){if(++syncTicks>=5){syncTicks=0;if(dirty)sendUpdateToClient();dirty=false;}}
    public boolean safeRecovery(){return level!=null&&level.isClientSide?recoveryAllowed:failureId==null&&WatzStackSimulation.canDismantle(this);}
    public ItemStack getLock(int slot){return slot<0||slot>=INVENTORY_SIZE?ItemStack.EMPTY:locks[slot].copy();}
    public void setLocked(boolean value){
        if(failureId!=null||level!=null&&level.isClientSide||locked==value)return;
        locked=value;
        for(int slot=0;slot<INVENTORY_SIZE;slot++)locks[slot]=value?inventory.getStackInSlot(slot).copyWithCount(1):ItemStack.EMPTY;
        dirty=true;setChanged();sendUpdateToClient();
    }
    public void markFailureQueued(UUID id){
        if(failureId!=null&&!failureId.equals(id))throw new IllegalStateException("WATZ segment already claimed by a different irreversible failure");
        failureId=id;on=false;recoveryAllowed=false;dirty=true;setChanged();
        if(level instanceof ServerLevel server){WatzStackSimulation.invalidate(server,worldPosition);sendUpdateToClient();}
    }
    public void consumeForFailure(UUID id){
        if(failureId==null)markFailureQueued(id);if(!id.equals(failureId)||failureConsumed)return;
        failureConsumed=true;on=false;
        for(int slot=0;slot<INVENTORY_SIZE;slot++)inventory.setStackInSlot(slot,ItemStack.EMPTY);
        for(var tank:tanks)tank.drainMb(tank.getFill());Arrays.fill(locks,ItemStack.EMPTY);heat=0;fluxBase=fluxReaction=0;pendingMud=0;dirty=true;setChanged();
    }
    public void dropFuelForDismantle(){
        if(failureId!=null||level==null)return;
        for(int slot=0;slot<INVENTORY_SIZE;slot++){var stack=inventory.getStackInSlot(slot);if(stack.isEmpty())continue;inventory.setStackInSlot(slot,ItemStack.EMPTY);Containers.dropItemStack(level,worldPosition.getX()+.5,worldPosition.getY()+.5,worldPosition.getZ()+.5,stack.copy());}
    }
    @Override protected boolean isItemValidForSlot(int slot,ItemStack stack){
        if(slot<0||slot>=INVENTORY_SIZE||failureId!=null||!(stack.getItem() instanceof WatzPelletItem pellet)||pellet.state()!=WatzPelletItem.State.FRESH)return false;
        return !locked||locks[slot].getItem() instanceof WatzPelletItem expected&&expected.definition()==pellet.definition();
    }
    private final class ItemPort implements IItemHandler {
        final int created=generation;boolean live(){return created==generation&&isLoaded()&&failureId==null&&WatzStackSimulation.isFormed(MachineWatzPowerplantBlockEntity.this);}
        @Override public int getSlots(){return INVENTORY_SIZE;}
        @Override public ItemStack getStackInSlot(int slot){return live()&&slot>=0&&slot<INVENTORY_SIZE?inventory.getStackInSlot(slot).copy():ItemStack.EMPTY;}
        @Override public int getSlotLimit(int slot){return 1;}
        @Override public boolean isItemValid(int slot,ItemStack stack){return live()&&isItemValidForSlot(slot,stack);}
        @Override public ItemStack insertItem(int slot,ItemStack stack,boolean simulate){return live()&&slot>=0&&slot<INVENTORY_SIZE?inventory.insertItem(slot,stack,simulate):stack;}
        @Override public ItemStack extractItem(int slot,int amount,boolean simulate){if(!live()||slot<0||slot>=INVENTORY_SIZE||!(inventory.getStackInSlot(slot).getItem() instanceof WatzPelletItem pellet)||pellet.state()!=WatzPelletItem.State.DEPLETED)return ItemStack.EMPTY;return inventory.extractItem(slot,amount,simulate);}
    }
    public IItemHandler getAutomationItems(){return items.orElseThrow(IllegalStateException::new);}
    private final class FluidPort implements IFluidHandler {
        final int created=generation;final boolean top,bottom;
        FluidPort(boolean top,boolean bottom){this.top=top;this.bottom=bottom;}
        boolean live(){return created==generation&&isLoaded()&&failureId==null&&WatzStackSimulation.isFormed(MachineWatzPowerplantBlockEntity.this);}
        private FluidTank[] actual(){return WatzStackSimulation.portTanks(MachineWatzPowerplantBlockEntity.this);}
        @Override public int getTanks(){return live()?actual().length:0;}
        @Override public FluidStack getFluidInTank(int index){if(!live())return FluidStack.EMPTY;var actual=actual();return index<0||index>=actual.length||actual[index].isEmpty()?FluidStack.EMPTY:new FluidStack(actual[index].getStoredFluid(),actual[index].getFill());}
        @Override public int getTankCapacity(int index){if(!live())return 0;var actual=actual();return index>=0&&index<actual.length?actual[index].getCapacityMb():0;}
        @Override public boolean isFluidValid(int index,FluidStack stack){return live()&&top&&index>=0&&index%3==0&&index<getTanks()&&!stack.isEmpty()&&VanillaFluidEquivalence.sameSubstance(stack.getFluid(),ModFluids.COOLANT.getSource())&&getDemand(stack.getFluid(),0)>0;}
        @Override public int fill(FluidStack stack,FluidAction action){if(!live()||!top||stack.isEmpty())return 0;int amount=(int)Math.min(stack.getAmount(),getDemand(stack.getFluid(),0));return action.execute()?amount-(int)transferFluid(stack.getFluid(),0,amount):amount;}
        @Override public FluidStack drain(FluidStack stack,FluidAction action){
            if(!live()||!bottom||stack.isEmpty())return FluidStack.EMPTY;
            return drainFluid(stack.getFluid(),stack.getAmount(),action);
        }
        @Override public FluidStack drain(int amount,FluidAction action){if(!live()||!bottom)return FluidStack.EMPTY;var actual=actual();for(int index=0;index<actual.length;index++)if(index%3!=0&&!actual[index].isEmpty()){var result=drainFluid(actual[index].getStoredFluid(),amount,action);if(!result.isEmpty())return result;}return FluidStack.EMPTY;}
        private FluidStack drainFluid(Fluid fluid,int requested,FluidAction action){
            if(requested<=0)return FluidStack.EMPTY;
            int amount=(int)Math.min(requested,getFluidAvailable(fluid,0));if(amount<=0)return FluidStack.EMPTY;
            if(action.execute())useUpFluid(fluid,0,amount);return new FluidStack(fluid,amount);
        }
    }
    public IFluidHandler getPortFluids(boolean top){return (top?topFluids:bottomFluids).orElseThrow(IllegalStateException::new);}
    private void rebuildCaps(){capsLive=true;generation++;items=LazyOptional.of(ItemPort::new);topFluids=LazyOptional.of(()->new FluidPort(true,false));bottomFluids=LazyOptional.of(()->new FluidPort(false,true));internalFluids=LazyOptional.of(()->new FluidPort(true,true));}
    @Override protected void setupFluidCapability(){}
    @Override public <T> LazyOptional<T> getMachineCapability(Capability<T> capability,@Nullable Direction side){
        if(capability==ForgeCapabilities.ENERGY||capability==ModCapabilities.HBM_ENERGY_PROVIDER||capability==ModCapabilities.HBM_ENERGY_RECEIVER||capability==ModCapabilities.HBM_ENERGY_CONNECTOR)return LazyOptional.empty();
        if(capability==ForgeCapabilities.ITEM_HANDLER)return side==null||side==Direction.DOWN?items.cast():LazyOptional.empty();
        if(capability==ForgeCapabilities.FLUID_HANDLER)return side==null?internalFluids.cast():side==Direction.DOWN?bottomFluids.cast():LazyOptional.empty();return super.getMachineCapability(capability,side);
    }
    @Override public boolean canConnectEnergy(Direction side){return false;}
    @Override public boolean canReceive(){return false;}
    @Override public long receiveEnergy(long amount,boolean simulate){return 0;}
    @Override public boolean canExtract(){return false;}
    @Override public long extractEnergy(long amount,boolean simulate){return 0;}
    @Override public boolean isLoaded(){return capsLive&&!isRemoved()&&level!=null&&level.hasChunkAt(worldPosition);}
    @Override public boolean canConnect(Fluid fluid,Direction side){return side==null||side.getAxis().isVertical();}
    @Override public long getDemand(Fluid fluid,int pressure){return pressure==0&&failureId==null?WatzStackSimulation.coldDemand(this,fluid):0;}
    @Override public long transferFluid(Fluid fluid,int pressure,long amount){return amount>0&&pressure==0&&failureId==null?amount-WatzStackSimulation.fillCold(this,fluid,amount):amount;}
    @Override public long getFluidAvailable(Fluid fluid,int pressure){return pressure==0&&failureId==null?WatzStackSimulation.outputAvailable(this,fluid):0;}
    @Override public void useUpFluid(Fluid fluid,int pressure,long amount){if(amount>0&&pressure==0&&failureId==null)WatzStackSimulation.drainOutput(this,fluid,amount);}
    @Override public void invalidateCaps(){capsLive=false;generation++;items.invalidate();topFluids.invalidate();bottomFluids.invalidate();internalFluids.invalidate();super.invalidateCaps();}
    @Override public void reviveCaps(){super.reviveCaps();super.onLoad();rebuildCaps();}
    @Override public void onLoad(){super.onLoad();if(level instanceof ServerLevel server)WatzStackSimulation.invalidate(server,worldPosition);}
    @Override public void setRemoved(){if(level instanceof ServerLevel server)WatzStackSimulation.invalidate(server,worldPosition);super.setRemoved();}
    @Override public void saveAdditional(CompoundTag tag){
        super.saveAdditional(tag);tag.putInt("watz_version",1);tag.putBoolean("assembled",assembled);tag.putInt("heat",heat);tag.putDouble("lastFluxB",fluxBase);tag.putDouble("lastFluxR",fluxReaction);tag.putBoolean("isOn",on);tag.putBoolean("isLocked",locked);tag.putBoolean("safeRecovery",safeRecovery());
        for(int i=0;i<3;i++){tanks[i].writeToNBT(tag,"t"+i);shared[i].writeToNBT(tag,"display"+i);}
        var list=new ListTag();for(int slot=0;slot<INVENTORY_SIZE;slot++)if(!locks[slot].isEmpty()){var entry=new CompoundTag();entry.putInt("slot",slot);locks[slot].save(entry);list.add(entry.copy());}tag.put("locks",list);
        if(failureId!=null)tag.putUUID("failureId",failureId);tag.putBoolean("failureConsumed",failureConsumed);tag.putLong("pendingMud",pendingMud);
    }
    @Override public void load(CompoundTag tag){loading=true;try{
        super.load(tag);assembled=tag.getBoolean("assembled");heat=Math.max(0,tag.getInt("heat"));fluxBase=finite(tag.getDouble("lastFluxB"));fluxReaction=finite(tag.getDouble("lastFluxR"));on=tag.getBoolean("isOn");locked=tag.getBoolean("isLocked");recoveryAllowed=tag.getBoolean("safeRecovery");
        for(int i=0;i<3;i++){tanks[i].readFromNBT(tag,"t"+i);shared[i].readFromNBT(tag,"display"+i);}
        Arrays.fill(locks,ItemStack.EMPTY);for(var value:tag.getList("locks",Tag.TAG_COMPOUND)){var entry=(CompoundTag)value;int slot=entry.getInt("slot");if(slot>=0&&slot<INVENTORY_SIZE)locks[slot]=ItemStack.of(entry).copy();}
        failureId=tag.hasUUID("failureId")?tag.getUUID("failureId"):null;failureConsumed=tag.getBoolean("failureConsumed");pendingMud=Math.max(0,tag.getLong("pendingMud"));if(failureId!=null){on=false;recoveryAllowed=false;}
        if(level instanceof ServerLevel server)WatzStackSimulation.invalidate(server,worldPosition);
    }finally{loading=false;}}
    @Override public AABB getRenderBoundingBox(){return new AABB(worldPosition.offset(-3,0,-3),worldPosition.offset(4,3,4));}
    @Override public Component getDisplayName(){return getDefaultName();}
    @Override protected Component getDefaultName(){return Component.translatable("container.hbm_m.watz_powerplant");}
    @Override public @Nullable AbstractContainerMenu createMenu(int id,Inventory inventory,Player player){Milestones.rememberOperatorIfAbsent(this,player);return new WatzMenu(id,inventory,this);}
}
