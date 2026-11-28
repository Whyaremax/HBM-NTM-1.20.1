package com.hbm_m.blockentity.machines.fusion;

import com.hbm_m.api.energy.LongEnergyWrapper;
import com.hbm_m.api.fluids.IFluidStandardReceiverMK2;
import com.hbm_m.api.fluids.IFluidStandardTransceiverMK2;
import com.hbm_m.api.fluids.VanillaFluidEquivalence;
import com.hbm_m.blockentity.BaseMachineBlockEntity;
import com.hbm_m.blockentity.machines.UniversalMachinePartBlockEntity;
import com.hbm_m.capability.ModCapabilities;
import com.hbm_m.interfaces.IEnergyProvider;
import com.hbm_m.interfaces.IEnergyReceiver;
import com.hbm_m.interfaces.IMultiblockController;
import com.hbm_m.inventory.fluid.tank.FluidTank;
import com.hbm_m.multiblock.PartRole;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.IItemHandler;
import org.jetbrains.annotations.Nullable;

/** Shared physical-port lifecycle, not a second simulation/network or an internal power generator. */
public abstract class FusionMachineBlockEntity extends BaseMachineBlockEntity implements IFluidStandardTransceiverMK2,FusionEndpoint {
    protected boolean loading,networkDirty=true;
    private boolean capsLive=true,cachedReady;
    private int generation;
    private long lastFusionTick=Long.MIN_VALUE,lastStructureCheck=Long.MIN_VALUE;
    private BlockState checkedState;
    private record Member(BlockPos position,PartRole role){}
    private List<Member> members=List.of();private List<BlockPos> chunks=List.of();
    private Ports rootPorts;private final Map<BlockPos,Ports> partPorts=new HashMap<>();
    protected FusionMachineBlockEntity(BlockEntityType<?> type,BlockPos pos,BlockState state,int slots,long capacity){this(type,pos,state,slots,capacity,Integer.MAX_VALUE,0);}
    protected FusionMachineBlockEntity(BlockEntityType<?> type,BlockPos pos,BlockState state,int slots,long capacity,long receiveRate,long extractRate){super(type,pos,state,slots,capacity,receiveRate,extractRate);rebuildCaps();}
    /** Directional contracts are explicit: an extraction machine cannot also become an energy input. */
    protected boolean acceptsFusionEnergy(){return true;}
    protected boolean providesFusionEnergy(){return false;}
    protected long getFusionEnergyProvideSpeed(){return 0;}
    @Override public boolean canReceive(){return acceptsFusionEnergy()&&isFacilityReady()&&super.canReceive();}
    @Override public long getReceiveSpeed(){return acceptsFusionEnergy()&&isFacilityReady()?super.getReceiveSpeed():0;}
    @Override public long receiveEnergy(long amount,boolean simulate){return amount>0&&canReceive()?super.receiveEnergy(amount,simulate):0;}
    @Override public boolean canExtract(){return providesFusionEnergy()&&isFacilityReady()&&super.canExtract();}
    @Override public long getProvideSpeed(){return providesFusionEnergy()&&isFacilityReady()?Math.min(maxExtract,Math.max(0,getFusionEnergyProvideSpeed())):0;}
    @Override public long extractEnergy(long amount,boolean simulate){return amount>0&&canExtract()?super.extractEnergy(Math.min(amount,getProvideSpeed()),simulate):0;}
    protected final FluidTank makeTank(Fluid fluid,int capacity){return new FluidTank(fluid,capacity){@Override public void onContentsChanged(){if(!loading)markFusionChanged();}};}
    protected final void markFusionChanged(){networkDirty=true;setChanged();}
    @Override public void setEnergyStored(long amount){long previous=energy;super.setEnergyStored(amount);if(!loading&&energy!=previous)markFusionChanged();}
    @Override public boolean isLoaded(){return capsLive&&!isRemoved()&&level!=null&&level.hasChunkAt(worldPosition)&&level.getBlockEntity(worldPosition)==this;}
    @Override public boolean canConnectEnergy(Direction side){return side==null&&isFacilityReady();}
    @Override public boolean canConnect(Fluid fluid,Direction side){return side==null&&isFacilityReady();}
    @Override public boolean claimFusionTick(long time){if(time<=lastFusionTick)return false;lastFusionTick=time;setChanged();return true;}
    public long getLastFusionTick(){return lastFusionTick;}
    public void refreshStructure(){checkedState=null;lastStructureCheck=Long.MIN_VALUE;cachedReady=false;if(level instanceof ServerLevel server)FusionNetworkCoordinator.invalidate(server);}
    /** A cached, loaded-only check for the source's ordinary proxy-built attachments. */
    protected final boolean checkUniversalStructure(){
        if(!isLoaded()||!(getBlockState().getBlock() instanceof IMultiblockController block))return false;
        var state=getBlockState();if(state!=checkedState){checkedState=state;var helper=block.getStructureHelper();var facing=state.getValue(HorizontalDirectionalBlock.FACING);members=helper.getStructureMap().keySet().stream().map(local->new Member(helper.getRotatedPos(worldPosition,local,facing),helper.resolvePartRole(local,block))).toList();chunks=members.stream().map(m->new ChunkPos(m.position())).distinct().map(c->new BlockPos(c.x<<4,worldPosition.getY(),c.z<<4)).toList();lastStructureCheck=Long.MIN_VALUE;}
        for(var chunk:chunks)if(!level.hasChunkAt(chunk)){cachedReady=false;lastStructureCheck=Long.MIN_VALUE;return false;}
        long now=level.getGameTime();if(lastStructureCheck==Long.MIN_VALUE||now<lastStructureCheck||now-lastStructureCheck>=20){lastStructureCheck=now;cachedReady=true;for(var m:members)if(!(level.getBlockEntity(m.position()) instanceof UniversalMachinePartBlockEntity part)||!worldPosition.equals(part.getControllerPos())||part.getPartRole()!=m.role()){cachedReady=false;break;}}
        return cachedReady;
    }
    @Override public long getDemand(Fluid fluid,int pressure){if(!isFacilityReady())return 0;long room=0;for(var tank:getReceivingTanks())if(IFluidStandardReceiverMK2.receiverTankMatches(tank,fluid,pressure))room+=Math.max(0,tank.getCapacityMb()-tank.getFill());return room;}
    @Override public long transferFluid(Fluid fluid,int pressure,long amount){if(amount<=0||!isFacilityReady())return amount;long remaining=amount;for(var tank:getReceivingTanks())if(remaining>0&&IFluidStandardReceiverMK2.receiverTankMatches(tank,fluid,pressure)){int n=(int)Math.min(Integer.MAX_VALUE,remaining);remaining-=tank.fillNativeMb(IFluidStandardReceiverMK2.receiverResolveFillFluid(tank,fluid),pressure,n);}return remaining;}
    @Override public long getFluidAvailable(Fluid fluid,int pressure){if(!isFacilityReady())return 0;long available=0;for(var tank:getSendingTanks())if(tank.getPressure()==pressure&&!tank.isEmpty()&&VanillaFluidEquivalence.sameSubstance(fluid,tank.getStoredFluid()))available+=tank.getFill();return available;}
    @Override public void useUpFluid(Fluid fluid,int pressure,long amount){if(amount<=0||!isFacilityReady())return;for(var tank:getSendingTanks())if(amount>0&&tank.getPressure()==pressure&&!tank.isEmpty()&&VanillaFluidEquivalence.sameSubstance(fluid,tank.getStoredFluid()))amount-=tank.drainMb((int)Math.min(Integer.MAX_VALUE,amount));}
    protected boolean canInsertFusionItem(int slot,ItemStack stack){return isItemValidForSlot(slot,stack);}
    protected boolean canExtractFusionItem(int slot){return true;}
    protected int fusionSlotLimit(int slot){return 64;}
    private final class Ports {
        final int born=generation,partGeneration;final @Nullable UniversalMachinePartBlockEntity part;
        final LazyOptional<IFluidHandler> fluids=LazyOptional.of(()->new Fluids(this));final LazyOptional<IItemHandler> items=LazyOptional.of(()->new Items(this));final Energy power=new Energy(this);final LazyOptional<Energy> nativePower=LazyOptional.of(()->power);final LazyOptional<IEnergyStorage> fe=LazyOptional.of(()->new LongEnergyWrapper(power,null));
        Ports(@Nullable UniversalMachinePartBlockEntity part){this.part=part;partGeneration=part==null?0:part.getCapabilityGeneration();}
        boolean live(){return generation==born&&isFacilityReady()&&(part==null||!part.isRemoved()&&partGeneration==part.getCapabilityGeneration()&&level.hasChunkAt(part.getBlockPos())&&level.getBlockEntity(part.getBlockPos())==part&&worldPosition.equals(part.getControllerPos()));}
        void invalidate(){fluids.invalidate();items.invalidate();nativePower.invalidate();fe.invalidate();}
    }
    private final class Energy implements IEnergyReceiver,IEnergyProvider {
        @Override public Object energyStorageIdentity(){return FusionMachineBlockEntity.this;}
        final Ports ports;Energy(Ports p){ports=p;}@Override public boolean canConnectEnergy(Direction side){return ports.live();}@Override public long getEnergyStored(){return ports.live()?energy:0;}@Override public long getMaxEnergyStored(){return ports.live()?capacity:0;}@Override public void setEnergyStored(long value){if(ports.live())FusionMachineBlockEntity.this.setEnergyStored(value);}@Override public long getReceiveSpeed(){return ports.live()?FusionMachineBlockEntity.this.getReceiveSpeed():0;}@Override public Priority getPriority(){return Priority.NORMAL;}@Override public long receiveEnergy(long amount,boolean simulate){return ports.live()&&amount>0?FusionMachineBlockEntity.this.receiveEnergy(amount,simulate):0;}@Override public boolean canReceive(){return ports.live()&&FusionMachineBlockEntity.this.canReceive();}@Override public long getProvideSpeed(){return ports.live()?FusionMachineBlockEntity.this.getProvideSpeed():0;}@Override public long extractEnergy(long amount,boolean simulate){return ports.live()?FusionMachineBlockEntity.this.extractEnergy(amount,simulate):0;}@Override public boolean canExtract(){return ports.live()&&FusionMachineBlockEntity.this.canExtract();}
    }
    private final class Items implements IItemHandler {
        final Ports ports;Items(Ports p){ports=p;}@Override public int getSlots(){return inventory.getSlots();}@Override public int getSlotLimit(int slot){return slot>=0&&slot<getSlots()?fusionSlotLimit(slot):0;}@Override public ItemStack getStackInSlot(int slot){return ports.live()&&slot>=0&&slot<getSlots()?inventory.getStackInSlot(slot).copy():ItemStack.EMPTY;}
        @Override public boolean isItemValid(int slot,ItemStack stack){return ports.live()&&slot>=0&&slot<getSlots()&&canInsertFusionItem(slot,stack);}
        @Override public ItemStack insertItem(int slot,ItemStack stack,boolean simulate){if(stack.isEmpty()||!isItemValid(slot,stack))return stack;int n=Math.min(stack.getCount(),Math.max(0,getSlotLimit(slot)-inventory.getStackInSlot(slot).getCount()));if(n<=0)return stack;var rest=inventory.insertItem(slot,stack.copyWithCount(n),simulate);int inserted=n-rest.getCount();return inserted==stack.getCount()?ItemStack.EMPTY:stack.copyWithCount(stack.getCount()-inserted);}
        @Override public ItemStack extractItem(int slot,int amount,boolean simulate){return ports.live()&&slot>=0&&slot<getSlots()&&canExtractFusionItem(slot)?inventory.extractItem(slot,amount,simulate):ItemStack.EMPTY;}
    }
    private final class Fluids implements IFluidHandler {
        final Ports ports;Fluids(Ports p){ports=p;}@Override public int getTanks(){return getAllTanks().length;}@Override public int getTankCapacity(int i){var tanks=getAllTanks();return i>=0&&i<tanks.length?tanks[i].getCapacityMb():0;}@Override public FluidStack getFluidInTank(int i){var tanks=getAllTanks();return !ports.live()||i<0||i>=tanks.length||tanks[i].getPressure()!=0||tanks[i].isEmpty()?FluidStack.EMPTY:new FluidStack(tanks[i].getStoredFluid(),tanks[i].getFill());}
        @Override public boolean isFluidValid(int i,FluidStack stack){var tanks=getAllTanks();if(!ports.live()||stack.isEmpty()||i<0||i>=tanks.length)return false;for(var input:getReceivingTanks())if(input==tanks[i])return IFluidStandardReceiverMK2.receiverTankMatches(input,stack.getFluid(),0);return false;}
        @Override public int fill(FluidStack stack,FluidAction action){if(!ports.live()||stack.isEmpty())return 0;int n=(int)Math.min(stack.getAmount(),getDemand(stack.getFluid(),0));return action.execute()?n-(int)transferFluid(stack.getFluid(),0,n):n;}
        @Override public FluidStack drain(FluidStack stack,FluidAction action){return stack.isEmpty()?FluidStack.EMPTY:drainMatching(stack.getFluid(),stack.getAmount(),action);}@Override public FluidStack drain(int amount,FluidAction action){return drainMatching(null,amount,action);}
        private FluidStack drainMatching(@Nullable Fluid fluid,int amount,FluidAction action){if(!ports.live()||amount<=0)return FluidStack.EMPTY;int count=0;for(var tank:getSendingTanks()){if(tank.isEmpty()||tank.getPressure()!=0||fluid!=null&&!VanillaFluidEquivalence.sameSubstance(fluid,tank.getStoredFluid()))continue;if(fluid==null)fluid=tank.getStoredFluid();int n=Math.min(amount-count,tank.getFill());count+=action.execute()?tank.drainMb(n):n;if(count==amount)break;}return count==0?FluidStack.EMPTY:new FluidStack(VanillaFluidEquivalence.forVanillaContainerFill(fluid),count);}
    }
    private void rebuildCaps(){capsLive=true;generation++;rootPorts=new Ports(null);partPorts.clear();}
    public <T> LazyOptional<T> getCapabilityForPart(UniversalMachinePartBlockEntity part,Capability<T> cap,@Nullable Direction side){
        if(!worldPosition.equals(part.getControllerPos()))return LazyOptional.empty();var role=part.getPartRole();boolean fluid=cap==ForgeCapabilities.FLUID_HANDLER,items=cap==ForgeCapabilities.ITEM_HANDLER;boolean power=cap==ForgeCapabilities.ENERGY||cap==ModCapabilities.HBM_ENERGY_CONNECTOR||cap==ModCapabilities.HBM_ENERGY_RECEIVER||cap==ModCapabilities.HBM_ENERGY_PROVIDER;
        if(fluid&&role!=PartRole.FLUID_CONNECTOR&&role!=PartRole.UNIVERSAL_CONNECTOR||items&&role!=PartRole.UNIVERSAL_CONNECTOR||power&&!(acceptsFusionEnergy()&&role.canReceiveEnergy()||providesFusionEnergy()&&role.canSendEnergy()))return LazyOptional.empty();var sides=power?part.getAllowedEnergySides():part.getAllowedFluidSides();if(side!=null&&!sides.contains(side))return LazyOptional.empty();var view=partPorts.get(part.getBlockPos());if(view==null||view.part!=part||view.partGeneration!=part.getCapabilityGeneration()){if(view!=null)view.invalidate();view=new Ports(part);partPorts.put(part.getBlockPos(),view);}return capability(view,cap);
    }
    private <T> LazyOptional<T> capability(Ports p,Capability<T> cap){if(cap==ForgeCapabilities.FLUID_HANDLER)return p.fluids.cast();if(cap==ForgeCapabilities.ITEM_HANDLER)return p.items.cast();if(cap==ForgeCapabilities.ENERGY)return acceptsFusionEnergy()||providesFusionEnergy()?p.fe.cast():LazyOptional.empty();if(cap==ModCapabilities.HBM_ENERGY_RECEIVER)return acceptsFusionEnergy()?p.nativePower.cast():LazyOptional.empty();if(cap==ModCapabilities.HBM_ENERGY_PROVIDER)return providesFusionEnergy()?p.nativePower.cast():LazyOptional.empty();if(cap==ModCapabilities.HBM_ENERGY_CONNECTOR)return acceptsFusionEnergy()||providesFusionEnergy()?p.nativePower.cast():LazyOptional.empty();return LazyOptional.empty();}
    @Override public <T> LazyOptional<T> getMachineCapability(Capability<T> cap,@Nullable Direction side){if(cap==ForgeCapabilities.FLUID_HANDLER||cap==ForgeCapabilities.ITEM_HANDLER||cap==ForgeCapabilities.ENERGY||cap==ModCapabilities.HBM_ENERGY_CONNECTOR||cap==ModCapabilities.HBM_ENERGY_RECEIVER||cap==ModCapabilities.HBM_ENERGY_PROVIDER)return side==null?capability(rootPorts,cap):LazyOptional.empty();return super.getMachineCapability(cap,side);}
    @Override public void invalidateCaps(){capsLive=false;generation++;if(rootPorts!=null)rootPorts.invalidate();for(var p:partPorts.values())p.invalidate();partPorts.clear();super.invalidateCaps();}@Override public void reviveCaps(){super.reviveCaps();rebuildCaps();}@Override protected void setupFluidCapability(){}
    @Override public void onLoad(){super.onLoad();if(level instanceof ServerLevel)FusionNetworkCoordinator.register(this);}
    /** Chunk unload invalidates captured raw views as well as the LazyOptionals. */
    @Override public void onChunkUnloaded(){invalidateCaps();if(level instanceof ServerLevel)FusionNetworkCoordinator.unregister(this);super.onChunkUnloaded();}
    @Override public void setRemoved(){if(level instanceof ServerLevel)FusionNetworkCoordinator.unregister(this);super.setRemoved();}
    @Override public void saveAdditional(CompoundTag tag){super.saveAdditional(tag);tag.putLong("fusionLastTick",lastFusionTick);}
    @Override public void load(CompoundTag tag){super.load(tag);lastFusionTick=tag.contains("fusionLastTick")?tag.getLong("fusionLastTick"):Long.MIN_VALUE;refreshStructure();}
    @Override public void dropInventoryContents(){if(level==null)return;for(int i=0;i<inventory.getSlots();i++){var item=inventory.getStackInSlot(i);if(!item.isEmpty()){inventory.setStackInSlot(i,ItemStack.EMPTY);net.minecraft.world.Containers.dropItemStack(level,worldPosition.getX()+.5,worldPosition.getY()+.5,worldPosition.getZ()+.5,item.copy());}}}
}
