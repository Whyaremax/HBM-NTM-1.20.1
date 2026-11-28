package com.hbm_m.blockentity.machines;

import com.hbm_m.api.energy.LongEnergyWrapper;
import com.hbm_m.api.fluids.IFluidStandardTransceiverMK2;
import com.hbm_m.api.fluids.VanillaFluidEquivalence;
import com.hbm_m.blockentity.BaseMachineBlockEntity;
import com.hbm_m.blockentity.ModBlockEntities;
import com.hbm_m.capability.ModCapabilities;
import com.hbm_m.interfaces.IEnergyReceiver;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.inventory.fluid.tank.FluidTank;
import com.hbm_m.inventory.menu.MachineMixerMenu;
import com.hbm_m.item.liquids.FluidIdentifierItem;
import com.hbm_m.multiblock.PartRole;
import com.hbm_m.recipe.CompressorRecipes;
import com.hbm_m.recipe.MixerRecipes;
import com.hbm_m.recipe.MixerRecipes.MixerRecipe;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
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
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.IItemHandler;
import org.jetbrains.annotations.Nullable;

/** Source solid-reagent mixer plus the four preserved published fluid-only compatibility recipes. */
public final class MachineMixerBlockEntity extends BaseMachineBlockEntity implements IFluidStandardTransceiverMK2 {
    public static final int SLOT_BATTERY=0,SLOT_SOLID=1,SLOT_IDENTIFIER=2,SLOT_UPGRADE_1=3,SLOT_UPGRADE_2=4,SLOT_COUNT=5;
    public static final int TANK_INPUT_A=0,TANK_INPUT_B=1,TANK_OUTPUT=2,INPUT_CAPACITY=16_000,OUTPUT_CAPACITY=24_000,DATA_COUNT=12;
    // Retain the published modern100k buffer. Source reaction work/power remain recipe-specific.
    public static final long ENERGY_CAPACITY=100_000,ENERGY_RECEIVE_RATE=1_000;
    private final FluidTank[] tanks={new FluidTank(INPUT_CAPACITY),new FluidTank(INPUT_CAPACITY),new FluidTank(OUTPUT_CAPACITY)};
    private int progress,maxProgress=100,stateVersion=1,generation;
    private String paidFingerprint="";
    private boolean active,recoveryPaused,capsLive=true;
    private LazyOptional<IItemHandler> items=LazyOptional.of(()->new ItemsPort(()->true));
    private LazyOptional<IFluidHandler> fluids=LazyOptional.of(()->new FluidPort(()->true));
    private LazyOptional<IEnergyReceiver> nativePower=LazyOptional.of(()->new EnergyPort(()->true));
    private LazyOptional<IEnergyStorage> forgePower=LazyOptional.of(()->new LongEnergyWrapper(new EnergyPort(()->true),null));
    private final ContainerData data=new ContainerData(){
        @Override public int getCount(){return DATA_COUNT;}
        @Override public int get(int i){if(i<0||i>=DATA_COUNT)return 0;
            if(i<2)return progress>>>(i*16)&65535;if(i<4)return maxProgress>>>((i-2)*16)&65535;
            long value=i<8?energy:capacity;return (int)(value>>>((i-(i<8?4:8))*16))&65535;
        }
        @Override public void set(int i,int value){}
    };
    public MachineMixerBlockEntity(BlockPos pos,BlockState state){super(ModBlockEntities.MIXER_BE.get(),pos,state,SLOT_COUNT,ENERGY_CAPACITY,ENERGY_RECEIVE_RATE);}
    private boolean live(){return capsLive&&level!=null&&!isRemoved()&&level.hasChunkAt(worldPosition)&&level.getBlockEntity(worldPosition)==this;}
    @Override public boolean isLoaded(){return live();}
    public List<MixerRecipe> getAvailableRecipes(){return MixerRecipes.getAll();}
    public FluidTank[] getTanks(){return tanks;}
    public FluidTank getTank(int index){return tanks[index>=0&&index<3?index:0];}
    public FluidTank[] getInputTanks(){return new FluidTank[]{tanks[0],tanks[1]};}
    public FluidTank[] getOutputTanks(){return new FluidTank[]{tanks[2]};}
    public ContainerData getContainerData(){return data;}
    public int getProgress(){return progress;}
    public int getMaxProgress(){return maxProgress;}
    public int getProgressScaled(int scale){return maxProgress<=0?0:(int)((long)progress*scale/maxProgress);}
    public boolean isActive(){return active;}
    public void setActive(boolean active){this.active=active;setChanged();}
    public boolean isRecoveryPaused(){return recoveryPaused;}
    public boolean setRecoveryPaused(boolean value){if(!live()||level.isClientSide||!value&&stateVersion!=1)return false;
        recoveryPaused=value;active=false;setChanged();sendUpdateToClient();return true;}
    private @Nullable Fluid outputFilter(){
        var identifier=inventory.getStackInSlot(SLOT_IDENTIFIER);
        if(identifier.isEmpty())return null;
        return identifier.getItem() instanceof FluidIdentifierItem?FluidIdentifierItem.getType(identifier,true):ModFluids.NONE.getSource();
    }
    private Fluid contents(int index){var tank=tanks[index];return tank.isEmpty()?tank.getTankType():tank.getStoredFluid();}
    public @Nullable MixerRecipe getCurrentRecipe(){
        var filter=outputFilter();
        for(var row:MixerRecipes.getAll())if((filter==null||VanillaFluidEquivalence.sameSubstance(filter,row.output()))
                &&row.matches(contents(0),contents(1))&&row.matchesSolid(inventory.getStackInSlot(SLOT_SOLID)))return row;
        return null;
    }
    private String fingerprint(MixerRecipe row){
        var text=new StringBuilder();
        text.append(BuiltInRegistries.FLUID.getKey(row.inputA())).append(':').append(row.amountA()).append('|')
            .append(BuiltInRegistries.FLUID.getKey(row.inputB())).append(':').append(row.amountB()).append('|')
            .append(BuiltInRegistries.FLUID.getKey(row.output())).append(':').append(row.outputAmount()).append('|')
            .append(row.duration()).append('|').append(row.energyPerTick()).append('|').append(row.solidCount());
        if(row.solidInput()!=null){var solid=inventory.getStackInSlot(SLOT_SOLID);text.append('|').append(row.solidInput().toJson())
            .append('|').append(BuiltInRegistries.ITEM.getKey(solid.getItem())).append('|').append(solid.getTag());}
        return text.toString();
    }
    private boolean canProcess(MixerRecipe row){
        boolean direct=row.isDirectOrder(contents(0));var a=tanks[direct?0:1];var b=tanks[direct?1:0];var out=tanks[2];
        return energy>=row.energyPerTick()&&row.matchesSolid(inventory.getStackInSlot(SLOT_SOLID))
            &&(row.amountA()==0||a.getPressure()==0&&a.getFill()>=row.amountA())
            &&(row.amountB()==0||b.getPressure()==0&&b.getFill()>=row.amountB())
            &&out.getPressure()==0&&(out.isEmpty()||VanillaFluidEquivalence.sameSubstance(out.getStoredFluid(),row.output()))
            &&(long)out.getFill()+row.outputAmount()<=OUTPUT_CAPACITY;
    }
    private void complete(MixerRecipe row){
        boolean direct=row.isDirectOrder(contents(0));var a=tanks[direct?0:1];var b=tanks[direct?1:0];var out=tanks[2];
        if(out.isEmpty())out.conform(row.output());
        if(out.fillNativeMb(row.output(),0,row.outputAmount())!=row.outputAmount())throw new IllegalStateException("Validated mixer output batch rejected");
        // Amounts belong to SOURCE A/B, not physical tank order. Never swap them twice.
        if(row.amountA()>0)a.drainMb(row.amountA());if(row.amountB()>0)b.drainMb(row.amountB());
        if(row.solidInput()!=null)inventory.getStackInSlot(SLOT_SOLID).shrink(row.solidCount());
    }
    public static void tick(Level level,BlockPos pos,BlockState state,MachineMixerBlockEntity be){
        if(level.isClientSide||!be.live())return;be.active=false;
        if(be.stateVersion==1&&!be.recoveryPaused){
            be.ensureNetworkInitialized();be.chargeFromBatterySlot(SLOT_BATTERY);
            var row=be.getCurrentRecipe();String current=row==null?"":be.fingerprint(row);
            if(!current.equals(be.paidFingerprint)){be.progress=0;be.paidFingerprint=current;be.setChanged();}
            if(row!=null){be.maxProgress=row.duration();if(be.progress<0||be.progress>=be.maxProgress)be.progress=0;
                if(be.canProcess(row)){be.energy-=row.energyPerTick();be.progress++;be.active=true;
                    if(be.progress==be.maxProgress){be.complete(row);be.progress=0;}be.setChanged();}}
        }
        if(be.active||level.getGameTime()%5==0)be.sendUpdateToClient();
    }
    @Override protected Component getDefaultName(){return Component.translatable("container.hbm_m.mixer");}
    @Override public Component getDisplayName(){return getDefaultName();}
    @Override public AbstractContainerMenu createMenu(int id,Inventory inventory,Player player){sendUpdateToClient();return MachineMixerMenu.create(id,inventory,this);}
    @Override protected boolean isItemValidForSlot(int slot,ItemStack stack){
        if(stateVersion!=1||recoveryPaused||stack.isEmpty())return false;
        return switch(slot){
            case SLOT_BATTERY->isEnergyProviderItem(stack);
            case SLOT_SOLID->MixerRecipes.getAll().stream().anyMatch(row->row.solidInput()!=null&&row.solidInput().test(stack));
            case SLOT_IDENTIFIER->stack.getItem() instanceof FluidIdentifierItem;
            default->false; // Source upgrade slots are retained/recoverable, not falsely advertised as implemented.
        };
    }
    @Override public FluidTank[] getAllTanks(){return tanks;}
    @Override public FluidTank[] getReceivingTanks(){return stateVersion==1&&!recoveryPaused?getInputTanks():FluidTank.EMPTY_ARRAY;}
    @Override public FluidTank[] getSendingTanks(){return recoveryPaused?tanks:getOutputTanks();}
    @Override public boolean canConnect(Fluid fluid,Direction side){return live();}
    private boolean isInput(Fluid fluid){return CompressorRecipes.validFluid(fluid)&&MixerRecipes.getAll().stream()
        .anyMatch(row->row.amountA()>0&&VanillaFluidEquivalence.sameSubstance(row.inputA(),fluid)
            ||row.amountB()>0&&VanillaFluidEquivalence.sameSubstance(row.inputB(),fluid));}
    private int inputTank(Fluid fluid){
        if(!live()||level.isClientSide||stateVersion!=1||recoveryPaused||!isInput(fluid))return -1;
        var filter=outputFilter();
        if(filter!=null){
            for(var row:MixerRecipes.getAll())if(VanillaFluidEquivalence.sameSubstance(row.output(),filter)){
                for(int i=0;i<2;i++){int required=i==0?row.amountA():row.amountB();Fluid expected=i==0?row.inputA():row.inputB();
                    if(required>0&&VanillaFluidEquivalence.sameSubstance(expected,fluid)&&fillable(i,fluid))return i;}
            }return -1;
        }
        for(int i=0;i<2;i++)if(!tanks[i].isEmpty()&&fillable(i,fluid))return i;
        for(int i=0;i<2;i++)if(tanks[i].isEmpty()&&VanillaFluidEquivalence.sameSubstance(tanks[i].getTankType(),fluid)&&fillable(i,fluid))return i;
        for(int i=0;i<2;i++)if(tanks[i].isEmpty()&&fillable(i,fluid))return i;
        return -1;
    }
    private boolean fillable(int i,Fluid fluid){return tanks[i].getPressure()==0&&tanks[i].getFill()<INPUT_CAPACITY
        &&(tanks[i].isEmpty()||VanillaFluidEquivalence.sameSubstance(tanks[i].getStoredFluid(),fluid));}
    @Override public long getDemand(Fluid fluid,int pressure){int i=pressure==0?inputTank(fluid):-1;return i<0?0:INPUT_CAPACITY-tanks[i].getFill();}
    @Override public long transferFluid(Fluid fluid,int pressure,long amount){
        if(amount<=0)return amount;int i=pressure==0?inputTank(fluid):-1;if(i<0)return amount;
        int n=(int)Math.min(amount,INPUT_CAPACITY-tanks[i].getFill());
        if(tanks[i].isEmpty())tanks[i].conform(VanillaFluidEquivalence.forVanillaContainerFill(fluid));
        int accepted=tanks[i].fillNativeMb(fluid,0,n);if(accepted>0)setChanged();return amount-accepted;
    }
    @Override public long receiveEnergy(long amount,boolean simulate){if(!live()||level.isClientSide||stateVersion!=1||amount<=0)return 0;
        long n=Math.min(amount,Math.min(ENERGY_RECEIVE_RATE,Math.max(0,ENERGY_CAPACITY-energy)));if(!simulate&&n>0){energy+=n;setChanged();}return n;}
    @Override public boolean canReceive(){return live()&&stateVersion==1&&energy<ENERGY_CAPACITY;}
    @Override public void setEnergyStored(long amount){energy=Math.max(0,Math.min(ENERGY_CAPACITY,amount));setChanged();}
    private final class EnergyPort implements IEnergyReceiver {
        final int born=generation;final java.util.function.BooleanSupplier parent;EnergyPort(java.util.function.BooleanSupplier parent){this.parent=parent;}
        boolean valid(){return born==generation&&live()&&parent.getAsBoolean();}
        @Override public Object energyStorageIdentity(){return MachineMixerBlockEntity.this;}
        @Override public boolean canConnectEnergy(Direction side){return valid();}
        @Override public long getEnergyStored(){return valid()?energy:0;}
        @Override public long getMaxEnergyStored(){return valid()?ENERGY_CAPACITY:0;}
        @Override public void setEnergyStored(long n){if(valid()&&!level.isClientSide)MachineMixerBlockEntity.this.setEnergyStored(n);}
        @Override public long getReceiveSpeed(){return valid()?ENERGY_RECEIVE_RATE:0;}
        @Override public Priority getPriority(){return Priority.NORMAL;}
        @Override public long receiveEnergy(long n,boolean simulate){return valid()?MachineMixerBlockEntity.this.receiveEnergy(n,simulate):0;}
        @Override public boolean canReceive(){return valid()&&MachineMixerBlockEntity.this.canReceive();}
    }
    private final class ItemsPort implements IItemHandler {
        final int born=generation;final java.util.function.BooleanSupplier parent;ItemsPort(java.util.function.BooleanSupplier parent){this.parent=parent;}
        boolean valid(){return born==generation&&live()&&!level.isClientSide&&parent.getAsBoolean();}
        @Override public int getSlots(){return SLOT_COUNT;}
        @Override public int getSlotLimit(int i){return i<0||i>=SLOT_COUNT?0:i==SLOT_IDENTIFIER?1:64;}
        @Override public ItemStack getStackInSlot(int i){return valid()&&i>=0&&i<SLOT_COUNT?inventory.getStackInSlot(i).copy():ItemStack.EMPTY;}
        @Override public boolean isItemValid(int i,ItemStack stack){return valid()&&i==SLOT_SOLID&&isItemValidForSlot(i,stack);}
        @Override public ItemStack insertItem(int i,ItemStack stack,boolean simulate){return isItemValid(i,stack)?inventory.insertItem(i,stack,simulate):stack;}
        @Override public ItemStack extractItem(int i,int n,boolean simulate){return valid()&&recoveryPaused&&i>=0&&i<SLOT_COUNT?inventory.extractItem(i,n,simulate):ItemStack.EMPTY;}
    }
    private final class FluidPort implements IFluidHandler {
        final int born=generation;final java.util.function.BooleanSupplier parent;FluidPort(java.util.function.BooleanSupplier parent){this.parent=parent;}
        boolean valid(){return born==generation&&live()&&!level.isClientSide&&parent.getAsBoolean();}
        @Override public int getTanks(){return 3;}
        @Override public int getTankCapacity(int i){return valid()&&i>=0&&i<3?(i<2?INPUT_CAPACITY:OUTPUT_CAPACITY):0;}
        @Override public FluidStack getFluidInTank(int i){return valid()&&i>=0&&i<3&&!tanks[i].isEmpty()&&tanks[i].getPressure()==0
            ?new FluidStack(VanillaFluidEquivalence.forVanillaContainerFill(tanks[i].getStoredFluid()),tanks[i].getFill()):FluidStack.EMPTY;}
        @Override public boolean isFluidValid(int i,FluidStack stack){return valid()&&i>=0&&i<2&&!stack.isEmpty()&&!stack.hasTag()&&inputTank(stack.getFluid())==i;}
        @Override public int fill(FluidStack stack,FluidAction action){if(!valid()||stack.isEmpty()||stack.hasTag())return 0;
            int n=(int)Math.min(stack.getAmount(),getDemand(stack.getFluid(),0));return action.execute()?n-(int)transferFluid(stack.getFluid(),0,n):n;}
        @Override public FluidStack drain(FluidStack stack,FluidAction action){return !valid()||stack.isEmpty()||stack.hasTag()?FluidStack.EMPTY:drainMatching(stack.getFluid(),stack.getAmount(),action);}
        @Override public FluidStack drain(int amount,FluidAction action){return drainMatching(null,amount,action);}
        private FluidStack drainMatching(@Nullable Fluid requested,int amount,FluidAction action){
            if(!valid()||amount<=0)return FluidStack.EMPTY;int n=0;Fluid chosen=requested;
            for(var tank:getSendingTanks()){if(tank.isEmpty()||tank.getPressure()!=0||chosen!=null&&!VanillaFluidEquivalence.sameSubstance(chosen,tank.getStoredFluid()))continue;
                if(chosen==null)chosen=tank.getStoredFluid();int part=Math.min(amount-n,tank.getFill());n+=part;
                if(action.execute())tank.drainMb(part);if(n==amount)break;}
            if(n>0&&action.execute())setChanged();return n==0?FluidStack.EMPTY:new FluidStack(VanillaFluidEquivalence.forVanillaContainerFill(chosen),n);
        }
    }
    @Override public <T> LazyOptional<T> getMachineCapability(Capability<T> cap,@Nullable Direction side){
        if(cap==ForgeCapabilities.ITEM_HANDLER)return items.cast();if(cap==ForgeCapabilities.FLUID_HANDLER)return fluids.cast();
        if(cap==ForgeCapabilities.ENERGY)return forgePower.cast();
        if(cap==ModCapabilities.HBM_ENERGY_RECEIVER||cap==ModCapabilities.HBM_ENERGY_CONNECTOR)return nativePower.cast();
        if(cap==ModCapabilities.HBM_ENERGY_PROVIDER)return LazyOptional.empty();return super.getMachineCapability(cap,side);
    }
    public <T> LazyOptional<T> getCapabilityForPart(UniversalMachinePartBlockEntity part,Capability<T> cap,@Nullable Direction side){
        int born=generation,partBorn=part.getCapabilityGeneration();
        boolean energyCap=cap==ForgeCapabilities.ENERGY||cap==ModCapabilities.HBM_ENERGY_CONNECTOR||cap==ModCapabilities.HBM_ENERGY_RECEIVER;
        java.util.function.BooleanSupplier parent=()->born==generation&&live()&&!part.isRemoved()&&partBorn==part.getCapabilityGeneration()
            &&level.hasChunkAt(part.getBlockPos())&&level.getBlockEntity(part.getBlockPos())==part&&worldPosition.equals(part.getControllerPos())
            &&part.getPartRole()==PartRole.UNIVERSAL_CONNECTOR&&(side==null||(energyCap?part.getAllowedEnergySides():part.getAllowedFluidSides()).isEmpty()
                ||(energyCap?part.getAllowedEnergySides():part.getAllowedFluidSides()).contains(side));
        if(!parent.getAsBoolean())return LazyOptional.empty();
        if(cap==ForgeCapabilities.ITEM_HANDLER)return LazyOptional.of(()->new ItemsPort(parent)).cast();
        if(cap==ForgeCapabilities.FLUID_HANDLER)return LazyOptional.of(()->new FluidPort(parent)).cast();
        if(cap==ForgeCapabilities.ENERGY)return LazyOptional.of(()->new LongEnergyWrapper(new EnergyPort(parent),null)).cast();
        if(cap==ModCapabilities.HBM_ENERGY_RECEIVER||cap==ModCapabilities.HBM_ENERGY_CONNECTOR)return LazyOptional.of(()->new EnergyPort(parent)).cast();
        return LazyOptional.empty();
    }
    private void rebuild(){items.invalidate();fluids.invalidate();nativePower.invalidate();forgePower.invalidate();capsLive=true;generation++;
        items=LazyOptional.of(()->new ItemsPort(()->true));fluids=LazyOptional.of(()->new FluidPort(()->true));
        nativePower=LazyOptional.of(()->new EnergyPort(()->true));forgePower=LazyOptional.of(()->new LongEnergyWrapper(new EnergyPort(()->true),null));}
    @Override public void onLoad(){super.onLoad();rebuild();}
    @Override public void invalidateCaps(){capsLive=false;generation++;items.invalidate();fluids.invalidate();nativePower.invalidate();forgePower.invalidate();super.invalidateCaps();}
    @Override public void reviveCaps(){super.reviveCaps();super.onLoad();rebuild();}
    @Override protected void saveAdditional(CompoundTag tag){super.saveAdditional(tag);tag.putInt("mixerVersion",stateVersion);tag.putInt("progress",progress);
        tag.putInt("max_progress",maxProgress);tag.putBoolean("active",active);tag.putBoolean("recovery",recoveryPaused);tag.putString("paidFingerprint",paidFingerprint);
        for(int i=0;i<3;i++)tag.put("tank_"+i,tanks[i].writeNBT(new CompoundTag()));}
    @Override public void load(CompoundTag source){var tag=source.copy();super.load(tag);capacity=ENERGY_CAPACITY;energy=Math.max(0,Math.min(ENERGY_CAPACITY,energy));
        stateVersion=tag.contains("mixerVersion")?tag.getInt("mixerVersion"):1;
        progress=stateVersion==1&&tag.contains("mixerVersion")?Math.max(0,Math.min(999_999,tag.getInt("progress"))):0;
        maxProgress=Math.max(1,Math.min(1_000_000,tag.getInt("max_progress")));active=stateVersion==1&&tag.getBoolean("active");
        recoveryPaused=tag.getBoolean("recovery")||stateVersion!=1;paidFingerprint=tag.getString("paidFingerprint");
        for(int i=0;i<3;i++)if(tag.contains("tank_"+i))tanks[i].readNBT(tag.getCompound("tank_"+i));
    }
}
