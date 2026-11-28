package com.hbm_m.blockentity.machines;

import com.hbm_m.api.energy.LongEnergyWrapper;
import com.hbm_m.api.fluids.IFluidConnectorMK2;
import com.hbm_m.api.fluids.IFluidStandardTransceiverMK2;
import com.hbm_m.api.fluids.VanillaFluidEquivalence;
import com.hbm_m.blockentity.BaseMachineBlockEntity;
import com.hbm_m.blockentity.ModBlockEntities;
import com.hbm_m.capability.ModCapabilities;
import com.hbm_m.interfaces.IEnergyModeHolder;
import com.hbm_m.interfaces.IEnergyProvider;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.inventory.fluid.tank.FluidTank;
import com.hbm_m.inventory.menu.MachineSteamTurbineMenu;
import com.hbm_m.item.liquids.FluidIdentifierItem;
import com.hbm_m.recipe.SteamTurbineProcess;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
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

/** Shared conservative generator. The published small turbine runs eight whole operations, not eight mB. */
public class MachineSteamTurbineBlockEntity extends BaseMachineBlockEntity implements IFluidStandardTransceiverMK2,IEnergyModeHolder {
    public static final int SLOT_FLUID_ID_IN=0,SLOT_FLUID_ID_OUT=1,SLOT_INPUT_IO_IN=2,SLOT_INPUT_IO_OUT=3,
            SLOT_BATTERY=4,SLOT_OUTPUT_IO_IN=5,SLOT_OUTPUT_IO_OUT=6,INVENTORY_SIZE=7,DATA_COUNT=8;
    private static final int MAX_PROGRESS=200;
    public static final double SMALL_EFFICIENCY=1D;
    private final FluidTank[] tanks;
    private final int inputCapacity,outputCapacity,maxOperations,maxInputPerTick;
    private final double efficiency;
    private int progress,packetTicks,capGeneration;
    private boolean active,dirty,loading,capsLive=true;
    private LazyOptional<IFluidHandler> fluidCap=LazyOptional.empty();
    private LazyOptional<IItemHandler> itemCap=LazyOptional.empty();
    private LazyOptional<IEnergyProvider> nativeEnergyCap=LazyOptional.empty();
    private LazyOptional<IEnergyStorage> forgeEnergyCap=LazyOptional.empty();
    private final ContainerData data=new ContainerData(){
        @Override public int get(int index){return index>=0&&index<DATA_COUNT?(int)(((index<4?energy:capacity)>>>((index%4)*16))&65535):0;}
        @Override public void set(int index,int value){}
        @Override public int getCount(){return DATA_COUNT;}
    };
    public MachineSteamTurbineBlockEntity(BlockPos pos,BlockState state){this(ModBlockEntities.STEAM_TURBINE_BE.get(),pos,state,24_000,24_000,SMALL_EFFICIENCY,8,Integer.MAX_VALUE);}
    protected MachineSteamTurbineBlockEntity(BlockEntityType<?> type,BlockPos pos,BlockState state,int inputCapacity,int outputCapacity,double efficiency,int maxOperations,int maxInputPerTick){
        super(type,pos,state,INVENTORY_SIZE,1_000_000L,0L,50_000L);
        this.inputCapacity=inputCapacity;this.outputCapacity=outputCapacity;this.efficiency=efficiency;this.maxOperations=maxOperations;this.maxInputPerTick=maxInputPerTick;
        tanks=new FluidTank[]{tank(ModFluids.STEAM.getSource(),inputCapacity),tank(ModFluids.SPENTSTEAM.getSource(),outputCapacity)};rebuildCaps();
    }
    private FluidTank tank(Fluid fluid,int size){return new FluidTank(fluid,size){@Override public void onContentsChanged(){if(!loading){dirty=true;setChanged();}}};}
    public static void tick(Level level,BlockPos pos,BlockState state,MachineSteamTurbineBlockEntity be){if(!level.isClientSide)be.serverTick();}
    protected final void serverTick(){
        if(!isLoaded())return;ensureNetworkInitialized();boolean wasActive=active;processContainers();
        var definition=SteamTurbineProcess.resolve(tanks[0].getTankType(),efficiency);
        int limit=definition==null?0:Math.min(maxOperations,maxInputPerTick/definition.inputAmount());
        var credit = tanks[0].reactorPowerCredit();
        var result=SteamTurbineProcess.process(tanks[0],tanks[1],limit,efficiency,Math.max(0,capacity-energy));active=result.operations()>0;
        if(active){setEnergyStored(energy+result.energyGenerated());progress=(progress+1)%MAX_PROGRESS;dirty=true;}else progress=0;
        if (active && credit != null) credit.generated(level, result.energyGenerated());
        // A generator charges its item. It never discharges a battery to create power.
        long previous=energy;chargeItemInSlot(SLOT_BATTERY);dirty|=previous!=energy;
        for(var direction:Direction.values()){
            var neighbor=worldPosition.relative(direction);if(level.isOutsideBuildHeight(neighbor)||!level.hasChunkAt(neighbor))continue;
            if(!(level.getBlockEntity(neighbor) instanceof IFluidConnectorMK2))continue;
            if(!tanks[1].isEmpty())tryProvide(tanks[1],level,neighbor,direction);
            if(definition!=null)trySubscribe(tanks[0].getTankType(),level,neighbor,direction);
        }
        dirty|=wasActive!=active;if(dirty)setChanged();if(wasActive!=active){sendUpdateToClient();dirty=false;}
        if(++packetTicks>=5){packetTicks=0;if(dirty)sendUpdateToClient();dirty=false;}
    }
    private boolean accepts(Fluid fluid){var recipe=SteamTurbineProcess.resolve(fluid,efficiency);return recipe!=null
            &&(tanks[0].isEmpty()||VanillaFluidEquivalence.sameSubstance(tanks[0].getStoredFluid(),fluid))
            &&(tanks[1].isEmpty()||VanillaFluidEquivalence.sameSubstance(tanks[1].getStoredFluid(),recipe.output()));}
    /** Identifiers may not discard either retained steam stage. */
    public boolean configureInput(Fluid fluid){
        if(!accepts(fluid))return false;if(tanks[0].isEmpty())tanks[0].conform(fluid);
        if(tanks[1].isEmpty())tanks[1].conform(SteamTurbineProcess.resolve(fluid,efficiency).output());dirty=true;setChanged();return true;
    }
    private void processContainers(){
        var slots=new ItemStack[INVENTORY_SIZE];for(int i=0;i<slots.length;i++)slots[i]=inventory.getStackInSlot(i);boolean changed=false;
        if(slots[SLOT_FLUID_ID_IN].getItem() instanceof FluidIdentifierItem&&slots[SLOT_FLUID_ID_OUT].isEmpty()){
            var selected=FluidIdentifierItem.resolvePrimaryForTank(slots[SLOT_FLUID_ID_IN]);
            if(selected!=null&&configureInput(selected)){slots[SLOT_FLUID_ID_OUT]=slots[SLOT_FLUID_ID_IN].copy();slots[SLOT_FLUID_ID_IN]=ItemStack.EMPTY;changed=true;}
        }
        if(!slots[SLOT_INPUT_IO_IN].isEmpty()&&tanks[0].isEmpty()){
            var source=slots[SLOT_INPUT_IO_IN].getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).orElse(null);
            if(source!=null)for(int i=0;i<Math.min(64,source.getTanks());i++){var fluid=source.getFluidInTank(i);if(!fluid.isEmpty()&&configureInput(fluid.getFluid()))break;}
        }
        if(SteamTurbineProcess.resolve(tanks[0].getTankType(),efficiency)!=null)changed|=tanks[0].loadTank(SLOT_INPUT_IO_IN,SLOT_INPUT_IO_OUT,slots);
        changed|=tanks[1].unloadTank(SLOT_OUTPUT_IO_IN,SLOT_OUTPUT_IO_OUT,slots);
        if(changed)for(int i=0;i<slots.length;i++)inventory.setStackInSlot(i,slots[i]);
    }
    /** One-stage yield. Full cascade valuation is SteamTurbineProcess.recoverableEnergy. */
    public static long getEnergyPerMb(Fluid fluid){var d=SteamTurbineProcess.resolve(fluid,1D);return d==null?0:(long)(d.energyPerOperation()/d.inputAmount());}
    public FluidTank[] getTanks(){return tanks;}
    public FluidTank[] getInputTanks(){return new FluidTank[]{tanks[0]};}
    public FluidTank[] getOutputTanks(){return new FluidTank[]{tanks[1]};}
    public ContainerData getContainerData(){return data;}
    public double getEfficiency(){return efficiency;}
    public int getProgress(){return progress;}
    public int getMaxProgress(){return MAX_PROGRESS;}
    public int getProgressScaled(int scale){return progress*scale/MAX_PROGRESS;}
    public int getPowerScaled(int scale){return (int)Math.min(scale,energy*scale/Math.max(1,capacity));}
    public boolean isActive(){return active;}
    @Override public int getCurrentMode(){return 2;}
    @Override public FluidTank[] getAllTanks(){return tanks;}
    @Override public FluidTank[] getReceivingTanks(){return new FluidTank[]{tanks[0]};}
    @Override public FluidTank[] getSendingTanks(){return new FluidTank[]{tanks[1]};}
    @Override public boolean isLoaded(){return capsLive&&!isRemoved()&&level!=null&&level.hasChunkAt(worldPosition);}
    @Override public boolean canReceive(){return false;}
    @Override public long receiveEnergy(long amount,boolean simulate){return 0;}
    @Override public boolean canExtract(){return isLoaded()&&super.canExtract();}
    @Override public long extractEnergy(long amount,boolean simulate){return amount>0?super.extractEnergy(amount,simulate):0;}
    @Override public boolean canConnect(Fluid fluid,Direction side){return side!=null&&isLoaded()&&(accepts(fluid)||!tanks[1].isEmpty()&&VanillaFluidEquivalence.sameSubstance(fluid,tanks[1].getStoredFluid()));}
    @Override public long getDemand(Fluid fluid,int pressure){return isLoaded()&&pressure==0&&accepts(fluid)?Math.max(0,tanks[0].getCapacityMb()-tanks[0].getFill()):0;}
    @Override public long transferFluid(Fluid fluid,int pressure,long amount){if(amount<=0||getDemand(fluid,pressure)<=0)return amount;int accepted=(int)Math.min(Math.min(amount,Integer.MAX_VALUE),getDemand(fluid,pressure));configureInput(fluid);return amount-tanks[0].fillMb(fluid,accepted);}
    @Override public long getFluidAvailable(Fluid fluid,int pressure){return isLoaded()&&pressure==0&&!tanks[1].isEmpty()&&VanillaFluidEquivalence.sameSubstance(fluid,tanks[1].getStoredFluid())?tanks[1].getFill():0;}
    @Override public void useUpFluid(Fluid fluid,int pressure,long amount){if(amount>0&&getFluidAvailable(fluid,pressure)>0)tanks[1].drainMb((int)Math.min(amount,Integer.MAX_VALUE));}
    @Override protected boolean isItemValidForSlot(int slot,ItemStack stack){return switch(slot){
        case SLOT_FLUID_ID_IN->stack.getItem() instanceof FluidIdentifierItem;
        case SLOT_INPUT_IO_IN,SLOT_OUTPUT_IO_IN->stack.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).isPresent();
        case SLOT_BATTERY->isEnergyReceiverItem(stack);default->false;
    };}
    private final class ItemPort implements IItemHandler{
        final int generation=capGeneration;boolean live(){return generation==capGeneration&&isLoaded();}
        @Override public int getSlots(){return INVENTORY_SIZE;}
        @Override public ItemStack getStackInSlot(int slot){return live()?inventory.getStackInSlot(slot):ItemStack.EMPTY;}
        @Override public int getSlotLimit(int slot){return inventory.getSlotLimit(slot);}
        @Override public boolean isItemValid(int slot,ItemStack stack){return live()&&isItemValidForSlot(slot,stack);}
        @Override public ItemStack insertItem(int slot,ItemStack stack,boolean simulate){return live()?inventory.insertItem(slot,stack,simulate):stack;}
        @Override public ItemStack extractItem(int slot,int count,boolean simulate){return live()?inventory.extractItem(slot,count,simulate):ItemStack.EMPTY;}
    }
    private final class EnergyPort implements IEnergyProvider{
        final int generation=capGeneration;boolean live(){return generation==capGeneration&&isLoaded();}
        @Override public boolean canConnectEnergy(Direction side){return live();}
        @Override public long getEnergyStored(){return live()?energy:0;}
        @Override public long getMaxEnergyStored(){return live()?capacity:0;}
        @Override public void setEnergyStored(long amount){if(live())MachineSteamTurbineBlockEntity.this.setEnergyStored(amount);}
        @Override public long getProvideSpeed(){return live()?maxExtract:0;}
        @Override public long extractEnergy(long amount,boolean simulate){return live()&&amount>0?MachineSteamTurbineBlockEntity.this.extractEnergy(amount,simulate):0;}
        @Override public boolean canExtract(){return live()&&MachineSteamTurbineBlockEntity.this.canExtract();}
    }
    private final class FluidPort implements IFluidHandler{
        final int generation=capGeneration;boolean live(){return generation==capGeneration&&isLoaded();}
        @Override public int getTanks(){return 2;}
        @Override public FluidStack getFluidInTank(int slot){return !live()||slot<0||slot>1||tanks[slot].isEmpty()?FluidStack.EMPTY:new FluidStack(tanks[slot].getStoredFluid(),tanks[slot].getFill());}
        @Override public int getTankCapacity(int slot){return slot>=0&&slot<2?tanks[slot].getCapacityMb():0;}
        @Override public boolean isFluidValid(int slot,FluidStack stack){return slot==0&&live()&&!stack.isEmpty()&&accepts(stack.getFluid());}
        @Override public int fill(FluidStack stack,FluidAction action){if(!isFluidValid(0,stack))return 0;int count=Math.min(stack.getAmount(),tanks[0].getCapacityMb()-tanks[0].getFill());if(count<=0||!action.execute())return Math.max(0,count);configureInput(stack.getFluid());return tanks[0].fillMb(stack.getFluid(),count);}
        @Override public FluidStack drain(FluidStack stack,FluidAction action){return stack.isEmpty()||tanks[1].isEmpty()||!VanillaFluidEquivalence.sameSubstance(stack.getFluid(),tanks[1].getStoredFluid())?FluidStack.EMPTY:drain(stack.getAmount(),action);}
        @Override public FluidStack drain(int amount,FluidAction action){if(!live()||amount<=0||tanks[1].isEmpty())return FluidStack.EMPTY;var fluid=tanks[1].getStoredFluid();int count=Math.min(amount,tanks[1].getFill());return new FluidStack(fluid,action.execute()?tanks[1].drainMb(count):count);}
    }
    private void rebuildCaps(){capsLive=true;capGeneration++;var energyPort=new EnergyPort();nativeEnergyCap=LazyOptional.of(()->energyPort);forgeEnergyCap=LazyOptional.of(()->new LongEnergyWrapper(energyPort,null));fluidCap=LazyOptional.of(FluidPort::new);itemCap=LazyOptional.of(ItemPort::new);}
    @Override protected void setupFluidCapability(){}
    @Override public <T> LazyOptional<T> getMachineCapability(Capability<T> cap,@Nullable Direction side){
        if(cap==ForgeCapabilities.FLUID_HANDLER)return fluidCap.cast();if(cap==ForgeCapabilities.ITEM_HANDLER)return itemCap.cast();if(cap==ForgeCapabilities.ENERGY)return forgeEnergyCap.cast();
        if(cap==ModCapabilities.HBM_ENERGY_PROVIDER||cap==ModCapabilities.HBM_ENERGY_CONNECTOR)return nativeEnergyCap.cast();if(cap==ModCapabilities.HBM_ENERGY_RECEIVER)return LazyOptional.empty();return super.getMachineCapability(cap,side);
    }
    @Override public void invalidateCaps(){capsLive=false;capGeneration++;fluidCap.invalidate();itemCap.invalidate();nativeEnergyCap.invalidate();forgeEnergyCap.invalidate();super.invalidateCaps();}
    @Override public void reviveCaps(){super.reviveCaps();super.onLoad();rebuildCaps();}
    @Override public void saveAdditional(CompoundTag tag){super.saveAdditional(tag);tag.putInt("steam_turbine_version",1);tag.putInt("progress",progress);tag.putInt("max_progress",MAX_PROGRESS);tag.putBoolean("active",active);tanks[0].writeToNBT(tag,"input");tanks[1].writeToNBT(tag,"output");}
    @Override public void load(CompoundTag tag){loading=true;try{
        super.load(tag);capacity=1_000_000L;energy=Math.max(0,Math.min(capacity,energy));progress=Math.max(0,Math.min(MAX_PROGRESS-1,tag.getInt("progress")));active=tag.getBoolean("active");
        var safe=tag.copy();safe.putInt("input_max",inputCapacity);safe.putInt("output_max",outputCapacity);tanks[0].readFromNBT(safe,"input");tanks[1].readFromNBT(safe,"output");
    }finally{loading=false;}}
    @Override public Component getDisplayName(){return getDefaultName();}
    @Override protected Component getDefaultName(){return Component.translatable("container.hbm_m.steam_turbine");}
    @Override public @Nullable AbstractContainerMenu createMenu(int id,Inventory inventory,Player player){return MachineSteamTurbineMenu.create(id,inventory,this);}
}
