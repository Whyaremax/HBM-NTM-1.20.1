package com.hbm_m.blockentity.machines.fusion;

import com.hbm_m.blockentity.ModBlockEntities;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.inventory.fluid.tank.FluidTank;
import com.hbm_m.inventory.menu.FusionBreederMenu;
import com.hbm_m.item.liquids.FluidIdentifierItem;
import com.hbm_m.recipe.FusionBreederRecipes;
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
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.AABB;

/** Source neutron observer: consumes no plasma share and commits at most one strictly>10000 cycle per epoch. */
public final class MachineFusionBreederBlockEntity extends FusionMachineBlockEntity {
    public static final int SLOT_IDENTIFIER=0,SLOT_INPUT=1,SLOT_OUTPUT=2,TANK_CAPACITY=16000,DATA_COUNT=16;
    public static final double CAPACITY=10000;
    private final FluidTank[] tanks;
    private double progress,neutronEnergy;
    private boolean recoveryPaused,active;
    private int stateVersion=1,packetTicks;
    private long receivedEpoch=Long.MIN_VALUE;
    private String paidFingerprint="";
    private final ContainerData data=new ContainerData(){
        @Override public int getCount(){return DATA_COUNT;}
        @Override public int get(int index){if(index<0||index>=DATA_COUNT)return 0;if(index<12){long bits=Double.doubleToRawLongBits(index<4?progress:index<8?neutronEnergy:CAPACITY);return(int)(bits>>>(16*(index%4)))&65535;}return switch(index){case 12->active?1:0;case 13->recoveryPaused?1:0;case 14->isConnected()?1:0;case 15->getRecipeMode();default->0;};}
        @Override public void set(int index,int value){}
    };
    public MachineFusionBreederBlockEntity(BlockPos pos,BlockState state){super(ModBlockEntities.FUSION_BREEDER_BE.get(),pos,state,3,0);tanks=new FluidTank[]{makeTank(ModFluids.NONE.getSource(),TANK_CAPACITY),makeTank(ModFluids.NONE.getSource(),TANK_CAPACITY)};}
    public static void tick(Level level,BlockPos pos,BlockState state,MachineFusionBreederBlockEntity be){
        if(level.isClientSide||!be.isLoaded())return;FusionNetworkCoordinator.register(be);
        if(be.isFacilityReady()){
            var identifier=be.inventory.getStackInSlot(SLOT_IDENTIFIER);
            if(identifier.getItem() instanceof FluidIdentifierItem){var fluid=FluidIdentifierItem.resolvePrimaryForTank(identifier);if(fluid!=null&&fluid!=be.getSelectedFluid())be.setSelectedFluid(fluid);}
            var facing=state.getValue(HorizontalDirectionalBlock.FACING);var side=facing.getClockWise();
            for(int forward:new int[]{0,1})for(int sign:new int[]{-1,1}){var outward=sign==1?side:side.getOpposite();be.transferAt(pos.relative(facing,forward).relative(outward,2),outward);}
            be.transferAt(pos.relative(facing,3).above(2),facing);
        }
        if(++be.packetTicks>=5){be.packetTicks=0;if(be.networkDirty){be.sendUpdateToClient();be.networkDirty=false;}}
    }
    private void transferAt(BlockPos adjacent,Direction outward){if(!recoveryPaused&&FusionBreederRecipes.liquidFor(getSelectedFluid())!=null)trySubscribe(getSelectedFluid(),level,adjacent,outward);for(var tank:getSendingTanks())if(!tank.isEmpty())tryProvide(tank,level,adjacent,outward);}
    @Override public boolean isFacilityReady(){return tanks!=null&&checkUniversalStructure();}
    @Override protected boolean acceptsFusionEnergy(){return false;}
    @Override public boolean receivesFusionNeutrons(){return true;}
    @Override public boolean receivesFusionPower(){return false;}
    @Override public List<FusionPort> getFusionPorts(){var facing=getBlockState().getValue(HorizontalDirectionalBlock.FACING);return List.of(new FusionPort(worldPosition.relative(facing,-2).above(2),facing.getOpposite(),FusionPort.Kind.PLASMA_INPUT));}
    @Override public void beginFusionTick(long time){if(active||neutronEnergy!=0)markFusionChanged();active=false;neutronEnergy=0;validateFingerprint();}
    @Override public void receiveFusionPower(long plasma,double flux,float red,float green,float blue){
        if(!isFacilityReady()||stateVersion!=1||getLastFusionTick()==Long.MIN_VALUE||receivedEpoch==getLastFusionTick()||!Double.isFinite(flux)||flux<0||flux>1_000_000)return;
        receivedEpoch=getLastFusionTick();neutronEnergy=flux;markFusionChanged();if(recoveryPaused)return;validateFingerprint();
        int mode=getRecipeMode();if(mode==0||mode==1&&!canProcessSolid()||mode==2&&!canProcessLiquid())return;
        progress=Math.min(CAPACITY+1_000_000,progress+flux);active=flux>0;
        if(progress>CAPACITY){if(mode==1)processSolid();else processLiquid();progress=0;}
    }
    public FusionBreederRecipes.Solid getCurrentSolid(){return FusionBreederRecipes.solidFor(inventory.getStackInSlot(SLOT_INPUT));}
    public FusionBreederRecipes.Liquid getCurrentLiquid(){return FusionBreederRecipes.liquidFor(getSelectedFluid());}
    public boolean canProcessSolid(){
        var recipe=getCurrentSolid();if(recipe==null)return false;var result=recipe.itemOutput();var output=inventory.getStackInSlot(SLOT_OUTPUT);
        if(!result.isEmpty()&&!output.isEmpty()&&(!ItemStack.isSameItemSameTags(output,result)||(long)output.getCount()+result.getCount()>output.getMaxStackSize()))return false;
        return recipe.fluidAmount()==0||outputRoom(recipe.fluidOutput(),recipe.fluidAmount());
    }
    public boolean canProcessLiquid(){var recipe=getCurrentLiquid();return recipe!=null&&tanks[0].getPressure()==0&&tanks[0].getStoredFluid()==recipe.input()&&tanks[0].getFill()>=recipe.inputAmount()&&outputRoom(recipe.output(),recipe.outputAmount());}
    private boolean outputRoom(Fluid fluid,int amount){return tanks[1].getPressure()==0&&(tanks[1].isEmpty()||tanks[1].getStoredFluid()==fluid)&&(long)tanks[1].getFill()+amount<=TANK_CAPACITY;}
    public int getRecipeMode(){if(canProcessSolid())return 1;if(canProcessLiquid())return 2;return getCurrentSolid()!=null?1:getCurrentLiquid()!=null?2:0;}
    private String fingerprint(){int mode=getRecipeMode();if(mode==1){var recipe=getCurrentSolid();var input=inventory.getStackInSlot(SLOT_INPUT);return recipe.id()+"|"+recipe.itemOutput().save(new CompoundTag())+"|"+net.minecraft.core.registries.BuiltInRegistries.FLUID.getKey(recipe.fluidOutput())+"|"+recipe.fluidAmount()+"|"+net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(input.getItem())+"|"+input.getTag();}var recipe=mode==2?getCurrentLiquid():null;return recipe==null?"":recipe.id()+"|"+net.minecraft.core.registries.BuiltInRegistries.FLUID.getKey(recipe.input())+"|"+recipe.inputAmount()+"|"+net.minecraft.core.registries.BuiltInRegistries.FLUID.getKey(recipe.output())+"|"+recipe.outputAmount();}
    private void validateFingerprint(){String current=fingerprint();if(!current.equals(paidFingerprint)){progress=0;paidFingerprint=current;markFusionChanged();}}
    private void produceFluid(Fluid fluid,int amount){if(amount==0)return;if(tanks[1].isEmpty())tanks[1].conform(fluid);if(tanks[1].fillNativeMb(fluid,0,amount)!=amount)throw new IllegalStateException("Validated breeder output rejected its atomic batch");}
    private void processSolid(){var recipe=getCurrentSolid();produceFluid(recipe.fluidOutput(),recipe.fluidAmount());var result=recipe.itemOutput();if(!result.isEmpty()){var output=inventory.getStackInSlot(SLOT_OUTPUT);if(output.isEmpty())inventory.setStackInSlot(SLOT_OUTPUT,result);else output.grow(result.getCount());}inventory.getStackInSlot(SLOT_INPUT).shrink(1);}
    private void processLiquid(){var recipe=getCurrentLiquid();produceFluid(recipe.output(),recipe.outputAmount());tanks[0].drainMb(recipe.inputAmount());}
    public Fluid getSelectedFluid(){return tanks[0].getTankType();}
    public boolean setSelectedFluid(Fluid fluid){if(level==null||level.isClientSide||stateVersion!=1||FusionBreederRecipes.liquidFor(fluid)==null||!tanks[0].isEmpty()&&tanks[0].getStoredFluid()!=fluid)return false;if(getSelectedFluid()!=fluid){tanks[0].conform(fluid);validateFingerprint();markFusionChanged();sendUpdateToClient();}return true;}
    public boolean setRecoveryPaused(boolean paused){if(level==null||level.isClientSide||!paused&&stateVersion!=1)return false;recoveryPaused=paused;active=false;neutronEnergy=0;markFusionChanged();sendUpdateToClient();return true;}
    public boolean isRecoveryPaused(){return recoveryPaused;}public boolean isActive(){return active;}public boolean isConnected(){return FusionNetworkCoordinator.isConnected(this);}public double getProgress(){return progress;}public double getNeutronEnergy(){return neutronEnergy;}public double getCapacity(){return CAPACITY;}public FluidTank[] getTanks(){return tanks;}public ContainerData getData(){return data;}
    @Override public FluidTank[] getAllTanks(){return tanks;}@Override public FluidTank[] getReceivingTanks(){return !recoveryPaused&&stateVersion==1&&getCurrentLiquid()!=null?new FluidTank[]{tanks[0]}:FluidTank.EMPTY_ARRAY;}@Override public FluidTank[] getSendingTanks(){return recoveryPaused?tanks:new FluidTank[]{tanks[1]};}
    @Override protected boolean isItemValidForSlot(int slot,ItemStack stack){return slot==SLOT_IDENTIFIER?stack.getItem() instanceof FluidIdentifierItem:slot==SLOT_INPUT&&FusionBreederRecipes.solidFor(stack)!=null;}
    @Override protected boolean canInsertFusionItem(int slot,ItemStack stack){return stateVersion==1&&slot==SLOT_INPUT&&isItemValidForSlot(slot,stack);}@Override protected boolean canExtractFusionItem(int slot){return slot==SLOT_OUTPUT;}@Override protected int fusionSlotLimit(int slot){return slot==SLOT_IDENTIFIER?1:64;}
    @Override protected Component getDefaultName(){return Component.translatable("container.hbm_m.fusion_breeder");}@Override public Component getDisplayName(){return getDefaultName();}@Override public AbstractContainerMenu createMenu(int id,Inventory inventory,Player player){sendUpdateToClient();return new FusionBreederMenu(id,inventory,this);}
    @Override public AABB getRenderBoundingBox(){return new AABB(worldPosition.offset(-3,0,-3),worldPosition.offset(4,5,4));}
    @Override public void saveAdditional(CompoundTag tag){super.saveAdditional(tag);tag.putInt("fusionBreederVersion",stateVersion);tag.putDouble("progress",progress);tag.putDouble("neutron_display",neutronEnergy);tag.putLong("receivedEpoch",receivedEpoch);tag.putString("paidFingerprint",paidFingerprint);tag.putBoolean("recoveryPaused",recoveryPaused);tag.putBoolean("active",active);tanks[0].writeToNBT(tag,"t0");tanks[1].writeToNBT(tag,"t1");}
    @Override public void load(CompoundTag source){loading=true;try{var tag=source.copy();super.load(tag);capacity=energy=0;stateVersion=tag.contains("fusionBreederVersion")?tag.getInt("fusionBreederVersion"):1;progress=tag.getDouble("progress");if(!Double.isFinite(progress)||progress<0||progress>CAPACITY)progress=0;neutronEnergy=0;active=false;receivedEpoch=getLastFusionTick();paidFingerprint=tag.getString("paidFingerprint");recoveryPaused=tag.getBoolean("recoveryPaused")||stateVersion!=1;for(int i=0;i<2;i++){tag.putInt("t"+i+"_max",TANK_CAPACITY);tanks[i].readFromNBT(tag,"t"+i);}refreshStructure();}finally{loading=false;}}
    public CompoundTag portableState(){var tag=saveWithoutMetadata();tag.remove("inventory");tag.putDouble("neutron_display",0);tag.putBoolean("active",false);return tag;}
}
