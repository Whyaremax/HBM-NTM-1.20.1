package com.hbm_m.blockentity.machines;

import com.hbm_m.api.energy.LongEnergyWrapper;
import com.hbm_m.api.fluids.IFluidStandardTransceiverMK2;
import com.hbm_m.api.fluids.VanillaFluidEquivalence;
import com.hbm_m.block.machines.MachineCompressorBlock;
import com.hbm_m.blockentity.BaseMachineBlockEntity;
import com.hbm_m.blockentity.ModBlockEntities;
import com.hbm_m.capability.ModCapabilities;
import com.hbm_m.interfaces.IEnergyProvider;
import com.hbm_m.interfaces.IEnergyReceiver;
import com.hbm_m.interfaces.IUpgradeInfoProvider;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.inventory.fluid.tank.FluidTank;
import com.hbm_m.inventory.menu.MachineCompressorMenu;
import com.hbm_m.item.industrial.ItemMachineUpgrade;
import com.hbm_m.item.industrial.ItemMachineUpgrade.UpgradeType;
import com.hbm_m.item.liquids.FluidIdentifierItem;
import com.hbm_m.multiblock.PartRole;
import com.hbm_m.recipe.CompressorRecipes;
import com.hbm_m.sound.ModSounds;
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

/** Pressure is a paid material property, not a setting that can retag retained fluid. */
public final class MachineCompressorBlockEntity extends BaseMachineBlockEntity implements IFluidStandardTransceiverMK2,IUpgradeInfoProvider {
    public static final int SLOT_FLUID_ID=0,SLOT_BATTERY=1,SLOT_UPGRADE_1=2,SLOT_UPGRADE_2=3,SLOT_COUNT=4,DATA_COUNT=13,TANK_CAPACITY=16000;
    public static final long ENERGY_CAPACITY=100000;
    private static final Map<UpgradeType,Integer> UPGRADES=Map.of(UpgradeType.SPEED,3,UpgradeType.POWER,3,UpgradeType.OVERDRIVE,9);
    private final FluidTank[] tanks,inputs,outputs;
    private boolean active,recoveryPaused,loading,dirty,capsLive=true,formed;
    private int progress,cycleDuration=100,generation,packetTicks;
    private int stateVersion=2,cycleSpeed,cyclePower,cycleOverdrive;
    private long cycleCost=2500;
    private String cycleFingerprint="";
    private BlockState checkedState;private long checkedAt=Long.MIN_VALUE;
    private record Member(BlockPos position,PartRole role){}
    private List<Member> members=List.of();private List<BlockPos> chunks=List.of();
    private Ports rootPorts;private final Map<BlockPos,Ports> partPorts=new HashMap<>();
    private float fan,previousFan,piston,previousPiston,pistonFallSpeed=.1F;private boolean pistonFalling;
    private final ContainerData data=new ContainerData(){
        @Override public int get(int i){if(i<0||i>=DATA_COUNT)return 0;if(i<2)return (progress>>>(16*i))&65535;if(i<4)return (getMaxProgress()>>>(16*(i-2)))&65535;if(i<12)return (int)((i<8?energy:capacity)>>>(16*((i-4)%4)))&65535;return active?1:0;}
        @Override public void set(int i,int value){}@Override public int getCount(){return DATA_COUNT;}
    };
    public MachineCompressorBlockEntity(BlockPos pos,BlockState state){
        super(ModBlockEntities.COMPRESSOR_BE.get(),pos,state,SLOT_COUNT,ENERGY_CAPACITY,Integer.MAX_VALUE);
        tanks=new FluidTank[]{tank(),tank().withPressure(1)};inputs=new FluidTank[]{tanks[0]};outputs=new FluidTank[]{tanks[1]};rebuildCaps();
    }
    private FluidTank tank(){return new FluidTank(ModFluids.NONE.getSource(),TANK_CAPACITY){@Override public void onContentsChanged(){if(!loading){dirty=true;setChanged();}}};}
    public static void tick(Level level,BlockPos pos,BlockState state,MachineCompressorBlockEntity be){
        if(level.isClientSide){be.clientTick();return;}if(!be.isLoaded())return;be.ensureNetworkInitialized();boolean previous=be.active;be.active=false;
        if(be.isFacilityReady()){
            be.chargeFromBatterySlot(SLOT_BATTERY);
            var identifier=be.inventory.getStackInSlot(SLOT_FLUID_ID);if(identifier.getItem() instanceof FluidIdentifierItem){var selected=FluidIdentifierItem.resolvePrimaryForTank(identifier);if(selected!=null&&!VanillaFluidEquivalence.sameSubstance(selected,be.getSelectedFluid()))be.configure(selected,be.getInputPressure());}
            var recipe=be.getCurrentRecipe();String fingerprint=recipe==null?"":fingerprint(recipe);
            if(!be.cycleFingerprint.equals(fingerprint)){be.progress=0;be.cycleFingerprint=fingerprint;be.dirty=true;}
            if(recipe!=null){
                int speed=be.getSpeedLevel(),power=be.getPowerLevel(),overdrive=be.getOverdriveLevel();
                // Benefits require the actual installed upgrades throughout
                // the cycle. Moving one set between machines cannot leave a
                // fleet of cheap/fast latched batches behind. Already-spent
                // energy is not refunded; fluid commits still remain atomic.
                if(be.progress>0&&(be.cycleSpeed!=speed||be.cyclePower!=power||be.cycleOverdrive!=overdrive)){be.progress=0;be.dirty=true;}
                if(be.progress==0){be.cycleSpeed=speed;be.cyclePower=power;be.cycleOverdrive=overdrive;be.cycleDuration=duration(recipe,speed,overdrive);be.cycleCost=cost(power,overdrive);}
                be.configureOutput(recipe);
                if(be.isProcessingStateValid()&&!be.recoveryPaused&&be.canProcess(recipe)&&be.energy>=be.cycleCost){
                    be.setEnergyStored(be.energy-be.cycleCost);be.progress++;be.active=true;be.dirty=true;
                    if(be.progress>=be.cycleDuration){
                        int filled=be.tanks[1].fillNativeMb(recipe.output(),recipe.outputPressure(),recipe.outputAmount());
                        if(filled!=recipe.outputAmount())throw new IllegalStateException("Validated compressor output rejected an atomic native-pressure batch");
                        be.tanks[0].drainMb(recipe.inputAmount());be.progress=0;
                    }
                }
            }
        }
        be.dirty|=previous!=be.active;if(be.dirty)be.setChanged();if(++be.packetTicks>=5){be.packetTicks=0;if(be.dirty)be.sendUpdateToClient();be.dirty=false;}
    }
    private int level(UpgradeType type){int value=0;for(int slot=1;slot<4;slot++){var stack=inventory.getStackInSlot(slot);if(stack.getItem() instanceof ItemMachineUpgrade upgrade&&upgrade.getUpgradeType()==type)value+=Math.max(1,upgrade.getTier());}return Math.min(UPGRADES.getOrDefault(type,0),value);}
    public int getSpeedLevel(){return level(UpgradeType.SPEED);}public int getPowerLevel(){return level(UpgradeType.POWER);}public int getOverdriveLevel(){return level(UpgradeType.OVERDRIVE);}
    private int duration(CompressorRecipes.Entry recipe){return duration(recipe,getSpeedLevel(),getOverdriveLevel());}
    private static int duration(CompressorRecipes.Entry recipe,int speed,int overdrive){int base=recipe.generic()?switch(speed){case 1->60;case 2->20;case 3->10;default->100;}:recipe.duration()/(speed+1);return Math.max(1,base/(overdrive+1));}
    private long cost(){return cost(getPowerLevel(),getOverdriveLevel());}
    private static long cost(int power,int overdrive){return (2500L/(power+1))*(2L*overdrive+1);}
    private static boolean validUpgrades(int speed,int power,int overdrive){return speed>=0&&speed<=3&&power>=0&&power<=3&&overdrive>=0&&overdrive<=9&&(speed>0?1:0)+(power>0?1:0)+(overdrive+2)/3<=3;}
    private static String fingerprint(CompressorRecipes.Entry r){return r.id()+"|"+BuiltInRegistries.FLUID.getKey(r.input())+"|"+r.inputPressure()+"|"+r.inputAmount()+"|"+BuiltInRegistries.FLUID.getKey(r.output())+"|"+r.outputPressure()+"|"+r.outputAmount()+"|"+r.duration()+"|"+r.generic();}
    private boolean canProcess(CompressorRecipes.Entry recipe){return tanks[0].getFill()<=TANK_CAPACITY&&tanks[1].getFill()<=TANK_CAPACITY&&tanks[0].getPressure()==recipe.inputPressure()&&VanillaFluidEquivalence.sameSubstance(tanks[0].getStoredFluid(),recipe.input())&&tanks[0].getFill()>=recipe.inputAmount()&&outputCompatible(recipe)&&tanks[1].getCapacityMb()-tanks[1].getFill()>=recipe.outputAmount();}
    private boolean outputCompatible(CompressorRecipes.Entry recipe){return tanks[1].isEmpty()||tanks[1].getPressure()==recipe.outputPressure()&&VanillaFluidEquivalence.sameSubstance(tanks[1].getStoredFluid(),recipe.output());}
    private void configureOutput(CompressorRecipes.Entry recipe){if(!tanks[1].isEmpty())return;boolean changed=tanks[1].getPressure()!=recipe.outputPressure()||!VanillaFluidEquivalence.sameSubstance(tanks[1].getTankType(),recipe.output());if(changed){tanks[1].conform(recipe.output());tanks[1].withPressure(recipe.outputPressure());dirty=true;}}
    public @Nullable CompressorRecipes.Entry getCurrentRecipe(){return CompressorRecipes.resolve(getSelectedFluid(),getInputPressure());}
    public Fluid getSelectedFluid(){return tanks[0].getTankType();}public int getInputPressure(){return tanks[0].getPressure();}public int getOutputPressure(){return tanks[1].getPressure();}
    private boolean canConfigure(Fluid fluid,int pressure){var recipe=CompressorRecipes.resolve(fluid,pressure);return recipe!=null&&(tanks[0].isEmpty()||tanks[0].getPressure()==pressure&&VanillaFluidEquivalence.sameSubstance(tanks[0].getStoredFluid(),fluid))&&outputCompatible(recipe);}
    private boolean configure(Fluid fluid,int pressure){
        fluid=VanillaFluidEquivalence.forVanillaContainerFill(fluid);if(!canConfigure(fluid,pressure))return false;
        boolean changed=!VanillaFluidEquivalence.sameSubstance(getSelectedFluid(),fluid)||getInputPressure()!=pressure;
        if(changed){if(!tanks[0].isEmpty())return false;tanks[0].conform(fluid);tanks[0].withPressure(pressure);progress=0;cycleFingerprint="";dirty=true;}
        configureOutput(CompressorRecipes.resolve(fluid,pressure));return true;
    }
    public boolean setSelectedFluid(Fluid fluid){if(level==null||level.isClientSide||fluid==null)return false;if(!configure(fluid,getInputPressure()))return false;setChanged();sendUpdateToClient();return true;}
    public boolean setInputPressure(int pressure){
        if(level==null||level.isClientSide||pressure<0||pressure>4)return false;if(pressure==getInputPressure())return true;
        if(!tanks[0].isEmpty())return false;
        if(getSelectedFluid()==ModFluids.NONE.getSource()||getSelectedFluid()==Fluids.EMPTY){if(!tanks[1].isEmpty())return false;tanks[0].withPressure(pressure);tanks[1].withPressure(pressure+1);progress=0;cycleFingerprint="";dirty=true;}
        else if(!configure(getSelectedFluid(),pressure))return false;
        setChanged();sendUpdateToClient();return true;
    }
    public boolean setRecoveryPaused(boolean pause){if(level==null||level.isClientSide)return false;recoveryPaused=pause;active=false;dirty=true;setChanged();sendUpdateToClient();return true;}
    public boolean isRecoveryPaused(){return recoveryPaused;}public boolean isActive(){return active;}public int getProgress(){return progress;}public int getMaxProgress(){var recipe=getCurrentRecipe();return progress>0?cycleDuration:recipe==null?100:duration(recipe);}public long getConsumption(){return progress>0?cycleCost:cost();}
    /** Future save schemas remain paused/recoverable instead of becoming free current-schema work. */
    public boolean isProcessingStateValid(){return stateVersion>=0&&stateVersion<=2;}
    public ContainerData getData(){return data;}public ContainerData getContainerData(){return data;}public FluidTank[] getTanks(){return tanks;}public FluidTank[] getInputTanks(){return inputs;}public FluidTank[] getOutputTanks(){return outputs;}
    @Override public FluidTank[] getAllTanks(){return tanks;}@Override public FluidTank[] getReceivingTanks(){return recoveryPaused?new FluidTank[0]:inputs;}@Override public FluidTank[] getSendingTanks(){return recoveryPaused?tanks:outputs;}
    @Override public boolean isLoaded(){return capsLive&&!isRemoved()&&level!=null&&level.hasChunkAt(worldPosition)&&level.getBlockEntity(worldPosition)==this;}
    @Override public boolean canConnectEnergy(Direction side){return side==null;}@Override public boolean canConnect(Fluid fluid,Direction side){return side==null;}
    @Override public void setEnergyStored(long amount){long previous=energy;super.setEnergyStored(amount);if(!loading&&energy!=previous)dirty=true;}
    @Override public long getDemand(Fluid fluid,int pressure){if(!isFacilityReady()||!isProcessingStateValid()||recoveryPaused||pressure!=getInputPressure()||!(getSelectedFluid()==ModFluids.NONE.getSource()||getSelectedFluid()==Fluids.EMPTY||VanillaFluidEquivalence.sameSubstance(fluid,getSelectedFluid()))||!canConfigure(fluid,pressure))return 0;return Math.max(0,tanks[0].getCapacityMb()-tanks[0].getFill());}
    @Override public long transferFluid(Fluid fluid,int pressure,long amount){if(amount<=0)return amount;int n=(int)Math.min(Math.min(Integer.MAX_VALUE,amount),getDemand(fluid,pressure));if(n<=0||!configure(fluid,pressure))return amount;return amount-tanks[0].fillNativeMb(fluid,pressure,n);}
    @Override public long getFluidAvailable(Fluid fluid,int pressure){if(!isFacilityReady())return 0;long amount=0;for(var tank:getSendingTanks())if(tank.getPressure()==pressure&&!tank.isEmpty()&&VanillaFluidEquivalence.sameSubstance(fluid,tank.getStoredFluid()))amount+=tank.getFill();return amount;}
    @Override public void useUpFluid(Fluid fluid,int pressure,long amount){if(amount<=0||!isFacilityReady())return;for(var tank:getSendingTanks())if(amount>0&&tank.getPressure()==pressure&&!tank.isEmpty()&&VanillaFluidEquivalence.sameSubstance(fluid,tank.getStoredFluid()))amount-=tank.drainMb((int)Math.min(Integer.MAX_VALUE,amount));}
    public boolean isFacilityReady(){
        if(!isLoaded()||!(getBlockState().getBlock() instanceof MachineCompressorBlock block))return false;
        var state=getBlockState();if(checkedState!=state){checkedState=state;var helper=block.getStructureHelper();var facing=state.getValue(MachineCompressorBlock.FACING);
            members=helper.getStructureMap().keySet().stream().map(local->new Member(helper.getRotatedPos(worldPosition,local,facing),helper.resolvePartRole(local,block))).toList();
            chunks=members.stream().map(member->new ChunkPos(member.position())).distinct().map(chunk->new BlockPos(chunk.x<<4,worldPosition.getY(),chunk.z<<4)).toList();checkedAt=Long.MIN_VALUE;
        }
        for(var chunk:chunks)if(!level.hasChunkAt(chunk)){formed=false;checkedAt=Long.MIN_VALUE;return false;}
        long now=level.getGameTime();if(checkedAt==Long.MIN_VALUE||now<checkedAt||now-checkedAt>=20){checkedAt=now;formed=true;for(var member:members)if(!(level.getBlockEntity(member.position()) instanceof UniversalMachinePartBlockEntity part)||!worldPosition.equals(part.getControllerPos())||part.getPartRole()!=member.role()){formed=false;break;}}
        return formed;
    }
    public void refreshStructure(){checkedState=null;checkedAt=Long.MIN_VALUE;formed=false;}
    public float getFan(float partial){return previousFan+(fan-previousFan)*partial;}public float getPiston(float partial){return previousPiston+(piston-previousPiston)*partial;}
    private void clientTick(){previousFan=fan;previousPiston=piston;if(!active)return;fan+=15;if(fan>=360){fan-=360;previousFan-=360;}if(pistonFalling){piston=Math.max(0,piston-pistonFallSpeed);if(piston<=0){pistonFalling=false;clientPistonImpact();}}else{piston=Math.min(1,piston+.05F);if(piston>=1){pistonFalling=true;pistonFallSpeed=.085F+level.random.nextFloat()*.03F;}}}
    private void clientPistonImpact(){if(level!=null&&level.isClientSide)level.playLocalSound(worldPosition.getX()+.5,worldPosition.getY(),worldPosition.getZ()+.5,ModSounds.COMPRESSOR_STROKE.get(),SoundSource.BLOCKS,.5F,.75F,false);}
    @Override protected boolean isItemValidForSlot(int slot,ItemStack stack){if(slot==SLOT_FLUID_ID)return stack.getItem() instanceof FluidIdentifierItem;boolean upgrade=stack.getItem() instanceof ItemMachineUpgrade item&&UPGRADES.containsKey(item.getUpgradeType());return slot==SLOT_BATTERY?upgrade||isEnergyProviderItem(stack):(slot==2||slot==3)&&upgrade;}
    @Override public Map<UpgradeType,Integer> getValidUpgrades(){return UPGRADES;}
    private final class Ports {
        final int born=generation,partGeneration;final @Nullable UniversalMachinePartBlockEntity part;
        final LazyOptional<IFluidHandler> fluid=LazyOptional.of(()->new FluidPort(this));final LazyOptional<IItemHandler> item=LazyOptional.of(()->new ItemPort(this));final EnergyPort power=new EnergyPort(this);final LazyOptional<EnergyPort> nativePower=LazyOptional.of(()->power);final LazyOptional<IEnergyStorage> fe=LazyOptional.of(()->new LongEnergyWrapper(power,null));
        Ports(@Nullable UniversalMachinePartBlockEntity part){this.part=part;partGeneration=part==null?0:part.getCapabilityGeneration();}
        boolean live(){return born==generation&&isFacilityReady()&&(part==null||!part.isRemoved()&&partGeneration==part.getCapabilityGeneration()&&level.hasChunkAt(part.getBlockPos())&&level.getBlockEntity(part.getBlockPos())==part&&worldPosition.equals(part.getControllerPos())&&part.getPartRole()==PartRole.UNIVERSAL_CONNECTOR);}
        void invalidate(){fluid.invalidate();item.invalidate();nativePower.invalidate();fe.invalidate();}
    }
    private final class EnergyPort implements IEnergyReceiver,IEnergyProvider {
        final Ports ports;EnergyPort(Ports ports){this.ports=ports;}@Override public boolean canConnectEnergy(Direction side){return ports.live();}@Override public long getEnergyStored(){return ports.live()?energy:0;}@Override public long getMaxEnergyStored(){return ports.live()?capacity:0;}@Override public void setEnergyStored(long value){if(ports.live())MachineCompressorBlockEntity.this.setEnergyStored(value);}@Override public long getReceiveSpeed(){return ports.live()?maxReceive:0;}@Override public Priority getPriority(){return Priority.NORMAL;}@Override public long receiveEnergy(long amount,boolean simulate){return ports.live()&&amount>0?MachineCompressorBlockEntity.this.receiveEnergy(amount,simulate):0;}@Override public boolean canReceive(){return ports.live();}@Override public long getProvideSpeed(){return 0;}@Override public long extractEnergy(long amount,boolean simulate){return 0;}@Override public boolean canExtract(){return false;}
    }
    private final class ItemPort implements IItemHandler {
        final Ports ports;ItemPort(Ports ports){this.ports=ports;}@Override public int getSlots(){return SLOT_COUNT;}@Override public int getSlotLimit(int i){return i>=0&&i<SLOT_COUNT?1:0;}@Override public ItemStack getStackInSlot(int i){return ports.live()&&i>=0&&i<SLOT_COUNT?inventory.getStackInSlot(i).copy():ItemStack.EMPTY;}
        @Override public boolean isItemValid(int i,ItemStack stack){return ports.live()&&i>=0&&i<SLOT_COUNT&&isItemValidForSlot(i,stack);}
        @Override public ItemStack insertItem(int i,ItemStack stack,boolean simulate){if(!isItemValid(i,stack)||stack.isEmpty())return stack;int room=Math.max(0,1-inventory.getStackInSlot(i).getCount());if(room==0)return stack;var remainder=inventory.insertItem(i,stack.copyWithCount(1),simulate);return remainder.isEmpty()?(stack.getCount()==1?ItemStack.EMPTY:stack.copyWithCount(stack.getCount()-1)):stack;}
        @Override public ItemStack extractItem(int i,int amount,boolean simulate){return ports.live()&&i>=0&&i<SLOT_COUNT?inventory.extractItem(i,amount,simulate):ItemStack.EMPTY;}
    }
    private final class FluidPort implements IFluidHandler {
        final Ports ports;FluidPort(Ports ports){this.ports=ports;}@Override public int getTanks(){return 2;}@Override public FluidStack getFluidInTank(int i){return !ports.live()||i<0||i>1||tanks[i].getPressure()!=0||tanks[i].isEmpty()?FluidStack.EMPTY:new FluidStack(tanks[i].getStoredFluid(),tanks[i].getFill());}@Override public int getTankCapacity(int i){return i>=0&&i<2?tanks[i].getCapacityMb():0;}
        @Override public boolean isFluidValid(int i,FluidStack stack){return ports.live()&&i==0&&getInputPressure()==0&&!stack.isEmpty()&&getDemand(stack.getFluid(),0)>0;}@Override public int fill(FluidStack stack,FluidAction action){if(!ports.live()||stack.isEmpty()||getInputPressure()!=0)return 0;int amount=(int)Math.min(stack.getAmount(),getDemand(stack.getFluid(),0));return action.execute()?amount-(int)transferFluid(stack.getFluid(),0,amount):amount;}
        @Override public FluidStack drain(FluidStack stack,FluidAction action){return stack.isEmpty()?FluidStack.EMPTY:drainMatching(stack.getFluid(),stack.getAmount(),action);}@Override public FluidStack drain(int amount,FluidAction action){return drainMatching(null,amount,action);}
        private FluidStack drainMatching(@Nullable Fluid chosen,int amount,FluidAction action){if(!ports.live()||amount<=0)return FluidStack.EMPTY;int result=0;for(var tank:getSendingTanks()){if(tank.getPressure()!=0||tank.isEmpty()||chosen!=null&&!VanillaFluidEquivalence.sameSubstance(chosen,tank.getStoredFluid()))continue;if(chosen==null)chosen=tank.getStoredFluid();int n=Math.min(amount-result,tank.getFill());result+=action.execute()?tank.drainMb(n):n;if(result==amount)break;}return result==0?FluidStack.EMPTY:new FluidStack(VanillaFluidEquivalence.forVanillaContainerFill(chosen),result);}
    }
    private void rebuildCaps(){capsLive=true;generation++;rootPorts=new Ports(null);partPorts.clear();}
    public <T> LazyOptional<T> getCapabilityForPart(UniversalMachinePartBlockEntity part,Capability<T> cap,@Nullable Direction side){if(part.getPartRole()!=PartRole.UNIVERSAL_CONNECTOR||!worldPosition.equals(part.getControllerPos()))return LazyOptional.empty();boolean fluid=cap==ForgeCapabilities.FLUID_HANDLER||cap==ForgeCapabilities.ITEM_HANDLER;var allowed=fluid?part.getAllowedFluidSides():part.getAllowedEnergySides();if(side!=null&&!allowed.contains(side))return LazyOptional.empty();var ports=partPorts.get(part.getBlockPos());if(ports==null||ports.part!=part||ports.partGeneration!=part.getCapabilityGeneration()){if(ports!=null)ports.invalidate();ports=new Ports(part);partPorts.put(part.getBlockPos(),ports);}return capability(ports,cap);}
    private <T> LazyOptional<T> capability(Ports ports,Capability<T> cap){if(cap==ForgeCapabilities.FLUID_HANDLER)return ports.fluid.cast();if(cap==ForgeCapabilities.ITEM_HANDLER)return ports.item.cast();if(cap==ForgeCapabilities.ENERGY)return ports.fe.cast();if(cap==ModCapabilities.HBM_ENERGY_CONNECTOR||cap==ModCapabilities.HBM_ENERGY_RECEIVER||cap==ModCapabilities.HBM_ENERGY_PROVIDER)return ports.nativePower.cast();return LazyOptional.empty();}
    @Override public <T> LazyOptional<T> getMachineCapability(Capability<T> cap,@Nullable Direction side){if(cap==ForgeCapabilities.FLUID_HANDLER||cap==ForgeCapabilities.ITEM_HANDLER||cap==ForgeCapabilities.ENERGY||cap==ModCapabilities.HBM_ENERGY_CONNECTOR||cap==ModCapabilities.HBM_ENERGY_RECEIVER||cap==ModCapabilities.HBM_ENERGY_PROVIDER)return side==null?capability(rootPorts,cap):LazyOptional.empty();return super.getMachineCapability(cap,side);}
    @Override public void invalidateCaps(){capsLive=false;generation++;if(rootPorts!=null)rootPorts.invalidate();for(var ports:partPorts.values())ports.invalidate();partPorts.clear();super.invalidateCaps();}@Override public void reviveCaps(){super.reviveCaps();super.onLoad();rebuildCaps();}@Override protected void setupFluidCapability(){}
    @Override protected Component getDefaultName(){return Component.translatable("container.hbm_m.compressor");}@Override public Component getDisplayName(){return getDefaultName();}@Override public @Nullable AbstractContainerMenu createMenu(int id,Inventory inventory,Player player){sendUpdateToClient();return new MachineCompressorMenu(id,inventory,this);}
    @Override public AABB getRenderBoundingBox(){return new AABB(worldPosition.offset(-3,0,-3),worldPosition.offset(4,10,4));}
    @Override public void saveAdditional(CompoundTag tag){super.saveAdditional(tag);tag.putInt("compressor_version",isProcessingStateValid()?2:stateVersion);tanks[0].writeToNBT(tag,"input");tanks[1].writeToNBT(tag,"output");tag.putInt("progress",progress);tag.putInt("cycleDuration",cycleDuration);tag.putLong("cycleCost",cycleCost);tag.putInt("cycleSpeed",cycleSpeed);tag.putInt("cyclePower",cyclePower);tag.putInt("cycleOverdrive",cycleOverdrive);tag.putString("cycleFingerprint",cycleFingerprint);tag.putBoolean("active",active);tag.putBoolean("recoveryPaused",recoveryPaused);}
    @Override public void load(CompoundTag source){loading=true;try{
        var tag=source.copy();super.load(tag);capacity=ENERGY_CAPACITY;energy=Math.max(0,Math.min(capacity,energy));
        // Clamp physical capacity, not stored volume. An overfilled historical
        // tank is held without processing and can be drained, never truncated.
        for(String prefix:new String[]{"input","output"}){if(tag.contains(prefix+"_amount"))tag.putInt(prefix+"_max",TANK_CAPACITY);}
        tanks[0].readFromNBT(tag,"input");tanks[1].readFromNBT(tag,"output");
        stateVersion=tag.getInt("compressor_version");cycleDuration=tag.getInt("cycleDuration");cycleCost=tag.getLong("cycleCost");cycleFingerprint=tag.getString("cycleFingerprint");progress=tag.getInt("progress");cycleSpeed=tag.getInt("cycleSpeed");cyclePower=tag.getInt("cyclePower");cycleOverdrive=tag.getInt("cycleOverdrive");
        var recipe=getCurrentRecipe();boolean validTerms=recipe!=null&&cycleFingerprint.equals(fingerprint(recipe));
        if(validTerms&&stateVersion<2){
            // Best-effort migration of the first implementation's valid work:
            // accept only a duration/cost genuinely attainable in the source.
            validTerms=false;outer:for(int speed=0;speed<=3;speed++)for(int power=0;power<=3;power++)for(int overdrive=0;overdrive<=9;overdrive++)if(validUpgrades(speed,power,overdrive)&&cycleDuration==duration(recipe,speed,overdrive)&&cycleCost==cost(power,overdrive)){cycleSpeed=speed;cyclePower=power;cycleOverdrive=overdrive;validTerms=true;break outer;}
        }
        else if(validTerms)validTerms=validUpgrades(cycleSpeed,cyclePower,cycleOverdrive)&&cycleDuration==duration(recipe,cycleSpeed,cycleOverdrive)&&cycleCost==cost(cyclePower,cycleOverdrive);
        if(!isProcessingStateValid()||!validTerms||progress<0||progress>=cycleDuration){progress=0;cycleFingerprint="";cycleSpeed=getSpeedLevel();cyclePower=getPowerLevel();cycleOverdrive=getOverdriveLevel();cycleDuration=recipe==null?100:duration(recipe,cycleSpeed,cycleOverdrive);cycleCost=cost(cyclePower,cycleOverdrive);}
        active=isProcessingStateValid()&&tag.getBoolean("active");recoveryPaused=tag.getBoolean("recoveryPaused");refreshStructure();
    }finally{loading=false;}}
    public CompoundTag portableState(){var tag=saveWithoutMetadata();tag.remove("inventory");tag.putLong("energy",0);tag.putLong("lastEnergy",0);tag.putLong("energyDelta",0);tag.putInt("progress",0);tag.putString("cycleFingerprint","");tag.putBoolean("active",false);return tag;}
    @Override public void dropInventoryContents(){if(level==null)return;for(int slot=0;slot<SLOT_COUNT;slot++){var item=inventory.getStackInSlot(slot);if(!item.isEmpty()){inventory.setStackInSlot(slot,ItemStack.EMPTY);net.minecraft.world.Containers.dropItemStack(level,worldPosition.getX()+.5,worldPosition.getY()+.5,worldPosition.getZ()+.5,item.copy());}}}
}
