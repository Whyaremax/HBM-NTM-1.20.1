package com.hbm_m.blockentity.machines;
import com.hbm_m.api.energy.LongEnergyWrapper;
import com.hbm_m.api.fluids.IFluidStandardTransceiverMK2;
import com.hbm_m.block.machines.MachineCatalyticReformerBlock;
import com.hbm_m.blockentity.BaseMachineBlockEntity;
import com.hbm_m.blockentity.ModBlockEntities;
import com.hbm_m.capability.ModCapabilities;
import com.hbm_m.interfaces.IItemFluidIdentifier;
import com.hbm_m.interfaces.IEnergyReceiver;
import com.hbm_m.interfaces.IEnergyProvider;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.inventory.fluid.tank.FluidTank;
import com.hbm_m.inventory.menu.MachineCatalyticReformerMenu;
import com.hbm_m.item.ModItems;
import com.hbm_m.multiblock.PartRole;
import com.hbm_m.recipe.ReformingRecipes;
import com.hbm_m.recipe.ReformingProcess;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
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
import net.minecraftforge.items.IItemHandler;
import org.jetbrains.annotations.Nullable;

/** One exact100mB/20kHE reaction per world epoch, reusable catalyst and three atomic products. */
public final class MachineCatalyticReformerBlockEntity extends BaseMachineBlockEntity implements IFluidStandardTransceiverMK2 {
    public static final long ENERGY_CAPACITY=ReformingRecipes.ENERGY_CAPACITY,POWER_PER_BATCH=ReformingRecipes.POWER_PER_BATCH;
    public static final int SLOT_BATTERY=0,SLOT_INPUT_CONTAINER=1,SLOT_INPUT_REMAINDER=2,SLOT_IDENTIFIER=9,SLOT_CATALYST=10,SLOT_COUNT=11,DATA_COUNT=10;
    private final FluidTank[] tanks=new FluidTank[4],inputs=new FluidTank[1],outputs=new FluidTank[3];
    private boolean loading,dirty,active,recoveryPaused,capsLive=true,formed;private int version=1,generation,packetTicks;
    private long lastEpoch=Long.MIN_VALUE;private BlockState checkedState;private long checkedAt=Long.MIN_VALUE;
    private record Member(BlockPos position,PartRole role){}public record Connection(BlockPos position,Direction side){}
    private List<Member> members=List.of();private List<BlockPos> chunks=List.of();private List<Connection> connections=List.of();
    private Port rootPort;private final Map<BlockPos,Port> partPorts=new HashMap<>();
    private final ContainerData data=new ContainerData(){@Override public int get(int i){if(i>=0&&i<8)return (int)((i<4?energy:capacity)>>>(16*(i%4)))&65535;return i==8&&active?1:i==9&&recoveryPaused?1:0;}@Override public void set(int i,int value){}@Override public int getCount(){return DATA_COUNT;}};
    public MachineCatalyticReformerBlockEntity(BlockPos pos,BlockState state){
        super(ModBlockEntities.CATALYTIC_REFORMER_BE.get(),pos,state,SLOT_COUNT,ENERGY_CAPACITY,ENERGY_CAPACITY,0);
        for(int i=0;i<4;i++)tanks[i]=new FluidTank(ReformingProcess.capacity(i)){@Override public void onContentsChanged(){if(!loading){dirty=true;setChanged();}}};inputs[0]=tanks[0];for(int i=0;i<3;i++)outputs[i]=tanks[i+1];tanks[0].conform(ModFluids.NAPHTHA.getSource());configureEmpty();rebuildCaps();
    }
    public static void tick(Level level,BlockPos pos,BlockState state,MachineCatalyticReformerBlockEntity be){if(!level.isClientSide)be.serverTick();}
    private void serverTick(){
        if(!isLoaded()||!ReformingProcess.isNewEpoch(level.getGameTime(),lastEpoch))return;lastEpoch=level.getGameTime();setChanged();boolean old=active;active=false;
        if(isProcessingStateValid()&&isFacilityReady()){
            chargeFromBatterySlot(SLOT_BATTERY);var identifier=inventory.getStackInSlot(SLOT_IDENTIFIER);if(identifier.getItem() instanceof IItemFluidIdentifier item){var fluid=item.getType(level,worldPosition,identifier);if(fluid!=null&&fluid!=getSelectedFluid())select(fluid);}
            configureEmpty();containers(true);var recipe=getCurrentRecipe();
            if(!recoveryPaused&&recipe!=null&&energy>=POWER_PER_BATCH&&inventory.getStackInSlot(SLOT_CATALYST).is(ModItems.CATALYTIC_CONVERTER.get())&&canProcess(recipe)){
                setEnergyStored(energy-POWER_PER_BATCH);tanks[0].drainMb(ReformingRecipes.INPUT_AMOUNT);tanks[1].fillNativeMb(recipe.first(),0,recipe.firstAmount());tanks[2].fillNativeMb(recipe.second(),0,recipe.secondAmount());tanks[3].fillNativeMb(recipe.third(),0,recipe.thirdAmount());active=true;dirty=true;
            }
            containers(false);
        }
        dirty|=old!=active;if(dirty)setChanged();if(++packetTicks>=5){packetTicks=0;if(dirty)sendUpdateToClient();dirty=false;}
    }
    private void containers(boolean load){
        var slots=new ItemStack[SLOT_COUNT];for(int i=0;i<SLOT_COUNT;i++)slots[i]=inventory.getStackInSlot(i).copy();boolean changed=false;
        if(load){if(!recoveryPaused&&tanks[0].getPressure()==0)changed=tanks[0].loadTank(1,2,slots);}
        else for(int i=1;i<4;i++)if(tanks[i].getPressure()==0&&!tanks[i].isEmpty())changed|=tanks[i].unloadTank(i*2+1,i*2+2,slots);
        if(changed){for(int i=0;i<SLOT_COUNT;i++)if(!ItemStack.matches(slots[i],inventory.getStackInSlot(i)))inventory.setStackInSlot(i,slots[i]);dirty=true;}
    }
    private static boolean fits(FluidTank tank,Fluid fluid,int amount){return tank.getPressure()==0&&tank.getFill()<=tank.getCapacityMb()-amount&&(tank.isEmpty()||tank.getStoredFluid()==fluid);}
    private boolean canProcess(ReformingRecipes.Entry recipe){for(int i=0;i<4;i++)if(tanks[i].getPressure()!=0||tanks[i].getFill()>ReformingProcess.capacity(i))return false;return tanks[0].getStoredFluid()==recipe.input()&&tanks[0].getFill()>=100&&fits(tanks[1],recipe.first(),recipe.firstAmount())&&fits(tanks[2],recipe.second(),recipe.secondAmount())&&fits(tanks[3],recipe.third(),recipe.thirdAmount());}
    private void configureEmpty(){var recipe=getCurrentRecipe();Fluid[] desired={getSelectedFluid(),recipe==null?ModFluids.NONE.getSource():recipe.first(),recipe==null?ModFluids.NONE.getSource():recipe.second(),recipe==null?ModFluids.NONE.getSource():recipe.third()};for(int i=0;i<4;i++)if(tanks[i].isEmpty()&&(tanks[i].getTankType()!=desired[i]||tanks[i].getPressure()!=0)){tanks[i].withPressure(0);tanks[i].conform(desired[i]);}}
    private boolean select(Fluid fluid){if(ReformingRecipes.resolve(fluid)==null)return false;if(fluid==getSelectedFluid()){configureEmpty();return true;}for(var tank:tanks)if(!tank.isEmpty())return false;tanks[0].conform(fluid);configureEmpty();dirty=true;return true;}
    public boolean setSelectedFluid(Fluid fluid){if(level==null||level.isClientSide||!isProcessingStateValid()||fluid==null||!select(fluid))return false;dirty=true;setChanged();sendUpdateToClient();return true;}
    public boolean setRecoveryPaused(boolean paused){if(level==null||level.isClientSide)return false;recoveryPaused=paused;active=false;dirty=true;setChanged();sendUpdateToClient();return true;}
    public boolean isRecoveryPaused(){return recoveryPaused;}public boolean isActive(){return active;}public boolean isProcessingStateValid(){return version==1;}public Fluid getSelectedFluid(){return tanks[0].getTankType();}public @Nullable ReformingRecipes.Entry getCurrentRecipe(){return ReformingRecipes.resolve(getSelectedFluid());}
    public ContainerData getData(){return data;}public ContainerData getContainerData(){return data;}public long getLastEpoch(){return lastEpoch;}public long getLastProcessingEpoch(){return lastEpoch;}public int getProgress(){return active?1:0;}public int getMaxProgress(){return 1;}
    public FluidTank[] getInputTanks(){return inputs;}public FluidTank[] getOutputTanks(){return outputs;}@Override public FluidTank[] getAllTanks(){return tanks;}@Override public FluidTank[] getReceivingTanks(){return isProcessingStateValid()&&!recoveryPaused?inputs:FluidTank.EMPTY_ARRAY;}@Override public FluidTank[] getSendingTanks(){return recoveryPaused?tanks:outputs;}
    @Override public boolean isLoaded(){return capsLive&&!isRemoved()&&level!=null&&level.hasChunkAt(worldPosition)&&level.getBlockEntity(worldPosition)==this;}
    @Override public boolean canReceive(){return isProcessingStateValid()&&isFacilityReady()&&super.canReceive();}@Override public long receiveEnergy(long amount,boolean simulate){return amount>0&&canReceive()?super.receiveEnergy(amount,simulate):0;}@Override public boolean canConnectEnergy(Direction side){return side==null;}@Override public boolean canExtract(){return false;}@Override public long extractEnergy(long amount,boolean simulate){return 0;}
    @Override public void setEnergyStored(long amount){long previous=energy;super.setEnergyStored(amount);if(!loading&&energy!=previous)dirty=true;}
    @Override public boolean canConnect(Fluid fluid,Direction side){return isFacilityReady()&&side==null;}
    @Override public long getDemand(Fluid fluid,int pressure){return isFacilityReady()&&isProcessingStateValid()&&getCurrentRecipe()!=null&&!recoveryPaused&&pressure==0&&tanks[0].getPressure()==0&&fluid==getSelectedFluid()&&(tanks[0].isEmpty()||tanks[0].getStoredFluid()==fluid)?Math.max(0,64000-tanks[0].getFill()):0;}
    @Override public long transferFluid(Fluid fluid,int pressure,long amount){if(amount<=0)return amount;int n=(int)Math.min(amount,getDemand(fluid,pressure));return n<=0?amount:amount-tanks[0].fillNativeMb(fluid,0,n);}
    @Override public long getFluidAvailable(Fluid fluid,int pressure){if(!isFacilityReady())return 0;long total=0;for(var tank:getSendingTanks())if(!tank.isEmpty()&&tank.getStoredFluid()==fluid&&tank.getPressure()==pressure)total+=tank.getFill();return total;}
    @Override public void useUpFluid(Fluid fluid,int pressure,long amount){if(amount<=0||!isFacilityReady())return;for(var tank:getSendingTanks())if(!tank.isEmpty()&&tank.getStoredFluid()==fluid&&tank.getPressure()==pressure){int n=(int)Math.min(amount,tank.getFill());tank.drainMb(n);amount-=n;if(amount==0)return;}}
    private void topology(){var state=getBlockState();if(checkedState==state)return;checkedState=state;checkedAt=Long.MIN_VALUE;formed=false;if(!(state.getBlock() instanceof MachineCatalyticReformerBlock block)){members=List.of();chunks=List.of();connections=List.of();return;}var facing=state.getValue(MachineCatalyticReformerBlock.FACING);var helper=block.getStructureHelper();members=helper.getStructureMap().keySet().stream().map(local->new Member(helper.getRotatedPos(worldPosition,local,facing),helper.resolvePartRole(local,block))).toList();chunks=members.stream().map(member->new ChunkPos(member.position())).distinct().map(chunk->new BlockPos(chunk.x<<4,worldPosition.getY(),chunk.z<<4)).toList();connections=MachineCatalyticReformerBlock.sourcePorts().stream().map(port->new Connection(helper.getRotatedPos(worldPosition,port.offset(),facing),MachineCatalyticReformerBlock.rotateSide(port.side(),facing))).toList();}
    public List<Connection> getConnectionPositions(){topology();return connections;}
    public boolean isFacilityReady(){if(!isLoaded())return false;topology();if(members.isEmpty())return false;for(var at:chunks)if(!level.hasChunkAt(at)){formed=false;checkedAt=Long.MIN_VALUE;return false;}long now=level.getGameTime();if(checkedAt==Long.MIN_VALUE||now<checkedAt||now-checkedAt>=20){checkedAt=now;formed=true;for(var member:members)if(!(level.getBlockEntity(member.position()) instanceof UniversalMachinePartBlockEntity part)||!worldPosition.equals(part.getControllerPos())||part.getPartRole()!=member.role()){formed=false;break;}}return formed;}
    public void refreshStructure(){checkedState=null;checkedAt=Long.MIN_VALUE;formed=false;}
    public boolean canPlayerAccess(Player player){if(player==null||player.level()!=level||player.isSpectator()||!isFacilityReady())return false;if(player.distanceToSqr(worldPosition.getX()+.5,worldPosition.getY()+.5,worldPosition.getZ()+.5)<=64)return true;for(var member:members){var pos=member.position();if(player.distanceToSqr(pos.getX()+.5,pos.getY()+.5,pos.getZ()+.5)<=64&&level.hasChunkAt(pos)&&level.getBlockEntity(pos) instanceof UniversalMachinePartBlockEntity part&&worldPosition.equals(part.getControllerPos()))return true;}return false;}
    public boolean isValidFluidPart(UniversalMachinePartBlockEntity part){return isFacilityReady()&&!part.isRemoved()&&part.getPartRole()==PartRole.UNIVERSAL_CONNECTOR&&worldPosition.equals(part.getControllerPos())&&level.hasChunkAt(part.getBlockPos())&&level.getBlockEntity(part.getBlockPos())==part&&connections.stream().anyMatch(connection->connection.position().equals(part.getBlockPos()));}public boolean isValidEnergyPart(UniversalMachinePartBlockEntity part){return isValidFluidPart(part);}
    private final class Port {
        final int born=generation,partGeneration;final @Nullable UniversalMachinePartBlockEntity part;final EnergyPort energyPort=new EnergyPort(this);final LazyOptional<EnergyPort> nativeEnergy=LazyOptional.of(()->energyPort);final LazyOptional<IEnergyStorage> fe=LazyOptional.of(()->new LongEnergyWrapper(energyPort,null));final LazyOptional<IFluidHandler> fluids=LazyOptional.of(()->new Fluids(this));final LazyOptional<IItemHandler> items=LazyOptional.of(()->new Items(this));
        Port(@Nullable UniversalMachinePartBlockEntity part){this.part=part;partGeneration=part==null?0:part.getCapabilityGeneration();}boolean live(){return born==generation&&isFacilityReady()&&(part==null||part.getCapabilityGeneration()==partGeneration&&isValidFluidPart(part));}void invalidate(){nativeEnergy.invalidate();fe.invalidate();fluids.invalidate();items.invalidate();}
    }
    private final class EnergyPort implements IEnergyReceiver,IEnergyProvider {
        final Port port;EnergyPort(Port port){this.port=port;}@Override public Object energyStorageIdentity(){return MachineCatalyticReformerBlockEntity.this;}@Override public boolean canConnectEnergy(Direction side){return port.live();}@Override public long getEnergyStored(){return port.live()?energy:0;}@Override public long getMaxEnergyStored(){return port.live()?capacity:0;}@Override public void setEnergyStored(long amount){if(port.live())MachineCatalyticReformerBlockEntity.this.setEnergyStored(amount);}@Override public long getReceiveSpeed(){return port.live()?maxReceive:0;}@Override public Priority getPriority(){return Priority.NORMAL;}@Override public boolean canReceive(){return port.live()&&MachineCatalyticReformerBlockEntity.this.canReceive();}@Override public long receiveEnergy(long amount,boolean simulate){return port.live()?MachineCatalyticReformerBlockEntity.this.receiveEnergy(amount,simulate):0;}@Override public long getProvideSpeed(){return 0;}@Override public long extractEnergy(long amount,boolean simulate){return 0;}@Override public boolean canExtract(){return false;}
    }
    private final class Fluids implements IFluidHandler {
        final Port port;Fluids(Port port){this.port=port;}@Override public int getTanks(){return 4;}@Override public int getTankCapacity(int i){return ReformingProcess.capacity(i);}@Override public FluidStack getFluidInTank(int i){return port.live()&&i>=0&&i<4&&tanks[i].getPressure()==0&&!tanks[i].isEmpty()?new FluidStack(tanks[i].getStoredFluid(),tanks[i].getFill()):FluidStack.EMPTY;}
        @Override public boolean isFluidValid(int i,FluidStack stack){return port.live()&&i==0&&!stack.isEmpty()&&!stack.hasTag()&&getDemand(stack.getFluid(),0)>0;}@Override public int fill(FluidStack stack,FluidAction action){if(!isFluidValid(0,stack))return 0;int n=(int)Math.min(stack.getAmount(),getDemand(stack.getFluid(),0));return action.execute()?n-(int)transferFluid(stack.getFluid(),0,n):n;}
        @Override public FluidStack drain(FluidStack stack,FluidAction action){return stack.isEmpty()||stack.hasTag()?FluidStack.EMPTY:drainType(stack.getFluid(),stack.getAmount(),action);}@Override public FluidStack drain(int amount,FluidAction action){return drainType(null,amount,action);}private FluidStack drainType(@Nullable Fluid type,int amount,FluidAction action){if(!port.live()||amount<=0)return FluidStack.EMPTY;for(var tank:getSendingTanks())if(!tank.isEmpty()&&tank.getPressure()==0&&(type==null||tank.getStoredFluid()==type)){int n=Math.min(amount,tank.getFill());var fluid=tank.getStoredFluid();if(action.execute())tank.drainMb(n);return new FluidStack(fluid,n);}return FluidStack.EMPTY;}
    }
    private final class Items implements IItemHandler {
        final Port port;Items(Port port){this.port=port;}@Override public int getSlots(){return 11;}@Override public int getSlotLimit(int slot){return slot==0||slot==9||slot==10?1:slot>=0&&slot<11?64:0;}@Override public ItemStack getStackInSlot(int slot){return port.live()&&slot>=0&&slot<11?inventory.getStackInSlot(slot).copy():ItemStack.EMPTY;}@Override public boolean isItemValid(int slot,ItemStack stack){return port.live()&&isItemValidForSlot(slot,stack);}
        @Override public ItemStack insertItem(int slot,ItemStack stack,boolean simulate){if(!isItemValid(slot,stack))return stack;int room=Math.max(0,getSlotLimit(slot)-inventory.getStackInSlot(slot).getCount());if(room==0)return stack;var offer=stack.copyWithCount(Math.min(room,stack.getCount()));var remainder=inventory.insertItem(slot,offer,simulate);int inserted=offer.getCount()-remainder.getCount();return inserted==stack.getCount()?ItemStack.EMPTY:stack.copyWithCount(stack.getCount()-inserted);}
        @Override public ItemStack extractItem(int slot,int amount,boolean simulate){return port.live()&&slot>=0&&slot<11&&(slot%2==0||slot==9||recoveryPaused)?inventory.extractItem(slot,amount,simulate):ItemStack.EMPTY;}
    }
    private void rebuildCaps(){capsLive=true;generation++;rootPort=new Port(null);partPorts.clear();}
    private Port partPort(UniversalMachinePartBlockEntity part){var port=partPorts.get(part.getBlockPos());if(port==null||port.part!=part||port.partGeneration!=part.getCapabilityGeneration()){if(port!=null)port.invalidate();port=new Port(part);partPorts.put(part.getBlockPos(),port);}return port;}
    public @Nullable IEnergyReceiver getEnergyEndpointForPart(UniversalMachinePartBlockEntity part){return isValidEnergyPart(part)?partPort(part).energyPort:null;}
    private <T> LazyOptional<T> capability(Port port,Capability<T> cap){if(cap==ForgeCapabilities.FLUID_HANDLER)return port.fluids.cast();if(cap==ForgeCapabilities.ENERGY)return port.fe.cast();if(cap==ModCapabilities.HBM_ENERGY_RECEIVER||cap==ModCapabilities.HBM_ENERGY_CONNECTOR)return port.nativeEnergy.cast();return LazyOptional.empty();}
    public <T> LazyOptional<T> getCapabilityForPart(UniversalMachinePartBlockEntity part,Capability<T> cap,@Nullable Direction side){if(!isValidFluidPart(part)||side!=null&&connections.stream().noneMatch(connection->connection.position().equals(part.getBlockPos())&&connection.side()==side))return LazyOptional.empty();return capability(partPort(part),cap);}
    @Override public <T> LazyOptional<T> getMachineCapability(Capability<T> cap,@Nullable Direction side){if(cap==ForgeCapabilities.ITEM_HANDLER)return side==null||side==Direction.DOWN?rootPort.items.cast():LazyOptional.empty();if(cap==ForgeCapabilities.ENERGY||cap==ForgeCapabilities.FLUID_HANDLER||cap==ModCapabilities.HBM_ENERGY_RECEIVER||cap==ModCapabilities.HBM_ENERGY_CONNECTOR||cap==ModCapabilities.HBM_ENERGY_PROVIDER)return side==null?capability(rootPort,cap):LazyOptional.empty();return super.getMachineCapability(cap,side);}
    @Override protected void setupFluidCapability(){}@Override public void invalidateCaps(){capsLive=false;generation++;if(rootPort!=null)rootPort.invalidate();for(var port:partPorts.values())port.invalidate();partPorts.clear();super.invalidateCaps();}@Override public void reviveCaps(){super.reviveCaps();rebuildCaps();}@Override public void onChunkUnloaded(){invalidateCaps();super.onChunkUnloaded();}
    private boolean container(ItemStack stack){return !stack.isEmpty()&&(stack.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).isPresent()||stack.getItem() instanceof net.minecraft.world.item.BucketItem);}
    @Override protected boolean isItemValidForSlot(int slot,ItemStack stack){if(!isProcessingStateValid()||stack.isEmpty())return false;if(slot==0)return isEnergyProviderItem(stack);if(slot==9)return stack.getItem() instanceof IItemFluidIdentifier;if(slot==10)return stack.is(ModItems.CATALYTIC_CONVERTER.get());return (slot==1||slot==3||slot==5||slot==7)&&container(stack);}
    @Override protected Component getDefaultName(){return Component.translatable("container.hbm_m.catalytic_reformer");}@Override public Component getDisplayName(){return getDefaultName();}@Override public AbstractContainerMenu createMenu(int id,Inventory inventory,Player player){sendUpdateToClient();return new MachineCatalyticReformerMenu(id,inventory,this);}@Override public AABB getRenderBoundingBox(){return new AABB(worldPosition.offset(-3,0,-3),worldPosition.offset(4,8,4));}
    @Override public void saveAdditional(CompoundTag tag){super.saveAdditional(tag);tag.putInt("reformerVersion",version);tag.putLong("lastEpoch",lastEpoch);tag.putBoolean("active",active);tag.putBoolean("recoveryPaused",recoveryPaused);for(int i=0;i<4;i++)tanks[i].writeToNBT(tag,"tank"+i);}
    @Override public void load(CompoundTag source){loading=true;try{var tag=source.copy();super.load(tag);capacity=ENERGY_CAPACITY;energy=Math.max(0,Math.min(capacity,energy));version=tag.contains("reformerVersion")?tag.getInt("reformerVersion"):1;if(tag.contains("reformerVersion")&&!tag.contains("lastEpoch",Tag.TAG_LONG))version=-1;lastEpoch=tag.contains("lastEpoch",Tag.TAG_LONG)?tag.getLong("lastEpoch"):Long.MIN_VALUE;active=isProcessingStateValid()&&tag.getBoolean("active");recoveryPaused=tag.getBoolean("recoveryPaused");for(int i=0;i<4;i++){tag.putInt("tank"+i+"_max",ReformingProcess.capacity(i));tanks[i].readFromNBT(tag,"tank"+i);}refreshStructure();}finally{loading=false;}}
    public CompoundTag portableState(){var tag=saveWithoutMetadata();tag.remove("inventory");tag.putLong("energy",0);tag.putLong("lastEnergy",0);tag.putLong("energyDelta",0);tag.putLong("lastEpoch",Long.MIN_VALUE);tag.putBoolean("active",false);return tag;}
    @Override public void dropInventoryContents(){if(level==null)return;for(int i=0;i<11;i++){var stack=inventory.getStackInSlot(i);if(!stack.isEmpty()){var paid=stack.copy();inventory.setStackInSlot(i,ItemStack.EMPTY);net.minecraft.world.Containers.dropItemStack(level,worldPosition.getX()+.5,worldPosition.getY()+.5,worldPosition.getZ()+.5,paid);}}}
}
