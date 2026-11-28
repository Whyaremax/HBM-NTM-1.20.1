package com.hbm_m.blockentity.machines;

import com.hbm_m.api.fluids.IFluidStandardTransceiverMK2;
import com.hbm_m.blockentity.BaseMachineBlockEntity;
import com.hbm_m.blockentity.ModBlockEntities;
import com.hbm_m.capability.ModCapabilities;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.inventory.fluid.tank.FluidTank;
import com.hbm_m.inventory.menu.IcfPressMenu;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.industrial.IcfPelletItem;
import com.hbm_m.item.liquids.FluidIdentifierItem;
import com.hbm_m.recipe.IcfFuel;
import com.hbm_m.recipe.IcfPressRecipes;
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

/** Passive source press: one atomic pellet per server tick, no fabricated HE requirement or generation. */
public final class MachineIcfPressBlockEntity extends BaseMachineBlockEntity implements IFluidStandardTransceiverMK2 {
    public static final int SLOT_EMPTY=0,SLOT_OUTPUT=1,SLOT_MUON=2,SLOT_RETURN=3,SLOT_SOLID_A=4,SLOT_SOLID_B=5,
            SLOT_IDENTIFIER_A=6,SLOT_IDENTIFIER_B=7,SLOT_COUNT=8,DATA_COUNT=4,TANK_CAPACITY=16_000;
    private final FluidTank[] tanks={new FluidTank(TANK_CAPACITY),new FluidTank(TANK_CAPACITY)};
    private int muon,stateVersion=1,generation;
    private boolean recoveryPaused,active,capsLive=true;
    private LazyOptional<IItemHandler> itemCap=LazyOptional.of(()->new ItemsPort(null));
    private LazyOptional<IFluidHandler> fluidCap=LazyOptional.of(FluidPort::new);
    private final ContainerData data=new ContainerData(){
        @Override public int getCount(){return DATA_COUNT;}
        @Override public int get(int i){return switch(i){case 0->muon;case 1->active?1:0;case 2->recoveryPaused?1:0;case 3->stateVersion==1?1:0;default->0;};}
        @Override public void set(int i,int value){}
    };
    public MachineIcfPressBlockEntity(BlockPos pos,BlockState state){
        super(ModBlockEntities.ICF_PRESS_BE.get(),pos,state,SLOT_COUNT,0,0);
        tanks[0].conform(ModFluids.DEUTERIUM.getSource());tanks[1].conform(ModFluids.TRITIUM.getSource());
    }
    private boolean live(){return capsLive&&level!=null&&!isRemoved()&&level.hasChunkAt(worldPosition)&&level.getBlockEntity(worldPosition)==this;}
    public boolean isFacilityReady(){return live();}
    @Override public boolean isLoaded(){return live();}
    public FluidTank[] getTanks(){return tanks;}
    public int getMuon(){return muon;}
    public int getMaxMuon(){return IcfPressRecipes.MUON_CREDIT;}
    public boolean isActive(){return active;}
    public ContainerData getData(){return data;}
    public ContainerData getContainerData(){return data;}
    public boolean isRecoveryPaused(){return recoveryPaused;}
    public boolean setRecoveryPaused(boolean value){
        if(!live()||level.isClientSide||!value&&stateVersion!=1)return false;
        recoveryPaused=value;active=false;setChanged();sendUpdateToClient();return true;
    }
    private @Nullable Fluid selected(int channel){
        var identifier=inventory.getStackInSlot(SLOT_IDENTIFIER_A+channel);
        if(!identifier.isEmpty()){
            if(!(identifier.getItem() instanceof FluidIdentifierItem))return null;
            var fluid=FluidIdentifierItem.getType(identifier,true);return IcfPressRecipes.fuelForFluid(fluid)==null?null:fluid;
        }
        var configured=tanks[channel].getTankType();return IcfPressRecipes.fuelForFluid(configured)==null?null:configured;
    }
    public boolean setSelectedFluid(int channel,Fluid fluid){
        if(channel<0||channel>1||!live()||level.isClientSide||stateVersion!=1||IcfPressRecipes.fuelForFluid(fluid)==null
                ||!tanks[channel].isEmpty()||tanks[channel].getPressure()!=0)return false;
        tanks[channel].conform(fluid);setChanged();sendUpdateToClient();return true;
    }
    private record FuelComponent(IcfFuel fuel,boolean fluid){}
    private @Nullable FuelComponent component(int channel){
        var tank=tanks[channel];
        var gas=IcfPressRecipes.fuelForFluid(tank.getStoredFluid());
        if(tank.getPressure()==0&&tank.getFill()>=IcfPressRecipes.FLUID_PER_COMPONENT&&gas!=null)return new FuelComponent(gas,true);
        var solid=IcfPressRecipes.fuelForSolid(inventory.getStackInSlot(SLOT_SOLID_A+channel));
        return solid==null?null:new FuelComponent(solid,false);
    }
    private boolean reloadMuon(){
        if(muon!=0)return false;var source=inventory.getStackInSlot(SLOT_MUON);
        if(!source.is(ModItems.PARTICLE_MUON.get())||source.hasTag())return false;
        var container=source.getCraftingRemainingItem();
        if(!container.is(ModItems.PARTICLE_EMPTY.get())||container.getCount()!=1)return false;
        var previous=inventory.getStackInSlot(SLOT_RETURN);
        if(!previous.isEmpty()&&(!ItemStack.isSameItemSameTags(previous,container)
                ||(long)previous.getCount()+container.getCount()>previous.getMaxStackSize()))return false;
        if(previous.isEmpty())inventory.setStackInSlot(SLOT_RETURN,container.copy());else previous.grow(container.getCount());
        source.shrink(1);muon=IcfPressRecipes.MUON_CREDIT;return true;
    }
    private boolean press(){
        if(!inventory.getStackInSlot(SLOT_EMPTY).is(ModItems.ICF_PELLET_EMPTY.get())||!inventory.getStackInSlot(SLOT_OUTPUT).isEmpty())return false;
        var first=component(0);var second=component(1);if(first==null||second==null||first.fuel()==second.fuel())return false;
        // Validate every component and the destination before any irreversible source consumption.
        var pellet=IcfPelletItem.create(first.fuel(),second.fuel(),muon>0);
        if(!IcfPelletItem.valid(pellet))throw new IllegalStateException("Validated source ICF pair could not be encoded");
        inventory.setStackInSlot(SLOT_OUTPUT,pellet);inventory.getStackInSlot(SLOT_EMPTY).shrink(1);
        if(first.fluid())tanks[0].drainMb(IcfPressRecipes.FLUID_PER_COMPONENT);else inventory.getStackInSlot(SLOT_SOLID_A).shrink(1);
        if(second.fluid())tanks[1].drainMb(IcfPressRecipes.FLUID_PER_COMPONENT);else inventory.getStackInSlot(SLOT_SOLID_B).shrink(1);
        if(muon>0)muon--;return true;
    }
    public static void tick(Level level,BlockPos pos,BlockState state,MachineIcfPressBlockEntity be){
        if(level.isClientSide||!be.live())return;be.active=false;
        if(be.stateVersion==1&&!be.recoveryPaused){
            for(int i=0;i<2;i++){var selected=be.selected(i);if(selected!=null&&be.tanks[i].isEmpty()&&be.tanks[i].getPressure()==0)be.tanks[i].conform(selected);}
            boolean changed=be.reloadMuon();be.active=be.press();
            if(changed||be.active)be.setChanged();
        }
        if(be.active||level.getGameTime()%5==0)be.sendUpdateToClient();
    }
    @Override protected boolean isItemValidForSlot(int slot,ItemStack stack){
        if(stateVersion!=1||recoveryPaused||stack.isEmpty())return false;
        return switch(slot){
            case SLOT_EMPTY->stack.is(ModItems.ICF_PELLET_EMPTY.get());
            case SLOT_MUON->stack.is(ModItems.PARTICLE_MUON.get())&&!stack.hasTag();
            case SLOT_SOLID_A,SLOT_SOLID_B->IcfPressRecipes.fuelForSolid(stack)!=null;
            case SLOT_IDENTIFIER_A,SLOT_IDENTIFIER_B->stack.getItem() instanceof FluidIdentifierItem;
            default->false;
        };
    }
    @Override protected Component getDefaultName(){return Component.translatable("container.hbm_m.icf_press");}
    @Override public Component getDisplayName(){return getDefaultName();}
    @Override public AbstractContainerMenu createMenu(int id,Inventory inventory,Player player){sendUpdateToClient();return new IcfPressMenu(id,inventory,this);}
    @Override public boolean canConnectEnergy(Direction side){return false;}
    @Override public boolean canReceive(){return false;}
    @Override public long receiveEnergy(long amount,boolean simulate){return 0;}
    @Override public void setEnergyStored(long amount){energy=capacity=0;}
    @Override public FluidTank[] getAllTanks(){return tanks;}
    @Override public FluidTank[] getReceivingTanks(){return stateVersion==1&&!recoveryPaused?tanks:FluidTank.EMPTY_ARRAY;}
    @Override public FluidTank[] getSendingTanks(){return recoveryPaused?tanks:FluidTank.EMPTY_ARRAY;}
    @Override public boolean canConnect(Fluid fluid,Direction side){return live();}
    private int demand(int channel,Fluid fluid,int pressure){var tank=tanks[channel];return live()&&!level.isClientSide&&stateVersion==1&&!recoveryPaused&&pressure==0
            &&IcfPressRecipes.fuelForFluid(fluid)!=null&&tank.getPressure()==0&&selected(channel)==fluid
            &&(tank.isEmpty()||tank.getStoredFluid()==fluid)?Math.max(0,TANK_CAPACITY-tank.getFill()):0;}
    @Override public long getDemand(Fluid fluid,int pressure){return (long)demand(0,fluid,pressure)+demand(1,fluid,pressure);}
    @Override public long transferFluid(Fluid fluid,int pressure,long amount){
        if(amount<=0)return amount;long remaining=amount;
        for(int i=0;i<2&&remaining>0;i++){int n=(int)Math.min(remaining,demand(i,fluid,pressure));if(n<=0)continue;
            if(tanks[i].isEmpty())tanks[i].conform(fluid);remaining-=tanks[i].fillNativeMb(fluid,pressure,n);}
        if(remaining!=amount)setChanged();return remaining;
    }
    private final class ItemsPort implements IItemHandler {
        private final int born=generation;private final @Nullable Direction side;
        ItemsPort(@Nullable Direction side){this.side=side;}private boolean valid(){return born==generation&&live()&&!level.isClientSide;}
        @Override public int getSlots(){return SLOT_COUNT;}
        @Override public ItemStack getStackInSlot(int i){return valid()&&i>=0&&i<SLOT_COUNT?inventory.getStackInSlot(i).copy():ItemStack.EMPTY;}
        @Override public int getSlotLimit(int i){return i<0||i>=SLOT_COUNT?0:i==SLOT_OUTPUT||i>=SLOT_IDENTIFIER_A?1:64;}
        @Override public boolean isItemValid(int i,ItemStack stack){boolean top=side==Direction.UP||side==Direction.DOWN;
            return valid()&&i>=0&&i<SLOT_IDENTIFIER_A&&(side==null||i<4||i==(top?SLOT_SOLID_A:SLOT_SOLID_B))&&isItemValidForSlot(i,stack);}
        @Override public ItemStack insertItem(int i,ItemStack stack,boolean simulate){return isItemValid(i,stack)?inventory.insertItem(i,stack,simulate):stack;}
        @Override public ItemStack extractItem(int i,int amount,boolean simulate){return valid()&&i>=0&&i<SLOT_COUNT&&amount>0
                &&(i==SLOT_OUTPUT||i==SLOT_RETURN||recoveryPaused)?inventory.extractItem(i,amount,simulate):ItemStack.EMPTY;}
    }
    private final class FluidPort implements IFluidHandler {
        private final int born=generation;private boolean valid(){return born==generation&&live()&&!level.isClientSide;}
        @Override public int getTanks(){return 2;}
        @Override public int getTankCapacity(int i){return valid()&&i>=0&&i<2?TANK_CAPACITY:0;}
        @Override public FluidStack getFluidInTank(int i){return valid()&&i>=0&&i<2&&!tanks[i].isEmpty()&&tanks[i].getPressure()==0?new FluidStack(tanks[i].getStoredFluid(),tanks[i].getFill()):FluidStack.EMPTY;}
        @Override public boolean isFluidValid(int i,FluidStack stack){return valid()&&i>=0&&i<2&&!stack.isEmpty()&&!stack.hasTag()&&demand(i,stack.getFluid(),0)>0;}
        @Override public int fill(FluidStack stack,FluidAction action){if(!valid()||stack.isEmpty()||stack.hasTag())return 0;int n=(int)Math.min(stack.getAmount(),getDemand(stack.getFluid(),0));
            return action.execute()?n-(int)transferFluid(stack.getFluid(),0,n):n;}
        @Override public FluidStack drain(FluidStack stack,FluidAction action){if(!valid()||stack.isEmpty()||stack.hasTag())return FluidStack.EMPTY;
            return drainMatching(stack.getFluid(),stack.getAmount(),action);}
        @Override public FluidStack drain(int amount,FluidAction action){return drainMatching(null,amount,action);}
        private FluidStack drainMatching(@Nullable Fluid wanted,int amount,FluidAction action){
            if(!valid()||!recoveryPaused||amount<=0)return FluidStack.EMPTY;int removed=0;Fluid selected=wanted;
            for(var tank:tanks){if(tank.isEmpty()||tank.getPressure()!=0||selected!=null&&tank.getStoredFluid()!=selected)continue;
                if(selected==null)selected=tank.getStoredFluid();int n=Math.min(amount-removed,tank.getFill());removed+=n;
                if(action.execute())tank.drainMb(n);if(removed>=amount)break;}
            if(removed>0&&action.execute())setChanged();return removed>0?new FluidStack(selected,removed):FluidStack.EMPTY;
        }
    }
    @Override public <T> LazyOptional<T> getMachineCapability(Capability<T> cap,@Nullable Direction side){
        if(cap==ForgeCapabilities.ENERGY||cap==ModCapabilities.HBM_ENERGY_RECEIVER||cap==ModCapabilities.HBM_ENERGY_PROVIDER||cap==ModCapabilities.HBM_ENERGY_CONNECTOR)return LazyOptional.empty();
        if(cap==ForgeCapabilities.FLUID_HANDLER)return fluidCap.cast();
        if(cap==ForgeCapabilities.ITEM_HANDLER)return side==null?itemCap.cast():LazyOptional.of(()->new ItemsPort(side)).cast();
        return super.getMachineCapability(cap,side);
    }
    private void rebuildCaps(){itemCap.invalidate();fluidCap.invalidate();capsLive=true;generation++;itemCap=LazyOptional.of(()->new ItemsPort(null));fluidCap=LazyOptional.of(FluidPort::new);}
    @Override public void onLoad(){super.onLoad();rebuildCaps();}
    @Override public void invalidateCaps(){capsLive=false;generation++;itemCap.invalidate();fluidCap.invalidate();super.invalidateCaps();}
    @Override public void reviveCaps(){super.reviveCaps();super.onLoad();rebuildCaps();}
    @Override public void saveAdditional(CompoundTag tag){super.saveAdditional(tag);tag.putInt("icfPressVersion",stateVersion);tag.putInt("muon",muon);
        tag.putBoolean("recovery",recoveryPaused);tag.putBoolean("active",active);for(int i=0;i<2;i++)tanks[i].writeToNBT(tag,"t"+i);}
    @Override public void load(CompoundTag source){var tag=source.copy();super.load(tag);capacity=energy=0;
        stateVersion=tag.contains("icfPressVersion")?tag.getInt("icfPressVersion"):1;
        boolean validMuon=!tag.contains("muon")||tag.contains("muon",Tag.TAG_INT)||tag.contains("muon",Tag.TAG_BYTE);
        int credit=tag.getInt("muon");if(!validMuon||credit<0||credit>IcfPressRecipes.MUON_CREDIT)stateVersion=-1;
        muon=stateVersion==1?credit:0;recoveryPaused=tag.getBoolean("recovery")||stateVersion!=1;active=false;
        for(int i=0;i<2;i++){tag.putInt("t"+i+"_max",TANK_CAPACITY);tanks[i].readFromNBT(tag,"t"+i);}
    }
}
