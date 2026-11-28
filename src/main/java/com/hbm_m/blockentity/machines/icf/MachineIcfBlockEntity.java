package com.hbm_m.blockentity.machines.icf;

import com.hbm_m.advancement.Milestones;
import com.hbm_m.advancement.GenerationStreak;
import com.hbm_m.api.energy.LongEnergyWrapper;
import com.hbm_m.api.fluids.IFluidStandardReceiverMK2;
import com.hbm_m.api.fluids.IFluidStandardTransceiverMK2;
import com.hbm_m.api.fluids.VanillaFluidEquivalence;
import com.hbm_m.blockentity.BaseMachineBlockEntity;
import com.hbm_m.blockentity.ModBlockEntities;
import com.hbm_m.blockentity.machines.UniversalMachinePartBlockEntity;
import com.hbm_m.capability.ModCapabilities;
import com.hbm_m.inventory.fluid.FluidType;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.inventory.fluid.tank.FluidTank;
import com.hbm_m.inventory.fluid.trait.FT_Heatable;
import com.hbm_m.inventory.menu.IcfMenu;
import com.hbm_m.interfaces.IEnergyProvider;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.industrial.IcfPelletItem;
import com.hbm_m.item.liquids.FluidIdentifierItem;
import com.hbm_m.multiblock.PartRole;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.IItemHandler;
import org.jetbrains.annotations.Nullable;

/** Physical ICF vessel: paid optical pulses are not FE and never persist as usable input. */
public final class MachineIcfBlockEntity extends BaseMachineBlockEntity implements IFluidStandardTransceiverMK2 {
    public static final long MAX_HEAT=IcfThermalProcess.MAX_HEAT,MAX_LASER=1_000_000_000_000L;
    public static final long RATED_OUTPUT = 1_000_000_000_000L;
    public static final long ENERGY_CAPACITY = 2 * RATED_OUTPUT;
    private static final long RATED_HEATING = 50_000_000L;
    public static final int COOLANT_CAPACITY=512000,STELLAR_CAPACITY=24000,DATA_COUNT=32;
    private final FluidTank[] tanks,inputs,outputs;
    private int stateVersion=1,generation,packetTicks;
    private boolean loading,dirty,capsLive=true,assembled,recoveryPaused,cachedFormed;
    private long heat,heatup,laser,maxLaser,incomingLaser,incomingCapacity,lastIcfTick=Long.MIN_VALUE,pendingEpoch=Long.MIN_VALUE,checkedAt=Long.MIN_VALUE;
    private long generatedPower;
    private final GenerationStreak sustainedOutput = new GenerationStreak("icf_sustained", 1, 200);
    private int consumption,output;
    private Ports rootPorts;
    private LazyOptional<PowerPort> nativePower;
    private LazyOptional<IEnergyStorage> forgePower;
    private final Map<BlockPos,Ports> partPorts=new HashMap<>();
    private final ContainerData data=new ContainerData(){@Override public int getCount(){return DATA_COUNT;}@Override public int get(int i){if(i<0||i>=DATA_COUNT)return 0;long n=switch(i/4){case 0->laser;case 1->maxLaser;case 2->heat;case 3->heatup;case 4->consumption;case 5->output;case 6->generatedPower;default->energy;};return(int)(n>>>(16*(i%4)))&65535;}@Override public void set(int i,int value){}};
    public MachineIcfBlockEntity(BlockPos pos,BlockState state){super(ModBlockEntities.ICF_BE.get(),pos,state,12,ENERGY_CAPACITY,0,RATED_OUTPUT);tanks=new FluidTank[]{tank(ModFluids.SODIUM.getSource(),COOLANT_CAPACITY),tank(ModFluids.SODIUM_HOT.getSource(),COOLANT_CAPACITY),tank(ModFluids.STELLAR_FLUX.getSource(),STELLAR_CAPACITY)};inputs=new FluidTank[]{tanks[0]};outputs=new FluidTank[]{tanks[1],tanks[2]};rebuildCaps();}
    private FluidTank tank(Fluid fluid,int size){return new FluidTank(fluid,size){@Override public void onContentsChanged(){changed();}};}
    private void changed(){if(!loading){dirty=true;setChanged();}}
    public Direction getFacing(){return getBlockState().getValue(com.hbm_m.block.machines.icf.MachineIcfBlock.FACING);}
    public boolean isLoaded(){return capsLive&&!isRemoved()&&level!=null&&level.hasChunkAt(worldPosition)&&level.getBlockEntity(worldPosition)==this;}
    public void markAssembled(){assembled=true;checkedAt=Long.MIN_VALUE;changed();if(level instanceof ServerLevel)IcfSimulationManager.register(this);}
    public boolean isFacilityReady(){if(!assembled||!isLoaded())return false;if(!(level instanceof ServerLevel server))return level.isClientSide;if(!IcfVesselAssembly.allLoaded(server,worldPosition,getFacing())){checkedAt=Long.MIN_VALUE;return false;}long now=level.getGameTime();if(checkedAt==Long.MIN_VALUE||now<checkedAt||now-checkedAt>=20){checkedAt=now;cachedFormed=IcfVesselAssembly.formed(server,this);}return cachedFormed;}
    public long getLastIcfTick(){return lastIcfTick;}
    public void beginIcfTick(long epoch){if(level==null||level.isClientSide||epoch!=level.getGameTime()||epoch<=lastIcfTick||epoch==pendingEpoch||!isFacilityReady())return;pendingEpoch=epoch;incomingLaser=incomingCapacity=0;}
    public void receiveIcfLaser(long paid,long available,long epoch){if(level==null||level.isClientSide||epoch!=pendingEpoch||epoch!=level.getGameTime()||epoch<=lastIcfTick||paid<0||available<paid||available<=0||available>MAX_LASER||!isFacilityReady()||stateVersion!=1)return;incomingLaser=Math.min(MAX_LASER,incomingLaser+paid);incomingCapacity=Math.min(MAX_LASER,incomingCapacity+available);}
    public void finishIcfTick(long epoch){
        if(level==null||level.isClientSide||epoch!=pendingEpoch||epoch!=level.getGameTime()||epoch<=lastIcfTick||!isFacilityReady())return;
        long oldHeat=heat,oldHeatup=heatup,oldLaser=laser,oldMaxLaser=maxLaser,oldPower=generatedPower;int oldConsumption=consumption,oldOutput=output;
        generatedPower = 0;
        lastIcfTick=epoch;pendingEpoch=Long.MIN_VALUE;laser=incomingLaser;maxLaser=incomingCapacity;incomingLaser=incomingCapacity=0;heatup=0;consumption=output=0;
        if(stateVersion!=1){setChanged();return;}
        if(!recoveryPaused)queuePellets();
        var active=inventory.getStackInSlot(5);var fuel=IcfPelletItem.read(active);
        if(!recoveryPaused&&active.getCount()==1&&fuel.isPresent()&&laser>=IcfPelletItem.ignitionEnergy(fuel.get())){
            long paid=Math.min(laser,IcfPelletItem.maxDepletion(fuel.get())-fuel.get().depletion());long predicted=(long)(paid*IcfPelletItem.reactivity(fuel.get()));int stellar=IcfThermalProcess.stellarForHeat(heat+predicted);
            if(paid>0&&tanks[2].getPressure()==0&&tanks[2].getTankType()==ModFluids.STELLAR_FLUX.getSource()&&tanks[2].getFill()<=STELLAR_CAPACITY-stellar){
                heatup=IcfPelletItem.react(active,paid);heat+=heatup;
                if(tanks[2].fillNativeMb(ModFluids.STELLAR_FLUX.getSource(),0,stellar)!=stellar)throw new IllegalStateException("Validated ICF stellar output rejected");
                if(IcfPelletItem.isDepleted(active))inventory.setStackInSlot(5,new ItemStack(ModItems.ICF_PELLET_DEPLETED.get()));
            }
        }
        // A full/wrong product buffer stops fuel burn, not the paid laser's
        // visible physical heating. No false SCRAM or material deletion.
        if(heatup==0)heat+=laser/4;
        cool();heat=IcfThermalProcess.passive(heat);
        if (consumption > 0 && heatup > 0) {
            // Count fresh fusion heat only. Optical heating and stored heat cannot produce electrical output.
            long potential = Math.min(heatup, RATED_HEATING) * (RATED_OUTPUT / RATED_HEATING);
            generatedPower = Math.min(potential, capacity - energy);
            if (generatedPower > 0) {
                setEnergyStored(energy + generatedPower);
                Milestones.award(this, "icf");
                sustainedOutput.record(this, epoch, generatedPower);
            }
        }
        if(heat!=oldHeat||heatup!=oldHeatup||laser!=oldLaser||maxLaser!=oldMaxLaser||consumption!=oldConsumption||output!=oldOutput||generatedPower!=oldPower)changed();else setChanged();
    }
    private void queuePellets(){var active=inventory.getStackInSlot(5);if(active.getCount()==1&&IcfPelletItem.valid(active)&&IcfPelletItem.isDepleted(active)){inventory.setStackInSlot(5,new ItemStack(ModItems.ICF_PELLET_DEPLETED.get()));active=inventory.getStackInSlot(5);changed();}if(active.getCount()==1&&active.is(ModItems.ICF_PELLET_DEPLETED.get()))for(int i=6;i<=10;i++)if(inventory.getStackInSlot(i).isEmpty()){inventory.setStackInSlot(i,active.copy());inventory.setStackInSlot(5,ItemStack.EMPTY);changed();break;}if(inventory.getStackInSlot(5).isEmpty())for(int i=0;i<5;i++){var fresh=inventory.getStackInSlot(i);if(fresh.getCount()==1&&IcfPelletItem.valid(fresh)&&!IcfPelletItem.isDepleted(fresh)){inventory.setStackInSlot(5,fresh.copy());inventory.setStackInSlot(i,ItemStack.EMPTY);changed();break;}}}
    private static @Nullable FT_Heatable heating(Fluid fluid){var trait=FluidType.getTrait(fluid,FT_Heatable.class);if(trait==null||!Double.isFinite(trait.getEfficiency(FT_Heatable.HeatingType.ICF))||trait.getEfficiency(FT_Heatable.HeatingType.ICF)<=0)return null;var step=trait.getFirstStep();return step!=null&&step.amountReq>0&&step.amountProduced>0&&step.heatReq>0&&step.typeProduced!=Fluids.EMPTY&&step.typeProduced!=ModFluids.NONE.getSource()?trait:null;}
    private void cool(){var trait=heating(tanks[0].getTankType());if(trait==null||tanks[0].getPressure()!=0||tanks[1].getPressure()!=0)return;var step=trait.getFirstStep();if(!tanks[1].isEmpty()&&tanks[1].getStoredFluid()!=step.typeProduced)return;
        long cycles=Math.min(tanks[0].getFill()/step.amountReq,Math.min(Math.max(0,COOLANT_CAPACITY-tanks[1].getFill())/step.amountProduced,IcfThermalProcess.heatLimitedCycles(heat,step.heatReq,trait.getEfficiency(FT_Heatable.HeatingType.ICF))));if(cycles<=0)return;
        int used=(int)(cycles*step.amountReq),made=(int)(cycles*step.amountProduced);if(tanks[1].isEmpty())tanks[1].conform(step.typeProduced);if(tanks[1].fillNativeMb(step.typeProduced,0,made)!=made)throw new IllegalStateException("Validated ICF coolant output rejected");tanks[0].drainMb(used);heat-=cycles*step.heatReq;consumption=used;output=made;
    }
    public boolean setSelectedFluid(Fluid fluid){var trait=heating(fluid);if(level==null||level.isClientSide||stateVersion!=1||trait==null||!tanks[0].isEmpty()&&(tanks[0].getStoredFluid()!=fluid||tanks[0].getPressure()!=0)||!tanks[1].isEmpty()&&(tanks[1].getStoredFluid()!=trait.getFirstStep().typeProduced||tanks[1].getPressure()!=0))return false;if(tanks[0].isEmpty())tanks[0].withPressure(0).conform(fluid);if(tanks[1].isEmpty())tanks[1].withPressure(0).conform(trait.getFirstStep().typeProduced);changed();return true;}
    public Fluid getSelectedFluid(){return tanks[0].getTankType();}
    public boolean setRecoveryPaused(boolean paused){if(level==null||level.isClientSide||!paused&&stateVersion!=1)return false;if(!paused){var trait=heating(getSelectedFluid());if(trait!=null){if(tanks[0].isEmpty())tanks[0].withPressure(0);if(tanks[1].isEmpty())tanks[1].withPressure(0).conform(trait.getFirstStep().typeProduced);}}recoveryPaused=paused;if(paused)generatedPower=0;changed();sendUpdateToClient();return true;}
    public boolean isRecoveryPaused(){return recoveryPaused;}
    public static void tick(Level level,BlockPos pos,BlockState state,MachineIcfBlockEntity vessel){if(level.isClientSide||!vessel.isLoaded())return;IcfSimulationManager.register(vessel);if(vessel.assembled&&Math.floorMod(level.getGameTime()+pos.asLong(),20)==0&&IcfVesselAssembly.allLoaded((ServerLevel)level,pos,vessel.getFacing())&&!IcfVesselAssembly.formed((ServerLevel)level,vessel)){IcfVesselAssembly.dismantle((ServerLevel)level,vessel,null);return;}if(vessel.isFacilityReady()){if(vessel.stateVersion==1)vessel.ensureNetworkInitialized();var id=vessel.inventory.getStackInSlot(11);if(id.getItem() instanceof FluidIdentifierItem){var fluid=FluidIdentifierItem.resolvePrimaryForTank(id);if(fluid!=null&&fluid!=vessel.getSelectedFluid())vessel.setSelectedFluid(fluid);}for(var cell:IcfVesselAssembly.automationCells()){var sides=IcfVesselAssembly.automationFaces(cell.offset(),vessel.getFacing());var at=IcfVesselAssembly.position(pos,cell.offset(),vessel.getFacing());for(var outward:sides){var adjacent=at.relative(outward);if(!vessel.recoveryPaused&&vessel.stateVersion==1)vessel.trySubscribe(vessel.getSelectedFluid(),level,adjacent,outward);for(var tank:vessel.getSendingTanks())if(!tank.isEmpty())vessel.tryProvide(tank,level,adjacent,outward);}}}if(++vessel.packetTicks>=5){vessel.packetTicks=0;if(vessel.dirty){vessel.dirty=false;vessel.sendUpdateToClient();}}}
    public long getGeneratedPower() { return generatedPower; }
    public long getHeat(){return heat;}public long getMaxHeat(){return MAX_HEAT;}public long getHeatup(){return heatup;}public long getLaser(){return laser;}public long getMaxLaser(){return maxLaser;}public int getConsumption(){return consumption;}public int getOutput(){return output;}public boolean isActive(){return heatup>0;}public FluidTank[] getTanks(){return tanks;}public ContainerData getData(){return data;}
    @Override public FluidTank[] getAllTanks(){return tanks;}@Override public FluidTank[] getReceivingTanks(){return !recoveryPaused&&stateVersion==1&&tanks[0].getPressure()==0&&heating(getSelectedFluid())!=null?inputs:FluidTank.EMPTY_ARRAY;}@Override public FluidTank[] getSendingTanks(){return recoveryPaused?tanks:outputs;}
    @Override public boolean canConnect(Fluid fluid,Direction side){return isFacilityReady();}
    @Override public long getDemand(Fluid fluid,int pressure){if(!isFacilityReady())return 0;long room=0;for(var t:getReceivingTanks())if(IFluidStandardReceiverMK2.receiverTankMatches(t,fluid,pressure))room+=Math.max(0,t.getCapacityMb()-t.getFill());return room;}
    @Override public long transferFluid(Fluid fluid,int pressure,long amount){if(amount<=0||!isFacilityReady())return amount;long left=amount;for(var t:getReceivingTanks())if(IFluidStandardReceiverMK2.receiverTankMatches(t,fluid,pressure))left-=t.fillNativeMb(IFluidStandardReceiverMK2.receiverResolveFillFluid(t,fluid),pressure,(int)Math.min(Integer.MAX_VALUE,left));return left;}
    @Override public long getFluidAvailable(Fluid fluid,int pressure){if(!isFacilityReady())return 0;long count=0;for(var t:getSendingTanks())if(t.getPressure()==pressure&&!t.isEmpty()&&VanillaFluidEquivalence.sameSubstance(fluid,t.getStoredFluid()))count+=t.getFill();return count;}
    @Override public void useUpFluid(Fluid fluid,int pressure,long amount){if(!isFacilityReady())return;for(var t:getSendingTanks())if(amount>0&&t.getPressure()==pressure&&!t.isEmpty()&&VanillaFluidEquivalence.sameSubstance(fluid,t.getStoredFluid()))amount-=t.drainMb((int)Math.min(Integer.MAX_VALUE,amount));}
    @Override public boolean canConnectEnergy(@Nullable Direction side) {
        return (side == null || side == Direction.DOWN) && stateVersion == 1 && isFacilityReady();
    }
    @Override public boolean canExtract() {
        return canConnectEnergy(null) && super.canExtract();
    }
    @Override public void setEnergyStored(long value) {
        long stored = Math.max(0, Math.min(capacity, value));
        if (energy != stored) {
            energy = stored;
            changed();
        }
    }
    private final class PowerPort implements IEnergyProvider {
        private final int born = generation;

        private boolean live() {
            return born == generation && MachineIcfBlockEntity.this.canConnectEnergy(null);
        }
        @Override public Object energyStorageIdentity() { return MachineIcfBlockEntity.this; }
        @Override public boolean canConnectEnergy(@Nullable Direction side) {
            return born == generation && MachineIcfBlockEntity.this.canConnectEnergy(side);
        }
        @Override public long getEnergyStored() { return live() ? energy : 0; }
        @Override public long getMaxEnergyStored() { return live() ? capacity : 0; }
        @Override public long getProvideSpeed() { return live() ? RATED_OUTPUT : 0; }
        @Override public boolean canExtract() { return live() && energy > 0; }
        @Override public void setEnergyStored(long value) {
            if (live()) MachineIcfBlockEntity.this.setEnergyStored(value);
        }
        @Override public long extractEnergy(long amount, boolean simulate) {
            return live() && amount > 0 ? MachineIcfBlockEntity.this.extractEnergy(amount, simulate) : 0;
        }
    }
    @Override protected boolean isItemValidForSlot(int slot,ItemStack stack){if(slot==11)return stack.getItem() instanceof FluidIdentifierItem;if(slot<0||slot>=5||stack.isEmpty())return false;var one=stack.copyWithCount(1);return IcfPelletItem.valid(one)&&!IcfPelletItem.isDepleted(one);}
    private boolean canInsert(int slot,ItemStack stack){return stateVersion==1&&slot>=0&&slot<5&&isItemValidForSlot(slot,stack);}
    private boolean canExtractItem(int slot){return slot>=6&&slot<=10||recoveryPaused&&slot>=0&&slot<=5;}
    private final class Ports {final int born=generation,partGeneration;final @Nullable UniversalMachinePartBlockEntity part;final LazyOptional<IFluidHandler> fluids=LazyOptional.of(()->new FluidPort(this));final LazyOptional<IItemHandler> items=LazyOptional.of(()->new ItemPort(this));Ports(@Nullable UniversalMachinePartBlockEntity part){this.part=part;partGeneration=part==null?0:part.getCapabilityGeneration();}boolean live(){return born==generation&&isFacilityReady()&&(part==null||partGeneration==part.getCapabilityGeneration()&&!part.isRemoved()&&level.hasChunkAt(part.getBlockPos())&&level.getBlockEntity(part.getBlockPos())==part&&worldPosition.equals(part.getControllerPos()));}void invalidate(){fluids.invalidate();items.invalidate();}}
    private final class ItemPort implements IItemHandler {final Ports p;ItemPort(Ports p){this.p=p;}@Override public int getSlots(){return 12;}@Override public int getSlotLimit(int i){return i>=0&&i<12?1:0;}@Override public ItemStack getStackInSlot(int i){return p.live()&&i>=0&&i<12?inventory.getStackInSlot(i).copy():ItemStack.EMPTY;}@Override public boolean isItemValid(int i,ItemStack s){return p.live()&&canInsert(i,s);}@Override public ItemStack insertItem(int i,ItemStack s,boolean simulate){if(s.isEmpty()||!isItemValid(i,s)||!inventory.getStackInSlot(i).isEmpty())return s;var remainder=inventory.insertItem(i,s.copyWithCount(1),simulate);return remainder.isEmpty()?s.getCount()==1?ItemStack.EMPTY:s.copyWithCount(s.getCount()-1):s;}@Override public ItemStack extractItem(int i,int amount,boolean simulate){return p.live()&&i>=0&&i<12&&canExtractItem(i)?inventory.extractItem(i,amount,simulate):ItemStack.EMPTY;}}
    private final class FluidPort implements IFluidHandler {final Ports p;FluidPort(Ports p){this.p=p;}@Override public int getTanks(){return 3;}@Override public int getTankCapacity(int i){return i>=0&&i<3?tanks[i].getCapacityMb():0;}@Override public FluidStack getFluidInTank(int i){return p.live()&&i>=0&&i<3&&tanks[i].getPressure()==0&&!tanks[i].isEmpty()?new FluidStack(tanks[i].getStoredFluid(),tanks[i].getFill()):FluidStack.EMPTY;}@Override public boolean isFluidValid(int i,FluidStack s){return p.live()&&i==0&&!s.isEmpty()&&!recoveryPaused&&stateVersion==1&&IFluidStandardReceiverMK2.receiverTankMatches(tanks[0],s.getFluid(),0);}@Override public int fill(FluidStack s,FluidAction action){if(!isFluidValid(0,s))return 0;int n=(int)Math.min(s.getAmount(),getDemand(s.getFluid(),0));return action.execute()?n-(int)transferFluid(s.getFluid(),0,n):n;}@Override public FluidStack drain(FluidStack s,FluidAction action){return s.isEmpty()?FluidStack.EMPTY:drainMatching(s.getFluid(),s.getAmount(),action);}@Override public FluidStack drain(int n,FluidAction action){return drainMatching(null,n,action);}private FluidStack drainMatching(Fluid selected,int amount,FluidAction action){if(!p.live()||amount<=0)return FluidStack.EMPTY;int n=0;for(var tank:getSendingTanks()){if(tank.isEmpty()||tank.getPressure()!=0||selected!=null&&!VanillaFluidEquivalence.sameSubstance(selected,tank.getStoredFluid()))continue;if(selected==null)selected=tank.getStoredFluid();int take=Math.min(amount-n,tank.getFill());n+=action.execute()?tank.drainMb(take):take;if(n==amount)break;}return n==0?FluidStack.EMPTY:new FluidStack(VanillaFluidEquivalence.forVanillaContainerFill(selected),n);}}
    private void rebuildCaps(){
        generation++;
        capsLive = true;
        rootPorts = new Ports(null);
        var power = new PowerPort();
        nativePower = LazyOptional.of(() -> power);
        forgePower = LazyOptional.of(() -> new LongEnergyWrapper(power, Direction.DOWN));
        partPorts.clear();
    }
    public <T> LazyOptional<T> getCapabilityForPart(UniversalMachinePartBlockEntity part,Capability<T> cap,@Nullable Direction side){if(!worldPosition.equals(part.getControllerPos())||part.getPartRole()!=PartRole.UNIVERSAL_CONNECTOR||side!=null&&!part.getAllowedFluidSides().contains(side))return LazyOptional.empty();var port=partPorts.get(part.getBlockPos());if(port==null||port.part!=part||port.partGeneration!=part.getCapabilityGeneration()){if(port!=null)port.invalidate();port=new Ports(part);partPorts.put(part.getBlockPos(),port);}if(cap==ForgeCapabilities.FLUID_HANDLER)return port.fluids.cast();if(cap==ForgeCapabilities.ITEM_HANDLER)return port.items.cast();return LazyOptional.empty();}
    @Override public <T> LazyOptional<T> getMachineCapability(Capability<T> cap,@Nullable Direction side) {
        if (cap == ModCapabilities.HBM_ENERGY_RECEIVER) return LazyOptional.empty();
        if (cap == ForgeCapabilities.ENERGY) return canConnectEnergy(side) ? forgePower.cast() : LazyOptional.empty();
        if (cap == ModCapabilities.HBM_ENERGY_CONNECTOR || cap == ModCapabilities.HBM_ENERGY_PROVIDER) {
            return canConnectEnergy(side) ? nativePower.cast() : LazyOptional.empty();
        }
        if (cap == ForgeCapabilities.FLUID_HANDLER) return side == null || side == Direction.DOWN ? rootPorts.fluids.cast() : LazyOptional.empty();
        if (cap == ForgeCapabilities.ITEM_HANDLER) return side == null || side == Direction.DOWN ? rootPorts.items.cast() : LazyOptional.empty();
        return super.getMachineCapability(cap, side);
    }
    @Override public void invalidateCaps(){capsLive=false;generation++;networkInitialized=false;generatedPower=0;nativePower.invalidate();forgePower.invalidate();pendingEpoch=Long.MIN_VALUE;incomingLaser=incomingCapacity=laser=maxLaser=heatup=0;if(rootPorts!=null)rootPorts.invalidate();for(var p:partPorts.values())p.invalidate();partPorts.clear();super.invalidateCaps();}@Override public void reviveCaps(){super.reviveCaps();rebuildCaps();}@Override protected void setupFluidCapability(){}
    @Override public void onLoad(){super.onLoad();if(level instanceof ServerLevel)IcfSimulationManager.register(this);}@Override public void onChunkUnloaded(){invalidateCaps();IcfSimulationManager.unregister(this);super.onChunkUnloaded();}@Override public void setRemoved(){IcfSimulationManager.unregister(this);super.setRemoved();}
    @Override public void dropInventoryContents(){if(level==null)return;for(int i=0;i<inventory.getSlots();i++){var stack=inventory.getStackInSlot(i);if(stack.isEmpty())continue;var owned=stack.copy();inventory.setStackInSlot(i,ItemStack.EMPTY);net.minecraft.world.Containers.dropItemStack(level,worldPosition.getX()+.5,worldPosition.getY()+.5,worldPosition.getZ()+.5,owned);}}
    @Override protected Component getDefaultName(){return Component.translatable("container.hbm_m.icf");}@Override public Component getDisplayName(){return getDefaultName();}@Override public AbstractContainerMenu createMenu(int id,Inventory inventory,Player player){Milestones.rememberOperatorIfAbsent(this, player);sendUpdateToClient();return new IcfMenu(id,inventory,this);}@Override public AABB getRenderBoundingBox(){return new AABB(worldPosition.offset(-9,0,-9),worldPosition.offset(10,7,10));}
    @Override public void saveAdditional(CompoundTag tag){super.saveAdditional(tag);tag.putInt("icfVersion",stateVersion);tag.putLong("heat",heat);tag.putLong("lastIcfTick",lastIcfTick);tag.putBoolean("assembled",assembled);tag.putBoolean("recoveryPaused",recoveryPaused);for(int i=0;i<3;i++)tanks[i].writeToNBT(tag,"t"+i);}
    @Override public void load(CompoundTag source){loading=true;try{var tag=source.copy();super.load(tag);stateVersion=tag.contains("icfVersion")?tag.getInt("icfVersion"):1;capacity=stateVersion==1?ENERGY_CAPACITY:0;energy=Math.max(0,Math.min(capacity,energy));generatedPower=0;heat=Math.max(0,Math.min(MAX_HEAT,tag.getLong("heat")));lastIcfTick=tag.contains("lastIcfTick")?tag.getLong("lastIcfTick"):Long.MIN_VALUE;assembled=tag.getBoolean("assembled");recoveryPaused=tag.getBoolean("recoveryPaused")||stateVersion!=1;for(int i=0;i<3;i++){tag.putInt("t"+i+"_max",i==2?STELLAR_CAPACITY:COOLANT_CAPACITY);tanks[i].readFromNBT(tag,"t"+i);}pendingEpoch=Long.MIN_VALUE;incomingLaser=incomingCapacity=laser=maxLaser=heatup=0;consumption=output=0;checkedAt=Long.MIN_VALUE;}finally{loading=false;}}
    @Override public CompoundTag getUpdateTag(){var tag=super.getUpdateTag();tag.putLong("laserDisplay",laser);tag.putLong("maxLaserDisplay",maxLaser);tag.putLong("heatupDisplay",heatup);tag.putInt("consumptionDisplay",consumption);tag.putInt("outputDisplay",output);return tag;}
    @Override public void handleUpdateTag(CompoundTag tag){super.handleUpdateTag(tag);laser=Math.max(0,tag.getLong("laserDisplay"));maxLaser=Math.max(0,tag.getLong("maxLaserDisplay"));heatup=Math.max(0,tag.getLong("heatupDisplay"));consumption=Math.max(0,tag.getInt("consumptionDisplay"));output=Math.max(0,tag.getInt("outputDisplay"));}
    @Override public void onDataPacket(net.minecraft.network.Connection connection,net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket packet){if(level!=null&&level.isClientSide){var tag=com.hbm_m.platform.PlatformHooks.getItemTag(packet);if(tag!=null)handleUpdateTag(tag);}}
}
