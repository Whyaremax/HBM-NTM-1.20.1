package com.hbm_m.blockentity.machines;

import com.hbm_m.advancement.IndustryAdvancements;
import com.hbm_m.advancement.Milestones;

import com.hbm_m.api.fluids.IFluidStandardTransceiverMK2;
import com.hbm_m.api.fluids.IFluidStandardReceiverMK2;
import com.hbm_m.api.fluids.VanillaFluidEquivalence;
import com.hbm_m.blockentity.BaseMachineBlockEntity;
import com.hbm_m.blockentity.ModBlockEntities;
import com.hbm_m.capability.ModCapabilities;
import com.hbm_m.interfaces.IItemFluidIdentifier;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.inventory.fluid.tank.FluidTank;
import com.hbm_m.inventory.menu.MachineSilexMenu;
import com.hbm_m.recipe.SilexRecipe;
import com.hbm_m.recipe.SilexWavelength;
import com.hbm_m.recipe.index.ModRecipeIndex;
import com.hbm_m.recipe.index.RecipeFingerprint;
import java.util.UUID;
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
import org.jetbrains.annotations.Nullable;

/** A passive laser chamber. Dissolved identity and deterministic isotope cursor never reset on restart. */
public class MachineSilexBlockEntity extends BaseMachineBlockEntity implements IFluidStandardTransceiverMK2 {
    public static final int SLOT_COUNT=11,INPUT_SLOT=0,IDENTIFIER_SLOT=1,CONTAINER_IN=2,CONTAINER_OUT=3,OUTPUT_START=4,OUTPUT_END=10,MAX_FILL=16000,PROCESS_TIME=100,PRIME=137;
    private final FluidTank tank;
    private final FluidTank[] tanks;
    private LazyOptional<IFluidHandler> fluidCap=LazyOptional.empty();
    private LazyOptional<IItemHandler> itemCap=LazyOptional.empty();
    private int currentFill,progress,loadDelay,packetTicks,capGeneration;
    private long recipeIndex;
    private ResourceLocation solutionRecipeId;
    private String solutionFingerprint="";
    private ItemStack solutionIcon=ItemStack.EMPTY;
    private SilexRecipe cachedDefinition;
    private boolean refreshDefinition=true;
    private boolean recipeCompatible,active,recoveryPaused,hasLaser,dirty,loading,capsLive=true;
    private SilexWavelength mode=SilexWavelength.NULL,pendingMode=SilexWavelength.NULL;
    private UUID pendingSource,lastSource;
    private long pendingPulse,lastPulse=-1;
    private final ContainerData data=new ContainerData(){
        @Override public int get(int index){return switch(index){case 0->progress;case 1->currentFill;case 2->mode.ordinal();case 3->hasLaser?1:0;case 4->active?1:0;case 5->recoveryPaused?1:0;default->0;};}
        @Override public void set(int index,int value){}
        @Override public int getCount(){return 6;}
    };
    public MachineSilexBlockEntity(BlockPos pos,BlockState state){
        super(ModBlockEntities.SILEX_BE.get(),pos,state,SLOT_COUNT,0,0,0);
        tank=new FluidTank(ModFluids.PEROXIDE.getSource(),MAX_FILL){@Override public void onContentsChanged(){if(!loading){dirty=true;setChanged();}}};tanks=new FluidTank[]{tank};rebuildCaps();
    }
    public static void tick(Level level,BlockPos pos,BlockState state,MachineSilexBlockEntity be){if(!level.isClientSide)be.serverTick();}
    private void serverTick(){
        if(level==null||!level.hasChunkAt(worldPosition)||isRemoved())return;
        boolean previousActive=active,previousLaser=hasLaser;SilexWavelength previousMode=mode;
        active=false;mode=SilexWavelength.NULL;hasLaser=false;
        if(pendingSource!=null&&(!pendingSource.equals(lastSource)||pendingPulse!=lastPulse)){mode=pendingMode;hasLaser=mode!=SilexWavelength.NULL;lastSource=pendingSource;lastPulse=pendingPulse;}
        pendingSource=null;pendingMode=SilexWavelength.NULL;
        var identifier=inventory.getStackInSlot(IDENTIFIER_SLOT);
        if(identifier.getItem() instanceof IItemFluidIdentifier id)setInputFluid(id.getType(level,worldPosition,identifier));
        if(!recoveryPaused){loadContainer();loadSolution();}
        var recipe=currentRecipe();
        if(refreshDefinition||recipe!=cachedDefinition){refreshDefinition=false;cachedDefinition=recipe;recipeCompatible=recipe!=null&&solutionFingerprint.equals(RecipeFingerprint.of(recipe));if(!recipeCompatible)progress=0;dirty=true;}
        if(!recoveryPaused&&recipeCompatible&&recipe!=null&&currentFill>=recipe.getConsumedAmount()&&inventory.getStackInSlot(4).isEmpty()){
            int speed=mode.speedFor(recipe.getWavelength());
            if(speed>0){progress+=speed;active=true;dirty=true;if(progress>=PROCESS_TIME){
                var product = recipe.outputAt(recipeIndex);
                inventory.setStackInSlot(4,product);currentFill-=recipe.getConsumedAmount();recipeIndex=Math.floorMod(recipeIndex,recipe.getTotalWeight())+PRIME;progress=0;
                IndustryAdvancements.enrichmentProduced(this, product);
            }}
        }
        dequeue();
        if(currentFill<=0&&solutionRecipeId!=null){currentFill=0;solutionRecipeId=null;solutionFingerprint="";solutionIcon=ItemStack.EMPTY;cachedDefinition=null;recipeCompatible=false;dirty=true;}
        dirty|=previousActive!=active||previousLaser!=hasLaser||previousMode!=mode;
        if(dirty)setChanged();if(++packetTicks>=10){packetTicks=0;if(dirty)sendUpdateToClient();dirty=false;}
    }
    private void loadContainer(){
        if(inventory.getStackInSlot(CONTAINER_IN).isEmpty())return;
        var slots=new ItemStack[SLOT_COUNT];for(int i=0;i<SLOT_COUNT;i++)slots[i]=inventory.getStackInSlot(i);
        if(tank.loadTank(CONTAINER_IN,CONTAINER_OUT,slots)){inventory.setStackInSlot(CONTAINER_IN,slots[CONTAINER_IN]);inventory.setStackInSlot(CONTAINER_OUT,slots[CONTAINER_OUT]);dirty=true;}
    }
    private @Nullable SilexRecipe findFluidRecipe(Fluid fluid){if(level==null)return null;for(var recipe:ModRecipeIndex.of(level.getRecipeManager()).getAll(SilexRecipe.Type.INSTANCE))if(recipe.getFluidInput()!=null&&VanillaFluidEquivalence.sameSubstance(BuiltInRegistries.FLUID.get(recipe.getFluidInput()),fluid))return recipe;return null;}
    private @Nullable SilexRecipe findItemRecipe(ItemStack stack){if(level==null||stack.isEmpty())return null;for(var recipe:ModRecipeIndex.of(level.getRecipeManager()).getAll(SilexRecipe.Type.INSTANCE))if(recipe.getFluidInput()==null&&recipe.getItemInput().test(stack))return recipe;return null;}
    private boolean canLoad(SilexRecipe recipe){return currentFill==0||recipe.getId().equals(solutionRecipeId)&&(recipe==cachedDefinition?recipeCompatible:solutionFingerprint.equals(RecipeFingerprint.of(recipe)));}
    private void establish(SilexRecipe recipe,ItemStack icon){if(currentFill==0){solutionRecipeId=recipe.getId();solutionFingerprint=RecipeFingerprint.of(recipe);solutionIcon=icon.copy();cachedDefinition=recipe;recipeCompatible=true;}}
    private void loadSolution(){
        var fluidRecipe=findFluidRecipe(tank.getTankType());
        if(fluidRecipe!=null&&canLoad(fluidRecipe)){
            int amount=Math.min(50,Math.min(MAX_FILL-currentFill,tank.getFill()));if(amount>0){establish(fluidRecipe,fluidRecipe.getInputIcon());currentFill+=tank.drainMb(amount);dirty=true;}
        }
        if(++loadDelay<21)return;loadDelay=0;
        var item=inventory.getStackInSlot(0);var recipe=findItemRecipe(item);
        if(recipe==null||!VanillaFluidEquivalence.sameSubstance(tank.getTankType(),ModFluids.PEROXIDE.getSource())||!canLoad(recipe))return;
        int amount=recipe.getDissolvedAmount();if(amount>MAX_FILL-currentFill||tank.getFill()<amount)return;
        establish(recipe,item.copyWithCount(1));currentFill+=amount;tank.drainMb(amount);item.shrink(1);dirty=true;
    }
    private void dequeue(){
        var staging=inventory.getStackInSlot(4);if(staging.isEmpty())return;
        for(int slot=5;slot<11;slot++){
            var stored=inventory.getStackInSlot(slot);if(!stored.isEmpty()&&!ItemStack.isSameItemSameTags(stored,staging))continue;
            int room=stored.isEmpty()?staging.getMaxStackSize():stored.getMaxStackSize()-stored.getCount();int amount=Math.min(room,staging.getCount());if(amount<=0)continue;
            if(stored.isEmpty())inventory.setStackInSlot(slot,staging.copyWithCount(amount));else stored.grow(amount);staging.shrink(amount);dirty=true;if(staging.isEmpty())return;
        }
    }
    /** Only a powered, geometry-validated FEL may grant a single-use work pulse. */
    void acceptLaser(MachineFelBlockEntity source,SilexWavelength wavelength,long pulse){
        if(level==null||level.isClientSide||source.getLevel()!=level||!source.isActive()||!source.illuminates(worldPosition))return;
        if(pendingSource==null||wavelength.ordinal()>pendingMode.ordinal()){pendingSource=source.getLaserId();pendingPulse=pulse;pendingMode=wavelength;}
    }
    public boolean setInputFluid(Fluid fluid){
        if(level==null||level.isClientSide||fluid==null||fluid==Fluids.EMPTY)return false;
        if(VanillaFluidEquivalence.sameSubstance(fluid,tank.getTankType()))return true;
        if(!tank.isEmpty()||currentFill>0||!VanillaFluidEquivalence.sameSubstance(fluid,ModFluids.PEROXIDE.getSource())&&findFluidRecipe(fluid)==null)return false;
        tank.conform(fluid);progress=0;dirty=true;setChanged();sendUpdateToClient();return true;
    }
    public boolean setRecoveryPaused(boolean paused){if(level==null||level.isClientSide)return false;recoveryPaused=paused;active=false;dirty=true;setChanged();sendUpdateToClient();return true;}
    public boolean isRecoveryPaused(){return recoveryPaused;}
    private @Nullable SilexRecipe currentRecipe(){if(level==null||solutionRecipeId==null)return null;var recipe=level.getRecipeManager().byKey(solutionRecipeId).orElse(null);return recipe instanceof SilexRecipe silex?silex:null;}
    public @Nullable SilexRecipe getCurrentRecipe(){return currentRecipe();}
    public @Nullable ResourceLocation getSolutionRecipeId(){return solutionRecipeId;}
    public ItemStack getSolutionIcon(){return solutionIcon.copy();}
    public boolean isRecipeCompatible(){return recipeCompatible;}
    public int getCurrentFill(){return currentFill;}
    public long getRecipeIndex(){return recipeIndex;}
    public FluidTank getTank(){return tank;}
    public int getProgress(){return progress;}
    public int getMaxProgress(){return PROCESS_TIME;}
    public int getProgressScaled(int scale){return progress*scale/PROCESS_TIME;}
    public boolean isActive(){return active;}
    public boolean hasLaser(){return hasLaser;}
    public SilexWavelength getMode(){return mode;}
    public ContainerData getContainerData(){return data;}
    public void setActive(boolean active){setRecoveryPaused(!active);}
    @Override protected boolean isItemValidForSlot(int slot,ItemStack stack){return slot==0?findItemRecipe(stack)!=null:slot==1?stack.getItem() instanceof IItemFluidIdentifier:slot==2?stack.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).isPresent():false;}
    @Override public FluidTank[] getAllTanks(){return tanks;}
    @Override public FluidTank[] getReceivingTanks(){return recoveryPaused?new FluidTank[0]:tanks;}
    @Override public FluidTank[] getSendingTanks(){return recoveryPaused?tanks:new FluidTank[0];}
    @Override public boolean isLoaded(){return capsLive&&!isRemoved()&&level!=null&&level.hasChunkAt(worldPosition);}
    private boolean accepts(Fluid fluid,int pressure){return isLoaded()&&!recoveryPaused&&IFluidStandardReceiverMK2.receiverTankMatches(tank,fluid,pressure)&&(VanillaFluidEquivalence.sameSubstance(tank.getTankType(),ModFluids.PEROXIDE.getSource())||findFluidRecipe(tank.getTankType())!=null);}
    @Override public long getDemand(Fluid fluid,int pressure){return accepts(fluid,pressure)?MAX_FILL-tank.getFill():0;}
    @Override public long transferFluid(Fluid fluid,int pressure,long amount){return amount>0&&accepts(fluid,pressure)?amount-IFluidStandardReceiverMK2.receiverFillReceivingTankMb(tank,fluid,amount):amount;}
    @Override public long getFluidAvailable(Fluid fluid,int pressure){return isLoaded()?IFluidStandardTransceiverMK2.super.getFluidAvailable(fluid,pressure):0;}
    @Override public void useUpFluid(Fluid fluid,int pressure,long amount){if(isLoaded())IFluidStandardTransceiverMK2.super.useUpFluid(fluid,pressure,amount);}
    private final class FluidPort implements IFluidHandler {
        final int generation=capGeneration;boolean live(){return generation==capGeneration&&isLoaded();}
        @Override public int getTanks(){return 1;}@Override public FluidStack getFluidInTank(int index){return tank.isEmpty()?FluidStack.EMPTY:new FluidStack(tank.getStoredFluid(),tank.getFill());}@Override public int getTankCapacity(int index){return MAX_FILL;}
        @Override public boolean isFluidValid(int index,FluidStack stack){return live()&&!stack.isEmpty()&&accepts(stack.getFluid(),0);}
        @Override public int fill(FluidStack stack,FluidAction action){if(!live()||stack.isEmpty()||!accepts(stack.getFluid(),0))return 0;int amount=Math.min(stack.getAmount(),MAX_FILL-tank.getFill());return action.execute()?tank.fillMb(stack.getFluid(),amount):amount;}
        @Override public FluidStack drain(FluidStack stack,FluidAction action){return stack.isEmpty()||!VanillaFluidEquivalence.sameSubstance(stack.getFluid(),tank.getStoredFluid())?FluidStack.EMPTY:drain(stack.getAmount(),action);}
        @Override public FluidStack drain(int amount,FluidAction action){if(!live()||!recoveryPaused||tank.isEmpty()||amount<=0)return FluidStack.EMPTY;Fluid fluid=tank.getStoredFluid();int count=Math.min(amount,tank.getFill());if(action.execute())count=tank.drainMb(count);return new FluidStack(VanillaFluidEquivalence.forVanillaContainerFill(fluid),count);}
    }
    private final class ItemPort implements IItemHandler {
        final int generation=capGeneration;boolean live(){return generation==capGeneration&&isLoaded();}
        private int slot(int index){return index==0?0:index+4;}
        @Override public int getSlots(){return 7;}@Override public ItemStack getStackInSlot(int index){return inventory.getStackInSlot(slot(index));}@Override public int getSlotLimit(int index){return 64;}
        @Override public ItemStack insertItem(int index,ItemStack stack,boolean simulate){return live()&&index==0?inventory.insertItem(0,stack,simulate):stack;}
        @Override public ItemStack extractItem(int index,int amount,boolean simulate){return live()&&(index>0||recoveryPaused)?inventory.extractItem(slot(index),amount,simulate):ItemStack.EMPTY;}
        @Override public boolean isItemValid(int index,ItemStack stack){return live()&&index==0&&isItemValidForSlot(0,stack);}
    }
    private void rebuildCaps(){capsLive=true;capGeneration++;fluidCap=LazyOptional.of(FluidPort::new);itemCap=LazyOptional.of(ItemPort::new);}
    @Override public <T> LazyOptional<T> getMachineCapability(Capability<T> cap,@Nullable Direction side){if(cap==ForgeCapabilities.FLUID_HANDLER)return fluidCap.cast();if(cap==ForgeCapabilities.ITEM_HANDLER)return itemCap.cast();if(cap==ForgeCapabilities.ENERGY||cap==ModCapabilities.HBM_ENERGY_CONNECTOR||cap==ModCapabilities.HBM_ENERGY_RECEIVER||cap==ModCapabilities.HBM_ENERGY_PROVIDER)return LazyOptional.empty();return super.getMachineCapability(cap,side);}
    @Override public void invalidateCaps(){capsLive=false;capGeneration++;fluidCap.invalidate();itemCap.invalidate();super.invalidateCaps();}
    @Override public void reviveCaps(){super.reviveCaps();super.onLoad();rebuildCaps();}
    @Override public AABB getRenderBoundingBox(){return new AABB(worldPosition.offset(-1,0,-1),worldPosition.offset(2,3,2));}
    @Override public void saveAdditional(CompoundTag tag){super.saveAdditional(tag);tag.putInt("silex_version",1);tag.put("tank",tank.writeNBT(new CompoundTag()));tag.putInt("currentFill",currentFill);tag.putInt("progress",progress);tag.putInt("loadDelay",loadDelay);tag.putLong("recipeIndex",recipeIndex);if(solutionRecipeId!=null)tag.putString("solutionRecipe",solutionRecipeId.toString());tag.putString("solutionFingerprint",solutionFingerprint);tag.put("solutionIcon",solutionIcon.save(new CompoundTag()));tag.putBoolean("recoveryPaused",recoveryPaused);tag.putBoolean("active",active);tag.putBoolean("hasLaser",hasLaser);tag.putBoolean("recipeCompatible",recipeCompatible);tag.putString("mode",mode.name());if(lastSource!=null)tag.putUUID("lastLaserSource",lastSource);tag.putLong("lastLaserPulse",lastPulse);}
    @Override public void load(CompoundTag tag){
        loading=true;
        try{
            super.load(tag);if(tag.contains("tank"))tank.readNBT(tag.getCompound("tank"));
            currentFill=Math.max(0,Math.min(MAX_FILL,tag.getInt("currentFill")));progress=Math.max(0,Math.min(PROCESS_TIME-1,tag.getInt("progress")));loadDelay=Math.max(0,Math.min(20,tag.getInt("loadDelay")));recipeIndex=Math.max(0,tag.getLong("recipeIndex"));
            String id=tag.getString("solutionRecipe");solutionRecipeId=id.isBlank()?null:ResourceLocation.tryParse(id);solutionFingerprint=tag.getString("solutionFingerprint");solutionIcon=ItemStack.of(tag.getCompound("solutionIcon"));
            recoveryPaused=tag.getBoolean("recoveryPaused");active=tag.getBoolean("active");hasLaser=tag.getBoolean("hasLaser");recipeCompatible=tag.getBoolean("recipeCompatible");
            try{mode=SilexWavelength.parse(tag.getString("mode"));}catch(IllegalArgumentException ignored){mode=SilexWavelength.NULL;}
            lastSource=tag.hasUUID("lastLaserSource")?tag.getUUID("lastLaserSource"):null;lastPulse=tag.getLong("lastLaserPulse");
            cachedDefinition=null;refreshDefinition=true;pendingSource=null;pendingMode=SilexWavelength.NULL;
        }finally{loading=false;}
    }
    @Override protected Component getDefaultName(){return Component.translatable("container.hbm_m.silex");}
    @Override public Component getDisplayName(){return getDefaultName();}
    @Override public AbstractContainerMenu createMenu(int id,Inventory inv,Player player){Milestones.rememberOperatorIfAbsent(this,player);sendUpdateToClient();return MachineSilexMenu.create(id,inv,this);}
}
