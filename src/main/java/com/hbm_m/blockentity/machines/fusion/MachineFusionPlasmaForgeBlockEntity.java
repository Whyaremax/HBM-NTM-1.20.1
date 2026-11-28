package com.hbm_m.blockentity.machines.fusion;

import com.hbm_m.blockentity.ModBlockEntities;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.inventory.fluid.tank.FluidTank;
import com.hbm_m.inventory.menu.FusionPlasmaForgeMenu;
import com.hbm_m.item.industrial.ItemBlueprintFolder;
import com.hbm_m.recipe.PlasmaForgeRecipe;
import com.hbm_m.recipe.PlasmaForgeRecipes;
import java.util.List;
import java.util.Objects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

/** Source electrically-paid forging and 75% physical plasma forwarding are independent transactions. */
public final class MachineFusionPlasmaForgeBlockEntity extends FusionMachineBlockEntity {
    public static final int SLOT_BATTERY=0,SLOT_BLUEPRINT=1,SLOT_BOOSTER=2,FIRST_INPUT=3,LAST_INPUT=14,SLOT_OUTPUT=15,DATA_COUNT=16;
    public static final int BASE_TANK_CAPACITY=16_000,MAX_TANK_CAPACITY=2_000_000;
    public static final long INITIAL_ENERGY_CAPACITY=10_000_000,MAX_ENERGY_CAPACITY=100_000_000_000L;
    private final FluidTank inputTank;
    private final FluidTank[] tanks;
    private @Nullable ResourceLocation selectedRecipeId,boosterId;
    private @Nullable FusionPlasmaPulse forwarded;
    private String paidFingerprint="";
    private @Nullable PlasmaForgeRecipe cachedFingerprintRecipe;
    private String cachedFingerprint="";
    private boolean fingerprintCached;
    private int stateVersion=1,workUnits,booster,maxBooster,packetTicks;
    private boolean recoveryPaused,didProcess,connectedDisplay;
    private long receivedEpoch=Long.MIN_VALUE,plasmaEnergySync;
    private float plasmaRed=1,plasmaGreen=.5F,plasmaBlue=1;
    private final ContainerData data=new ContainerData(){
        @Override public int getCount(){return DATA_COUNT;}
        @Override public int get(int i){if(i<0||i>=DATA_COUNT)return 0;if(i<8)return(int)((i<4?energy:capacity)>>>(16*(i%4)))&65535;return switch(i){case 8->(int)Math.round(getProgress()*10000);case 9->booster;case 10->maxBooster;case 11->didProcess?1:0;default->(int)(plasmaEnergySync>>>(16*(i-12)))&65535;};}
        @Override public void set(int i,int value){}
    };
    public MachineFusionPlasmaForgeBlockEntity(BlockPos pos,BlockState state){super(ModBlockEntities.PLASMA_FORGE_BE.get(),pos,state,16,INITIAL_ENERGY_CAPACITY);inputTank=makeTank(ModFluids.NONE.getSource(),BASE_TANK_CAPACITY);tanks=new FluidTank[]{inputTank};}
    @Override protected boolean acceptsFusionEnergy(){return stateVersion==1;}
    @Override public boolean isFacilityReady(){return inputTank!=null&&checkUniversalStructure();}
    @Override public boolean receivesFusionPower(){return true;}
    @Override public List<FusionPort> getFusionPorts(){var inlet=getBlockState().getValue(HorizontalDirectionalBlock.FACING).getClockWise();return List.of(new FusionPort(worldPosition.relative(inlet,5).above(2),inlet,FusionPort.Kind.PLASMA_INPUT),new FusionPort(worldPosition.relative(inlet,-5).above(2),inlet.getOpposite(),FusionPort.Kind.PLASMA_OUTPUT));}
    @Override public @Nullable FusionPlasmaPulse drainPlasmaOutput(){var value=forwarded;forwarded=null;return value;}
    @Override public void beginFusionTick(long time){
        if(didProcess||plasmaEnergySync!=0)markFusionChanged();didProcess=false;plasmaEnergySync=0;forwarded=null;
        boolean connected=FusionNetworkCoordinator.hasOutputConnection(this,FusionPort.Kind.PLASMA_OUTPUT);if(connected!=connectedDisplay){connectedDisplay=connected;markFusionChanged();}
        if(stateVersion!=1)return;autoSwitch();var recipe=getCurrentRecipe();validatePaidRecipe(recipe);configure(recipe);chargeFromBatterySlot(SLOT_BATTERY);
        // Source boosters are paid into an installed credit buffer, never consumed every idle tick.
        if(booster==0){var source=PlasmaForgeRecipes.boosterFor(inventory.getStackInSlot(SLOT_BOOSTER));if(source!=null){booster=maxBooster=source.ticks();boosterId=source.id();inventory.getStackInSlot(SLOT_BOOSTER).shrink(1);markFusionChanged();}}
    }
    @Override public void receiveFusionPower(long plasma,double flux,float r,float g,float b){
        FusionPlasmaPulse pulse;try{pulse=new FusionPlasmaPulse(plasma,flux,r,g,b);}catch(IllegalArgumentException invalid){return;}
        receiveFusionPulse(pulse);
    }
    @Override public void receiveFusionPulse(FusionPlasmaPulse pulse) {
        if(level==null||level.isClientSide||!isFacilityReady()||getLastFusionTick()!=level.getGameTime()||receivedEpoch==getLastFusionTick())return;
        receivedEpoch=getLastFusionTick();plasmaEnergySync=pulse.plasma();plasmaRed=pulse.red();plasmaGreen=pulse.green();plasmaBlue=pulse.blue();markFusionChanged();
        if(stateVersion!=1)return;
        forwarded=pulse.forwardedThreeQuarters(); // also while the local recipe is paused or its output is blocked
        var recipe=getCurrentRecipe();validatePaidRecipe(recipe);
        if(recoveryPaused||recipe==null||pulse.plasma()<recipe.getIgnitionPlasma()||!isRecipeAvailable(recipe)||!configure(recipe)||!canProcess(recipe))return;
        setEnergyStored(energy-recipe.getPowerConsumption());workUnits+=Math.min(booster>0?4:1,recipe.getDuration());didProcess=true;
        if(workUnits>=recipe.getDuration()){
            int carry=workUnits-recipe.getDuration();
            for(int i=0;i<recipe.getItemInputs().size();i++)inventory.getStackInSlot(FIRST_INPUT+i).shrink(recipe.getItemInputs().get(i).count());
            if(recipe.getFluidInput()!=null)inputTank.drainMb(recipe.getFluidInput().amount());
            var output=inventory.getStackInSlot(SLOT_OUTPUT);var result=recipe.getOutput();if(output.isEmpty())inventory.setStackInSlot(SLOT_OUTPUT,result);else output.grow(result.getCount());
            workUnits=canProcess(recipe)?carry:0;
        }
        if(booster>0)booster--;markFusionChanged();
    }
    private void autoSwitch(){var current=getCurrentRecipe();if(current==null||current.getAutoSwitchGroup()==null)return;var first=inventory.getStackInSlot(FIRST_INPUT);if(first.isEmpty())return;for(var next:PlasmaForgeRecipes.all())if(!next.getId().equals(current.getId())&&Objects.equals(next.getAutoSwitchGroup(),current.getAutoSwitchGroup())&&isRecipeAvailable(next)&&!next.getItemInputs().isEmpty()&&matchesType(next.getItemInputs().get(0),first)&&retainedCompatible(next)){selectedRecipeId=next.getId();workUnits=0;paidFingerprint="";markFusionChanged();return;}}
    private boolean retainedCompatible(@Nullable PlasmaForgeRecipe recipe){var fluid=recipe==null?null:recipe.getFluidInput();return inputTank.isEmpty()||fluid!=null&&inputTank.getPressure()==fluid.pressure()&&inputTank.getStoredFluid()==fluid.fluid();}
    private boolean configure(@Nullable PlasmaForgeRecipe recipe){
        if(recipe!=null)capacity=Math.max(energy,Math.max(100000,recipe.getPowerConsumption()*100));
        else capacity=Math.max(energy,Math.max(100000,Math.min(MAX_ENERGY_CAPACITY,capacity)));
        if(recipe==null||!retainedCompatible(recipe))return false;
        var fluid=recipe.getFluidInput();if(fluid!=null){int size=Math.max(BASE_TANK_CAPACITY,Math.max(inputTank.getFill(),fluid.amount()*2));if(size>MAX_TANK_CAPACITY)return false;if(inputTank.isEmpty()){if(inputTank.getTankType()!=fluid.fluid()||inputTank.getPressure()!=fluid.pressure())inputTank.withPressure(fluid.pressure()).conform(fluid.fluid());if(inputTank.getCapacityMb()!=size)inputTank.changeTankSize(size);}else if(inputTank.getCapacityMb()<size)inputTank.changeTankSize(size);}
        return inputTank.getFill()<=MAX_TANK_CAPACITY;
    }
    private boolean canProcess(PlasmaForgeRecipe recipe){
        if(energy<recipe.getPowerConsumption()||!retainedCompatible(recipe)||inputTank.getFill()>MAX_TANK_CAPACITY)return false;
        for(int i=0;i<recipe.getItemInputs().size();i++)if(!recipe.getItemInputs().get(i).matches(inventory.getStackInSlot(FIRST_INPUT+i)))return false;
        if(recipe.getFluidInput()!=null&&inputTank.getFill()<recipe.getFluidInput().amount())return false;
        var output=inventory.getStackInSlot(SLOT_OUTPUT);var product=recipe.getOutput();return output.isEmpty()||ItemStack.isSameItemSameTags(output,product)&&(long)output.getCount()+product.getCount()<=output.getMaxStackSize();
    }
    private static String fingerprint(@Nullable PlasmaForgeRecipe recipe){if(recipe==null)return "";var text=new StringBuilder(recipe.getId().toString()).append('|').append(recipe.getDuration()).append('|').append(recipe.getPowerConsumption()).append('|').append(recipe.getIgnitionPlasma()).append('|').append(recipe.getBlueprintPool()).append('|').append(recipe.getAutoSwitchGroup()).append('|').append(recipe.getOutput().save(new CompoundTag()));for(var input:recipe.getItemInputs())text.append('|').append(input.count()).append(':').append(input.ingredient().toJson());var fluid=recipe.getFluidInput();if(fluid!=null)text.append('|').append(BuiltInRegistries.FLUID.getKey(fluid.fluid())).append(':').append(fluid.pressure()).append(':').append(fluid.amount());return text.toString();}
    private String fingerprintForRecipe(@Nullable PlasmaForgeRecipe recipe){if(!fingerprintCached||cachedFingerprintRecipe!=recipe){cachedFingerprintRecipe=recipe;cachedFingerprint=fingerprint(recipe);fingerprintCached=true;}return cachedFingerprint;}
    private void validatePaidRecipe(@Nullable PlasmaForgeRecipe recipe){var next=fingerprintForRecipe(recipe);if(!next.equals(paidFingerprint)){workUnits=0;paidFingerprint=next;markFusionChanged();}}
    public boolean setSelectedRecipeId(@Nullable ResourceLocation id){
        if(level==null||level.isClientSide||stateVersion!=1)return false;var recipe=id==null?null:PlasmaForgeRecipes.get(id);if(id!=null&&(recipe==null||!retainedCompatible(recipe)))return false;
        if(Objects.equals(selectedRecipeId,id))return true;selectedRecipeId=id;workUnits=0;paidFingerprint="";if(id==null)recoveryPaused=true;else configure(recipe);markFusionChanged();sendUpdateToClient();return true;
    }
    public boolean setRecoveryPaused(boolean paused){if(level==null||level.isClientSide||!paused&&stateVersion!=1)return false;recoveryPaused=paused;didProcess=false;markFusionChanged();sendUpdateToClient();return true;}
    public boolean isRecoveryPaused(){return recoveryPaused;}
    public boolean isRecipeAvailable(PlasmaForgeRecipe recipe){
        if(recipe==null)return false;var expected=recipe.getBlueprintPool();if(expected==null)return true;
        var folder=inventory.getStackInSlot(SLOT_BLUEPRINT);if(!(folder.getItem() instanceof ItemBlueprintFolder))return false;
        String installed=ItemBlueprintFolder.getBlueprintPool(folder);
        return ItemBlueprintFolder.matchesBlueprintPool(installed,expected);
    }
    public List<PlasmaForgeRecipe> getAvailableRecipes(){return PlasmaForgeRecipes.all().stream().filter(this::isRecipeAvailable).toList();}
    public @Nullable PlasmaForgeRecipe getCurrentRecipe(){return selectedRecipeId==null?null:PlasmaForgeRecipes.get(selectedRecipeId);}
    public @Nullable ResourceLocation getSelectedRecipeId(){return selectedRecipeId;}
    public static void tick(Level level,BlockPos pos,BlockState state,MachineFusionPlasmaForgeBlockEntity be){
        if(level.isClientSide||!be.isLoaded())return;FusionNetworkCoordinator.register(be);be.ensureNetworkInitialized();
        if(be.isFacilityReady()&&!be.recoveryPaused&&be.stateVersion==1&&be.retainedCompatible(be.getCurrentRecipe())){var fluid=be.getCurrentRecipe()==null?null:be.getCurrentRecipe().getFluidInput();if(fluid!=null){var facing=state.getValue(HorizontalDirectionalBlock.FACING);var right=facing.getClockWise();for(int forward:new int[]{-6,6})for(int offset=-2;offset<=2;offset++){var outward=forward>0?facing:facing.getOpposite();be.trySubscribe(fluid.fluid(),level,pos.relative(facing,forward).relative(right,offset),outward);}}}
        if(++be.packetTicks>=5){be.packetTicks=0;if(be.networkDirty){be.networkDirty=false;be.sendUpdateToClient();}}
    }
    public FluidTank getInputTank(){return inputTank;}public FluidTank[] getTanks(){return tanks;}@Override public FluidTank[] getAllTanks(){return tanks;}
    @Override public FluidTank[] getReceivingTanks(){return !recoveryPaused&&stateVersion==1&&getCurrentRecipe()!=null&&getCurrentRecipe().getFluidInput()!=null&&retainedCompatible(getCurrentRecipe())?tanks:FluidTank.EMPTY_ARRAY;}
    @Override public FluidTank[] getSendingTanks(){return recoveryPaused?tanks:FluidTank.EMPTY_ARRAY;}
    private static boolean matchesType(PlasmaForgeRecipe.CountedIngredient input,ItemStack stack){return !stack.isEmpty()&&!stack.hasTag()&&!stack.is(Items.BARRIER)&&input.ingredient().test(stack);}
    @Override protected boolean isItemValidForSlot(int slot,ItemStack stack){if(slot==SLOT_BATTERY)return isEnergyProviderItem(stack);if(slot==SLOT_BLUEPRINT)return stack.getItem() instanceof ItemBlueprintFolder;if(slot==SLOT_BOOSTER)return PlasmaForgeRecipes.boosterFor(stack)!=null;var recipe=getCurrentRecipe();int i=slot-FIRST_INPUT;return recipe!=null&&i>=0&&i<recipe.getItemInputs().size()&&matchesType(recipe.getItemInputs().get(i),stack);}
    @Override protected boolean canInsertFusionItem(int slot,ItemStack stack){return stateVersion==1&&slot>=SLOT_BOOSTER&&slot<=LAST_INPUT&&isItemValidForSlot(slot,stack);}
    @Override protected boolean canExtractFusionItem(int slot){return slot==SLOT_OUTPUT||slot>=SLOT_BOOSTER&&slot<=LAST_INPUT&&(recoveryPaused||slot>=FIRST_INPUT&&!isItemValidForSlot(slot,inventory.getStackInSlot(slot)));}
    @Override protected int fusionSlotLimit(int slot){return slot<=SLOT_BLUEPRINT?1:64;}
    public double getProgress(){var recipe=getCurrentRecipe();return recipe==null?0:Math.max(0,Math.min(1,(double)workUnits/recipe.getDuration()));}
    public int getWorkUnits(){return workUnits;}public int getBooster(){return booster;}public int getMaxBooster(){return maxBooster;}public boolean isActive(){return didProcess;}public boolean didProcess(){return didProcess;}public boolean isConnected(){return level!=null&&(level.isClientSide?connectedDisplay:FusionNetworkCoordinator.hasOutputConnection(this,FusionPort.Kind.PLASMA_OUTPUT));}public ContainerData getData(){return data;}public long getPlasmaEnergySync(){return plasmaEnergySync;}public float getPlasmaRed(){return plasmaRed;}public float getPlasmaGreen(){return plasmaGreen;}public float getPlasmaBlue(){return plasmaBlue;}
    @Override protected Component getDefaultName(){return Component.translatable("container.hbm_m.plasma_forge");}@Override public Component getDisplayName(){return getDefaultName();}@Override public AbstractContainerMenu createMenu(int id,Inventory inventory,Player player){sendUpdateToClient();return new FusionPlasmaForgeMenu(id,inventory,this);}public boolean stillValid(Player player){return level!=null&&level.getBlockEntity(worldPosition)==this&&!player.isSpectator()&&player.distanceToSqr(worldPosition.getX()+.5,worldPosition.getY()+.5,worldPosition.getZ()+.5)<=1024;}
    @Override public AABB getRenderBoundingBox(){return new AABB(worldPosition.offset(-6,0,-6),worldPosition.offset(7,7,7));}
    @Override public void invalidateCaps(){forwarded=null;didProcess=false;plasmaEnergySync=0;super.invalidateCaps();}
    @Override public void saveAdditional(CompoundTag tag){super.saveAdditional(tag);tag.putInt("plasmaForgeVersion",stateVersion);if(selectedRecipeId!=null)tag.putString("SelectedRecipe",selectedRecipeId.toString());tag.putInt("workUnits",workUnits);tag.putString("paidFingerprint",paidFingerprint);tag.putInt("booster",booster);tag.putInt("maxBooster",maxBooster);if(boosterId!=null)tag.putString("boosterId",boosterId.toString());tag.putLong("receivedEpoch",receivedEpoch);tag.putBoolean("recoveryPaused",recoveryPaused);tag.putBoolean("connectedDisplay",connectedDisplay);inputTank.writeToNBT(tag,"plasmaInput");}
    @Override public void load(CompoundTag source){
        loading=true;
        try{
            var tag=source.copy();super.load(tag);stateVersion=tag.contains("plasmaForgeVersion")?tag.getInt("plasmaForgeVersion"):1;
            String id=tag.getString("SelectedRecipe");selectedRecipeId=id.isBlank()?null:ResourceLocation.tryParse(id);if(selectedRecipeId!=null&&selectedRecipeId.getPath().isEmpty())selectedRecipeId=null;
            energy=Math.max(0,Math.min(MAX_ENERGY_CAPACITY,energy));capacity=Math.max(energy,Math.max(100000,Math.min(MAX_ENERGY_CAPACITY,capacity)));
            int tankMax=Math.max(BASE_TANK_CAPACITY,Math.min(MAX_TANK_CAPACITY,tag.getInt("plasmaInput_max")));tag.putInt("plasmaInput_max",tankMax);inputTank.readFromNBT(tag,"plasmaInput");
            fingerprintCached=false;cachedFingerprintRecipe=null;cachedFingerprint="";
            paidFingerprint=tag.getString("paidFingerprint");if(paidFingerprint.length()>16384)paidFingerprint="";
            workUnits=Math.max(0,tag.getInt("workUnits"));var recipe=getCurrentRecipe();if(recipe==null||workUnits>=recipe.getDuration()||!paidFingerprint.equals(fingerprintForRecipe(recipe)))workUnits=0;
            String boosterName=tag.getString("boosterId");boosterId=boosterName.isBlank()?null:ResourceLocation.tryParse(boosterName);var credit=PlasmaForgeRecipes.boosters().stream().filter(value->value.id().equals(boosterId)).findFirst().orElse(null);
            maxBooster=credit==null?0:credit.ticks();booster=Math.max(0,Math.min(maxBooster,tag.getInt("booster")));receivedEpoch=tag.contains("receivedEpoch")?tag.getLong("receivedEpoch"):getLastFusionTick();
            recoveryPaused=tag.getBoolean("recoveryPaused")||stateVersion!=1||inputTank.getFill()>MAX_TANK_CAPACITY;connectedDisplay=tag.getBoolean("connectedDisplay");forwarded=null;didProcess=false;plasmaEnergySync=0;configure(recipe);
        }finally{loading=false;}
    }
    public CompoundTag portableState(){var tag=saveWithoutMetadata();tag.remove("inventory");tag.remove("fusionLastTick");tag.remove("receivedEpoch");tag.putInt("workUnits",0);tag.putString("paidFingerprint","");return tag;}
    @Override public CompoundTag getUpdateTag(){var tag=super.getUpdateTag();tag.putBoolean("processDisplay",didProcess);tag.putLong("plasmaDisplay",plasmaEnergySync);tag.putFloat("redDisplay",plasmaRed);tag.putFloat("greenDisplay",plasmaGreen);tag.putFloat("blueDisplay",plasmaBlue);return tag;}
    @Override public void handleUpdateTag(CompoundTag tag){super.handleUpdateTag(tag);didProcess=tag.getBoolean("processDisplay");plasmaEnergySync=Math.max(0,tag.getLong("plasmaDisplay"));plasmaRed=tag.getFloat("redDisplay");plasmaGreen=tag.getFloat("greenDisplay");plasmaBlue=tag.getFloat("blueDisplay");}
    @Override public void onDataPacket(net.minecraft.network.Connection connection,net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket packet){if(level!=null&&level.isClientSide){var tag=com.hbm_m.platform.PlatformHooks.getItemTag(packet);if(tag!=null)handleUpdateTag(tag);}}
}
