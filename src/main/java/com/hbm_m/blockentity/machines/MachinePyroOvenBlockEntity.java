package com.hbm_m.blockentity.machines;

import com.hbm_m.api.energy.LongEnergyWrapper;
import com.hbm_m.api.fluids.IFluidStandardTransceiverMK2;
import com.hbm_m.api.fluids.VanillaFluidEquivalence;
import com.hbm_m.block.machines.MachinePyroOvenBlock;
import com.hbm_m.blockentity.BaseMachineBlockEntity;
import com.hbm_m.blockentity.ModBlockEntities;
import com.hbm_m.capability.ModCapabilities;
import com.hbm_m.interfaces.IEnergyProvider;
import com.hbm_m.interfaces.IEnergyReceiver;
import com.hbm_m.interfaces.IUpgradeInfoProvider;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.inventory.fluid.tank.FluidTank;
import com.hbm_m.inventory.menu.MachinePyroOvenMenu;
import com.hbm_m.item.industrial.ItemMachineUpgrade;
import com.hbm_m.item.industrial.ItemMachineUpgrade.UpgradeType;
import com.hbm_m.item.liquids.FluidIdentifierItem;
import com.hbm_m.multiblock.PartRole;
import com.hbm_m.recipe.PyroOvenRecipes;
import com.hbm_m.sound.ClientSoundBootstrap;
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

/** Electric source pyrolysis, with atomic item and dual-gas coproduct commits. */
public final class MachinePyroOvenBlockEntity extends BaseMachineBlockEntity implements IFluidStandardTransceiverMK2,IUpgradeInfoProvider {
    public static final int SLOT_BATTERY=0,SLOT_INPUT=1,SLOT_OUTPUT=2,SLOT_FLUID_ID=3,SLOT_UPGRADE_1=4,SLOT_UPGRADE_2=5,SLOT_COUNT=6,DATA_COUNT=16,TANK_CAPACITY=24000;
    public static final long ENERGY_CAPACITY=10000000;
    private static final Map<UpgradeType,Integer> UPGRADES=Map.of(UpgradeType.SPEED,3,UpgradeType.POWER,3,UpgradeType.OVERDRIVE,3);
    private static final FluidTank[] NO_TANKS=new FluidTank[0];
    private final FluidTank[] tanks,inputs,outputs;
    private boolean active,recoveryPaused,loading,dirty,capsLive=true,formed;
    private int progress,generation,packetTicks,stateVersion=1;
    private String cycleFingerprint="";
    private PyroOvenRecipes.Entry fingerprintRecipe;
    private String recipeFingerprint="";
    private float anim,previousAnim;
    private BlockState checkedState;private long checkedAt=Long.MIN_VALUE;
    private record Member(BlockPos position,PartRole role){}
    private List<Member> members=List.of();private List<BlockPos> chunks=List.of();
    private Ports rootPorts;private final Map<BlockPos,Ports> partPorts=new HashMap<>();
    private final ContainerData data=new ContainerData(){
        @Override public int get(int i){if(i<0||i>=DATA_COUNT)return 0;if(i<8)return (int)((i<4?energy:capacity)>>>(16*(i%4)))&65535;
            if(i<10)return (progress>>>(16*(i-8)))&65535;if(i<12)return (getMaxProgress()>>>(16*(i-10)))&65535;return (int)(getConsumption()>>>(16*(i-12)))&65535;}
        @Override public void set(int i,int value){}@Override public int getCount(){return DATA_COUNT;}
    };
    public MachinePyroOvenBlockEntity(BlockPos pos,BlockState state){
        super(ModBlockEntities.PYROOVEN_BE.get(),pos,state,SLOT_COUNT,ENERGY_CAPACITY,Integer.MAX_VALUE);
        tanks=new FluidTank[]{tank(),tank(),tank()};inputs=new FluidTank[]{tanks[0]};outputs=new FluidTank[]{tanks[1],tanks[2]};rebuildCaps();
    }
    private FluidTank tank(){return new FluidTank(ModFluids.NONE.getSource(),TANK_CAPACITY){@Override public void onContentsChanged(){if(!loading){dirty=true;setChanged();}}};}
    public static void tick(Level level,BlockPos pos,BlockState state,MachinePyroOvenBlockEntity be){
        if(level.isClientSide){be.clientTick();return;}if(!be.isLoaded())return;be.ensureNetworkInitialized();boolean old=be.active;be.active=false;
        if(be.isFacilityReady()&&be.isProcessingStateValid()){
            be.chargeFromBatterySlot(SLOT_BATTERY);
            var identifier=be.inventory.getStackInSlot(SLOT_FLUID_ID);
            if(identifier.getItem() instanceof FluidIdentifierItem){var selected=FluidIdentifierItem.resolvePrimaryForTank(identifier);if(selected!=null&&!VanillaFluidEquivalence.sameSubstance(selected,be.getSelectedFluid()))be.configure(selected);}
            var recipe=be.getCurrentRecipe();String fingerprint=be.fingerprint(recipe);
            if(!fingerprint.equals(be.cycleFingerprint)){be.progress=0;be.cycleFingerprint=fingerprint;be.dirty=true;}
            if(recipe!=null){be.configureOutputs(recipe);
                if(!be.recoveryPaused&&be.canProcess(recipe)&&be.energy>=be.getConsumption()){
                    be.setEnergyStored(be.energy-be.getConsumption());be.progress++;be.active=true;be.dirty=true;
                    if(be.progress>=be.getMaxProgress()){
                        for(int i=0;i<recipe.fluidOutputs().size();i++){var product=recipe.fluidOutputs().get(i);if(be.tanks[i+1].fillNativeMb(product.fluid(),0,product.amount())!=product.amount())throw new IllegalStateException("Validated pyro gas coproduct rejected");}
                        var product=recipe.output();if(!product.isEmpty()){var existing=be.inventory.getStackInSlot(SLOT_OUTPUT);be.inventory.setStackInSlot(SLOT_OUTPUT,product.copyWithCount(existing.getCount()+product.getCount()));}
                        if(recipe.fluidInput()!=null)be.tanks[0].drainMb(recipe.fluidInput().amount());
                        if(recipe.input()!=null){var source=be.inventory.getStackInSlot(SLOT_INPUT).copy();source.shrink(recipe.inputCount());be.inventory.setStackInSlot(SLOT_INPUT,source);}
                        be.progress=0;
                    }
                }
            }
        }
        be.dirty|=old!=be.active;if(be.dirty)be.setChanged();if(++be.packetTicks>=5){be.packetTicks=0;if(be.dirty)be.sendUpdateToClient();be.dirty=false;}
    }
    private int level(UpgradeType type){int value=0;for(int slot=4;slot<=5;slot++){var stack=inventory.getStackInSlot(slot);if(stack.getItem() instanceof ItemMachineUpgrade upgrade&&upgrade.getUpgradeType()==type)value+=Math.max(1,upgrade.getTier());}return Math.min(3,value);}
    public int getSpeedLevel(){return level(UpgradeType.SPEED);}public int getPowerLevel(){return level(UpgradeType.POWER);}public int getOverdriveLevel(){return level(UpgradeType.OVERDRIVE);}
    private String fingerprint(@Nullable PyroOvenRecipes.Entry r){
        if(r==null)return "";
        if(fingerprintRecipe!=r){fingerprintRecipe=r;StringBuilder text=new StringBuilder().append(r.id()).append('|').append(r.duration()).append('|').append(r.inputCount()).append('|').append(r.input()==null?"":r.input().toJson());
            if(r.fluidInput()!=null)text.append('|').append(BuiltInRegistries.FLUID.getKey(r.fluidInput().fluid())).append(':').append(r.fluidInput().amount());
            for(var fluid:r.fluidOutputs())text.append('|').append(BuiltInRegistries.FLUID.getKey(fluid.fluid())).append(':').append(fluid.amount());
            text.append('|').append(r.output().save(new CompoundTag()));
            if(r.sourceEnergyPerBucket()>0)text.append("|heat=").append(r.sourceEnergyPerBucket());
            recipeFingerprint=text.toString();}
        return recipeFingerprint+"|"+getSpeedLevel()+"|"+getPowerLevel()+"|"+getOverdriveLevel();
    }
    private boolean canProcess(PyroOvenRecipes.Entry r){
        if(!outputCompatible(r)||!r.accepts(inventory.getStackInSlot(SLOT_INPUT))||inventory.getStackInSlot(SLOT_INPUT).getCount()<r.inputCount())return false;
        if(r.fluidInput()!=null&&(tanks[0].getPressure()!=0||!VanillaFluidEquivalence.sameSubstance(tanks[0].getStoredFluid(),r.fluidInput().fluid())||tanks[0].getFill()<r.fluidInput().amount()))return false;
        for(int i=0;i<r.fluidOutputs().size();i++)if(tanks[i+1].getCapacityMb()-tanks[i+1].getFill()<r.fluidOutputs().get(i).amount())return false;
        var output=r.output();var existing=inventory.getStackInSlot(SLOT_OUTPUT);
        return output.isEmpty()||existing.isEmpty()||ItemStack.isSameItemSameTags(existing,output)&&existing.getCount()+output.getCount()<=Math.min(output.getMaxStackSize(),inventory.getSlotLimit(SLOT_OUTPUT));
    }
    private boolean outputCompatible(PyroOvenRecipes.Entry r){
        for(int i=0;i<2;i++)if(!tanks[i+1].isEmpty()&&(i>=r.fluidOutputs().size()||tanks[i+1].getPressure()!=0||!VanillaFluidEquivalence.sameSubstance(tanks[i+1].getStoredFluid(),r.fluidOutputs().get(i).fluid())))return false;
        return true;
    }
    private void configureOutputs(PyroOvenRecipes.Entry r){if(!outputCompatible(r))return;for(int i=0;i<2;i++)if(tanks[i+1].isEmpty()){
        var target=i<r.fluidOutputs().size()?r.fluidOutputs().get(i).fluid():ModFluids.NONE.getSource();
        if(tanks[i+1].getPressure()!=0||!VanillaFluidEquivalence.sameSubstance(tanks[i+1].getTankType(),target)){tanks[i+1].withPressure(0);tanks[i+1].conform(target);dirty=true;}
    }}
    public @Nullable PyroOvenRecipes.Entry getCurrentRecipe(){return PyroOvenRecipes.resolve(inventory.getStackInSlot(SLOT_INPUT),getSelectedFluid());}
    public Fluid getSelectedFluid(){return tanks[0].getTankType();}
    private boolean canConfigure(Fluid fluid){
        if(!com.hbm_m.recipe.CompressorRecipes.validFluid(fluid)||!tanks[0].isEmpty()&&(tanks[0].getPressure()!=0||!VanillaFluidEquivalence.sameSubstance(tanks[0].getStoredFluid(),fluid)))return false;
        var candidate=PyroOvenRecipes.resolve(inventory.getStackInSlot(SLOT_INPUT),fluid);
        if(candidate!=null)return outputCompatible(candidate);
        for(var r:PyroOvenRecipes.all())if(r.fluidInput()!=null&&VanillaFluidEquivalence.sameSubstance(r.fluidInput().fluid(),fluid)&&outputCompatible(r))return true;
        // An item-only recipe may still be staged with its existing selected fluid.
        return candidate==null&&tanks[1].isEmpty()&&tanks[2].isEmpty();
    }
    private boolean configure(Fluid fluid){fluid=VanillaFluidEquivalence.forVanillaContainerFill(fluid);if(!canConfigure(fluid))return false;
        if(!VanillaFluidEquivalence.sameSubstance(getSelectedFluid(),fluid)||tanks[0].getPressure()!=0){if(!tanks[0].isEmpty())return false;tanks[0].withPressure(0);tanks[0].conform(fluid);progress=0;cycleFingerprint="";dirty=true;}return true;}
    public boolean setSelectedFluid(Fluid fluid){if(level==null||level.isClientSide||!isProcessingStateValid()||fluid==null||!configure(fluid))return false;setChanged();sendUpdateToClient();return true;}
    public boolean setRecoveryPaused(boolean value){if(level==null||level.isClientSide)return false;recoveryPaused=value;active=false;dirty=true;setChanged();sendUpdateToClient();return true;}
    public boolean isRecoveryPaused(){return recoveryPaused;}public boolean isActive(){return active;}public int getProgressTicks(){return progress;}
    public double getProgress(){return progress/(double)getMaxProgress();}
    public int getMaxProgress(){var r=getCurrentRecipe();return r==null?100:PyroOvenRecipes.duration(r,getSpeedLevel(),getOverdriveLevel());}
    public long getConsumption(){return PyroOvenRecipes.power(getSpeedLevel(),getPowerLevel(),getOverdriveLevel());}
    public boolean isProcessingStateValid(){return stateVersion==0||stateVersion==1;}
    public ContainerData getData(){return data;}public ContainerData getContainerData(){return data;}
    public FluidTank[] getTanks(){return tanks;}public FluidTank[] getInputTanks(){return inputs;}public FluidTank[] getOutputTanks(){return outputs;}
    @Override public FluidTank[] getAllTanks(){return tanks;}@Override public FluidTank[] getReceivingTanks(){return recoveryPaused||!isProcessingStateValid()?NO_TANKS:inputs;}@Override public FluidTank[] getSendingTanks(){return recoveryPaused?tanks:outputs;}
    @Override public boolean isLoaded(){return capsLive&&!isRemoved()&&level!=null&&level.hasChunkAt(worldPosition)&&level.getBlockEntity(worldPosition)==this;}
    @Override public boolean canConnectEnergy(Direction side){return side==null;}@Override public boolean canConnect(Fluid fluid,Direction side){return side==null;}
    @Override public void setEnergyStored(long amount){long before=energy;super.setEnergyStored(amount);if(!loading&&energy!=before)dirty=true;}
    @Override public long getDemand(Fluid fluid,int pressure){if(!isFacilityReady()||!isProcessingStateValid()||recoveryPaused||pressure!=0||!canConfigure(fluid)||getSelectedFluid()!=ModFluids.NONE.getSource()&&getSelectedFluid()!=Fluids.EMPTY&&!VanillaFluidEquivalence.sameSubstance(fluid,getSelectedFluid()))return 0;return Math.max(0,TANK_CAPACITY-tanks[0].getFill());}
    @Override public long transferFluid(Fluid fluid,int pressure,long amount){if(amount<=0)return amount;int n=(int)Math.min(Math.min(Integer.MAX_VALUE,amount),getDemand(fluid,pressure));if(n<=0||!configure(fluid))return amount;return amount-tanks[0].fillNativeMb(fluid,pressure,n);}
    @Override public long getFluidAvailable(Fluid fluid,int pressure){if(!isFacilityReady())return 0;long amount=0;for(var tank:getSendingTanks())if(tank.getPressure()==pressure&&!tank.isEmpty()&&VanillaFluidEquivalence.sameSubstance(fluid,tank.getStoredFluid()))amount+=tank.getFill();return amount;}
    @Override public void useUpFluid(Fluid fluid,int pressure,long amount){if(amount<=0||!isFacilityReady())return;for(var tank:getSendingTanks())if(amount>0&&tank.getPressure()==pressure&&!tank.isEmpty()&&VanillaFluidEquivalence.sameSubstance(fluid,tank.getStoredFluid()))amount-=tank.drainMb((int)Math.min(Integer.MAX_VALUE,amount));}
    public boolean isFacilityReady(){
        if(!isLoaded()||!(getBlockState().getBlock() instanceof MachinePyroOvenBlock block))return false;
        var state=getBlockState();if(checkedState!=state){checkedState=state;var helper=block.getStructureHelper();var facing=state.getValue(MachinePyroOvenBlock.FACING);
            members=helper.getStructureMap().keySet().stream().map(local->new Member(helper.getRotatedPos(worldPosition,local,facing),helper.resolvePartRole(local,block))).toList();
            chunks=members.stream().map(member->new ChunkPos(member.position())).distinct().map(chunk->new BlockPos(chunk.x<<4,worldPosition.getY(),chunk.z<<4)).toList();checkedAt=Long.MIN_VALUE;
        }
        for(var chunk:chunks)if(!level.hasChunkAt(chunk)){formed=false;checkedAt=Long.MIN_VALUE;return false;}
        long now=level.getGameTime();if(checkedAt==Long.MIN_VALUE||now<checkedAt||now-checkedAt>=20){checkedAt=now;formed=true;for(var member:members)if(!(level.getBlockEntity(member.position()) instanceof UniversalMachinePartBlockEntity part)||!worldPosition.equals(part.getControllerPos())||part.getPartRole()!=member.role()){formed=false;break;}}
        return formed;
    }
    public void refreshStructure(){checkedState=null;checkedAt=Long.MIN_VALUE;formed=false;}

    public float getAnim(float partial){return previousAnim+(anim-previousAnim)*partial;}
    private void clientTick(){previousAnim=anim;if(active)anim++;ClientSoundBootstrap.updateSound(this,active,()->{try{return Class.forName("com.hbm_m.sound.PyroOvenSoundInstance").getConstructor(BlockPos.class).newInstance(worldPosition);}catch(ReflectiveOperationException ex){throw new IllegalStateException(ex);}});}
    @Override protected boolean isItemValidForSlot(int slot,ItemStack stack){if(!isProcessingStateValid())return false;if(slot==SLOT_BATTERY)return isEnergyProviderItem(stack);if(slot==SLOT_FLUID_ID)return stack.getItem() instanceof FluidIdentifierItem;if(slot==SLOT_INPUT)return !stack.hasTag()&&PyroOvenRecipes.all().stream().anyMatch(r->r.input()!=null&&r.input().test(stack));return (slot==4||slot==5)&&stack.getItem() instanceof ItemMachineUpgrade upgrade&&UPGRADES.containsKey(upgrade.getUpgradeType());}
    @Override public Map<UpgradeType,Integer> getValidUpgrades(){return UPGRADES;}
    private final class Ports {
        final int born=generation,partGeneration;final @Nullable UniversalMachinePartBlockEntity part;
        final LazyOptional<IFluidHandler> fluid=LazyOptional.of(()->new FluidPort(this));final LazyOptional<IItemHandler> item=LazyOptional.of(()->new ItemPort(this));final EnergyPort power=new EnergyPort(this);final LazyOptional<EnergyPort> nativePower=LazyOptional.of(()->power);final LazyOptional<IEnergyStorage> fe=LazyOptional.of(()->new LongEnergyWrapper(power,null));
        Ports(@Nullable UniversalMachinePartBlockEntity part){this.part=part;partGeneration=part==null?0:part.getCapabilityGeneration();}
        boolean live(){return born==generation&&isFacilityReady()&&(part==null||!part.isRemoved()&&partGeneration==part.getCapabilityGeneration()&&level.hasChunkAt(part.getBlockPos())&&level.getBlockEntity(part.getBlockPos())==part&&worldPosition.equals(part.getControllerPos())&&part.getPartRole()==PartRole.UNIVERSAL_CONNECTOR);}
        void invalidate(){fluid.invalidate();item.invalidate();nativePower.invalidate();fe.invalidate();}
    }
    private final class EnergyPort implements IEnergyReceiver,IEnergyProvider {
        @Override public Object energyStorageIdentity(){return MachinePyroOvenBlockEntity.this;}
        final Ports ports;EnergyPort(Ports ports){this.ports=ports;}@Override public boolean canConnectEnergy(Direction side){return ports.live();}@Override public long getEnergyStored(){return ports.live()?energy:0;}@Override public long getMaxEnergyStored(){return ports.live()?capacity:0;}@Override public void setEnergyStored(long value){if(ports.live())MachinePyroOvenBlockEntity.this.setEnergyStored(value);}@Override public long getReceiveSpeed(){return ports.live()?maxReceive:0;}@Override public Priority getPriority(){return Priority.NORMAL;}@Override public long receiveEnergy(long amount,boolean simulate){return ports.live()&&isProcessingStateValid()&&amount>0?MachinePyroOvenBlockEntity.this.receiveEnergy(amount,simulate):0;}@Override public boolean canReceive(){return ports.live()&&isProcessingStateValid();}@Override public long getProvideSpeed(){return 0;}@Override public long extractEnergy(long amount,boolean simulate){return 0;}@Override public boolean canExtract(){return false;}
    }
    private final class ItemPort implements IItemHandler {
        final Ports ports;ItemPort(Ports ports){this.ports=ports;}@Override public int getSlots(){return SLOT_COUNT;}@Override public int getSlotLimit(int i){return i>=0&&i<SLOT_COUNT?(i==SLOT_INPUT||i==SLOT_OUTPUT?64:1):0;}@Override public ItemStack getStackInSlot(int i){return ports.live()&&i>=0&&i<SLOT_COUNT?inventory.getStackInSlot(i).copy():ItemStack.EMPTY;}
        @Override public boolean isItemValid(int i,ItemStack stack){return ports.live()&&isProcessingStateValid()&&i>=0&&i<SLOT_COUNT&&isItemValidForSlot(i,stack);}
        @Override public ItemStack insertItem(int i,ItemStack stack,boolean simulate){if(!isItemValid(i,stack)||stack.isEmpty())return stack;int accepted=Math.min(stack.getCount(),Math.max(0,getSlotLimit(i)-inventory.getStackInSlot(i).getCount()));if(accepted==0)return stack;var remainder=inventory.insertItem(i,stack.copyWithCount(accepted),simulate);int inserted=accepted-remainder.getCount();return inserted==stack.getCount()?ItemStack.EMPTY:stack.copyWithCount(stack.getCount()-inserted);}
        @Override public ItemStack extractItem(int i,int amount,boolean simulate){return ports.live()&&i>=0&&i<SLOT_COUNT&&(i!=SLOT_INPUT||recoveryPaused)?inventory.extractItem(i,amount,simulate):ItemStack.EMPTY;}
    }
    private final class FluidPort implements IFluidHandler {
        final Ports ports;FluidPort(Ports ports){this.ports=ports;}@Override public int getTanks(){return 3;}@Override public FluidStack getFluidInTank(int i){return !ports.live()||i<0||i>2||tanks[i].getPressure()!=0||tanks[i].isEmpty()?FluidStack.EMPTY:new FluidStack(tanks[i].getStoredFluid(),tanks[i].getFill());}@Override public int getTankCapacity(int i){return i>=0&&i<3?tanks[i].getCapacityMb():0;}
        @Override public boolean isFluidValid(int i,FluidStack stack){return ports.live()&&i==0&&tanks[0].getPressure()==0&&!stack.isEmpty()&&getDemand(stack.getFluid(),0)>0;}@Override public int fill(FluidStack stack,FluidAction action){if(!ports.live()||stack.isEmpty()||tanks[0].getPressure()!=0)return 0;int amount=(int)Math.min(stack.getAmount(),getDemand(stack.getFluid(),0));return action.execute()?amount-(int)transferFluid(stack.getFluid(),0,amount):amount;}
        @Override public FluidStack drain(FluidStack stack,FluidAction action){return stack.isEmpty()?FluidStack.EMPTY:drainMatching(stack.getFluid(),stack.getAmount(),action);}@Override public FluidStack drain(int amount,FluidAction action){return drainMatching(null,amount,action);}
        private FluidStack drainMatching(@Nullable Fluid chosen,int amount,FluidAction action){if(!ports.live()||amount<=0)return FluidStack.EMPTY;int result=0;for(var tank:getSendingTanks()){if(tank.getPressure()!=0||tank.isEmpty()||chosen!=null&&!VanillaFluidEquivalence.sameSubstance(chosen,tank.getStoredFluid()))continue;if(chosen==null)chosen=tank.getStoredFluid();int n=Math.min(amount-result,tank.getFill());result+=action.execute()?tank.drainMb(n):n;if(result==amount)break;}return result==0?FluidStack.EMPTY:new FluidStack(VanillaFluidEquivalence.forVanillaContainerFill(chosen),result);}
    }
    private void rebuildCaps(){capsLive=true;generation++;rootPorts=new Ports(null);partPorts.clear();}
    public <T> LazyOptional<T> getCapabilityForPart(UniversalMachinePartBlockEntity part,Capability<T> cap,@Nullable Direction side){if(part.getPartRole()!=PartRole.UNIVERSAL_CONNECTOR||!worldPosition.equals(part.getControllerPos()))return LazyOptional.empty();boolean fluid=cap==ForgeCapabilities.FLUID_HANDLER||cap==ForgeCapabilities.ITEM_HANDLER;var allowed=fluid?part.getAllowedFluidSides():part.getAllowedEnergySides();if(side!=null&&!allowed.contains(side))return LazyOptional.empty();var ports=partPorts.get(part.getBlockPos());if(ports==null||ports.part!=part||ports.partGeneration!=part.getCapabilityGeneration()){if(ports!=null)ports.invalidate();ports=new Ports(part);partPorts.put(part.getBlockPos(),ports);}return capability(ports,cap);}
    private <T> LazyOptional<T> capability(Ports ports,Capability<T> cap){if(cap==ForgeCapabilities.FLUID_HANDLER)return ports.fluid.cast();if(cap==ForgeCapabilities.ITEM_HANDLER)return ports.item.cast();if(cap==ForgeCapabilities.ENERGY)return ports.fe.cast();if(cap==ModCapabilities.HBM_ENERGY_CONNECTOR||cap==ModCapabilities.HBM_ENERGY_RECEIVER)return ports.nativePower.cast();return LazyOptional.empty();}
    @Override public <T> LazyOptional<T> getMachineCapability(Capability<T> cap,@Nullable Direction side){if(cap==ForgeCapabilities.FLUID_HANDLER||cap==ForgeCapabilities.ITEM_HANDLER||cap==ForgeCapabilities.ENERGY||cap==ModCapabilities.HBM_ENERGY_CONNECTOR||cap==ModCapabilities.HBM_ENERGY_RECEIVER||cap==ModCapabilities.HBM_ENERGY_PROVIDER)return side==null?capability(rootPorts,cap):LazyOptional.empty();return super.getMachineCapability(cap,side);}
    @Override public void invalidateCaps(){capsLive=false;generation++;if(rootPorts!=null)rootPorts.invalidate();for(var ports:partPorts.values())ports.invalidate();partPorts.clear();super.invalidateCaps();}@Override public void reviveCaps(){super.reviveCaps();super.onLoad();rebuildCaps();}@Override protected void setupFluidCapability(){}
    @Override protected Component getDefaultName(){return Component.translatable("container.hbm_m.pyrooven");}@Override public Component getDisplayName(){return getDefaultName();}@Override public @Nullable AbstractContainerMenu createMenu(int id,Inventory inventory,Player player){sendUpdateToClient();return new MachinePyroOvenMenu(id,inventory,this);}
    @Override public AABB getRenderBoundingBox(){return new AABB(worldPosition.offset(-4,0,-4),worldPosition.offset(5,5,5));}

    @Override public void onChunkUnloaded(){invalidateCaps();super.onChunkUnloaded();}
    @Override public void saveAdditional(CompoundTag tag){super.saveAdditional(tag);tag.putInt("pyrooven_version",isProcessingStateValid()?1:stateVersion);for(int i=0;i<3;i++)tanks[i].writeToNBT(tag,"tank"+i);tag.putInt("progress",progress);tag.putString("cycleFingerprint",cycleFingerprint);tag.putBoolean("active",active);tag.putBoolean("recoveryPaused",recoveryPaused);}
    @Override public void load(CompoundTag source){loading=true;try{
        var tag=source.copy();super.load(tag);capacity=ENERGY_CAPACITY;energy=Math.max(0,Math.min(capacity,energy));fingerprintRecipe=null;recipeFingerprint="";
        for(int i=0;i<3;i++){var prefix="tank"+i;if(tag.contains(prefix+"_amount"))tag.putInt(prefix+"_max",TANK_CAPACITY);tanks[i].readFromNBT(tag,prefix);}
        stateVersion=tag.getInt("pyrooven_version");cycleFingerprint=tag.getString("cycleFingerprint");if(cycleFingerprint.length()>16384)cycleFingerprint="";progress=tag.getInt("progress");
        if(!isProcessingStateValid()||!cycleFingerprint.equals(fingerprint(getCurrentRecipe()))||progress<0||progress>=getMaxProgress()){progress=0;cycleFingerprint="";}
        active=isProcessingStateValid()&&tag.getBoolean("active");recoveryPaused=tag.getBoolean("recoveryPaused");refreshStructure();
    }finally{loading=false;}}
    public CompoundTag portableState(){var tag=saveWithoutMetadata();tag.remove("inventory");tag.putLong("energy",0);tag.putLong("lastEnergy",0);tag.putLong("energyDelta",0);tag.putInt("progress",0);tag.putString("cycleFingerprint","");tag.putBoolean("active",false);return tag;}
    @Override public void dropInventoryContents(){if(level==null)return;for(int slot=0;slot<SLOT_COUNT;slot++){var item=inventory.getStackInSlot(slot);if(!item.isEmpty()){inventory.setStackInSlot(slot,ItemStack.EMPTY);net.minecraft.world.Containers.dropItemStack(level,worldPosition.getX()+.5,worldPosition.getY()+.5,worldPosition.getZ()+.5,item.copy());}}}
}

