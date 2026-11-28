package com.hbm_m.blockentity.machines;

import com.hbm_m.api.fluids.IFluidStandardTransceiverMK2;
import com.hbm_m.api.fluids.IFluidStandardReceiverMK2;
import com.hbm_m.api.fluids.VanillaFluidEquivalence;
import com.hbm_m.blockentity.BaseMachineBlockEntity;
import com.hbm_m.blockentity.ModBlockEntities;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.inventory.fluid.tank.FluidTank;
import com.hbm_m.inventory.menu.MachineFractionTowerMenu;
import com.hbm_m.recipe.FractionRecipes;
import com.hbm_m.capability.ModCapabilities;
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
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import org.jetbrains.annotations.Nullable;

/** Passive stackable legacy fractionator. Each segment adds 100mB/10t throughput, not energy demand. */
public class MachineFractionTowerBlockEntity extends BaseMachineBlockEntity implements IFluidStandardTransceiverMK2 {
    public static final int TANK_CAPACITY=FractionRecipes.TANK_CAPACITY,MAX_PROGRESS=FractionRecipes.DURATION;
    private final FluidTank[] tanks=new FluidTank[3],inputs=new FluidTank[1],outputs=new FluidTank[2];
    private LazyOptional<IFluidHandler> fluidCap=LazyOptional.empty();
    private boolean active,recoveryPaused,loading,dirty,capsLive=true;
    private int progress,packetTicks,capGeneration;
    private final ContainerData data=new ContainerData(){
        @Override public int get(int index){return index==0?progress:index==1&&active?1:0;}
        @Override public void set(int index,int value){}
        @Override public int getCount(){return 2;}
    };
    public MachineFractionTowerBlockEntity(BlockPos pos,BlockState state){
        super(ModBlockEntities.FRACTION_TOWER_BE.get(),pos,state,0,0L,0L,0L);
        for(int i=0;i<3;i++)tanks[i]=new FluidTank(TANK_CAPACITY){@Override public void onContentsChanged(){if(!loading){dirty=true;setChanged();}}};
        inputs[0]=tanks[0];outputs[0]=tanks[1];outputs[1]=tanks[2];configure(ModFluids.HEAVYOIL.getSource());rebuildCaps();
    }
    public static void tick(Level level,BlockPos pos,BlockState state,MachineFractionTowerBlockEntity be){if(!level.isClientSide)be.serverTick();}
    private void serverTick(){
        if(level==null||isRemoved()||!level.hasChunkAt(worldPosition))return;
        boolean previousActive=active;
        var above=segment(3);var below=segment(-3);
        // Configuration flows up; never relabel or erase already-retained substances.
        if(below!=null){if(recoveryPaused!=below.recoveryPaused){recoveryPaused=below.recoveryPaused;dirty=true;}if(!recoveryPaused&&canConfigure(below.getSelectedFluid()))configure(below.getSelectedFluid());}
        if(above!=null&&!recoveryPaused&&!above.recoveryPaused&&above.canConfigure(getSelectedFluid())){
            above.configure(getSelectedFluid());move(tanks[0],above.tanks[0]);move(above.tanks[1],tanks[1]);move(above.tanks[2],tanks[2]);
        }
        var recipe=FractionRecipes.get(getSelectedFluid());
        if(recipe!=null&&canConfigure(getSelectedFluid()))configure(getSelectedFluid());
        active=!recoveryPaused&&canProcess(recipe);
        if(active){dirty=true;if(++progress>=MAX_PROGRESS){
            // Both fractions were checked before consuming any feed.
            tanks[0].drainMb(FractionRecipes.INPUT_AMOUNT);tanks[1].fillMb(recipe.left(),recipe.leftAmount());tanks[2].fillMb(recipe.right(),recipe.rightAmount());progress=0;dirty=true;
        }}
        dirty|=active!=previousActive;
        if(dirty)setChanged();
        if(++packetTicks>=10){packetTicks=0;if(dirty)sendUpdateToClient();dirty=false;}
    }
    private @Nullable MachineFractionTowerBlockEntity segment(int dy){
        if(level==null)return null;var pos=worldPosition.offset(0,dy,0);
        if(level.isOutsideBuildHeight(pos)||!level.hasChunkAt(pos))return null;
        return level.getBlockEntity(pos) instanceof MachineFractionTowerBlockEntity be&&!be.isRemoved()?be:null;
    }
    private static void move(FluidTank source,FluidTank target){
        if(source.isEmpty()||!VanillaFluidEquivalence.sameSubstance(source.getStoredFluid(),target.getTankType())||source.getPressure()!=target.getPressure())return;
        int accepted=target.fillMb(source.getStoredFluid(),Math.min(source.getFill(),Math.max(0,target.getCapacityMb()-target.getFill())));if(accepted>0)source.drainMb(accepted);
    }
    private boolean canProcess(@Nullable FractionRecipes.Entry recipe){
        return recipe!=null&&tanks[0].getFill()>=FractionRecipes.INPUT_AMOUNT&&VanillaFluidEquivalence.sameSubstance(tanks[0].getStoredFluid(),recipe.input())
                &&outputFits(tanks[1],recipe.left(),recipe.leftAmount())&&outputFits(tanks[2],recipe.right(),recipe.rightAmount());
    }
    private static boolean outputFits(FluidTank tank,Fluid fluid,int amount){return tank.getFill()+amount<=tank.getCapacityMb()&&(tank.isEmpty()||VanillaFluidEquivalence.sameSubstance(tank.getStoredFluid(),fluid));}
    private boolean canConfigure(Fluid input){
        var recipe=FractionRecipes.get(input);if(recipe==null)return false;
        return (tanks[0].isEmpty()||VanillaFluidEquivalence.sameSubstance(tanks[0].getStoredFluid(),recipe.input()))
            &&(tanks[1].isEmpty()||VanillaFluidEquivalence.sameSubstance(tanks[1].getStoredFluid(),recipe.left()))
            &&(tanks[2].isEmpty()||VanillaFluidEquivalence.sameSubstance(tanks[2].getStoredFluid(),recipe.right()));
    }
    private void configure(Fluid input){
        var recipe=FractionRecipes.get(input);if(recipe==null||!canConfigure(input))return;
        if(!VanillaFluidEquivalence.sameSubstance(tanks[0].getTankType(),recipe.input()))tanks[0].conform(recipe.input());
        if(!VanillaFluidEquivalence.sameSubstance(tanks[1].getTankType(),recipe.left()))tanks[1].conform(recipe.left());
        if(!VanillaFluidEquivalence.sameSubstance(tanks[2].getTankType(),recipe.right()))tanks[2].conform(recipe.right());
    }
    public boolean isBottomSegment(){return segment(-3)==null;}
    public boolean setSelectedFluid(Fluid input){
        if(level==null||level.isClientSide||!isBottomSegment()||FractionRecipes.get(input)==null)return false;
        if(VanillaFluidEquivalence.sameSubstance(input,getSelectedFluid()))return true;
        // Bounded by dimension height, no recursive flood or chunk loading.
        for(var current=this;current!=null;current=current.segment(3))if(!current.isEmpty())return false;
        for(var current=this;current!=null;current=current.segment(3)){current.configure(input);current.progress=0;current.dirty=true;current.setChanged();current.sendUpdateToClient();}
        return true;
    }
    private boolean isEmpty(){for(var tank:tanks)if(!tank.isEmpty())return false;return true;}
    public boolean setRecoveryPaused(boolean paused){
        if(level==null||level.isClientSide||!isBottomSegment())return false;
        for(var current=this;current!=null;current=current.segment(3)){current.recoveryPaused=paused;current.active=false;current.dirty=true;current.setChanged();current.sendUpdateToClient();}return true;
    }
    public boolean isRecoveryPaused(){return recoveryPaused;}
    public Fluid getSelectedFluid(){return tanks[0].getTankType();}
    public FluidTank[] getInputTanks(){return inputs;}
    public FluidTank[] getOutputTanks(){return outputs;}
    @Override public FluidTank[] getAllTanks(){return tanks;}
    @Override public FluidTank[] getReceivingTanks(){return recoveryPaused?new FluidTank[0]:inputs;}
    @Override public FluidTank[] getSendingTanks(){return recoveryPaused?tanks:outputs;}
    @Override public boolean isLoaded(){return capsLive&&!isRemoved()&&level!=null&&level.hasChunkAt(worldPosition);}
    private boolean accepts(Fluid fluid,int pressure){return isLoaded()&&!recoveryPaused&&FractionRecipes.get(getSelectedFluid())!=null&&VanillaFluidEquivalence.sameSubstance(getSelectedFluid(),fluid)&&IFluidStandardReceiverMK2.receiverTankMatches(tanks[0],fluid,pressure);}
    @Override public long getDemand(Fluid fluid,int pressure){return accepts(fluid,pressure)?TANK_CAPACITY-tanks[0].getFill():0;}
    @Override public long transferFluid(Fluid fluid,int pressure,long amount){return amount>0&&accepts(fluid,pressure)?amount-IFluidStandardReceiverMK2.receiverFillReceivingTankMb(tanks[0],fluid,amount):amount;}
    @Override public long getFluidAvailable(Fluid fluid,int pressure){return isLoaded()?IFluidStandardTransceiverMK2.super.getFluidAvailable(fluid,pressure):0;}
    @Override public void useUpFluid(Fluid fluid,int pressure,long amount){if(isLoaded())IFluidStandardTransceiverMK2.super.useUpFluid(fluid,pressure,amount);}
    public int getProgress(){return progress;}
    public int getMaxProgress(){return MAX_PROGRESS;}
    public int getProgressScaled(int scale){return progress*scale/MAX_PROGRESS;}
    public boolean isActive(){return active;}
    /** Retained API: false pauses safely; true resumes, never fabricates feed or completed work. */
    public void setActive(boolean active){setRecoveryPaused(!active);}
    public ContainerData getContainerData(){return data;}
    private final class Port implements IFluidHandler {
        private final int generation=capGeneration;
        private boolean live(){return generation==capGeneration&&isLoaded();}
        @Override public int getTanks(){return 3;}
        @Override public FluidStack getFluidInTank(int i){return tanks[i].isEmpty()?FluidStack.EMPTY:new FluidStack(tanks[i].getStoredFluid(),tanks[i].getFill());}
        @Override public int getTankCapacity(int i){return TANK_CAPACITY;}
        @Override public boolean isFluidValid(int i,FluidStack stack){return live()&&i==0&&!stack.isEmpty()&&accepts(stack.getFluid(),0);}
        @Override public int fill(FluidStack stack,FluidAction action){if(!live()||stack.isEmpty()||!accepts(stack.getFluid(),0))return 0;int amount=Math.min(stack.getAmount(),TANK_CAPACITY-tanks[0].getFill());return action.execute()?tanks[0].fillMb(stack.getFluid(),amount):amount;}
        @Override public FluidStack drain(FluidStack stack,FluidAction action){return stack.isEmpty()?FluidStack.EMPTY:drainMatching(stack.getFluid(),stack.getAmount(),action);}
        @Override public FluidStack drain(int amount,FluidAction action){return drainMatching(null,amount,action);}
        private FluidStack drainMatching(Fluid fluid,int amount,FluidAction action){if(!live()||amount<=0)return FluidStack.EMPTY;Fluid chosen=fluid;int drained=0;for(var tank:getSendingTanks()){if(tank.isEmpty()||chosen!=null&&!VanillaFluidEquivalence.sameSubstance(chosen,tank.getStoredFluid()))continue;if(chosen==null)chosen=tank.getStoredFluid();int part=Math.min(amount-drained,tank.getFill());drained+=action.execute()?tank.drainMb(part):part;if(drained>=amount)break;}return drained==0?FluidStack.EMPTY:new FluidStack(VanillaFluidEquivalence.forVanillaContainerFill(chosen),drained);}
    }
    private void rebuildCaps(){capsLive=true;capGeneration++;fluidCap=LazyOptional.of(Port::new);}
    @Override public <T> LazyOptional<T> getMachineCapability(Capability<T> capability,@Nullable Direction side){
        if(capability==ForgeCapabilities.FLUID_HANDLER)return fluidCap.cast();
        if(capability==ForgeCapabilities.ENERGY||capability==ModCapabilities.HBM_ENERGY_CONNECTOR||capability==ModCapabilities.HBM_ENERGY_RECEIVER||capability==ModCapabilities.HBM_ENERGY_PROVIDER)return LazyOptional.empty();
        return super.getMachineCapability(capability,side);
    }
    @Override public void invalidateCaps(){capsLive=false;capGeneration++;fluidCap.invalidate();super.invalidateCaps();}
    @Override public void reviveCaps(){super.reviveCaps();super.onLoad();rebuildCaps();}
    @Override public AABB getRenderBoundingBox(){return new AABB(worldPosition.offset(-1,0,-1),worldPosition.offset(2,3,2));}
    @Override public void saveAdditional(CompoundTag tag){super.saveAdditional(tag);tag.putInt("fraction_version",1);tag.putInt("progress",progress);tag.putBoolean("active",active);tag.putBoolean("recoveryPaused",recoveryPaused);for(int i=0;i<3;i++)tag.put("fractionTank"+i,tanks[i].writeNBT(new CompoundTag()));}
    @Override public void load(CompoundTag tag){loading=true;try{super.load(tag);progress=Math.max(0,Math.min(MAX_PROGRESS-1,tag.getInt("progress")));active=tag.getBoolean("active");recoveryPaused=tag.getBoolean("recoveryPaused");for(int i=0;i<3;i++)if(tag.contains("fractionTank"+i))tanks[i].readNBT(tag.getCompound("fractionTank"+i));}finally{loading=false;}}
    @Override protected Component getDefaultName(){return Component.translatable("container.hbm_m.fraction_tower");}
    @Override public Component getDisplayName(){return getDefaultName();}
    @Override protected boolean isItemValidForSlot(int slot,ItemStack stack){return false;}
    @Override public AbstractContainerMenu createMenu(int id,Inventory inventory,Player player){sendUpdateToClient();return MachineFractionTowerMenu.create(id,inventory,this);}
}
