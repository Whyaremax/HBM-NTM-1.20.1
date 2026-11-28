package com.hbm_m.blockentity.machines;

import com.hbm_m.api.energy.LongEnergyWrapper;
import com.hbm_m.api.fluids.IFluidStandardTransceiverMK2;
import com.hbm_m.api.fluids.VanillaFluidEquivalence;
import com.hbm_m.block.machines.MachineLargeTurbineBlock;
import com.hbm_m.blockentity.BaseMachineBlockEntity;
import com.hbm_m.blockentity.ModBlockEntities;
import com.hbm_m.capability.ModCapabilities;
import com.hbm_m.interfaces.IEnergyModeHolder;
import com.hbm_m.interfaces.IEnergyProvider;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.inventory.fluid.tank.FluidTank;
import com.hbm_m.inventory.menu.MachineLargeTurbineMenu;
import com.hbm_m.item.liquids.FluidIdentifierItem;
import com.hbm_m.multiblock.PartRole;
import com.hbm_m.recipe.SteamTurbineProcess;
import com.hbm_m.sound.ClientSoundBootstrap;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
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

/** Original large turbine; stored electricity is retained instead of losing5% every tick. */
public final class MachineLargeTurbineBlockEntity extends BaseMachineBlockEntity
        implements IFluidStandardTransceiverMK2, IEnergyModeHolder {
    public static final int SLOT_FLUID_ID_IN=0, SLOT_FLUID_ID_OUT=1, SLOT_INPUT_IO_IN=2,
            SLOT_INPUT_IO_OUT=3, SLOT_BATTERY=4, SLOT_OUTPUT_IO_IN=5, SLOT_OUTPUT_IO_OUT=6;
    public static final int INVENTORY_SIZE=7, DATA_COUNT=8, INPUT_CAPACITY=512_000, OUTPUT_CAPACITY=10_240_000;
    public static final long ENERGY_CAPACITY=100_000_000;
    public static final double LARGE_EFFICIENCY=1D;
    private final FluidTank[] tanks;
    private final FluidTank[] inputs, outputs;
    private boolean loading, dirty, capsLive=true, active, formed;
    private int generation, packetTicks, lastInput, lastOutput;
    private long lastPower, checkedAt=Long.MIN_VALUE;
    private float rotor, previousRotor, fanAcceleration;
    private BlockState cachedState;
    private record Member(BlockPos position,PartRole role){}
    private List<Member> members=List.of();
    private List<BlockPos> chunks=List.of();
    private LazyOptional<IFluidHandler> fluids=LazyOptional.empty();
    private LazyOptional<IItemHandler> items=LazyOptional.empty();
    private LazyOptional<IEnergyProvider> nativeEnergy=LazyOptional.empty();
    private LazyOptional<IEnergyStorage> forgeEnergy=LazyOptional.empty();
    private final ContainerData data=new ContainerData(){
        @Override public int get(int index){return index<0||index>=DATA_COUNT?0:(int)(((index<4?energy:capacity)>>>((index%4)*16))&65535);}
        @Override public void set(int index,int value){
            if(level==null||!level.isClientSide||index<0||index>=DATA_COUNT)return;
            long mask=65535L<<((index%4)*16), word=((long)value&65535L)<<((index%4)*16);
            if(index<4)energy=(energy&~mask)|word;else capacity=(capacity&~mask)|word;
        }
        @Override public int getCount(){return DATA_COUNT;}
    };
    public MachineLargeTurbineBlockEntity(BlockPos pos,BlockState state){
        super(ModBlockEntities.LARGE_TURBINE_BE.get(),pos,state,INVENTORY_SIZE,ENERGY_CAPACITY,0,ENERGY_CAPACITY);
        tanks=new FluidTank[]{tank(ModFluids.STEAM.getSource(),INPUT_CAPACITY),tank(ModFluids.SPENTSTEAM.getSource(),OUTPUT_CAPACITY)};
        inputs=new FluidTank[]{tanks[0]};outputs=new FluidTank[]{tanks[1]};rebuildCaps();
    }
    private FluidTank tank(Fluid fluid,int capacity){return new FluidTank(fluid,capacity){
        @Override public void onContentsChanged(){if(!loading){dirty=true;setChanged();}}
    };}
    public static void tick(Level level,BlockPos pos,BlockState state,MachineLargeTurbineBlockEntity be){
        be.previousRotor=be.rotor;
        if(level.isClientSide){
            be.fanAcceleration=be.active?Math.min(15,be.fanAcceleration+.075F):Math.max(0,be.fanAcceleration-.1F);
            be.rotor+=be.fanAcceleration;
            if(be.rotor>=360){be.rotor-=360;be.previousRotor-=360;}
            ClientSoundBootstrap.updateSound(be,be.fanAcceleration>0,()->be.newLoopSound());return;
        }
        if(!be.isLoaded())return;
        be.ensureNetworkInitialized();boolean oldActive=be.active;
        be.lastInput=be.lastOutput=0;be.lastPower=0;be.active=false;
        if(be.isFacilityReady()){
            be.processContainers();
            var definition=SteamTurbineProcess.resolve(be.tanks[0].getTankType(),LARGE_EFFICIENCY);
            int complete=definition==null?0:be.tanks[0].getFill()/definition.inputAmount();
            // Original cap is ceil(wholeOps/5), not ceil(mB*.2)/quantum.
            int budget=complete/5+(complete%5==0?0:1);
            var credit = be.tanks[0].reactorPowerCredit();
            var result=SteamTurbineProcess.process(be.tanks[0],be.tanks[1],budget,LARGE_EFFICIENCY,Math.max(0,be.capacity-be.energy));
            be.active=result.operations()>0;
            if(be.active){be.setEnergyStored(be.energy+result.energyGenerated());be.lastInput=result.inputConsumed();be.lastOutput=result.outputProduced();be.lastPower=result.energyGenerated();}
            if (be.active && credit != null) credit.generated(level, result.energyGenerated());
            long previous=be.energy;be.chargeItemInSlot(SLOT_BATTERY);be.dirty|=previous!=be.energy;
        }
        be.dirty|=oldActive!=be.active;
        if(be.dirty)be.setChanged();
        if(++be.packetTicks>=5){be.packetTicks=0;if(be.dirty)be.sendUpdateToClient();be.dirty=false;}
    }
    private Object newLoopSound(){try{return Class.forName("com.hbm_m.sound.LargeTurbineSoundInstance").getConstructor(BlockPos.class).newInstance(worldPosition);}catch(ReflectiveOperationException error){throw new IllegalStateException(error);}}
    public boolean isFacilityReady(){
        if(!isLoaded()||!(getBlockState().getBlock() instanceof MachineLargeTurbineBlock block))return false;
        var state=getBlockState();
        if(state!=cachedState){
            cachedState=state;var helper=block.getStructureHelper();var facing=state.getValue(MachineLargeTurbineBlock.FACING);
            members=helper.getStructureMap().keySet().stream().filter(local->!local.equals(helper.getControllerOffset()))
                    .map(local->new Member(helper.getRotatedPos(worldPosition,local,facing),helper.resolvePartRole(local,block))).toList();
            chunks=members.stream().map(member->new ChunkPos(member.position())).distinct().map(chunk->new BlockPos(chunk.x<<4,worldPosition.getY(),chunk.z<<4)).toList();checkedAt=Long.MIN_VALUE;
        }
        for(var pos:chunks)if(!level.hasChunkAt(pos)){formed=false;checkedAt=Long.MIN_VALUE;return false;}
        long now=level.getGameTime();
        if(checkedAt==Long.MIN_VALUE||now<checkedAt||now-checkedAt>=20){
            checkedAt=now;formed=true;
            for(var member:members)if(!(level.getBlockEntity(member.position()) instanceof UniversalMachinePartBlockEntity part)
                    ||!worldPosition.equals(part.getControllerPos())||part.getPartRole()!=member.role()){formed=false;break;}
        }
        return formed;
    }
    public void refreshStructure(){cachedState=null;formed=false;checkedAt=Long.MIN_VALUE;}
    private boolean accepts(Fluid fluid){
        var definition=SteamTurbineProcess.resolve(fluid,LARGE_EFFICIENCY);
        return definition!=null&&tanks[0].getPressure()==0&&tanks[1].getPressure()==0
                &&(tanks[0].isEmpty()||VanillaFluidEquivalence.sameSubstance(tanks[0].getStoredFluid(),fluid))
                &&(tanks[1].isEmpty()||VanillaFluidEquivalence.sameSubstance(tanks[1].getStoredFluid(),definition.output()));
    }
    public boolean configureInput(Fluid fluid){
        if(!isFacilityReady()||!accepts(fluid))return false;
        if(tanks[0].isEmpty()&&!VanillaFluidEquivalence.sameSubstance(tanks[0].getTankType(),fluid))tanks[0].conform(fluid);
        var output=SteamTurbineProcess.resolve(fluid,LARGE_EFFICIENCY).output();
        if(tanks[1].isEmpty()&&!VanillaFluidEquivalence.sameSubstance(tanks[1].getTankType(),output))tanks[1].conform(output);
        dirty=true;setChanged();return true;
    }
    private void processContainers(){
        var slots=new ItemStack[INVENTORY_SIZE];for(int i=0;i<slots.length;i++)slots[i]=inventory.getStackInSlot(i);boolean changed=false;
        if(slots[0].getItem() instanceof FluidIdentifierItem&&slots[1].isEmpty()){
            var selected=FluidIdentifierItem.resolvePrimaryForTank(slots[0]);
            if(selected!=null&&configureInput(selected)){slots[1]=slots[0].copy();slots[0]=ItemStack.EMPTY;changed=true;}
        }
        if(!slots[2].isEmpty()&&tanks[0].isEmpty()){
            var container=slots[2].getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).orElse(null);
            if(container!=null)for(int i=0;i<Math.min(64,container.getTanks());i++){var fluid=container.getFluidInTank(i);if(!fluid.isEmpty()&&configureInput(fluid.getFluid()))break;}
        }
        // Never load a container against a newly incompatible retained output.
        if(accepts(tanks[0].getTankType()))changed|=tanks[0].loadTank(2,3,slots);
        changed|=tanks[1].unloadTank(5,6,slots);
        if(changed)for(int i=0;i<slots.length;i++)inventory.setStackInSlot(i,slots[i]);
    }
    public FluidTank[] getTanks(){return tanks;}
    public FluidTank[] getInputTanks(){return inputs;}
    public FluidTank[] getOutputTanks(){return outputs;}
    public ContainerData getData(){return data;}
    public ContainerData getContainerData(){return data;}
    public double getEfficiency(){return LARGE_EFFICIENCY;}
    public boolean isActive(){return active;}
    public int getLastInput(){return lastInput;}
    public int getLastOutput(){return lastOutput;}
    public long getLastPower(){return lastPower;}
    public float getAnim(float partial){return previousRotor+(rotor-previousRotor)*partial;}
    public float getFanAcceleration(){return fanAcceleration;}
    public int getPowerScaled(int scale){return (int)Math.min(scale,(double)energy*scale/Math.max(1,capacity));}
    @Override public int getCurrentMode(){return 2;}
    @Override public FluidTank[] getAllTanks(){return tanks;}
    @Override public FluidTank[] getReceivingTanks(){return inputs;}
    @Override public FluidTank[] getSendingTanks(){return outputs;}
    @Override public boolean isLoaded(){return capsLive&&!isRemoved()&&level!=null&&level.hasChunkAt(worldPosition);}
    @Override public boolean canConnectEnergy(Direction side){return side==null||side==getBlockState().getValue(MachineLargeTurbineBlock.FACING).getOpposite();}
    private boolean fluidSide(Direction side){return side==null||side.getAxis().isHorizontal()&&side!=getBlockState().getValue(MachineLargeTurbineBlock.FACING).getOpposite();}
    @Override public boolean canConnect(Fluid fluid,Direction side){return fluidSide(side)&&(accepts(fluid)||VanillaFluidEquivalence.sameSubstance(fluid,tanks[1].getTankType()));}
    @Override public boolean canReceive(){return false;}
    @Override public long receiveEnergy(long amount,boolean simulate){return 0;}
    @Override public boolean canExtract(){return isFacilityReady()&&super.canExtract();}
    @Override public long extractEnergy(long amount,boolean simulate){return amount>0?super.extractEnergy(amount,simulate):0;}
    @Override public void setEnergyStored(long amount){super.setEnergyStored(amount);if(!loading)dirty=true;}
    @Override public long getDemand(Fluid fluid,int pressure){return isFacilityReady()&&pressure==0&&accepts(fluid)?Math.max(0,tanks[0].getCapacityMb()-tanks[0].getFill()):0;}
    @Override public long transferFluid(Fluid fluid,int pressure,long amount){
        if(amount<=0||getDemand(fluid,pressure)<=0)return amount;
        int accepted=(int)Math.min(Math.min(amount,Integer.MAX_VALUE),getDemand(fluid,pressure));configureInput(fluid);return amount-tanks[0].fillMb(fluid,accepted);
    }
    @Override public long getFluidAvailable(Fluid fluid,int pressure){return isFacilityReady()&&pressure==0&&tanks[1].getPressure()==0&&!tanks[1].isEmpty()&&VanillaFluidEquivalence.sameSubstance(fluid,tanks[1].getStoredFluid())?tanks[1].getFill():0;}
    @Override public void useUpFluid(Fluid fluid,int pressure,long amount){if(amount>0&&getFluidAvailable(fluid,pressure)>0)tanks[1].drainMb((int)Math.min(Integer.MAX_VALUE,amount));}
    @Override protected boolean isItemValidForSlot(int slot,ItemStack stack){return switch(slot){
        case SLOT_FLUID_ID_IN->stack.getItem() instanceof FluidIdentifierItem;
        case SLOT_INPUT_IO_IN,SLOT_OUTPUT_IO_IN->stack.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).isPresent();
        case SLOT_BATTERY->isEnergyReceiverItem(stack);default->false;
    };}
    private final class ItemPort implements IItemHandler{
        final int created=generation;boolean live(){return created==generation&&isFacilityReady();}
        @Override public int getSlots(){return INVENTORY_SIZE;}
        @Override public ItemStack getStackInSlot(int slot){return live()?inventory.getStackInSlot(slot).copy():ItemStack.EMPTY;}
        @Override public int getSlotLimit(int slot){return inventory.getSlotLimit(slot);}
        @Override public boolean isItemValid(int slot,ItemStack stack){return live()&&isItemValidForSlot(slot,stack);}
        @Override public ItemStack insertItem(int slot,ItemStack stack,boolean simulate){return live()?inventory.insertItem(slot,stack,simulate):stack;}
        @Override public ItemStack extractItem(int slot,int amount,boolean simulate){return live()?inventory.extractItem(slot,amount,simulate):ItemStack.EMPTY;}
    }
    private final class EnergyPort implements IEnergyProvider{
        final int created=generation;boolean live(){return created==generation&&isFacilityReady();}
        @Override public boolean canConnectEnergy(Direction side){return live()&&MachineLargeTurbineBlockEntity.this.canConnectEnergy(side);}
        @Override public long getEnergyStored(){return live()?energy:0;}
        @Override public long getMaxEnergyStored(){return live()?capacity:0;}
        @Override public void setEnergyStored(long amount){if(live())MachineLargeTurbineBlockEntity.this.setEnergyStored(amount);}
        @Override public long getProvideSpeed(){return live()?maxExtract:0;}
        @Override public long extractEnergy(long amount,boolean simulate){return live()?MachineLargeTurbineBlockEntity.this.extractEnergy(amount,simulate):0;}
        @Override public boolean canExtract(){return live()&&MachineLargeTurbineBlockEntity.this.canExtract();}
    }
    private final class FluidPort implements IFluidHandler{
        final int created=generation;boolean live(){return created==generation&&isFacilityReady();}
        @Override public int getTanks(){return 2;}
        @Override public FluidStack getFluidInTank(int index){return !live()||index<0||index>1||tanks[index].isEmpty()?FluidStack.EMPTY:new FluidStack(tanks[index].getStoredFluid(),tanks[index].getFill());}
        @Override public int getTankCapacity(int index){return index<0||index>1?0:tanks[index].getCapacityMb();}
        @Override public boolean isFluidValid(int index,FluidStack stack){return live()&&index==0&&!stack.isEmpty()&&accepts(stack.getFluid());}
        @Override public int fill(FluidStack stack,FluidAction action){if(!isFluidValid(0,stack))return 0;int amount=(int)Math.min(stack.getAmount(),getDemand(stack.getFluid(),0));return action.execute()?amount-(int)transferFluid(stack.getFluid(),0,amount):amount;}
        @Override public FluidStack drain(FluidStack stack,FluidAction action){return stack.isEmpty()||!VanillaFluidEquivalence.sameSubstance(stack.getFluid(),tanks[1].getStoredFluid())?FluidStack.EMPTY:drain(stack.getAmount(),action);}
        @Override public FluidStack drain(int amount,FluidAction action){if(!live()||amount<=0||tanks[1].isEmpty())return FluidStack.EMPTY;var fluid=tanks[1].getStoredFluid();int drained=Math.min(amount,tanks[1].getFill());return new FluidStack(fluid,action.execute()?tanks[1].drainMb(drained):drained);}
    }
    private void rebuildCaps(){capsLive=true;generation++;var energyPort=new EnergyPort();nativeEnergy=LazyOptional.of(()->energyPort);forgeEnergy=LazyOptional.of(()->new LongEnergyWrapper(energyPort,null));fluids=LazyOptional.of(FluidPort::new);items=LazyOptional.of(ItemPort::new);}
    @Override protected void setupFluidCapability(){}
    @Override public <T> LazyOptional<T> getMachineCapability(Capability<T> capability,@Nullable Direction side){
        if(capability==ForgeCapabilities.FLUID_HANDLER)return fluidSide(side)?fluids.cast():LazyOptional.empty();
        if(capability==ForgeCapabilities.ITEM_HANDLER)return side==null?items.cast():LazyOptional.empty();
        if(capability==ForgeCapabilities.ENERGY)return canConnectEnergy(side)?forgeEnergy.cast():LazyOptional.empty();
        if(capability==ModCapabilities.HBM_ENERGY_PROVIDER||capability==ModCapabilities.HBM_ENERGY_CONNECTOR)return canConnectEnergy(side)?nativeEnergy.cast():LazyOptional.empty();
        if(capability==ModCapabilities.HBM_ENERGY_RECEIVER)return LazyOptional.empty();return super.getMachineCapability(capability,side);
    }
    @Override public void invalidateCaps(){capsLive=false;generation++;fluids.invalidate();items.invalidate();nativeEnergy.invalidate();forgeEnergy.invalidate();super.invalidateCaps();}
    @Override public void reviveCaps(){super.reviveCaps();super.onLoad();rebuildCaps();}
    @Override public void onChunkUnloaded(){if(level!=null&&level.isClientSide)ClientSoundBootstrap.updateSound(this,false,null);super.onChunkUnloaded();}
    @Override public void setRemoved(){if(level!=null&&level.isClientSide)ClientSoundBootstrap.updateSound(this,false,null);super.setRemoved();}
    @Override public void saveAdditional(CompoundTag tag){
        super.saveAdditional(tag);tag.putInt("large_turbine_version",1);tanks[0].writeToNBT(tag,"input");tanks[1].writeToNBT(tag,"output");
        tag.putBoolean("active",active);tag.putInt("lastInput",lastInput);tag.putInt("lastOutput",lastOutput);tag.putLong("lastPower",lastPower);
    }
    @Override public void load(CompoundTag tag){loading=true;try{
        super.load(tag);energy=Math.max(0,energy);capacity=Math.max(ENERGY_CAPACITY,Math.max(capacity,energy));
        tanks[0].readFromNBT(tag,"input");tanks[1].readFromNBT(tag,"output");active=tag.getBoolean("active");
        lastInput=Math.max(0,tag.getInt("lastInput"));lastOutput=Math.max(0,tag.getInt("lastOutput"));lastPower=Math.max(0,tag.getLong("lastPower"));refreshStructure();
    }finally{loading=false;}}
    @Override protected Component getDefaultName(){return Component.translatable("container.hbm_m.large_turbine");}
    @Override public Component getDisplayName(){return getDefaultName();}
    @Override public @Nullable AbstractContainerMenu createMenu(int id,Inventory inventory,Player player){return new MachineLargeTurbineMenu(id,inventory,this);}
    @Override public AABB getRenderBoundingBox(){return new AABB(worldPosition.offset(-4,0,-4),worldPosition.offset(5,3,5));}
}
