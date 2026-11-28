package com.hbm_m.blockentity.machines;

import com.hbm_m.api.fluids.IFluidStandardTransceiverMK2;
import com.hbm_m.block.machines.MachineCrackingTowerBlock;
import com.hbm_m.blockentity.BaseMachineBlockEntity;
import com.hbm_m.blockentity.ModBlockEntities;
import com.hbm_m.capability.ModCapabilities;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.inventory.fluid.tank.FluidTank;
import com.hbm_m.inventory.menu.MachineCrackingTowerMenu;
import com.hbm_m.multiblock.PartRole;
import com.hbm_m.recipe.CrackingProcess;
import com.hbm_m.recipe.CrackingRecipes;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import org.jetbrains.annotations.Nullable;

/** Source passive catalytic cracking: two whole atomic batches per five distinct world ticks. */
public final class MachineCrackingTowerBlockEntity extends BaseMachineBlockEntity implements IFluidStandardTransceiverMK2 {
    public static final int STATE_VERSION=1,DATA_COUNT=2;
    private final FluidTank[] tanks=new FluidTank[5],inputs=new FluidTank[2],outputs=new FluidTank[3];
    private boolean loading,dirty,active,recoveryPaused,capsLive=true,formed;
    private int stateVersion=STATE_VERSION,generation,progress,packetTicks;
    private long lastProcessingEpoch=Long.MIN_VALUE;
    private BlockState checkedState;private long checkedAt=Long.MIN_VALUE;
    private record Member(BlockPos position,PartRole role){}
    public record Connection(BlockPos position,Direction side){}
    private List<Member> members=List.of();private List<BlockPos> chunks=List.of();private List<Connection> connections=List.of();
    private final Map<BlockPos,Port> partPorts=new HashMap<>();private Port rootPort;
    private final ContainerData data=new ContainerData(){@Override public int get(int i){return i==0?progress:i==1&&active?1:0;}@Override public void set(int i,int value){}@Override public int getCount(){return DATA_COUNT;}};
    public MachineCrackingTowerBlockEntity(BlockPos pos,BlockState state){
        super(ModBlockEntities.CRACKING_TOWER_BE.get(),pos,state,0,0L,0L,0L);
        for(int i=0;i<5;i++)tanks[i]=new FluidTank(CrackingProcess.capacity(i)){@Override public void onContentsChanged(){if(!loading){dirty=true;setChanged();}}};
        inputs[0]=tanks[0];inputs[1]=tanks[1];for(int i=0;i<3;i++)outputs[i]=tanks[i+2];
        tanks[0].conform(ModFluids.BITUMEN.getSource());configureEmptyTanks(CrackingRecipes.resolve(getSelectedFluid()));rebuildCaps();
    }
    public static void tick(Level level,BlockPos pos,BlockState state,MachineCrackingTowerBlockEntity be){if(!level.isClientSide)be.serverTick();}
    private void serverTick(){
        if(!isLoaded())return;long now=level.getGameTime();boolean previous=active;
        // A duplicate callback at the same processing epoch may not even clear
        // the successful pulse's visual state, much less consume another batch.
        if(now==lastProcessingEpoch)return;
        active=false;progress=(int)Math.floorMod(now,CrackingRecipes.DURATION);
        if(isProcessingStateValid()&&isFacilityReady()&&CrackingProcess.isDue(now,lastProcessingEpoch)){
            lastProcessingEpoch=now;setChanged();
            var recipe=getCurrentRecipe();configureEmptyTanks(recipe);
            if(!recoveryPaused&&recipe!=null)for(int batch=0;batch<CrackingRecipes.MAX_BATCHES&&canProcess(recipe);batch++){
                tanks[0].drainMb(CrackingRecipes.INPUT_AMOUNT);tanks[1].drainMb(CrackingRecipes.STEAM_AMOUNT);
                tanks[2].fillNativeMb(recipe.left(),0,recipe.leftAmount());if(recipe.rightAmount()>0)tanks[3].fillNativeMb(recipe.right(),0,recipe.rightAmount());tanks[4].fillNativeMb(ModFluids.SPENTSTEAM.getSource(),0,CrackingRecipes.SPENT_AMOUNT);active=true;dirty=true;
            }
        }
        dirty|=previous!=active;if(dirty)setChanged();if(++packetTicks>=5){packetTicks=0;if(dirty)sendUpdateToClient();dirty=false;}
    }
    private static boolean fits(FluidTank tank,Fluid type,int amount){return tank.getPressure()==0&&tank.getFill()>=0&&tank.getFill()<=tank.getCapacityMb()-amount&&(tank.isEmpty()||tank.getStoredFluid()==type);}
    private boolean canProcess(CrackingRecipes.Entry recipe){
        for(int i=0;i<5;i++)if(tanks[i].getFill()>CrackingProcess.capacity(i)||tanks[i].getPressure()!=0)return false;
        return tanks[0].getStoredFluid()==recipe.input()&&tanks[0].getFill()>=CrackingRecipes.INPUT_AMOUNT&&tanks[1].getStoredFluid()==ModFluids.STEAM.getSource()&&tanks[1].getFill()>=CrackingRecipes.STEAM_AMOUNT
            &&fits(tanks[2],recipe.left(),recipe.leftAmount())&&(recipe.rightAmount()==0?tanks[3].isEmpty():fits(tanks[3],recipe.right(),recipe.rightAmount()))&&fits(tanks[4],ModFluids.SPENTSTEAM.getSource(),CrackingRecipes.SPENT_AMOUNT);
    }
    private void configureEmptyTanks(@Nullable CrackingRecipes.Entry recipe){
        Fluid[] desired={getSelectedFluid(),ModFluids.STEAM.getSource(),recipe==null?ModFluids.NONE.getSource():recipe.left(),recipe==null?ModFluids.NONE.getSource():recipe.right(),ModFluids.SPENTSTEAM.getSource()};
        for(int i=0;i<5;i++)if(tanks[i].isEmpty()&&(tanks[i].getTankType()!=desired[i]||tanks[i].getPressure()!=0)){tanks[i].withPressure(0);tanks[i].conform(desired[i]);}
    }
    public @Nullable CrackingRecipes.Entry getCurrentRecipe(){return CrackingRecipes.resolve(getSelectedFluid());}
    public Fluid getSelectedFluid(){return tanks[0].getTankType();}
    public boolean setSelectedFluid(Fluid fluid){
        if(level==null||level.isClientSide||!isProcessingStateValid()||CrackingRecipes.resolve(fluid)==null)return false;if(fluid==getSelectedFluid()){configureEmptyTanks(CrackingRecipes.resolve(fluid));dirty=true;setChanged();sendUpdateToClient();return true;}
        for(var tank:tanks)if(!tank.isEmpty())return false;
        tanks[0].withPressure(0);tanks[0].conform(fluid);configureEmptyTanks(CrackingRecipes.resolve(fluid));active=false;dirty=true;setChanged();sendUpdateToClient();return true;
    }
    public boolean setRecoveryPaused(boolean pause){if(level==null||level.isClientSide)return false;recoveryPaused=pause;active=false;dirty=true;setChanged();sendUpdateToClient();return true;}
    public boolean isRecoveryPaused(){return recoveryPaused;}public boolean isActive(){return active;}public boolean isProcessingStateValid(){return stateVersion==STATE_VERSION;}
    public int getProgress(){return progress;}public int getMaxProgress(){return CrackingRecipes.DURATION;}public int getProgressScaled(int scale){return Math.max(0,Math.min(scale,progress*scale/CrackingRecipes.DURATION));}public ContainerData getContainerData(){return data;}public ContainerData getData(){return data;}public long getLastProcessingEpoch(){return lastProcessingEpoch;}
    /** Retained compatibility method can only pause/resume; it never creates work. */
    public void setActive(boolean enabled){setRecoveryPaused(!enabled);}
    public FluidTank[] getInputTanks(){return inputs;}public FluidTank[] getOutputTanks(){return outputs;}@Override public FluidTank[] getAllTanks(){return tanks;}
    @Override public FluidTank[] getReceivingTanks(){return isProcessingStateValid()&&!recoveryPaused?inputs:FluidTank.EMPTY_ARRAY;}@Override public FluidTank[] getSendingTanks(){return recoveryPaused?tanks:outputs;}
    @Override public boolean isLoaded(){return capsLive&&!isRemoved()&&level!=null&&level.hasChunkAt(worldPosition)&&level.getBlockEntity(worldPosition)==this;}
    @Override public boolean canConnectEnergy(Direction side){return false;}@Override public boolean canReceive(){return false;}@Override public boolean canExtract(){return false;}@Override public long receiveEnergy(long amount,boolean simulate){return 0;}@Override public long extractEnergy(long amount,boolean simulate){return 0;}@Override public void setEnergyStored(long value){super.setEnergyStored(0);}
    @Override public boolean canConnect(Fluid fluid,Direction side){return isFacilityReady()&&(side==null||side.getAxis().isHorizontal());}
    @Override public long getDemand(Fluid fluid,int pressure){if(!isFacilityReady()||!isProcessingStateValid()||recoveryPaused||pressure!=0)return 0;int index=fluid==getSelectedFluid()?0:fluid==ModFluids.STEAM.getSource()?1:-1;if(index<0||tanks[index].getPressure()!=0||!tanks[index].isEmpty()&&tanks[index].getStoredFluid()!=fluid)return 0;return Math.max(0,CrackingProcess.capacity(index)-tanks[index].getFill());}
    @Override public long transferFluid(Fluid fluid,int pressure,long amount){if(amount<=0)return amount;int accepted=(int)Math.min(amount,getDemand(fluid,pressure));if(accepted<=0)return amount;var tank=fluid==getSelectedFluid()?tanks[0]:tanks[1];return amount-tank.fillNativeMb(fluid,0,accepted);}
    @Override public long getFluidAvailable(Fluid fluid,int pressure){if(!isFacilityReady())return 0;long total=0;for(var tank:getSendingTanks())if(!tank.isEmpty()&&tank.getStoredFluid()==fluid&&tank.getPressure()==pressure)total+=tank.getFill();return total;}
    @Override public void useUpFluid(Fluid fluid,int pressure,long amount){if(amount<=0||!isFacilityReady())return;for(var tank:getSendingTanks())if(!tank.isEmpty()&&tank.getStoredFluid()==fluid&&tank.getPressure()==pressure){int n=(int)Math.min(amount,tank.getFill());tank.drainMb(n);amount-=n;if(amount==0)return;}}
    private void topology(){
        var state=getBlockState();if(checkedState==state)return;checkedState=state;checkedAt=Long.MIN_VALUE;formed=false;
        if(!(state.getBlock() instanceof MachineCrackingTowerBlock block)){members=List.of();chunks=List.of();connections=List.of();return;}
        var face=state.getValue(MachineCrackingTowerBlock.FACING);var helper=block.getStructureHelper();members=helper.getStructureMap().keySet().stream().map(local->new Member(helper.getRotatedPos(worldPosition,local,face),helper.resolvePartRole(local,block))).toList();
        chunks=members.stream().map(member->new ChunkPos(member.position())).distinct().map(chunk->new BlockPos(chunk.x<<4,worldPosition.getY(),chunk.z<<4)).toList();connections=MachineCrackingTowerBlock.sourcePorts().stream().map(port->new Connection(helper.getRotatedPos(worldPosition,port.offset(),face),MachineCrackingTowerBlock.rotateSide(port.side(),face))).toList();
    }
    public List<Connection> getConnectionPositions(){topology();return connections;}
    public boolean isFacilityReady(){if(!isLoaded())return false;topology();if(members.isEmpty())return false;for(var at:chunks)if(!level.hasChunkAt(at)){formed=false;checkedAt=Long.MIN_VALUE;return false;}long now=level.getGameTime();if(checkedAt==Long.MIN_VALUE||now<checkedAt||now-checkedAt>=20){checkedAt=now;formed=true;for(var member:members)if(!(level.getBlockEntity(member.position()) instanceof UniversalMachinePartBlockEntity part)||!worldPosition.equals(part.getControllerPos())||part.getPartRole()!=member.role()){formed=false;break;}}return formed;}
    public void refreshStructure(){checkedState=null;checkedAt=Long.MIN_VALUE;formed=false;}
    /** Original upper towers are usable via their real parts, not a broad core-centered radius. */
    public boolean canPlayerAccess(Player player){
        if(player==null||player.level()!=level||player.isSpectator()||!isFacilityReady())return false;
        if(player.distanceToSqr(worldPosition.getX()+.5,worldPosition.getY()+.5,worldPosition.getZ()+.5)<=64)return true;
        for(var member:members){var at=member.position();if(player.distanceToSqr(at.getX()+.5,at.getY()+.5,at.getZ()+.5)<=64&&level.hasChunkAt(at)&&level.getBlockEntity(at) instanceof UniversalMachinePartBlockEntity part&&!part.isRemoved()&&worldPosition.equals(part.getControllerPos())&&part.getPartRole()==member.role())return true;}
        return false;
    }
    public boolean isValidFluidPart(UniversalMachinePartBlockEntity part){if(!isFacilityReady()||part.isRemoved()||part.getPartRole()!=PartRole.FLUID_CONNECTOR||!worldPosition.equals(part.getControllerPos())||!level.hasChunkAt(part.getBlockPos())||level.getBlockEntity(part.getBlockPos())!=part)return false;return connections.stream().anyMatch(connection->connection.position().equals(part.getBlockPos()));}
    private final class Port implements IFluidHandler {
        final int born=generation,partGeneration;final @Nullable UniversalMachinePartBlockEntity part;final LazyOptional<IFluidHandler> cap=LazyOptional.of(()->this);
        Port(@Nullable UniversalMachinePartBlockEntity part){this.part=part;partGeneration=part==null?0:part.getCapabilityGeneration();}
        boolean live(){return born==generation&&isFacilityReady()&&(part==null||part.getCapabilityGeneration()==partGeneration&&isValidFluidPart(part));}
        @Override public int getTanks(){return 5;}@Override public int getTankCapacity(int i){return CrackingProcess.capacity(i);}
        @Override public FluidStack getFluidInTank(int i){return live()&&i>=0&&i<5&&!tanks[i].isEmpty()&&tanks[i].getPressure()==0?new FluidStack(tanks[i].getStoredFluid(),tanks[i].getFill()):FluidStack.EMPTY;}
        @Override public boolean isFluidValid(int i,FluidStack stack){return live()&&!stack.isEmpty()&&!stack.hasTag()&&i>=0&&i<2&&(i==0?stack.getFluid()==getSelectedFluid():stack.getFluid()==ModFluids.STEAM.getSource())&&getDemand(stack.getFluid(),0)>0;}
        @Override public int fill(FluidStack stack,FluidAction action){if(!live()||stack.isEmpty()||stack.hasTag())return 0;int n=(int)Math.min(stack.getAmount(),getDemand(stack.getFluid(),0));return action.execute()?n-(int)transferFluid(stack.getFluid(),0,n):n;}
        @Override public FluidStack drain(FluidStack stack,FluidAction action){return !stack.isEmpty()&&!stack.hasTag()?drainType(stack.getFluid(),stack.getAmount(),action):FluidStack.EMPTY;}
        @Override public FluidStack drain(int amount,FluidAction action){return drainType(null,amount,action);}
        private FluidStack drainType(@Nullable Fluid type,int amount,FluidAction action){if(!live()||amount<=0)return FluidStack.EMPTY;for(var tank:getSendingTanks())if(!tank.isEmpty()&&tank.getPressure()==0&&(type==null||tank.getStoredFluid()==type)){int n=Math.min(amount,tank.getFill());var fluid=tank.getStoredFluid();if(action.execute())tank.drainMb(n);return new FluidStack(fluid,n);}return FluidStack.EMPTY;}
    }
    private void rebuildCaps(){capsLive=true;generation++;rootPort=new Port(null);partPorts.clear();}
    public <T> LazyOptional<T> getCapabilityForPart(UniversalMachinePartBlockEntity part,Capability<T> cap,@Nullable Direction side){if(cap!=ForgeCapabilities.FLUID_HANDLER||!isValidFluidPart(part)||side!=null&&connections.stream().noneMatch(connection->connection.position().equals(part.getBlockPos())&&connection.side()==side))return LazyOptional.empty();var port=partPorts.get(part.getBlockPos());if(port==null||port.part!=part||port.partGeneration!=part.getCapabilityGeneration()){if(port!=null)port.cap.invalidate();port=new Port(part);partPorts.put(part.getBlockPos(),port);}return port.cap.cast();}
    @Override public <T> LazyOptional<T> getMachineCapability(Capability<T> cap,@Nullable Direction side){if(cap==ForgeCapabilities.FLUID_HANDLER)return side==null?rootPort.cap.cast():LazyOptional.empty();if(cap==ForgeCapabilities.ENERGY||cap==ForgeCapabilities.ITEM_HANDLER||cap==ModCapabilities.HBM_ENERGY_CONNECTOR||cap==ModCapabilities.HBM_ENERGY_PROVIDER||cap==ModCapabilities.HBM_ENERGY_RECEIVER)return LazyOptional.empty();return super.getMachineCapability(cap,side);}
    @Override protected void setupFluidCapability(){}@Override public void invalidateCaps(){capsLive=false;generation++;if(rootPort!=null)rootPort.cap.invalidate();for(var port:partPorts.values())port.cap.invalidate();partPorts.clear();super.invalidateCaps();}@Override public void reviveCaps(){super.reviveCaps();rebuildCaps();}
    @Override public void onChunkUnloaded(){invalidateCaps();super.onChunkUnloaded();}
    @Override protected Component getDefaultName(){return Component.translatable("block.hbm_m.cracking_tower");}@Override public Component getDisplayName(){return getDefaultName();}@Override protected boolean isItemValidForSlot(int slot,ItemStack stack){return false;}@Override public AbstractContainerMenu createMenu(int id,Inventory inventory,Player player){sendUpdateToClient();return MachineCrackingTowerMenu.create(id,inventory,this);}
    @Override public AABB getRenderBoundingBox(){return new AABB(worldPosition.offset(-4,0,-4),worldPosition.offset(5,16,5));}
    @Override public void saveAdditional(CompoundTag tag){super.saveAdditional(tag);tag.putInt("crackerVersion",stateVersion);tag.putLong("lastProcessingEpoch",lastProcessingEpoch);tag.putBoolean("recoveryPaused",recoveryPaused);tag.putBoolean("active",active);tag.putInt("progress",progress);for(int i=0;i<5;i++)tanks[i].writeToNBT(tag,"tank"+i);}
    @Override public void load(CompoundTag source){loading=true;try{var tag=source.copy();super.load(tag);capacity=energy=0;stateVersion=tag.contains("crackerVersion")?tag.getInt("crackerVersion"):STATE_VERSION;
        lastProcessingEpoch=tag.contains("lastProcessingEpoch",Tag.TAG_LONG)?tag.getLong("lastProcessingEpoch"):Long.MIN_VALUE;recoveryPaused=tag.getBoolean("recoveryPaused");active=isProcessingStateValid()&&tag.getBoolean("active");progress=Math.max(0,Math.min(4,tag.getInt("progress")));
        for(int i=0;i<5;i++){tag.putInt("tank"+i+"_max",CrackingProcess.capacity(i));tanks[i].readFromNBT(tag,"tank"+i);}refreshStructure();
    }finally{loading=false;}}
    public CompoundTag portableState(){var tag=saveWithoutMetadata();tag.remove("lastProcessingEpoch");tag.putBoolean("active",false);tag.putInt("progress",0);tag.putLong("energy",0);tag.putLong("capacity",0);return tag;}
}
