package com.hbm_m.blockentity.machines;

import com.hbm_m.api.fluids.IFluidStandardTransceiverMK2;
import com.hbm_m.api.fluids.VanillaFluidEquivalence;
import com.hbm_m.block.machines.MachineSolarBoilerBlock;
import com.hbm_m.blockentity.BaseMachineBlockEntity;
import com.hbm_m.blockentity.ModBlockEntities;
import com.hbm_m.capability.ModCapabilities;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.inventory.fluid.tank.FluidTank;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandler;
import org.jetbrains.annotations.Nullable;

/** Original aimed-reflector heat, with published modern buffers retained for existing saves. */
public class MachineSolarBoilerBlockEntity extends BaseMachineBlockEntity implements IFluidStandardTransceiverMK2 {
    public static final int SLOT_WATER_IN=0, SLOT_WATER_OUT=1, SLOT_STEAM_IN=2, SLOT_STEAM_OUT=3, INVENTORY_SIZE=4;
    public static final int TANK_WATER=0, TANK_STEAM=1, HEAT_PER_WATER=50, STEAM_PER_WATER=100;
    private final FluidTank[] tanks;
    // Two bounded time buckets prevent block-entity tick ordering from changing delivered heat.
    private final List<Map<BlockPos,Integer>> sources = List.of(new HashMap<>(), new HashMap<>());
    private final long[] sourceTicks = {Long.MIN_VALUE, Long.MIN_VALUE};
    private int heatInput, activeMirrors, throughput, solarBrightness, generation, syncTicks;
    private long processedAt=Long.MIN_VALUE, structureCheckedAt=Long.MIN_VALUE;
    private boolean dirty, loading, capsLive=true, formed;
    private @Nullable BlockState cachedState;
    private List<BlockPos> members=List.of(), chunks=List.of();
    private LazyOptional<net.minecraftforge.fluids.capability.IFluidHandler> fluidCap=LazyOptional.empty();
    private LazyOptional<IItemHandler> itemCap=LazyOptional.empty();

    public MachineSolarBoilerBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SOLAR_BOILER_BE.get(), pos, state, INVENTORY_SIZE, 0L, 0L);
        tanks=new FluidTank[]{tank(Fluids.WATER,16_000),tank(ModFluids.STEAM.getSource(),1_600_000)};
        rebuildCapabilities();
    }
    private FluidTank tank(Fluid type,int size) {
        return new FluidTank(type,size) { @Override public void onContentsChanged() { if(!loading){dirty=true;setChanged();} } };
    }
    /** Accept at most one sample per real linked reflector per game tick, never arbitrary heat. */
    public void acceptMirrorHeat(BlockPos source,int heat,long tick) {
        if(!isLoaded() || level.isClientSide || tick!=level.getGameTime() || heat<=0 || heat>4
                || !MachineSolarMirrorsBlockEntity.canAimAt(source,worldPosition.above()) || !level.hasChunkAt(source)
                || !(level.getBlockEntity(source) instanceof MachineSolarMirrorsBlockEntity mirror)
                || !worldPosition.equals(mirror.getBoilerPos()) || mirror.getHeatContribution()!=heat) return;
        int slot=(int)(tick&1);
        if(sourceTicks[slot]!=tick){sources.get(slot).clear();sourceTicks[slot]=tick;}
        sources.get(slot).put(source.immutable(),heat);
    }
    private void collectHeat(long tick) {
        heatInput=0;activeMirrors=0;
        int slot=(int)((tick-1)&1); if(sourceTicks[slot]!=tick-1)return;
        for(var sample:sources.get(slot).entrySet()){
            BlockPos source=sample.getKey();
            if(level.hasChunkAt(source) && level.getBlockEntity(source) instanceof MachineSolarMirrorsBlockEntity mirror
                    && worldPosition.equals(mirror.getBoilerPos()) && mirror.hasSkyAccess()){
                heatInput+=sample.getValue();activeMirrors++;
            }
        }
        // Each position is within the fixed 100-block cone; 4 * its finite volume fits int.
        sources.get(slot).clear();sourceTicks[slot]=Long.MIN_VALUE;
    }
    public static void tick(Level level,BlockPos pos,BlockState state,MachineSolarBoilerBlockEntity be){
        if(level.isClientSide)return;
        long now=level.getGameTime(); if(!be.isLoaded()||be.processedAt==now)return;be.processedAt=now;
        int oldHeat=be.heatInput,oldMirrors=be.activeMirrors,oldThroughput=be.throughput,oldBrightness=be.solarBrightness;
        be.throughput=0;
        if(be.facilityReady()){
            be.processContainers();be.collectHeat(now);
            be.solarBrightness=Math.max(0,level.getBrightness(LightLayer.SKY,pos.above(3))-level.getSkyDarken());
            if(level.isDay())be.throughput=processSolarHeat(be.tanks[0],be.tanks[1],be.heatInput);
            be.pumpNative();
        }else {be.heatInput=0;be.activeMirrors=0;be.solarBrightness=0;}
        boolean active=be.throughput>0;
        if(state.getValue(MachineSolarBoilerBlock.LIT)!=active){level.setBlock(pos,state.setValue(MachineSolarBoilerBlock.LIT,active),3);be.dirty=true;}
        be.dirty|=oldHeat!=be.heatInput||oldMirrors!=be.activeMirrors||oldThroughput!=be.throughput||oldBrightness!=be.solarBrightness;
        if(be.dirty)be.setChanged();
        if(++be.syncTicks>=5){be.syncTicks=0;if(be.dirty)be.sendUpdateToClient();be.dirty=false;}
    }
    private void processContainers(){
        ItemStack[] slots=new ItemStack[INVENTORY_SIZE];for(int i=0;i<slots.length;i++)slots[i]=inventory.getStackInSlot(i);
        boolean changed=false;
        if(VanillaFluidEquivalence.sameSubstance(tanks[0].getTankType(),Fluids.WATER)&&tanks[0].getPressure()==0)changed|=tanks[0].loadTank(SLOT_WATER_IN,SLOT_WATER_OUT,slots);
        if(!tanks[1].isEmpty())changed|=tanks[1].unloadTank(SLOT_STEAM_IN,SLOT_STEAM_OUT,slots);
        if(changed){for(int i=0;i<slots.length;i++)inventory.setStackInSlot(i,slots[i]);dirty=true;}
    }
    public static int processSolarHeat(FluidTank water,FluidTank steam,int heat){
        if(heat<HEAT_PER_WATER||!VanillaFluidEquivalence.sameSubstance(water.getTankType(),Fluids.WATER)
                ||!VanillaFluidEquivalence.sameSubstance(steam.getTankType(),ModFluids.STEAM.getSource())
                ||(!water.isEmpty()&&!VanillaFluidEquivalence.sameSubstance(water.getStoredFluid(),Fluids.WATER))
                ||(!steam.isEmpty()&&!VanillaFluidEquivalence.sameSubstance(steam.getStoredFluid(),ModFluids.STEAM.getSource()))
                ||water.getPressure()!=0||steam.getPressure()!=0)return 0;
        int amount=Math.min(heat/HEAT_PER_WATER,Math.min(water.getFill(),Math.max(0,steam.getMaxFill()-steam.getFill())/STEAM_PER_WATER));
        if(amount>0){water.drainMb(amount);steam.fillMb(ModFluids.STEAM.getSource(),amount*STEAM_PER_WATER);}
        return amount;
    }
    private void pumpNative(){
        for(Direction side:new Direction[]{Direction.UP,Direction.DOWN}){
            BlockPos at=side==Direction.UP?worldPosition.above(3):worldPosition.below();
            if(!level.hasChunkAt(at))continue;
            trySubscribe(Fluids.WATER,level,at,side);
            if(!tanks[1].isEmpty())tryProvide(tanks[1],level,at,side);
        }
    }
    public boolean facilityReady(){
        if(!isLoaded()||!(getBlockState().getBlock() instanceof MachineSolarBoilerBlock block))return false;
        // LIT is visual only: do not rebuild cached ownership on each production toggle.
        BlockState state=getBlockState().setValue(MachineSolarBoilerBlock.LIT,false);
        if(cachedState==null||!cachedState.equals(state)){
            cachedState=state;var helper=block.getStructureHelper();var facing=state.getValue(MachineSolarBoilerBlock.FACING);
            members=helper.getStructureMap().keySet().stream().map(local->helper.getRotatedPos(worldPosition,local,facing)).filter(at->!at.equals(worldPosition)).toList();
            chunks=members.stream().map(net.minecraft.world.level.ChunkPos::new).distinct().map(chunk->new BlockPos(chunk.x<<4,worldPosition.getY(),chunk.z<<4)).toList();
            structureCheckedAt=Long.MIN_VALUE;
        }
        for(var at:chunks)if(!level.hasChunkAt(at)){formed=false;structureCheckedAt=Long.MIN_VALUE;return false;}
        long now=level.getGameTime();
        if(structureCheckedAt==Long.MIN_VALUE||now<structureCheckedAt||now-structureCheckedAt>=20){
            structureCheckedAt=now;formed=true;
            for(var at:members)if(!(level.getBlockEntity(at) instanceof UniversalMachinePartBlockEntity part)||!worldPosition.equals(part.getControllerPos())){formed=false;break;}
            // Best-effort role migration for already placed modern solar boilers.
            if(formed&&level.getBlockEntity(worldPosition.above(2)) instanceof UniversalMachinePartBlockEntity top){
                if(top.getPartRole()!=com.hbm_m.multiblock.PartRole.FLUID_CONNECTOR)top.setPartRole(com.hbm_m.multiblock.PartRole.FLUID_CONNECTOR);
                if(!top.getAllowedFluidSides().equals(java.util.Set.of(Direction.UP)))top.setAllowedFluidSides(java.util.Set.of(Direction.UP));
            }
        }
        return formed;
    }
    public void refreshStructure(){cachedState=null;structureCheckedAt=Long.MIN_VALUE;formed=false;}
    public boolean isPortLive(int createdGeneration){return createdGeneration==generation&&isLoaded()&&facilityReady();}
    public int getFluidGeneration(){return generation;}
    @Override public boolean isLoaded(){return capsLive&&!isRemoved()&&level!=null&&level.hasChunkAt(worldPosition);}
    @Override public boolean canConnectEnergy(Direction side){return false;}
    @Override public boolean canConnect(Fluid fluid,Direction side){return (side==null||side.getAxis().isVertical())&&(VanillaFluidEquivalence.sameSubstance(fluid,Fluids.WATER)||VanillaFluidEquivalence.sameSubstance(fluid,ModFluids.STEAM.getSource()));}
    @Override public long getDemand(Fluid fluid,int pressure){return isLoaded()&&facilityReady()&&pressure==0&&VanillaFluidEquivalence.sameSubstance(fluid,Fluids.WATER)?IFluidStandardTransceiverMK2.super.getDemand(fluid,pressure):0;}
    @Override public long transferFluid(Fluid fluid,int pressure,long amount){return amount>0&&getDemand(fluid,pressure)>0?IFluidStandardTransceiverMK2.super.transferFluid(fluid,pressure,amount):amount;}
    @Override public long getFluidAvailable(Fluid fluid,int pressure){return isLoaded()&&facilityReady()&&pressure==0?IFluidStandardTransceiverMK2.super.getFluidAvailable(fluid,pressure):0;}
    @Override public void useUpFluid(Fluid fluid,int pressure,long amount){if(amount>0&&getFluidAvailable(fluid,pressure)>0)IFluidStandardTransceiverMK2.super.useUpFluid(fluid,pressure,amount);}
    @Override public FluidTank[] getReceivingTanks(){return new FluidTank[]{tanks[0]};}
    @Override public FluidTank[] getSendingTanks(){return new FluidTank[]{tanks[1]};}
    @Override public FluidTank[] getAllTanks(){return tanks;}
    public FluidTank[] getTanks(){return tanks;}
    public @Nullable FluidTank getTank(int index){return index>=0&&index<2?tanks[index]:null;}
    public int getWaterAmount(){return tanks[0].getFill();} public int getWaterCapacity(){return tanks[0].getMaxFill();}
    public int getSteamAmount(){return tanks[1].getFill();} public int getSteamCapacity(){return tanks[1].getMaxFill();}
    public int getHeatInput(){return heatInput;} public int getActiveMirrorCount(){return activeMirrors;}
    public int getSolarBrightness(){return solarBrightness;} public int getThroughput(){return throughput;}
    public boolean isActive(){return throughput>0;}
    private void rebuildCapabilities(){capsLive=true;int createdGeneration=++generation;fluidCap=LazyOptional.of(()->new SolarBoilerFluidHandler(this,createdGeneration));itemCap=LazyOptional.of(()->new SolarItems(createdGeneration));}
    private final class SolarItems implements IItemHandler {
        final int createdGeneration;SolarItems(int createdGeneration){this.createdGeneration=createdGeneration;}boolean live(){return isPortLive(createdGeneration);}
        @Override public int getSlots(){return INVENTORY_SIZE;}
        @Override public ItemStack getStackInSlot(int slot){return live()&&slot>=0&&slot<INVENTORY_SIZE?inventory.getStackInSlot(slot).copy():ItemStack.EMPTY;}
        @Override public ItemStack insertItem(int slot,ItemStack stack,boolean simulate){return live()&&slot>=0&&slot<INVENTORY_SIZE?inventory.insertItem(slot,stack,simulate):stack;}
        @Override public ItemStack extractItem(int slot,int amount,boolean simulate){return live()&&slot>=0&&slot<INVENTORY_SIZE?inventory.extractItem(slot,amount,simulate):ItemStack.EMPTY;}
        @Override public int getSlotLimit(int slot){return slot>=0&&slot<INVENTORY_SIZE?inventory.getSlotLimit(slot):0;}
        @Override public boolean isItemValid(int slot,ItemStack stack){return live()&&slot>=0&&slot<INVENTORY_SIZE&&inventory.isItemValid(slot,stack);}
    }
    @Override protected void setupFluidCapability(){if(tanks!=null)rebuildCapabilities();}
    @Override public <T> LazyOptional<T> getMachineCapability(Capability<T> cap,@Nullable Direction side){
        if(cap==ForgeCapabilities.FLUID_HANDLER)return side==null||side.getAxis().isVertical()?fluidCap.cast():LazyOptional.empty();
        if(cap==ForgeCapabilities.ITEM_HANDLER)return itemCap.cast();
        if(cap==ForgeCapabilities.ENERGY||cap==ModCapabilities.HBM_ENERGY_PROVIDER||cap==ModCapabilities.HBM_ENERGY_RECEIVER||cap==ModCapabilities.HBM_ENERGY_CONNECTOR)return LazyOptional.empty();
        return super.getMachineCapability(cap,side);
    }
    @Override public void invalidateCaps(){capsLive=false;generation++;fluidCap.invalidate();itemCap.invalidate();super.invalidateCaps();}
    @Override public void reviveCaps(){super.reviveCaps();super.onLoad();rebuildCapabilities();}
    @Override protected void saveAdditional(CompoundTag tag){
        super.saveAdditional(tag);tag.putInt("solar_boiler_version",1);
        for(int i=0;i<2;i++)tanks[i].writeToNBT(tag,"tank_"+i);
        tag.putInt("SolarBrightness",solarBrightness);tag.putInt("ActiveMirrorCount",activeMirrors);tag.putInt("SolarHeatInput",heatInput);tag.putInt("SolarThroughput",throughput);
    }
    @Override public void load(CompoundTag tag){
        loading=true;
        try{super.load(tag);for(int i=0;i<2;i++)tanks[i].readFromNBT(tag,"tank_"+i);
            solarBrightness=Math.max(0,Math.min(15,tag.getInt("SolarBrightness")));activeMirrors=Math.max(0,tag.getInt("ActiveMirrorCount"));
            heatInput=Math.max(0,tag.getInt("SolarHeatInput"));throughput=Math.max(0,tag.getInt("SolarThroughput"));
            sources.forEach(Map::clear);sourceTicks[0]=sourceTicks[1]=Long.MIN_VALUE;processedAt=Long.MIN_VALUE;refreshStructure();
        }finally{loading=false;}
    }
    @Override public AABB getRenderBoundingBox(){return new AABB(worldPosition.offset(-1,0,-1),worldPosition.offset(2,3,2));}
    @Override public Component getDisplayName(){return getDefaultName();}
    @Override protected Component getDefaultName(){return Component.translatable("container.hbm_m.solar_boiler");}
    @Override public @Nullable AbstractContainerMenu createMenu(int id,Inventory inv,Player player){return null;}
    @Override protected boolean isItemValidForSlot(int slot,ItemStack stack){return (slot==SLOT_WATER_IN||slot==SLOT_STEAM_IN)&&com.hbm_m.api.fluids.FluidItemAccess.hasFluidHandler(stack);}
    public void drops(){dropInventoryContents();}
}
