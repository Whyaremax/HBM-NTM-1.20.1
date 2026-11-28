package com.hbm_m.blockentity.machines;

import com.hbm_m.api.energy.ItemEnergyAccess;
import com.hbm_m.api.energy.LongEnergyWrapper;
import com.hbm_m.capability.ModCapabilities;
import com.hbm_m.interfaces.IEnergyProvider;
import com.hbm_m.interfaces.IEnergyReceiver;
import com.hbm_m.interfaces.IEnergyConnector;
import com.hbm_m.api.fluids.IFluidStandardTransceiverMK2;
import com.hbm_m.api.fluids.IFluidStandardReceiverMK2;
import com.hbm_m.api.fluids.VanillaFluidEquivalence;
import com.hbm_m.blockentity.BaseMachineBlockEntity;
import com.hbm_m.blockentity.ModBlockEntities;
import com.hbm_m.inventory.UpgradeManager;
import com.hbm_m.inventory.fluid.tank.FluidTank;
import com.hbm_m.inventory.menu.MachinePurexMenu;
import com.hbm_m.item.fekal_electric.ItemCreativeBattery;
import com.hbm_m.item.industrial.ItemBlueprintFolder;
import com.hbm_m.item.industrial.ItemMachineUpgrade;
import com.hbm_m.item.industrial.ItemMachineUpgrade.UpgradeType;
import com.hbm_m.module.machine.MachineModulePurex;
import com.hbm_m.recipe.PurexRecipe;
import com.hbm_m.recipe.index.ModRecipeIndex;
import com.hbm_m.sound.ClientSoundBootstrap;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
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
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.energy.IEnergyStorage;
import org.jetbrains.annotations.Nullable;

/** Legacy three-feed PUREX, with six atomic coproducts and no hidden material deletion. */
public final class MachinePurexBlockEntity extends BaseMachineBlockEntity implements IFluidStandardTransceiverMK2, com.hbm_m.interfaces.IUpgradeInfoProvider {
    public static final int SLOT_BATTERY=0,SLOT_FOLDER=1,SLOT_UPGRADE_1=2,SLOT_UPGRADE_2=3,INPUT_START=4,OUTPUT_START=7,SLOT_COUNT=13;
    public static final int TANK_CAPACITY=24_000,DATA_COUNT=13;
    private static final long BASE_CAPACITY=1_000_000;
    private static final Map<UpgradeType,Integer> UPGRADES=Map.of(UpgradeType.SPEED,3,UpgradeType.POWER,3,UpgradeType.OVERDRIVE,3);
    private final FluidTank[] inputTanks=new FluidTank[3],outputTanks=new FluidTank[1];
    private final FluidTank[] allTanks=new FluidTank[4];
    private final MachineModulePurex module;
    private final UpgradeManager upgrades=new UpgradeManager();
    private LazyOptional<IFluidHandler> fluidCap=LazyOptional.empty();
    private LazyOptional<IItemHandler> automationCap=LazyOptional.empty();
    private LazyOptional<EnergyPort> nativeEnergyCap=LazyOptional.empty();
    private LazyOptional<IEnergyStorage> forgeEnergyCap=LazyOptional.empty();
    private boolean recoveryPaused,loading,dirty,frame,capsLive=true;
    private int capGeneration,packetTicks;
    private float anim,prevAnim;
    private PurexRecipe lastConfiguredRecipe;
    private final ContainerData data=new ContainerData() {
        @Override public int get(int index) {
            if(index<0||index>=DATA_COUNT)return 0;
            if(index<2)return (getProgress()>>>(16*index))&65535;
            if(index<4)return (getMaxProgress()>>>(16*(index-2)))&65535;
            if(index<12) return (int)((index<8?getEnergyStored():getMaxEnergyStored())>>>(16*((index-4)%4)))&65535;
            return isActive()?1:0;
        }
        @Override public void set(int index,int value) {}
        @Override public int getCount(){return DATA_COUNT;}
    };
    public MachinePurexBlockEntity(BlockPos pos,BlockState state) {
        super(ModBlockEntities.PUREX_BE.get(),pos,state,SLOT_COUNT,BASE_CAPACITY,Integer.MAX_VALUE);
        for(int i=0;i<3;i++){inputTanks[i]=tank();allTanks[i]=inputTanks[i];} outputTanks[0]=tank();allTanks[3]=outputTanks[0];
        module=new MachineModulePurex(this); rebuildCaps();
    }
    private FluidTank tank(){return new FluidTank(TANK_CAPACITY){@Override public void onContentsChanged(){if(!loading){dirty=true;setChanged();}}};}
    public static void tick(Level level,BlockPos pos,BlockState state,MachinePurexBlockEntity be) {
        be.prevAnim=be.anim; be.module.setLevel(level);
        if(level.isClientSide){if(be.isActive())be.anim++;if(++be.packetTicks%20==0&&level.hasChunkAt(pos.above(5)))be.frame=!level.getBlockState(pos.above(5)).isAir();ClientSoundBootstrap.updateSound(be,be.isActive(),be::newLoopSound);return;}
        be.ensureNetworkInitialized();
        if(!be.recoveryPaused&&be.getSelectedRecipeId()==null)be.autoSelect();
        var recipe=be.selectedRecipe();
        // Changing a folder cannot continue paid pooled work under an unauthorized recipe.
        if(recipe!=null&&!be.allowed(recipe)){be.module.setSelectedRecipeId(null);recipe=null;be.dirty=true;}
        if(recipe!=null&&be.canRetype(recipe))be.configureTanks(recipe);
        be.upgrades.checkSlots(be.inventory,2,3,UPGRADES);
        int speed=be.upgrades.getLevel(UpgradeType.SPEED),power=be.upgrades.getLevel(UpgradeType.POWER),overdrive=be.upgrades.getLevel(UpgradeType.OVERDRIVE);
        long desired=Math.max(BASE_CAPACITY,Math.max(be.energy,recipe==null?0:recipe.getPowerConsumption()*100L));
        if(be.capacity!=desired)be.setEnergyCapacity(desired);
        if(be.inventory.getStackInSlot(0).getItem() instanceof ItemCreativeBattery)be.setEnergyStored(be.capacity);else be.chargeFromBatterySlot(0);
        int progress=be.getProgress();boolean active=be.isActive();
        be.module.update(1+speed/3.0+overdrive,1-.25*power+speed+(10.0/3)*overdrive,!be.recoveryPaused,be.inventory.getStackInSlot(1));
        be.dirty|=be.module.needsSync||progress!=be.getProgress()||active!=be.isActive();
        if(be.dirty)be.setChanged();
        if(++be.packetTicks>=10){be.packetTicks=0;if(be.dirty)be.sendUpdateToClient();be.dirty=false;}
    }
    private void autoSelect(){
        for(var recipe:getAvailableRecipes()){
            if(recipe.getItemInputs().isEmpty())continue;
            boolean matches=true;
            for(int i=0;i<recipe.getItemInputs().size();i++)matches&=recipe.getItemInputs().get(i).ingredient().test(inventory.getStackInSlot(INPUT_START+i));
            if(matches&&canRetype(recipe)){module.setSelectedRecipeId(recipe.getId());configureTanks(recipe);dirty=true;return;}
        }
    }
    private boolean allowed(PurexRecipe recipe){return !recipe.requiresBlueprint()||Objects.equals(recipe.getBlueprintPool(),ItemBlueprintFolder.getBlueprintPool(inventory.getStackInSlot(SLOT_FOLDER)));}
    public @Nullable PurexRecipe selectedRecipe(){
        if(level==null||getSelectedRecipeId()==null)return null;
        var recipe=level.getRecipeManager().byKey(getSelectedRecipeId()).orElse(null);
        return recipe instanceof PurexRecipe purex?purex:null;
    }
    public boolean setSelectedRecipeId(@Nullable ResourceLocation id){
        if(level==null||level.isClientSide)return false;
        PurexRecipe recipe=null;
        if(id!=null){var found=level.getRecipeManager().byKey(id).orElse(null);if(!(found instanceof PurexRecipe p)||!allowed(p)||!canRetype(p))return false;recipe=p;}
        if(Objects.equals(id,getSelectedRecipeId())&&recoveryPaused==(id==null))return true;
        module.setLevel(level);module.setSelectedRecipeId(id);recoveryPaused=id==null;
        if(recipe!=null)configureTanks(recipe);dirty=true;setChanged();sendUpdateToClient();return true;
    }
    public boolean canRetype(PurexRecipe recipe){
        for(int i=0;i<3;i++){Fluid expected=i<recipe.getFluidInputs().size()?BuiltInRegistries.FLUID.get(recipe.getFluidInputs().get(i).fluidId()):Fluids.EMPTY;
            if(!inputTanks[i].isEmpty()&&!VanillaFluidEquivalence.sameSubstance(inputTanks[i].getStoredFluid(),expected))return false;}
        Fluid expected=recipe.getFluidOutputs().isEmpty()?Fluids.EMPTY:recipe.getFluidOutputs().get(0).getFluid();
        return outputTanks[0].isEmpty()||VanillaFluidEquivalence.sameSubstance(outputTanks[0].getStoredFluid(),expected);
    }
    private void configureTanks(PurexRecipe recipe){
        if(!canRetype(recipe))return;
        if(recipe==lastConfiguredRecipe)return;
        for(int i=0;i<3;i++)if(i<recipe.getFluidInputs().size())inputTanks[i].conform(BuiltInRegistries.FLUID.get(recipe.getFluidInputs().get(i).fluidId()));else if(inputTanks[i].isEmpty())inputTanks[i].resetTank();
        if(recipe.getFluidOutputs().isEmpty()){if(outputTanks[0].isEmpty())outputTanks[0].resetTank();}else outputTanks[0].conform(recipe.getFluidOutputs().get(0).getFluid());
        lastConfiguredRecipe=recipe;
    }
    public List<PurexRecipe> getAvailableRecipes(){return level==null?List.of():ModRecipeIndex.of(level.getRecipeManager()).getAll(PurexRecipe.Type.INSTANCE).stream().filter(this::allowed).toList();}
    public @Nullable ResourceLocation getSelectedRecipeId(){return module.getSelectedRecipeId();}
    public @Nullable PurexRecipe getCurrentRecipe(){return module.getCurrentRecipe()!=null?module.getCurrentRecipe():selectedRecipe();}
    public MachineModulePurex getModule(){return module;}
    public FluidTank[] getInputTanks(){return inputTanks;}
    public FluidTank[] getOutputTanks(){return outputTanks;}
    public ContainerData getContainerData(){return data;}
    public ContainerData getMenuData(){return data;}
    public int getProgress(){return module.getProgressInt();}
    public int getMaxProgress(){return module.getMaxProgress();}
    public boolean isActive(){return module.getDidProcess();}
    public boolean isRecoveryPaused(){return recoveryPaused;}
    public float getAnim(float partial){return prevAnim+(anim-prevAnim)*partial;}
    public boolean isFrameVisible(){return frame;}
    @Override public Map<UpgradeType,Integer> getValidUpgrades(){return UPGRADES;}
    @Override protected Component getDefaultName(){return Component.translatable("container.hbm_m.purex");}
    @Override public Component getDisplayName(){return getDefaultName();}
    @Override public AbstractContainerMenu createMenu(int id,Inventory inv,Player player){sendUpdateToClient();return new MachinePurexMenu(id,inv,this);}
    private Object newLoopSound(){try{return Class.forName("com.hbm_m.sound.PurexSoundInstance").getConstructor(BlockPos.class).newInstance(worldPosition);}catch(ReflectiveOperationException error){throw new IllegalStateException(error);}}
    @Override protected boolean isItemValidForSlot(int slot,ItemStack stack){
        if(slot==SLOT_BATTERY)return stack.getItem() instanceof ItemCreativeBattery||ItemEnergyAccess.getHbmProvider(stack).isPresent()||ItemEnergyAccess.canForgeExtract(stack);
        if(slot==SLOT_FOLDER)return stack.getItem() instanceof ItemBlueprintFolder;
        if(slot==2||slot==3)return stack.getItem() instanceof ItemMachineUpgrade upgrade&&UPGRADES.containsKey(upgrade.getUpgradeType());
        if(slot<INPUT_START||slot>=OUTPUT_START)return false;
        var selected=selectedRecipe();int index=slot-INPUT_START;
        if(selected!=null)return index<selected.getItemInputs().size()&&selected.getItemInputs().get(index).ingredient().test(stack);
        for(var recipe:getAvailableRecipes())if(index<recipe.getItemInputs().size()&&recipe.getItemInputs().get(index).ingredient().test(stack))return true;
        return false;
    }
    @Override public boolean isLoaded(){return capsLive&&!isRemoved()&&level!=null&&level.hasChunkAt(worldPosition);}
    @Override public FluidTank[] getAllTanks(){return allTanks;}
    @Override public FluidTank[] getReceivingTanks(){var recipe=selectedRecipe();return recipe==null||recoveryPaused?new FluidTank[0]:Arrays.copyOf(inputTanks,recipe.getFluidInputs().size());}
    @Override public FluidTank[] getSendingTanks(){return recoveryPaused?getAllTanks():outputTanks;}
    private boolean accepts(int index,Fluid fluid,int pressure){
        var recipe=selectedRecipe();return isLoaded()&&!recoveryPaused&&recipe!=null&&allowed(recipe)&&index>=0&&index<recipe.getFluidInputs().size()
                &&VanillaFluidEquivalence.sameSubstance(fluid,BuiltInRegistries.FLUID.get(recipe.getFluidInputs().get(index).fluidId()))
                &&IFluidStandardReceiverMK2.receiverTankMatches(inputTanks[index],fluid,pressure);
    }
    @Override public long getDemand(Fluid fluid,int pressure){long space=0;for(int i=0;i<3;i++)if(accepts(i,fluid,pressure))space+=inputTanks[i].getCapacityMb()-inputTanks[i].getFluidAmountMb();return space;}
    @Override public long transferFluid(Fluid fluid,int pressure,long amount){long remain=amount;if(amount<=0)return amount;for(int i=0;i<3&&remain>0;i++)if(accepts(i,fluid,pressure))remain-=IFluidStandardReceiverMK2.receiverFillReceivingTankMb(inputTanks[i],fluid,remain);return remain;}
    @Override public long getFluidAvailable(Fluid fluid,int pressure){return isLoaded()?IFluidStandardTransceiverMK2.super.getFluidAvailable(fluid,pressure):0;}
    @Override public void useUpFluid(Fluid fluid,int pressure,long amount){if(isLoaded())IFluidStandardTransceiverMK2.super.useUpFluid(fluid,pressure,amount);}
    private final class FluidsPort implements IFluidHandler {
        private final int generation=capGeneration;
        private boolean live(){return generation==capGeneration&&isLoaded();}
        @Override public int getTanks(){return 4;}
        @Override public FluidStack getFluidInTank(int i){var t=getAllTanks()[i];return t.isEmpty()?FluidStack.EMPTY:new FluidStack(t.getStoredFluid(),t.getFluidAmountMb());}
        @Override public int getTankCapacity(int i){return TANK_CAPACITY;}
        @Override public boolean isFluidValid(int i,FluidStack stack){return live()&&!stack.isEmpty()&&accepts(i,stack.getFluid(),0);}
        @Override public int fill(FluidStack stack,FluidAction action){if(!live()||stack.isEmpty())return 0;int remain=stack.getAmount();for(int i=0;i<3;i++)if(accepts(i,stack.getFluid(),0)){int part=Math.min(remain,TANK_CAPACITY-inputTanks[i].getFluidAmountMb());if(action.execute())part=inputTanks[i].fillMb(stack.getFluid(),part);remain-=part;}return stack.getAmount()-remain;}
        @Override public FluidStack drain(FluidStack stack,FluidAction action){return stack.isEmpty()?FluidStack.EMPTY:drainMatching(stack.getFluid(),stack.getAmount(),action);}
        @Override public FluidStack drain(int amount,FluidAction action){return drainMatching(null,amount,action);}
        private FluidStack drainMatching(Fluid fluid,int amount,FluidAction action){if(!live()||amount<=0)return FluidStack.EMPTY;Fluid chosen=fluid;int drained=0;for(var tank:getSendingTanks()){if(tank.isEmpty()||chosen!=null&&!VanillaFluidEquivalence.sameSubstance(chosen,tank.getStoredFluid()))continue;if(chosen==null)chosen=tank.getStoredFluid();int part=Math.min(amount-drained,tank.getFluidAmountMb());drained+=action.execute()?tank.drainMb(part):part;if(drained>=amount)break;}return drained==0?FluidStack.EMPTY:new FluidStack(VanillaFluidEquivalence.forVanillaContainerFill(chosen),drained);}
    }
    private final class ItemsPort implements IItemHandler {
        private final int generation=capGeneration;
        private boolean live(){return generation==capGeneration&&isLoaded();}
        @Override public int getSlots(){return 9;}
        @Override public ItemStack getStackInSlot(int i){return inventory.getStackInSlot(i+4);}
        @Override public ItemStack insertItem(int i,ItemStack stack,boolean simulate){return live()&&i<3?inventory.insertItem(i+4,stack,simulate):stack;}
        @Override public ItemStack extractItem(int i,int count,boolean simulate){return live()&&(i>=3||recoveryPaused||!isItemValidForSlot(i+4,inventory.getStackInSlot(i+4)))?inventory.extractItem(i+4,count,simulate):ItemStack.EMPTY;}
        @Override public int getSlotLimit(int i){return inventory.getSlotLimit(i+4);}
        @Override public boolean isItemValid(int i,ItemStack stack){return live()&&i<3&&inventory.isItemValid(i+4,stack);}
    }
    private final class EnergyPort implements IEnergyReceiver,IEnergyProvider {
        private final int generation=capGeneration;
        private boolean live(){return generation==capGeneration&&isLoaded();}
        @Override public boolean canConnectEnergy(Direction side){return live();}
        @Override public long getEnergyStored(){return live()?MachinePurexBlockEntity.this.getEnergyStored():0;}
        @Override public long getMaxEnergyStored(){return live()?MachinePurexBlockEntity.this.getMaxEnergyStored():0;}
        @Override public void setEnergyStored(long value){if(live())MachinePurexBlockEntity.this.setEnergyStored(value);}
        @Override public long getReceiveSpeed(){return live()?maxReceive:0;}
        @Override public Priority getPriority(){return Priority.NORMAL;}
        @Override public long receiveEnergy(long amount,boolean simulate){return live()?MachinePurexBlockEntity.this.receiveEnergy(amount,simulate):0;}
        @Override public boolean canReceive(){return live()&&MachinePurexBlockEntity.this.canReceive();}
        @Override public long getProvideSpeed(){return 0;}
        @Override public long extractEnergy(long amount,boolean simulate){return 0;}
        @Override public boolean canExtract(){return false;}
    }
    private void rebuildCaps(){capsLive=true;capGeneration++;fluidCap=LazyOptional.of(FluidsPort::new);automationCap=LazyOptional.of(ItemsPort::new);var energyPort=new EnergyPort();nativeEnergyCap=LazyOptional.of(()->energyPort);forgeEnergyCap=LazyOptional.of(()->new LongEnergyWrapper(energyPort,null));}
    @Override public <T> LazyOptional<T> getMachineCapability(Capability<T> capability,@Nullable Direction side){if(capability==ForgeCapabilities.FLUID_HANDLER)return fluidCap.cast();if(capability==ForgeCapabilities.ITEM_HANDLER)return automationCap.cast();if(capability==ForgeCapabilities.ENERGY)return forgeEnergyCap.cast();if(capability==ModCapabilities.HBM_ENERGY_CONNECTOR||capability==ModCapabilities.HBM_ENERGY_PROVIDER||capability==ModCapabilities.HBM_ENERGY_RECEIVER)return nativeEnergyCap.cast();return super.getMachineCapability(capability,side);}
    @Override public void invalidateCaps(){capsLive=false;capGeneration++;fluidCap.invalidate();automationCap.invalidate();nativeEnergyCap.invalidate();forgeEnergyCap.invalidate();super.invalidateCaps();}
    @Override public void reviveCaps(){super.reviveCaps();super.onLoad();rebuildCaps();}
    @Override public void setRemoved(){if(level!=null&&level.isClientSide)ClientSoundBootstrap.updateSound(this,false,null);super.setRemoved();}
    @Override public AABB getRenderBoundingBox(){return new AABB(worldPosition.offset(-2,0,-2),worldPosition.offset(3,6,3));}
    @Override protected void saveAdditional(CompoundTag tag){super.saveAdditional(tag);tag.putInt("purex_version",1);tag.putBoolean("recoveryPaused",recoveryPaused);for(int i=0;i<3;i++)tag.put("inputTank"+i,inputTanks[i].writeNBT(new CompoundTag()));tag.put("outputTank",outputTanks[0].writeNBT(new CompoundTag()));var state=new CompoundTag();module.writeNBT(state);state.putBoolean("didProcess",module.didProcess);tag.put("module",state);}
    @Override public void load(CompoundTag tag){loading=true;try{super.load(tag);capacity=Math.max(BASE_CAPACITY,capacity);energy=Math.max(0,Math.min(energy,capacity));recoveryPaused=tag.getBoolean("recoveryPaused");for(int i=0;i<3;i++)if(tag.contains("inputTank"+i))inputTanks[i].readNBT(tag.getCompound("inputTank"+i));if(tag.contains("outputTank"))outputTanks[0].readNBT(tag.getCompound("outputTank"));var state=tag.getCompound("module").copy();double progress=state.getDouble("Progress_0");if(!Double.isFinite(progress)||progress<0){state.putDouble("Progress_0",0);state.remove("ActiveRecipe_0");state.remove("ActiveRecipeFingerprint_0");}module.readNBT(state);module.didProcess=state.getBoolean("didProcess");}finally{loading=false;}}
}
