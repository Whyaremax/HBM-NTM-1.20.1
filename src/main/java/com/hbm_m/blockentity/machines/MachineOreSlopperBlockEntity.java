package com.hbm_m.blockentity.machines;

import com.hbm_m.api.energy.LongEnergyWrapper;
import com.hbm_m.api.fluids.IFluidStandardTransceiverMK2;
import com.hbm_m.api.fluids.VanillaFluidEquivalence;
import com.hbm_m.block.machines.MachineOreSlopperBlock;
import com.hbm_m.blockentity.BaseMachineBlockEntity;
import com.hbm_m.blockentity.ModBlockEntities;
import com.hbm_m.capability.ModCapabilities;
import com.hbm_m.config.ModClothConfig;
import com.hbm_m.interfaces.IEnergyProvider;
import com.hbm_m.interfaces.IEnergyReceiver;
import com.hbm_m.interfaces.IUpgradeInfoProvider;
import com.hbm_m.inventory.UpgradeManager;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.inventory.fluid.tank.FluidTank;
import com.hbm_m.inventory.menu.MachineOreSlopperMenu;
import com.hbm_m.item.industrial.ItemBedrockOreBase;
import com.hbm_m.item.industrial.ItemMachineUpgrade;
import com.hbm_m.item.industrial.ItemMachineUpgrade.UpgradeType;
import com.hbm_m.item.liquids.FluidIdentifierItem;
import com.hbm_m.multiblock.PartRole;
import com.hbm_m.worldgen.BedrockOreDensity;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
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

/** Original six-fraction washer; atomic completion, bounded credit flushing and resumable paid work. */
public final class MachineOreSlopperBlockEntity extends BaseMachineBlockEntity implements IFluidStandardTransceiverMK2,IUpgradeInfoProvider {
    public static final int SLOT_BATTERY=0,SLOT_FLUID_ID=1,SLOT_INPUT=2,OUTPUT_START=3,OUTPUT_END=8,SLOT_UPGRADE_1=9,SLOT_UPGRADE_2=10,SLOT_COUNT=11;
    public static final int CYCLE_TICKS=600,WATER_PER_CYCLE_MB=1000,TANK_CAPACITY_MB=16000,DATA_COUNT=13;
    public static final long CAPACITY=100000,ENERGY_PER_TICK=200;
    private static final ResourceKey<DamageType> BLADE_DAMAGE=ResourceKey.create(Registries.DAMAGE_TYPE,ResourceLocation.fromNamespaceAndPath("hbm_m","slopper_blades"));
    private static final Map<UpgradeType,Integer> UPGRADES=Map.of(UpgradeType.SPEED,3,UpgradeType.EFFECT,3);
    private final UpgradeManager upgrades=new UpgradeManager();
    private final double[] ores=new double[6];
    private final FluidTank[] tanks,inputs,outputs;
    private boolean active,recoveryPaused,loading,dirty,capsLive=true,formed;
    private int progressTicks,cycleSpeed,cycleEffect,generation,packetTicks;
    private ItemStack cycleInput=ItemStack.EMPTY;
    private ItemStack decodedInput=ItemStack.EMPTY;
    private Optional<double[]> decodedComposition=Optional.empty();
    private String fractionError="";
    private BlockState checkedState;
    private long checkedAt=Long.MIN_VALUE;
    private record Member(BlockPos position,PartRole role){}
    private List<Member> members=List.of();private List<BlockPos> chunks=List.of();
    public enum SlopperAnimation { LOWERING,LIFTING,MOVE_SHREDDER,DUMPING,MOVE_BUCKET }
    private SlopperAnimation animation=SlopperAnimation.LOWERING;
    private int delay;private float slider,previousSlider,bucket,previousBucket;
    public float fanRotation,prevFanRotation,bladesRotation,prevBladesRotation;
    private final Map<BlockPos,Ports> partPorts=new HashMap<>();private Ports rootPorts;
    private final ContainerData data=new ContainerData(){
        @Override public int get(int i){if(i<0||i>=DATA_COUNT)return 0;if(i<2)return (progressTicks>>>(16*i))&65535;if(i<4)return (getMaxProgress()>>>(16*(i-2)))&65535;if(i<12)return (int)((i<8?energy:capacity)>>>(16*((i-4)%4)))&65535;return active?1:0;}
        @Override public void set(int i,int value){}@Override public int getCount(){return DATA_COUNT;}
    };
    public MachineOreSlopperBlockEntity(BlockPos pos,BlockState state){
        super(ModBlockEntities.ORE_SLOPPER_BE.get(),pos,state,SLOT_COUNT,CAPACITY,Integer.MAX_VALUE);
        tanks=new FluidTank[]{tank(Fluids.WATER),tank(ModFluids.SLOP.getSource())};inputs=new FluidTank[]{tanks[0]};outputs=new FluidTank[]{tanks[1]};rebuildCaps();
    }
    private FluidTank tank(Fluid type){return new FluidTank(type,TANK_CAPACITY_MB){@Override public void onContentsChanged(){if(!loading){dirty=true;setChanged();}}};}
    public static void tick(Level level,BlockPos pos,BlockState state,MachineOreSlopperBlockEntity be){
        if(level.isClientSide){be.clientTick();return;}if(!be.isLoaded())return;be.ensureNetworkInitialized();boolean old=be.active;be.active=false;
        if(be.isFacilityReady()){
            be.upgrades.checkSlots(be.inventory,9,10,UPGRADES);be.chargeFromBatterySlot(SLOT_BATTERY);
            if(!be.cycleInput.isEmpty()&&!ItemStack.isSameItemSameTags(be.cycleInput,be.inventory.getStackInSlot(SLOT_INPUT))){be.progressTicks=0;be.cycleInput=ItemStack.EMPTY;be.dirty=true;}
            if(be.fractionError.isEmpty())be.dirty|=be.fitOutputs(null,true);
            var source=be.composition();
            if(source.isPresent()&&be.cycleInput.isEmpty()){be.cycleInput=be.inventory.getStackInSlot(SLOT_INPUT).copyWithCount(1);be.cycleSpeed=be.getSpeedLevel();be.cycleEffect=be.getEffectLevel();}
            if(!be.recoveryPaused&&source.isPresent()&&be.fractionError.isEmpty()&&be.validWater()&&be.validSlop()
                    &&be.tanks[0].getFill()>=WATER_PER_CYCLE_MB&&be.tanks[1].getCapacityMb()-be.tanks[1].getFill()>=WATER_PER_CYCLE_MB
                    &&be.energy>=be.getConsumption()&&be.fitOutputs(source.get(),false)){
                be.setEnergyStored(be.energy-be.getConsumption());be.progressTicks++;be.active=true;be.dirty=true;
                if(be.progressTicks>=be.getMaxProgress()){
                    be.fitOutputs(source.get(),true);be.inventory.extractItem(SLOT_INPUT,1,false);be.tanks[0].drainMb(WATER_PER_CYCLE_MB);
                    if(be.tanks[1].isEmpty()&&!VanillaFluidEquivalence.sameSubstance(be.tanks[1].getTankType(),ModFluids.SLOP.getSource()))be.tanks[1].conform(ModFluids.SLOP.getSource());
                    be.tanks[1].fillMb(ModFluids.SLOP.getSource(),WATER_PER_CYCLE_MB);be.progressTicks=0;be.cycleInput=ItemStack.EMPTY;
                }
            }
        }
        if(be.active&&ModClothConfig.get().enableSlopperBladeDamage){var damage=new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(BLADE_DAMAGE));for(var entity:level.getEntitiesOfClass(LivingEntity.class,be.getBladeBounds(),entity->entity.isAlive()))entity.hurt(damage,1000F);}
        be.dirty|=old!=be.active;if(be.dirty)be.setChanged();if(++be.packetTicks>=5){be.packetTicks=0;if(be.dirty)be.sendUpdateToClient();be.dirty=false;}
    }
    /** At most36 slot writes, irrespective of old accumulator size. New coproducts must all fit. */
    private boolean fitOutputs(@Nullable double[] gain,boolean execute){
        if(gain==null){boolean pending=false;for(double amount:ores)pending|=amount>=1;if(!pending)return false;}
        var copy=new ItemStack[6];for(int i=0;i<6;i++)copy[i]=inventory.getStackInSlot(OUTPUT_START+i).copy();
        double[] next=ores.clone();boolean changed=false;
        for(var type:BedrockOreDensity.Type.values()){
            int index=type.ordinal();if(gain!=null)next[index]+=gain[index]*(1+.1*cycleEffect);
            if(!Double.isFinite(next[index])||next[index]<0||next[index]>0x1.0p52)return false;
            var item=ItemBedrockOreBase.outputItem(type);int count=(int)Math.min(384,Math.floor(next[index]));int remaining=count;
            for(int pass=0;pass<2&&remaining>0;pass++)for(int slot=0;slot<6&&remaining>0;slot++){
                var stack=copy[slot];if(pass==0?(stack.isEmpty()||!stack.is(item)||stack.hasTag()):!stack.isEmpty())continue;
                int room=stack.isEmpty()?item.getMaxStackSize():stack.getMaxStackSize()-stack.getCount();int accepted=Math.min(remaining,room);if(accepted<=0)continue;
                if(stack.isEmpty())copy[slot]=new ItemStack(item,accepted);else stack.grow(accepted);remaining-=accepted;changed=true;
            }
            next[index]-=count-remaining;if(gain!=null&&next[index]>=1)return false;
        }
        if(execute){System.arraycopy(next,0,ores,0,6);for(int slot=0;slot<6;slot++)if(!ItemStack.matches(copy[slot],inventory.getStackInSlot(OUTPUT_START+slot)))inventory.setStackInSlot(OUTPUT_START+slot,copy[slot]);}
        return gain!=null||changed;
    }
    private boolean validWater(){return tanks[0].getPressure()==0&&(tanks[0].isEmpty()||VanillaFluidEquivalence.sameSubstance(tanks[0].getStoredFluid(),Fluids.WATER));}
    private Optional<double[]> composition(){var current=inventory.getStackInSlot(SLOT_INPUT);if(!ItemStack.isSameItemSameTags(current,decodedInput)){decodedInput=current.copyWithCount(1);decodedComposition=ItemBedrockOreBase.decode(current);}return decodedComposition;}
    private boolean validSlop(){return tanks[1].getPressure()==0&&(tanks[1].isEmpty()||VanillaFluidEquivalence.sameSubstance(tanks[1].getStoredFluid(),ModFluids.SLOP.getSource()));}
    public boolean isFacilityReady(){
        if(!isLoaded()||!(getBlockState().getBlock() instanceof MachineOreSlopperBlock block))return false;
        var state=getBlockState();if(checkedState!=state){checkedState=state;var helper=block.getStructureHelper();var facing=state.getValue(MachineOreSlopperBlock.FACING);
            members=helper.getStructureMap().keySet().stream().filter(local->!local.equals(helper.getControllerOffset())).map(local->new Member(helper.getRotatedPos(worldPosition,local,facing),helper.resolvePartRole(local,block))).toList();
            chunks=members.stream().map(member->new ChunkPos(member.position())).distinct().map(chunk->new BlockPos(chunk.x<<4,worldPosition.getY(),chunk.z<<4)).toList();checkedAt=Long.MIN_VALUE;
        }
        for(var chunk:chunks)if(!level.hasChunkAt(chunk)){formed=false;checkedAt=Long.MIN_VALUE;return false;}
        long now=level.getGameTime();if(checkedAt==Long.MIN_VALUE||now<checkedAt||now-checkedAt>=20){checkedAt=now;formed=true;for(var member:members)if(!(level.getBlockEntity(member.position()) instanceof UniversalMachinePartBlockEntity part)||!worldPosition.equals(part.getControllerPos())||part.getPartRole()!=member.role()){formed=false;break;}}
        return formed;
    }
    public void refreshStructure(){checkedState=null;checkedAt=Long.MIN_VALUE;formed=false;}
    public AABB getBladeBounds(){var facing=getBlockState().getValue(MachineOreSlopperBlock.FACING);return new AABB(worldPosition.getX()-.5,worldPosition.getY()+1,worldPosition.getZ()-.5,worldPosition.getX()+1.5,worldPosition.getY()+3,worldPosition.getZ()+1.5).move(facing.getStepX(),0,facing.getStepZ());}
    @Override public boolean isLoaded(){return capsLive&&!isRemoved()&&level!=null&&level.hasChunkAt(worldPosition)&&level.getBlockEntity(worldPosition)==this;}
    @Override public boolean canConnectEnergy(Direction side){return side==null;}
    @Override public void setEnergyStored(long amount){long before=energy;super.setEnergyStored(amount);if(!loading&&energy!=before)dirty=true;}
    @Override public boolean canConnect(Fluid fluid,Direction side){return side==null&&(VanillaFluidEquivalence.sameSubstance(fluid,Fluids.WATER)||VanillaFluidEquivalence.sameSubstance(fluid,ModFluids.SLOP.getSource()));}
    @Override public FluidTank[] getAllTanks(){return tanks;}public FluidTank[] getTanks(){return tanks;}public FluidTank[] getInputTanks(){return inputs;}public FluidTank[] getOutputTanks(){return outputs;}
    @Override public FluidTank[] getReceivingTanks(){return recoveryPaused?new FluidTank[0]:inputs;}@Override public FluidTank[] getSendingTanks(){return recoveryPaused?tanks:outputs;}
    @Override public long getDemand(Fluid fluid,int pressure){return isFacilityReady()&&!recoveryPaused&&pressure==0&&validWater()&&VanillaFluidEquivalence.sameSubstance(fluid,Fluids.WATER)?Math.max(0,tanks[0].getCapacityMb()-tanks[0].getFill()):0;}
    @Override public long transferFluid(Fluid fluid,int pressure,long amount){if(amount<=0)return amount;int n=(int)Math.min(Math.min(amount,Integer.MAX_VALUE),getDemand(fluid,pressure));if(n<=0)return amount;if(tanks[0].isEmpty()&&!VanillaFluidEquivalence.sameSubstance(tanks[0].getTankType(),fluid))tanks[0].conform(fluid);return amount-tanks[0].fillMb(fluid,n);}
    @Override public long getFluidAvailable(Fluid fluid,int pressure){if(!isFacilityReady())return 0;long amount=0;for(var tank:getSendingTanks())if(tank.getPressure()==pressure&&!tank.isEmpty()&&VanillaFluidEquivalence.sameSubstance(fluid,tank.getStoredFluid()))amount+=tank.getFill();return amount;}
    @Override public void useUpFluid(Fluid fluid,int pressure,long amount){if(amount<=0||!isFacilityReady())return;for(var tank:getSendingTanks())if(amount>0&&tank.getPressure()==pressure&&!tank.isEmpty()&&VanillaFluidEquivalence.sameSubstance(fluid,tank.getStoredFluid()))amount-=tank.drainMb((int)Math.min(Integer.MAX_VALUE,amount));}
    @Override protected boolean isItemValidForSlot(int slot,ItemStack stack){if(slot==SLOT_INPUT)return ItemBedrockOreBase.decode(stack).isPresent();if(slot==SLOT_BATTERY)return isEnergyProviderItem(stack);if(slot==SLOT_FLUID_ID){var fluid=FluidIdentifierItem.resolvePrimaryForTank(stack);return stack.getItem() instanceof FluidIdentifierItem&&fluid!=null&&VanillaFluidEquivalence.sameSubstance(fluid,Fluids.WATER);}return (slot==9||slot==10)&&stack.getItem() instanceof ItemMachineUpgrade upgrade&&UPGRADES.containsKey(upgrade.getUpgradeType());}
    @Override public Map<UpgradeType,Integer> getValidUpgrades(){return UPGRADES;}
    public boolean setRecoveryPaused(boolean pause){if(level==null||level.isClientSide)return false;recoveryPaused=pause;active=false;dirty=true;setChanged();sendUpdateToClient();return true;}
    public boolean isRecoveryPaused(){return recoveryPaused;}public boolean isActive(){return active;}public boolean isFractionStateValid(){return fractionError.isEmpty();}public String getFractionError(){return fractionError;}
    public double getFraction(BedrockOreDensity.Type type){return ores[type.ordinal()];}public int getSpeedLevel(){return upgrades.getLevel(UpgradeType.SPEED);}public int getEffectLevel(){return upgrades.getLevel(UpgradeType.EFFECT);}
    public long getConsumption(){return ENERGY_PER_TICK+100L*(cycleInput.isEmpty()?getSpeedLevel():cycleSpeed)+200L*(cycleInput.isEmpty()?getEffectLevel():cycleEffect);}
    public FluidTank getTank(){return tanks[0];}public int getProgress(){return progressTicks;}public int getMaxProgress(){return CYCLE_TICKS-150*(cycleInput.isEmpty()?getSpeedLevel():cycleSpeed);}public int getProgressScaled(int scale){return (int)((long)progressTicks*scale/Math.max(1,getMaxProgress()));}
    public ContainerData getData(){return data;}public ContainerData getContainerData(){return data;}
    public SlopperAnimation getAnimation(){return animation;}public boolean isLifting(){return animation==SlopperAnimation.LIFTING;}public float getSlider(float partial){return previousSlider+(slider-previousSlider)*partial;}public float getBucket(float partial){return previousBucket+(bucket-previousBucket)*partial;}public float getFan(float partial){return prevFanRotation+(fanRotation-prevFanRotation)*partial;}public float getBlades(float partial){return prevBladesRotation+(bladesRotation-prevBladesRotation)*partial;}
    private void clientTick(){previousSlider=slider;previousBucket=bucket;prevFanRotation=fanRotation;prevBladesRotation=bladesRotation;if(!active)return;bladesRotation+=15;fanRotation+=35;if(bladesRotation>=360){bladesRotation-=360;prevBladesRotation-=360;}if(fanRotation>=360){fanRotation-=360;prevFanRotation-=360;}if(delay>0){delay--;return;}switch(animation){
        case LOWERING->{bucket=Math.min(1,bucket+1F/40);if(bucket>=1){animation=SlopperAnimation.LIFTING;delay=20;}}
        case LIFTING->{bucket=Math.max(0,bucket-1F/40);if(bucket<=0){animation=SlopperAnimation.MOVE_SHREDDER;delay=10;}}
        case MOVE_SHREDDER->{slider=Math.min(1,slider+1F/50);if(slider>=1){animation=SlopperAnimation.DUMPING;delay=60;}}
        case DUMPING->animation=SlopperAnimation.MOVE_BUCKET;
        case MOVE_BUCKET->{slider=Math.max(0,slider-1F/50);if(slider<=0){animation=SlopperAnimation.LOWERING;delay=10;}}
    }}
    private final class Ports {
        final int born=generation,partGeneration;final @Nullable UniversalMachinePartBlockEntity part;
        final LazyOptional<IFluidHandler> fluid=LazyOptional.of(()->new FluidPort(this));final LazyOptional<IItemHandler> item=LazyOptional.of(()->new ItemPort(this));
        final EnergyPort power=new EnergyPort(this);final LazyOptional<EnergyPort> nativePower=LazyOptional.of(()->power);final LazyOptional<IEnergyStorage> fe=LazyOptional.of(()->new LongEnergyWrapper(power,null));
        Ports(@Nullable UniversalMachinePartBlockEntity part){this.part=part;partGeneration=part==null?0:part.getCapabilityGeneration();}
        boolean live(){return born==generation&&isFacilityReady()&&(part==null||!part.isRemoved()&&partGeneration==part.getCapabilityGeneration()&&level.hasChunkAt(part.getBlockPos())&&level.getBlockEntity(part.getBlockPos())==part&&worldPosition.equals(part.getControllerPos())&&part.getPartRole()==PartRole.UNIVERSAL_CONNECTOR);}
        void invalidate(){fluid.invalidate();item.invalidate();nativePower.invalidate();fe.invalidate();}
    }
    private final class ItemPort implements IItemHandler {
        final Ports ports;ItemPort(Ports ports){this.ports=ports;}@Override public int getSlots(){return 7;}@Override public int getSlotLimit(int i){return i>=0&&i<7?64:0;}
        @Override public ItemStack getStackInSlot(int i){return ports.live()&&i>=0&&i<7?inventory.getStackInSlot(i+2).copy():ItemStack.EMPTY;}
        @Override public boolean isItemValid(int i,ItemStack stack){return ports.live()&&i==0&&isItemValidForSlot(SLOT_INPUT,stack);}
        @Override public ItemStack insertItem(int i,ItemStack stack,boolean simulate){return isItemValid(i,stack)?inventory.insertItem(SLOT_INPUT,stack,simulate):stack;}
        @Override public ItemStack extractItem(int i,int amount,boolean simulate){return ports.live()&&i>=0&&i<7&&(i>0||recoveryPaused)?inventory.extractItem(i+2,amount,simulate):ItemStack.EMPTY;}
    }
    private final class EnergyPort implements IEnergyReceiver,IEnergyProvider {
        final Ports ports;EnergyPort(Ports ports){this.ports=ports;}@Override public boolean canConnectEnergy(Direction side){return ports.live();}@Override public long getEnergyStored(){return ports.live()?energy:0;}@Override public long getMaxEnergyStored(){return ports.live()?capacity:0;}@Override public void setEnergyStored(long amount){if(ports.live())MachineOreSlopperBlockEntity.this.setEnergyStored(amount);}@Override public long getReceiveSpeed(){return ports.live()?maxReceive:0;}@Override public Priority getPriority(){return Priority.NORMAL;}@Override public long receiveEnergy(long amount,boolean simulate){return ports.live()&&amount>0?MachineOreSlopperBlockEntity.this.receiveEnergy(amount,simulate):0;}@Override public boolean canReceive(){return ports.live();}@Override public long getProvideSpeed(){return 0;}@Override public long extractEnergy(long amount,boolean simulate){return 0;}@Override public boolean canExtract(){return false;}
    }
    private final class FluidPort implements IFluidHandler {
        final Ports ports;FluidPort(Ports ports){this.ports=ports;}@Override public int getTanks(){return 2;}@Override public FluidStack getFluidInTank(int i){return !ports.live()||i<0||i>=2||tanks[i].isEmpty()?FluidStack.EMPTY:new FluidStack(tanks[i].getStoredFluid(),tanks[i].getFill());}@Override public int getTankCapacity(int i){return i>=0&&i<2?tanks[i].getCapacityMb():0;}
        @Override public boolean isFluidValid(int i,FluidStack stack){return ports.live()&&i==0&&!stack.isEmpty()&&getDemand(stack.getFluid(),0)>0;}@Override public int fill(FluidStack stack,FluidAction action){if(!ports.live()||stack.isEmpty())return 0;int n=(int)Math.min(stack.getAmount(),getDemand(stack.getFluid(),0));return action.execute()?n-(int)transferFluid(stack.getFluid(),0,n):n;}
        @Override public FluidStack drain(FluidStack stack,FluidAction action){return stack.isEmpty()?FluidStack.EMPTY:drainMatching(stack.getFluid(),stack.getAmount(),action);}@Override public FluidStack drain(int amount,FluidAction action){return drainMatching(null,amount,action);}
        private FluidStack drainMatching(@Nullable Fluid chosen,int amount,FluidAction action){if(!ports.live()||amount<=0)return FluidStack.EMPTY;int total=0;for(var tank:getSendingTanks()){if(tank.isEmpty()||tank.getPressure()!=0||chosen!=null&&!VanillaFluidEquivalence.sameSubstance(chosen,tank.getStoredFluid()))continue;if(chosen==null)chosen=tank.getStoredFluid();int n=Math.min(amount-total,tank.getFill());total+=action.execute()?tank.drainMb(n):n;if(total==amount)break;}return total==0?FluidStack.EMPTY:new FluidStack(VanillaFluidEquivalence.forVanillaContainerFill(chosen),total);}
    }
    private void rebuildCaps(){capsLive=true;generation++;rootPorts=new Ports(null);partPorts.clear();}
    public <T> LazyOptional<T> getCapabilityForPart(UniversalMachinePartBlockEntity part,Capability<T> cap,@Nullable Direction side){
        if(part.getPartRole()!=PartRole.UNIVERSAL_CONNECTOR||!worldPosition.equals(part.getControllerPos()))return LazyOptional.empty();
        boolean fluid=cap==ForgeCapabilities.FLUID_HANDLER,energyCap=cap==ForgeCapabilities.ENERGY||cap==ModCapabilities.HBM_ENERGY_CONNECTOR||cap==ModCapabilities.HBM_ENERGY_RECEIVER||cap==ModCapabilities.HBM_ENERGY_PROVIDER;
        var allowed=fluid?part.getAllowedFluidSides():part.getAllowedEnergySides();if(side!=null&&((fluid||energyCap)&&!allowed.contains(side)||!fluid&&!energyCap&&!part.getAllowedFluidSides().contains(side)))return LazyOptional.empty();
        var ports=partPorts.get(part.getBlockPos());if(ports==null||ports.part!=part||ports.partGeneration!=part.getCapabilityGeneration()){if(ports!=null)ports.invalidate();ports=new Ports(part);partPorts.put(part.getBlockPos(),ports);}return capability(ports,cap);
    }
    private <T> LazyOptional<T> capability(Ports ports,Capability<T> cap){if(cap==ForgeCapabilities.FLUID_HANDLER)return ports.fluid.cast();if(cap==ForgeCapabilities.ITEM_HANDLER)return ports.item.cast();if(cap==ForgeCapabilities.ENERGY)return ports.fe.cast();if(cap==ModCapabilities.HBM_ENERGY_CONNECTOR||cap==ModCapabilities.HBM_ENERGY_RECEIVER||cap==ModCapabilities.HBM_ENERGY_PROVIDER)return ports.nativePower.cast();return LazyOptional.empty();}
    @Override public <T> LazyOptional<T> getMachineCapability(Capability<T> cap,@Nullable Direction side){if(cap==ForgeCapabilities.FLUID_HANDLER||cap==ForgeCapabilities.ITEM_HANDLER||cap==ForgeCapabilities.ENERGY||cap==ModCapabilities.HBM_ENERGY_CONNECTOR||cap==ModCapabilities.HBM_ENERGY_RECEIVER||cap==ModCapabilities.HBM_ENERGY_PROVIDER)return side==null?capability(rootPorts,cap):LazyOptional.empty();return super.getMachineCapability(cap,side);}
    @Override public void invalidateCaps(){capsLive=false;generation++;if(rootPorts!=null)rootPorts.invalidate();for(var ports:partPorts.values())ports.invalidate();partPorts.clear();super.invalidateCaps();}
    @Override public void reviveCaps(){super.reviveCaps();super.onLoad();rebuildCaps();}@Override protected void setupFluidCapability(){}
    @Override protected Component getDefaultName(){return Component.translatable("container.hbm_m.ore_slopper");}@Override public Component getDisplayName(){return getDefaultName();}
    @Override public @Nullable AbstractContainerMenu createMenu(int id,Inventory inv,Player player){sendUpdateToClient();return new MachineOreSlopperMenu(id,inv,this);}
    @Override public AABB getRenderBoundingBox(){return new AABB(worldPosition.offset(-4,0,-4),worldPosition.offset(5,7,5));}
    @Override public void saveAdditional(CompoundTag tag){super.saveAdditional(tag);tag.putInt("slopper_version",1);tag.putInt("progress",progressTicks);tag.putBoolean("active",active);tag.putBoolean("recoveryPaused",recoveryPaused);tag.putInt("cycleSpeed",cycleSpeed);tag.putInt("cycleEffect",cycleEffect);tag.put("cycleInput",cycleInput.save(new CompoundTag()).copy());for(var type:BedrockOreDensity.Type.values())tag.putDouble("ores_"+type.name().toLowerCase(Locale.ROOT),ores[type.ordinal()]);tanks[0].writeToNBT(tag,"tank");tanks[1].writeToNBT(tag,"slop");}
    @Override public void load(CompoundTag source){loading=true;try{
        var tag=source.copy();boolean legacy=!tag.contains("slopper_version");if(legacy){var old=tag.getCompound("inventory");var converted=old.copy();var list=old.getList("Items",Tag.TAG_COMPOUND).copy();for(int i=0;i<list.size();i++){var item=list.getCompound(i);int slot=item.getInt("Slot");item.putInt("Slot",slot==0?2:slot==7?0:slot>=1&&slot<=6?slot+2:slot);}converted.put("Items",list);converted.putInt("Size",SLOT_COUNT);tag.put("inventory",converted);}
        super.load(tag);capacity=Math.max(CAPACITY,capacity);energy=Math.max(0,Math.min(capacity,energy));fractionError="";
        for(var type:BedrockOreDensity.Type.values()){double value=tag.getDouble("ores_"+type.name().toLowerCase(Locale.ROOT));ores[type.ordinal()]=value;if(!Double.isFinite(value)||value<0||value>0x1.0p52)fractionError="Invalid retained ore fractions; processing quarantined";}
        // FluidTank's legacy prefix API writes flat tank_amount/tank_type
        // fields, not a compound named tank. Its reader safely handles an
        // absent prefix; checking the nonexistent compound lost both fluids
        // when loading a fresh block entity (in-place load hid that mistake).
        tanks[0].readFromNBT(tag,"tank");tanks[1].readFromNBT(tag,"slop");
        for(var tank:tanks)if(tank.getCapacityMb()<TANK_CAPACITY_MB)tank.changeTankSize(TANK_CAPACITY_MB);
        cycleSpeed=Math.max(0,Math.min(3,tag.getInt("cycleSpeed")));cycleEffect=Math.max(0,Math.min(3,tag.getInt("cycleEffect")));cycleInput=ItemStack.of(tag.getCompound("cycleInput"));
        progressTicks=Math.max(0,Math.min(getMaxProgress()-1,tag.getInt("progress")));if(legacy||cycleInput.isEmpty()||ItemBedrockOreBase.decode(cycleInput).isEmpty())progressTicks=0;
        recoveryPaused=tag.getBoolean("recoveryPaused");active=tag.getBoolean("active");decodedInput=ItemStack.EMPTY;decodedComposition=Optional.empty();refreshStructure();
    }finally{loading=false;}}
    /** Only paid buffers travel; inventory drops once, and FE/unfinished work are not duplicated. */
    public CompoundTag portableState(){var tag=saveWithoutMetadata();tag.remove("inventory");tag.putLong("energy",0);tag.putLong("lastEnergy",0);tag.putLong("energyDelta",0);tag.putInt("progress",0);tag.remove("cycleInput");tag.putBoolean("active",false);return tag;}
    @Override public void dropInventoryContents(){if(level==null)return;for(int i=0;i<inventory.getSlots();i++){var stack=inventory.getStackInSlot(i);if(!stack.isEmpty()){inventory.setStackInSlot(i,ItemStack.EMPTY);net.minecraft.world.Containers.dropItemStack(level,worldPosition.getX()+.5,worldPosition.getY()+.5,worldPosition.getZ()+.5,stack.copy());}}}
}
