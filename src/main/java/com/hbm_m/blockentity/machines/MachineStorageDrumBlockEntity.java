package com.hbm_m.blockentity.machines;

import com.hbm_m.api.fluids.IFluidConnectorMK2;
import com.hbm_m.api.fluids.IFluidStandardSenderMK2;
import com.hbm_m.api.fluids.VanillaFluidEquivalence;
import com.hbm_m.blockentity.BaseMachineBlockEntity;
import com.hbm_m.blockentity.ModBlockEntities;
import com.hbm_m.capability.ModCapabilities;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.inventory.fluid.tank.FluidTank;
import com.hbm_m.inventory.menu.MachineStorageDrumMenu;
import com.hbm_m.platform.ModItemStackHandler;
import com.hbm_m.recipe.StorageDrumDecay;
import java.util.Arrays;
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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.IItemHandler;
import org.jetbrains.annotations.Nullable;

/** Installed shielded aging vessel. No radiation ray scanner, fluid venting, or random progress loss. */
public final class MachineStorageDrumBlockEntity extends BaseMachineBlockEntity implements IFluidStandardSenderMK2 {
    public static final int SLOT_COUNT=24,TANK_CAPACITY=16000,DATA_COUNT=48;
    private final int[] decayProgress=new int[SLOT_COUNT];
    private final ItemStack[] tracked=new ItemStack[SLOT_COUNT];
    private final FluidTank[] tanks=new FluidTank[2];
    private boolean loading,dirty,active,capsLive=true;
    private int capGeneration,packetTicks,blockedSlots;
    private LazyOptional<IFluidHandler> fluidCap=LazyOptional.empty();
    private LazyOptional<IItemHandler> automationCap=LazyOptional.empty();
    private final ContainerData data=new ContainerData(){
        @Override public int get(int index){return index>=0&&index<DATA_COUNT?(decayProgress[index/2]>>>(16*(index%2)))&65535:0;}
        @Override public void set(int index,int value){}
        @Override public int getCount(){return DATA_COUNT;}
    };
    public MachineStorageDrumBlockEntity(BlockPos pos,BlockState state){
        super(ModBlockEntities.STORAGE_DRUM_BE.get(),pos,state,SLOT_COUNT,0,0,0);Arrays.fill(tracked,ItemStack.EMPTY);
        tanks[0]=tank(ModFluids.WASTEFLUID.getSource());tanks[1]=tank(ModFluids.WASTEGAS.getSource());rebuildCaps();
    }
    private FluidTank tank(Fluid fluid){return new FluidTank(fluid,TANK_CAPACITY){@Override public void onContentsChanged(){if(!loading){dirty=true;setChanged();}}};}
    @Override protected ModItemStackHandler createInventoryHandler(int size){return new ModItemStackHandler(size){
        @Override public int getSlotLimit(int slot){return 1;}
        @Override public boolean isItemValid(int slot,ItemStack stack){return isItemValidForSlot(slot,stack);}
        @Override protected void onContentsChanged(int slot){if(!loading){track(slot);dirty=true;setChanged();}}
    };}
    private void track(int slot){
        if(tracked==null)return;var stack=inventory.getStackInSlot(slot);var previous=tracked[slot];
        if(previous==null||!ItemStack.matches(previous,stack)){decayProgress[slot]=0;tracked[slot]=stack.copy();}
    }
    public static void tick(Level level,BlockPos pos,BlockState state,MachineStorageDrumBlockEntity be){
        if(level.isClientSide||be.isRemoved()||!level.hasChunkAt(pos))return;
        boolean wasActive=be.active;int oldBlocked=be.blockedSlots;be.active=false;be.blockedSlots=0;
        for(int slot=0;slot<SLOT_COUNT;slot++){
            be.track(slot);var stack=be.inventory.getStackInSlot(slot);var rule=StorageDrumDecay.find(stack);if(rule==null)continue;
            // Preserve oversized old/NBT stacks rather than overwriting64 items
            // with a single result. They remain manually/automatically recoverable.
            if(stack.getCount()!=1){be.blockedSlots++;continue;}
            int duration=rule.durationTicks();
            if(be.decayProgress[slot]<duration){be.decayProgress[slot]++;be.active=true;be.dirty=true;}
            if(be.decayProgress[slot]>=duration){
                if(!be.outputFits(rule)){be.blockedSlots++;continue;}
                // Validate both coproduct buffers before mutating any material.
                if(rule.liquid()>0)be.tanks[0].fillMb(ModFluids.WASTEFLUID.getSource(),rule.liquid());
                if(rule.gas()>0)be.tanks[1].fillMb(ModFluids.WASTEGAS.getSource(),rule.gas());
                be.inventory.setStackInSlot(slot,rule.output());be.active=true;be.dirty=true;
            }
        }
        // Six adjacent loaded connectors only; no world scan or forced chunks.
        for(var side:Direction.values()){
            var neighbor=pos.relative(side);if(level.isOutsideBuildHeight(neighbor)||!level.hasChunkAt(neighbor))continue;
            if(!(level.getBlockEntity(neighbor) instanceof IFluidConnectorMK2))continue;
            for(var tank:be.tanks)if(!tank.isEmpty())be.tryProvide(tank,level,neighbor,side);
        }
        be.dirty|=wasActive!=be.active||oldBlocked!=be.blockedSlots;if(be.dirty)be.setChanged();
        if(++be.packetTicks>=10){be.packetTicks=0;if(be.dirty)be.sendUpdateToClient();be.dirty=false;}
    }
    private boolean outputFits(StorageDrumDecay.Definition rule){return fits(tanks[0],ModFluids.WASTEFLUID.getSource(),rule.liquid())&&fits(tanks[1],ModFluids.WASTEGAS.getSource(),rule.gas());}
    private static boolean fits(FluidTank tank,Fluid fluid,int amount){return amount==0||tank.getPressure()==0&&VanillaFluidEquivalence.sameSubstance(tank.getTankType(),fluid)&&tank.getFill()+amount<=tank.getCapacityMb()&&(tank.isEmpty()||VanillaFluidEquivalence.sameSubstance(tank.getStoredFluid(),fluid));}
    public FluidTank[] getOutputTanks(){return tanks;}
    @Override public FluidTank[] getAllTanks(){return tanks;}
    @Override public FluidTank[] getSendingTanks(){return tanks;}
    public int getProgress(int slot){return slot>=0&&slot<SLOT_COUNT?decayProgress[slot]:0;}
    public int getDuration(int slot){if(slot<0||slot>=SLOT_COUNT)return 0;var rule=StorageDrumDecay.find(inventory.getStackInSlot(slot));return rule==null?0:rule.durationTicks();}
    public boolean isActive(){return active;}
    public int getBlockedSlots(){return blockedSlots;}
    public ContainerData getContainerData(){return data;}
    @Override public boolean isLoaded(){return capsLive&&!isRemoved()&&level!=null&&level.hasChunkAt(worldPosition);}
    @Override public boolean canConnectEnergy(Direction side){return false;}
    @Override public boolean canConnect(Fluid fluid,Direction side){return side!=null&&(VanillaFluidEquivalence.sameSubstance(fluid,ModFluids.WASTEFLUID.getSource())||VanillaFluidEquivalence.sameSubstance(fluid,ModFluids.WASTEGAS.getSource()));}
    @Override public long getFluidAvailable(Fluid fluid,int pressure){return isLoaded()?IFluidStandardSenderMK2.super.getFluidAvailable(fluid,pressure):0;}
    @Override public void useUpFluid(Fluid fluid,int pressure,long amount){if(isLoaded()&&amount>0)IFluidStandardSenderMK2.super.useUpFluid(fluid,pressure,amount);}
    @Override protected boolean isItemValidForSlot(int slot,ItemStack stack){return StorageDrumDecay.find(stack)!=null;}
    private boolean canExtract(int slot){var stack=inventory.getStackInSlot(slot);return stack.getCount()!=1||StorageDrumDecay.find(stack)==null;}
    private final class ItemPort implements IItemHandler {
        final int generation=capGeneration;boolean live(){return generation==capGeneration&&isLoaded();}
        @Override public int getSlots(){return SLOT_COUNT;}
        @Override public ItemStack getStackInSlot(int slot){return live()?inventory.getStackInSlot(slot):ItemStack.EMPTY;}
        @Override public int getSlotLimit(int slot){return 1;}
        @Override public boolean isItemValid(int slot,ItemStack stack){return live()&&isItemValidForSlot(slot,stack);}
        @Override public ItemStack insertItem(int slot,ItemStack stack,boolean simulate){return live()?inventory.insertItem(slot,stack,simulate):stack;}
        @Override public ItemStack extractItem(int slot,int amount,boolean simulate){return live()&&canExtract(slot)?inventory.extractItem(slot,amount,simulate):ItemStack.EMPTY;}
    }
    private final class FluidPort implements IFluidHandler {
        final int generation=capGeneration;boolean live(){return generation==capGeneration&&isLoaded();}
        @Override public int getTanks(){return 2;}
        @Override public FluidStack getFluidInTank(int index){return live()&&!tanks[index].isEmpty()?new FluidStack(tanks[index].getStoredFluid(),tanks[index].getFill()):FluidStack.EMPTY;}
        @Override public int getTankCapacity(int index){return TANK_CAPACITY;}
        @Override public boolean isFluidValid(int index,FluidStack stack){return false;}
        @Override public int fill(FluidStack stack,FluidAction action){return 0;}
        @Override public FluidStack drain(FluidStack stack,FluidAction action){return stack.isEmpty()?FluidStack.EMPTY:drainMatching(stack.getFluid(),stack.getAmount(),action);}
        @Override public FluidStack drain(int amount,FluidAction action){return drainMatching(null,amount,action);}
        private FluidStack drainMatching(Fluid fluid,int amount,FluidAction action){
            if(!live()||amount<=0)return FluidStack.EMPTY;Fluid chosen=fluid;int drained=0;
            for(var tank:tanks){if(tank.isEmpty()||chosen!=null&&!VanillaFluidEquivalence.sameSubstance(chosen,tank.getStoredFluid()))continue;if(chosen==null)chosen=tank.getStoredFluid();int part=Math.min(amount-drained,tank.getFill());drained+=action.execute()?tank.drainMb(part):part;if(drained>=amount)break;}
            return drained<=0?FluidStack.EMPTY:new FluidStack(chosen,drained);
        }
    }
    private void rebuildCaps(){capsLive=true;capGeneration++;fluidCap=LazyOptional.of(FluidPort::new);automationCap=LazyOptional.of(ItemPort::new);}
    @Override public <T> LazyOptional<T> getMachineCapability(Capability<T> cap,@Nullable Direction side){if(cap==ForgeCapabilities.FLUID_HANDLER)return fluidCap.cast();if(cap==ForgeCapabilities.ITEM_HANDLER)return automationCap.cast();if(cap==ForgeCapabilities.ENERGY||cap==ModCapabilities.HBM_ENERGY_PROVIDER||cap==ModCapabilities.HBM_ENERGY_RECEIVER||cap==ModCapabilities.HBM_ENERGY_CONNECTOR)return LazyOptional.empty();return super.getMachineCapability(cap,side);}
    @Override public void invalidateCaps(){capsLive=false;capGeneration++;fluidCap.invalidate();automationCap.invalidate();super.invalidateCaps();}
    @Override public void reviveCaps(){super.reviveCaps();super.onLoad();rebuildCaps();}
    @Override public void saveAdditional(CompoundTag tag){super.saveAdditional(tag);tag.putInt("storageDrumVersion",1);tag.putIntArray("decayProgress",decayProgress.clone());for(int i=0;i<2;i++)tag.put("wasteTank"+i,tanks[i].writeNBT(new CompoundTag()));tag.putBoolean("active",active);tag.putInt("blockedSlots",blockedSlots);}
    @Override public void load(CompoundTag tag){loading=true;try{
        super.load(tag);int[] saved=tag.getIntArray("decayProgress");
        for(int slot=0;slot<SLOT_COUNT;slot++){var stack=inventory.getStackInSlot(slot);tracked[slot]=stack.copy();var rule=StorageDrumDecay.find(stack);decayProgress[slot]=rule!=null&&stack.getCount()==1&&slot<saved.length?Math.max(0,Math.min(rule.durationTicks(),saved[slot])):0;}
        for(int i=0;i<2;i++)if(tag.contains("wasteTank"+i))tanks[i].readNBT(tag.getCompound("wasteTank"+i));active=tag.getBoolean("active");blockedSlots=Math.max(0,Math.min(SLOT_COUNT,tag.getInt("blockedSlots")));
    }finally{loading=false;}}
    @Override protected Component getDefaultName(){return Component.translatable("container.hbm_m.storage_drum");}
    @Override public Component getDisplayName(){return getDefaultName();}
    @Override public AbstractContainerMenu createMenu(int id,Inventory inventory,Player player){sendUpdateToClient();return new MachineStorageDrumMenu(id,inventory,this);}
}
