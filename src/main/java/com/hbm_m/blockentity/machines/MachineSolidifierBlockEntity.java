package com.hbm_m.blockentity.machines;

import com.hbm_m.api.energy.LongEnergyWrapper;
import com.hbm_m.api.fluids.IFluidStandardTransceiverMK2;
import com.hbm_m.api.fluids.VanillaFluidEquivalence;
import com.hbm_m.block.machines.MachineSolidifierBlock;
import com.hbm_m.blockentity.BaseMachineBlockEntity;
import com.hbm_m.blockentity.ModBlockEntities;
import com.hbm_m.capability.ModCapabilities;
import com.hbm_m.interfaces.IEnergyProvider;
import com.hbm_m.interfaces.IEnergyReceiver;
import com.hbm_m.interfaces.IUpgradeInfoProvider;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.inventory.fluid.tank.FluidTank;
import com.hbm_m.inventory.menu.SolidifierMenu;
import com.hbm_m.item.industrial.ItemMachineUpgrade;
import com.hbm_m.item.industrial.ItemMachineUpgrade.UpgradeType;
import com.hbm_m.item.liquids.FluidIdentifierItem;
import com.hbm_m.multiblock.PartRole;
import com.hbm_m.recipe.SolidificationRecipes;
import com.hbm_m.recipe.SolidifierProcess;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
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

/** Source electric solidifier: real cold fluid plus paid work, never a free recipe-only conversion. */
public final class MachineSolidifierBlockEntity extends BaseMachineBlockEntity implements IFluidStandardTransceiverMK2,IUpgradeInfoProvider {
    public static final int SLOT_OUTPUT=0,SLOT_BATTERY=1,SLOT_UPGRADE_1=2,SLOT_UPGRADE_2=3,SLOT_FLUID_ID=4,SLOT_COUNT=5,DATA_COUNT=16,TANK_CAPACITY=24000;
    public static final long ENERGY_CAPACITY=100000;
    private static final Map<UpgradeType,Integer> UPGRADES=Map.of(UpgradeType.SPEED,3,UpgradeType.POWER,3);
    private final FluidTank tank;
    private final FluidTank[] tanks;
    private boolean active,recoveryPaused,loading,dirty,capsLive=true,formed;
    private int progress,generation,packetTicks,stateVersion=1;
    private String paidFingerprint="",cachedFingerprint="";
    private SolidificationRecipes.Entry fingerprintRecipe;
    private BlockState checkedState;private long checkedAt=Long.MIN_VALUE;
    private record Member(BlockPos position,PartRole role){}
    private List<Member> members=List.of();private List<BlockPos> chunks=List.of();
    private Ports rootPorts;private final Map<BlockPos,Ports> partPorts=new HashMap<>();
    private final ContainerData data=new ContainerData(){
        @Override public int get(int i){if(i<0||i>=DATA_COUNT)return 0;if(i<8)return (int)((i<4?energy:capacity)>>>(16*(i%4)))&65535;if(i<10)return progress>>>(16*(i-8))&65535;if(i<12)return getMaxProgress()>>>(16*(i-10))&65535;return (int)(getConsumption()>>>(16*(i-12)))&65535;}
        @Override public void set(int i,int value){}@Override public int getCount(){return DATA_COUNT;}
    };
    public MachineSolidifierBlockEntity(BlockPos pos,BlockState state){
        super(ModBlockEntities.SOLIDIFIER_BE.get(),pos,state,SLOT_COUNT,ENERGY_CAPACITY,Integer.MAX_VALUE);
        tank=new FluidTank(ModFluids.NONE.getSource(),TANK_CAPACITY){@Override public void onContentsChanged(){if(!loading){dirty=true;setChanged();}}};tanks=new FluidTank[]{tank};rebuildCaps();
    }
    public static void tick(Level level,BlockPos pos,BlockState state,MachineSolidifierBlockEntity be){
        if(level.isClientSide||!be.isLoaded())return;be.ensureNetworkInitialized();boolean old=be.active;be.active=false;
        if(be.isFacilityReady()&&be.isProcessingStateValid()){
            be.chargeFromBatterySlot(SLOT_BATTERY);var selector=be.inventory.getStackInSlot(SLOT_FLUID_ID);
            if(selector.getItem() instanceof FluidIdentifierItem){var selected=FluidIdentifierItem.resolvePrimaryForTank(selector);if(selected!=null&&!VanillaFluidEquivalence.sameSubstance(selected,be.getSelectedFluid()))be.configure(selected);}
            var recipe=be.getCurrentRecipe();String signature=be.fingerprint(recipe);if(!signature.equals(be.paidFingerprint)){be.progress=0;be.paidFingerprint=signature;be.dirty=true;}
            if(recipe!=null&&!be.recoveryPaused&&be.canProcess(recipe)&&be.energy>=be.getConsumption()){
                be.setEnergyStored(be.energy-be.getConsumption());be.progress++;be.active=true;be.dirty=true;
                if(be.progress>=be.getMaxProgress()){var product=recipe.output();var oldOutput=be.inventory.getStackInSlot(SLOT_OUTPUT);be.inventory.setStackInSlot(SLOT_OUTPUT,product.copyWithCount(product.getCount()+oldOutput.getCount()));be.tank.drainMb(recipe.inputAmount());be.progress=0;}
            }
        }
        be.dirty|=old!=be.active;if(be.dirty)be.setChanged();if(++be.packetTicks>=5){be.packetTicks=0;if(be.dirty)be.sendUpdateToClient();be.dirty=false;}
    }
    private int level(UpgradeType type){int total=0;for(int slot=2;slot<=3;slot++){var stack=inventory.getStackInSlot(slot);if(stack.getItem() instanceof ItemMachineUpgrade item&&item.getUpgradeType()==type)total+=Math.max(1,item.getTier());}return Math.min(3,total);}
    public int getSpeedLevel(){return level(UpgradeType.SPEED);}public int getPowerLevel(){return level(UpgradeType.POWER);}
    private String fingerprint(@Nullable SolidificationRecipes.Entry r){
        if(r==null)return "";
        // Catalog entries are immutable snapshots, reused while their heat trait
        // is unchanged. Never read a mutable trait after reserving this batch.
        if(fingerprintRecipe!=r){
            fingerprintRecipe=r;
            cachedFingerprint=r.id()+"|"+BuiltInRegistries.FLUID.getKey(r.input())+"|"+r.inputAmount()+"|"+r.output().save(new CompoundTag());
            // Preserve published static-recipe save fingerprints. Dynamic fuels
            // have no old working saves and must include even heat changes that
            // round to the same input quantity.
            if(r.sourceEnergyPerBucket()>0)cachedFingerprint+="|heat="+r.sourceEnergyPerBucket();
        }
        return cachedFingerprint+"|"+getSpeedLevel()+"|"+getPowerLevel();
    }
    private boolean canProcess(SolidificationRecipes.Entry r){if(tank.getPressure()!=0||tank.getFill()>TANK_CAPACITY||!VanillaFluidEquivalence.sameSubstance(tank.getStoredFluid(),r.input())||tank.getFill()<r.inputAmount())return false;var output=inventory.getStackInSlot(SLOT_OUTPUT);var expected=r.output();return output.isEmpty()||ItemStack.isSameItemSameTags(output,expected)&&(long)output.getCount()+expected.getCount()<=Math.min(output.getMaxStackSize(),inventory.getSlotLimit(SLOT_OUTPUT));}
    public @Nullable SolidificationRecipes.Entry getCurrentRecipe(){return SolidificationRecipes.resolve(getSelectedFluid());}
    public Fluid getSelectedFluid(){return tank.getTankType();}
    private boolean configure(Fluid fluid){fluid=VanillaFluidEquivalence.forVanillaContainerFill(fluid);if(SolidificationRecipes.resolve(fluid)==null||!tank.isEmpty()&&(tank.getPressure()!=0||!VanillaFluidEquivalence.sameSubstance(tank.getStoredFluid(),fluid)))return false;if(!VanillaFluidEquivalence.sameSubstance(getSelectedFluid(),fluid)||tank.getPressure()!=0){if(!tank.isEmpty())return false;tank.withPressure(0);tank.conform(fluid);progress=0;paidFingerprint="";dirty=true;}return true;}
    public boolean setSelectedFluid(Fluid fluid){if(level==null||level.isClientSide||!isProcessingStateValid()||fluid==null||!configure(fluid))return false;setChanged();sendUpdateToClient();return true;}
    public boolean setRecoveryPaused(boolean pause){if(level==null||level.isClientSide)return false;recoveryPaused=pause;active=false;dirty=true;setChanged();sendUpdateToClient();return true;}
    public boolean isRecoveryPaused(){return recoveryPaused;}public boolean isActive(){return active;}public boolean isProcessingStateValid(){return stateVersion==1;}
    public int getProgressTicks(){return progress;}public double getProgress(){return progress/(double)getMaxProgress();}public int getMaxProgress(){return SolidifierProcess.duration(getSpeedLevel());}public long getConsumption(){return SolidifierProcess.power(getSpeedLevel(),getPowerLevel());}
    public ContainerData getData(){return data;}public ContainerData getContainerData(){return data;}public FluidTank getTank(){return tank;}public FluidTank[] getTanks(){return tanks;}public FluidTank[] getInputTanks(){return tanks;}
    @Override public FluidTank[] getAllTanks(){return tanks;}@Override public FluidTank[] getReceivingTanks(){return isProcessingStateValid()&&!recoveryPaused?tanks:FluidTank.EMPTY_ARRAY;}@Override public FluidTank[] getSendingTanks(){return recoveryPaused?tanks:FluidTank.EMPTY_ARRAY;}
    @Override public boolean isLoaded(){return capsLive&&!isRemoved()&&level!=null&&level.hasChunkAt(worldPosition)&&level.getBlockEntity(worldPosition)==this;}
    @Override public boolean canConnectEnergy(Direction side){return side==null||side==Direction.DOWN;}
    @Override public boolean canConnect(Fluid fluid,Direction side){return (side==null||side==Direction.DOWN)&&isFacilityReady();}
    @Override public boolean canReceive(){return isProcessingStateValid()&&isFacilityReady()&&super.canReceive();}
    @Override public long receiveEnergy(long amount,boolean simulate){return amount>0&&canReceive()?super.receiveEnergy(amount,simulate):0;}
    @Override public boolean canExtract(){return false;}@Override public long extractEnergy(long amount,boolean simulate){return 0;}
    @Override public void setEnergyStored(long amount){long old=energy;super.setEnergyStored(amount);if(!loading&&old!=energy)dirty=true;}
    @Override public long getDemand(Fluid fluid,int pressure){if(!isFacilityReady()||!isProcessingStateValid()||recoveryPaused||pressure!=0||tank.getPressure()!=0||SolidificationRecipes.resolve(fluid)==null||getSelectedFluid()!=ModFluids.NONE.getSource()&&getSelectedFluid()!=Fluids.EMPTY&&!VanillaFluidEquivalence.sameSubstance(fluid,getSelectedFluid()))return 0;return Math.max(0,TANK_CAPACITY-tank.getFill());}
    @Override public long transferFluid(Fluid fluid,int pressure,long amount){if(amount<=0)return amount;int accepted=(int)Math.min(Math.min(Integer.MAX_VALUE,amount),getDemand(fluid,pressure));if(accepted<=0||!configure(fluid))return amount;return amount-tank.fillNativeMb(fluid,pressure,accepted);}
    @Override public long getFluidAvailable(Fluid fluid,int pressure){return isFacilityReady()&&recoveryPaused&&tank.getPressure()==pressure&&!tank.isEmpty()&&VanillaFluidEquivalence.sameSubstance(fluid,tank.getStoredFluid())?tank.getFill():0;}
    @Override public void useUpFluid(Fluid fluid,int pressure,long amount){if(amount>0&&getFluidAvailable(fluid,pressure)>0)tank.drainMb((int)Math.min(Integer.MAX_VALUE,amount));}
    public boolean isFacilityReady(){
        if(!isLoaded()||!(getBlockState().getBlock() instanceof MachineSolidifierBlock block))return false;
        var state=getBlockState();if(checkedState!=state){checkedState=state;var helper=block.getStructureHelper();var facing=state.getValue(MachineSolidifierBlock.FACING);
            members=helper.getStructureMap().keySet().stream().map(local->new Member(helper.getRotatedPos(worldPosition,local,facing),helper.resolvePartRole(local,block))).toList();
            chunks=members.stream().map(member->new ChunkPos(member.position())).distinct().map(chunk->new BlockPos(chunk.x<<4,worldPosition.getY(),chunk.z<<4)).toList();checkedAt=Long.MIN_VALUE;
        }
        for(var chunk:chunks)if(!level.hasChunkAt(chunk)){formed=false;checkedAt=Long.MIN_VALUE;return false;}
        long now=level.getGameTime();if(checkedAt==Long.MIN_VALUE||now<checkedAt||now-checkedAt>=20){checkedAt=now;formed=true;for(var member:members)if(!(level.getBlockEntity(member.position()) instanceof UniversalMachinePartBlockEntity part)||!worldPosition.equals(part.getControllerPos())||part.getPartRole()!=member.role()){formed=false;break;}}
        return formed;
    }
    public void refreshStructure(){checkedState=null;checkedAt=Long.MIN_VALUE;formed=false;}
    private final class Ports {
        final int born=generation,partGeneration;final @Nullable UniversalMachinePartBlockEntity part;
        final LazyOptional<IFluidHandler> fluid=LazyOptional.of(()->new FluidPort(this));final LazyOptional<IItemHandler> item=LazyOptional.of(()->new ItemPort(this));final EnergyPort power=new EnergyPort(this);final LazyOptional<EnergyPort> nativePower=LazyOptional.of(()->power);final LazyOptional<IEnergyStorage> fe=LazyOptional.of(()->new LongEnergyWrapper(power,null));
        Ports(@Nullable UniversalMachinePartBlockEntity part){this.part=part;partGeneration=part==null?0:part.getCapabilityGeneration();}
        boolean live(){return born==generation&&isFacilityReady()&&(part==null||!part.isRemoved()&&partGeneration==part.getCapabilityGeneration()&&level.hasChunkAt(part.getBlockPos())&&level.getBlockEntity(part.getBlockPos())==part&&worldPosition.equals(part.getControllerPos())&&part.getPartRole()==PartRole.UNIVERSAL_CONNECTOR);}
        void invalidate(){fluid.invalidate();item.invalidate();nativePower.invalidate();fe.invalidate();}
    }
    private final class EnergyPort implements IEnergyReceiver,IEnergyProvider {
        @Override public Object energyStorageIdentity(){return MachineSolidifierBlockEntity.this;}
        final Ports ports;EnergyPort(Ports ports){this.ports=ports;}@Override public boolean canConnectEnergy(Direction side){return ports.live();}@Override public long getEnergyStored(){return ports.live()?energy:0;}@Override public long getMaxEnergyStored(){return ports.live()?capacity:0;}@Override public void setEnergyStored(long value){if(ports.live())MachineSolidifierBlockEntity.this.setEnergyStored(value);}@Override public long getReceiveSpeed(){return ports.live()?maxReceive:0;}@Override public Priority getPriority(){return Priority.NORMAL;}@Override public long receiveEnergy(long amount,boolean simulate){return ports.live()&&amount>0?MachineSolidifierBlockEntity.this.receiveEnergy(amount,simulate):0;}@Override public boolean canReceive(){return ports.live()&&MachineSolidifierBlockEntity.this.canReceive();}@Override public long getProvideSpeed(){return 0;}@Override public long extractEnergy(long amount,boolean simulate){return 0;}@Override public boolean canExtract(){return false;}
    }
    private final class ItemPort implements IItemHandler {
        final Ports ports;ItemPort(Ports ports){this.ports=ports;}
        @Override public int getSlots(){return 1;}@Override public int getSlotLimit(int slot){return slot==0?64:0;}
        @Override public ItemStack getStackInSlot(int slot){return ports.live()&&slot==0?inventory.getStackInSlot(SLOT_OUTPUT).copy():ItemStack.EMPTY;}
        @Override public boolean isItemValid(int slot,ItemStack stack){return false;}@Override public ItemStack insertItem(int slot,ItemStack stack,boolean simulate){return stack;}
        @Override public ItemStack extractItem(int slot,int amount,boolean simulate){return ports.live()&&slot==0?inventory.extractItem(SLOT_OUTPUT,amount,simulate):ItemStack.EMPTY;}
    }
    private final class FluidPort implements IFluidHandler {
        final Ports ports;FluidPort(Ports ports){this.ports=ports;}
        @Override public int getTanks(){return 1;}@Override public int getTankCapacity(int i){return i==0?TANK_CAPACITY:0;}
        @Override public FluidStack getFluidInTank(int i){return ports.live()&&i==0&&tank.getPressure()==0&&!tank.isEmpty()?new FluidStack(tank.getStoredFluid(),tank.getFill()):FluidStack.EMPTY;}
        @Override public boolean isFluidValid(int i,FluidStack stack){return ports.live()&&i==0&&!stack.isEmpty()&&!stack.hasTag()&&getDemand(stack.getFluid(),0)>0;}
        @Override public int fill(FluidStack stack,FluidAction action){if(!isFluidValid(0,stack))return 0;int n=(int)Math.min(stack.getAmount(),getDemand(stack.getFluid(),0));return action.execute()?n-(int)transferFluid(stack.getFluid(),0,n):n;}
        @Override public FluidStack drain(FluidStack stack,FluidAction action){return !ports.live()||stack.isEmpty()||stack.hasTag()||!VanillaFluidEquivalence.sameSubstance(stack.getFluid(),tank.getStoredFluid())?FluidStack.EMPTY:drain(stack.getAmount(),action);}
        @Override public FluidStack drain(int amount,FluidAction action){if(!ports.live()||!recoveryPaused||amount<=0||tank.getPressure()!=0||tank.isEmpty())return FluidStack.EMPTY;var type=tank.getStoredFluid();int n=Math.min(amount,tank.getFill());if(action.execute())tank.drainMb(n);return new FluidStack(VanillaFluidEquivalence.forVanillaContainerFill(type),n);}
    }
    private void rebuildCaps(){capsLive=true;generation++;rootPorts=new Ports(null);partPorts.clear();}
    public <T> LazyOptional<T> getCapabilityForPart(UniversalMachinePartBlockEntity part,Capability<T> cap,@Nullable Direction side){if(part.getPartRole()!=PartRole.UNIVERSAL_CONNECTOR||!worldPosition.equals(part.getControllerPos()))return LazyOptional.empty();boolean fluid=cap==ForgeCapabilities.FLUID_HANDLER||cap==ForgeCapabilities.ITEM_HANDLER;var allowed=fluid?part.getAllowedFluidSides():part.getAllowedEnergySides();if(side!=null&&!allowed.contains(side))return LazyOptional.empty();var ports=partPorts.get(part.getBlockPos());if(ports==null||ports.part!=part||ports.partGeneration!=part.getCapabilityGeneration()){if(ports!=null)ports.invalidate();ports=new Ports(part);partPorts.put(part.getBlockPos(),ports);}return capability(ports,cap);}
    private <T> LazyOptional<T> capability(Ports ports,Capability<T> cap){if(cap==ForgeCapabilities.FLUID_HANDLER)return ports.fluid.cast();if(cap==ForgeCapabilities.ITEM_HANDLER)return ports.item.cast();if(cap==ForgeCapabilities.ENERGY)return ports.fe.cast();if(cap==ModCapabilities.HBM_ENERGY_CONNECTOR||cap==ModCapabilities.HBM_ENERGY_RECEIVER)return ports.nativePower.cast();return LazyOptional.empty();}
    @Override public <T> LazyOptional<T> getMachineCapability(Capability<T> cap,@Nullable Direction side){if(cap==ForgeCapabilities.FLUID_HANDLER||cap==ForgeCapabilities.ITEM_HANDLER||cap==ForgeCapabilities.ENERGY||cap==ModCapabilities.HBM_ENERGY_CONNECTOR||cap==ModCapabilities.HBM_ENERGY_RECEIVER||cap==ModCapabilities.HBM_ENERGY_PROVIDER)return side==null||side==Direction.DOWN?capability(rootPorts,cap):LazyOptional.empty();return super.getMachineCapability(cap,side);}
    @Override public void invalidateCaps(){capsLive=false;generation++;if(rootPorts!=null)rootPorts.invalidate();for(var ports:partPorts.values())ports.invalidate();partPorts.clear();super.invalidateCaps();}@Override public void reviveCaps(){super.reviveCaps();super.onLoad();rebuildCaps();}@Override protected void setupFluidCapability(){}
    @Override protected Component getDefaultName(){return Component.translatable("container.hbm_m.solidifier");}@Override public Component getDisplayName(){return getDefaultName();}@Override public @Nullable AbstractContainerMenu createMenu(int id,Inventory inventory,Player player){sendUpdateToClient();return new SolidifierMenu(id,inventory,this);}
    @Override public AABB getRenderBoundingBox(){return new AABB(worldPosition.offset(-1,0,-1),worldPosition.offset(2,4,2));}

    @Override public Map<UpgradeType,Integer> getValidUpgrades(){return UPGRADES;}
    @Override protected boolean isItemValidForSlot(int slot,ItemStack stack){if(!isProcessingStateValid())return false;if(slot==SLOT_BATTERY)return isEnergyProviderItem(stack);if(slot==SLOT_FLUID_ID)return stack.getItem() instanceof FluidIdentifierItem;return (slot==2||slot==3)&&stack.getItem() instanceof ItemMachineUpgrade upgrade&&UPGRADES.containsKey(upgrade.getUpgradeType());}
    @Override public void onChunkUnloaded(){invalidateCaps();super.onChunkUnloaded();}
    @Override public void saveAdditional(CompoundTag tag){super.saveAdditional(tag);tag.putInt("solidifierVersion",stateVersion);tank.writeToNBT(tag,"tank");tag.putInt("progress",progress);tag.putString("paidFingerprint",paidFingerprint);tag.putBoolean("active",active);tag.putBoolean("recoveryPaused",recoveryPaused);}
    @Override public void load(CompoundTag source){loading=true;try{var tag=source.copy();super.load(tag);capacity=ENERGY_CAPACITY;energy=Math.max(0,Math.min(capacity,energy));fingerprintRecipe=null;cachedFingerprint="";
        if(tag.contains("tank_amount"))tag.putInt("tank_max",TANK_CAPACITY);tank.readFromNBT(tag,"tank");stateVersion=tag.contains("solidifierVersion")?tag.getInt("solidifierVersion"):1;progress=tag.getInt("progress");paidFingerprint=tag.getString("paidFingerprint");if(paidFingerprint.length()>16384)paidFingerprint="";
        if(!isProcessingStateValid()||progress<0||progress>=getMaxProgress()||!paidFingerprint.equals(fingerprint(getCurrentRecipe()))){progress=0;paidFingerprint="";}
        active=isProcessingStateValid()&&tag.getBoolean("active");recoveryPaused=tag.getBoolean("recoveryPaused");refreshStructure();
    }finally{loading=false;}}
    public CompoundTag portableState(){var tag=saveWithoutMetadata();tag.remove("inventory");tag.putLong("energy",0);tag.putLong("lastEnergy",0);tag.putLong("energyDelta",0);tag.putInt("progress",0);tag.putString("paidFingerprint","");tag.putBoolean("active",false);return tag;}
    @Override public void dropInventoryContents(){if(level==null)return;for(int slot=0;slot<SLOT_COUNT;slot++){var stack=inventory.getStackInSlot(slot);if(!stack.isEmpty()){var paid=stack.copy();inventory.setStackInSlot(slot,ItemStack.EMPTY);net.minecraft.world.Containers.dropItemStack(level,worldPosition.getX()+.5,worldPosition.getY()+.5,worldPosition.getZ()+.5,paid);}}}
}

