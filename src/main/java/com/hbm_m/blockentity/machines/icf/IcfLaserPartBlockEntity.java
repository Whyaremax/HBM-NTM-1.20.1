package com.hbm_m.blockentity.machines.icf;

import com.hbm_m.api.energy.EnergyNetworkManager;
import com.hbm_m.api.energy.LongEnergyWrapper;
import com.hbm_m.block.machines.icf.IcfLaserComponentBlock;
import com.hbm_m.block.machines.icf.IcfLaserPartBlock;
import com.hbm_m.blockentity.ModBlockEntities;
import com.hbm_m.capability.ModCapabilities;
import com.hbm_m.config.ModClothConfig;
import com.hbm_m.interfaces.IEnergyReceiver;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.IEnergyStorage;
import org.jetbrains.annotations.Nullable;

/** Source component identity and generation-bound view of one controller-owned energy store. */
public final class IcfLaserPartBlockEntity extends BlockEntity implements IEnergyReceiver {
    private @Nullable BlockPos controller;
    private @Nullable IcfLaserComponentBlock.Kind kind;
    private int version=1,generation;
    private boolean capsLive=true,nodeAdded;
    private @Nullable MachineIcfControllerBlockEntity boundCore;
    private int boundCoreGeneration=-1;
    private LazyOptional<EnergyPort> power=LazyOptional.of(EnergyPort::new);
    private LazyOptional<IEnergyStorage> forge=LazyOptional.of(()->new LongEnergyWrapper(power.orElseThrow(IllegalStateException::new),null));
    public IcfLaserPartBlockEntity(BlockPos pos,BlockState state){super(ModBlockEntities.ICF_LASER_PART_BE.get(),pos,state);}
    public void initialize(BlockPos owner,IcfLaserComponentBlock.Kind original){controller=owner.immutable();kind=original;version=1;rebuildCaps();setChanged();if(level!=null&&!level.isClientSide)level.sendBlockUpdated(worldPosition,getBlockState(),getBlockState(),3);}
    public @Nullable BlockPos getControllerPos(){return controller;}
    public @Nullable IcfLaserComponentBlock.Kind originalKind(){return version==1?kind:null;}
    public boolean live(){return capsLive&&!isRemoved()&&level!=null&&level.hasChunkAt(worldPosition)&&level.getBlockEntity(worldPosition)==this;}
    private @Nullable MachineIcfControllerBlockEntity core(){
        if(!live()||version!=1||kind!=IcfLaserComponentBlock.Kind.PORT||controller==null||!getBlockState().getValue(IcfLaserPartBlock.PORT)||!level.hasChunkAt(controller))return null;
        return level.getBlockEntity(controller) instanceof MachineIcfControllerBlockEntity be&&be.acceptsPart(this,be.capabilityGeneration())?be:null;
    }
    public void memberRemoved(){if(level!=null&&!level.isClientSide&&controller!=null&&level.hasChunkAt(controller)
            &&level.getBlockEntity(controller) instanceof MachineIcfControllerBlockEntity be&&be.ownsPosition(worldPosition,kind))be.disassemble(worldPosition);}
    private void ensureNode(){if(!nodeAdded&&level instanceof ServerLevel server&&version==1&&kind==IcfLaserComponentBlock.Kind.PORT){EnergyNetworkManager.get(server).addNode(worldPosition);nodeAdded=true;}}
    public static void tick(Level level,BlockPos pos,BlockState state,IcfLaserPartBlockEntity be){
        if(level.isClientSide||!be.live())return;be.ensureNode();
        if(Math.floorMod(level.getGameTime()+pos.asLong(),20)!=0||be.version!=1||be.controller==null||!level.hasChunkAt(be.controller))return;
        if(!(level.getBlockEntity(be.controller) instanceof MachineIcfControllerBlockEntity owner)||!owner.ownsPosition(pos,be.kind)){
            if(be.kind!=null&&!MachineIcfControllerBlockEntity.isMutating())level.setBlock(pos,IcfLaserComponentBlock.block(be.kind).defaultBlockState(),3);
        }
    }
    private final class EnergyPort implements IEnergyReceiver {
        private final int partGeneration=generation;
        private final MachineIcfControllerBlockEntity owner=core();
        private final int ownerGeneration=owner==null?-1:owner.capabilityGeneration();
        private boolean valid(){return partGeneration==generation&&live()&&owner!=null&&owner.acceptsPart(IcfLaserPartBlockEntity.this,ownerGeneration);}
        @Override public Object energyStorageIdentity(){return owner==null?this:owner;}
        @Override public boolean canConnectEnergy(Direction side){return valid();}
        @Override public long getEnergyStored(){return valid()?owner.getEnergyStored():0;}
        @Override public long getMaxEnergyStored(){return valid()?owner.getMaxEnergyStored():0;}
        @Override public long getReceiveSpeed(){return valid()?owner.getReceiveSpeed():0;}
        @Override public void setEnergyStored(long value){if(valid()&&!level.isClientSide)owner.setEnergyStored(value);}
        @Override public Priority getPriority(){return Priority.NORMAL;}
        @Override public long receiveEnergy(long amount,boolean simulate){return valid()?owner.receiveEnergy(amount,simulate):0;}
        @Override public boolean canReceive(){return valid()&&owner.canReceive();}
    }
    @Override public <T> LazyOptional<T> getCapability(Capability<T> cap,@Nullable Direction side){
        var current=core();if(current==null)return LazyOptional.empty();
        if(boundCore!=current||boundCoreGeneration!=current.capabilityGeneration()){
            rebuildCaps();boundCore=current;boundCoreGeneration=current.capabilityGeneration();
        }
        if(cap==ForgeCapabilities.ENERGY)return ModClothConfig.get().enableExternalEnergy?forge.cast():LazyOptional.empty();
        if(cap==ModCapabilities.HBM_ENERGY_CONNECTOR||cap==ModCapabilities.HBM_ENERGY_RECEIVER)return power.cast();
        return super.getCapability(cap,side);
    }
    @Override public Object energyStorageIdentity(){var be=core();return be==null?this:be;}
    @Override public boolean canConnectEnergy(Direction side){return core()!=null;}
    public boolean isLoaded(){return live();}
    @Override public long getEnergyStored(){var be=core();return be==null?0:be.getEnergyStored();}
    @Override public long getMaxEnergyStored(){var be=core();return be==null?0:be.getMaxEnergyStored();}
    @Override public long getReceiveSpeed(){var be=core();return be==null?0:be.getReceiveSpeed();}
    @Override public void setEnergyStored(long value){var be=core();if(be!=null&&!level.isClientSide)be.setEnergyStored(value);}
    @Override public Priority getPriority(){return Priority.NORMAL;}
    @Override public long receiveEnergy(long amount,boolean simulate){var be=core();return be==null?0:be.receiveEnergy(amount,simulate);}
    @Override public boolean canReceive(){var be=core();return be!=null&&be.canReceive();}
    private void rebuildCaps(){power.invalidate();forge.invalidate();capsLive=true;generation++;boundCore=null;boundCoreGeneration=-1;power=LazyOptional.of(EnergyPort::new);forge=LazyOptional.of(()->new LongEnergyWrapper(power.orElseThrow(IllegalStateException::new),null));}
    @Override public void invalidateCaps(){capsLive=false;generation++;power.invalidate();forge.invalidate();super.invalidateCaps();}
    @Override public void reviveCaps(){super.reviveCaps();rebuildCaps();}
    @Override public void onLoad(){super.onLoad();ensureNode();}
    @Override public void onChunkUnloaded(){invalidateCaps();removeNode();super.onChunkUnloaded();}
    private void removeNode(){if(nodeAdded&&level instanceof ServerLevel server){EnergyNetworkManager.get(server).removeNode(worldPosition);nodeAdded=false;}}
    @Override public void setRemoved(){removeNode();super.setRemoved();}
    @Override protected void saveAdditional(CompoundTag tag){super.saveAdditional(tag);tag.putInt("icfLaserPartVersion",version);if(controller!=null)tag.putLong("controller",controller.asLong());if(kind!=null)tag.putString("original",kind.name());}
    @Override public void load(CompoundTag tag){super.load(tag);version=tag.getInt("icfLaserPartVersion");controller=tag.contains("controller")?BlockPos.of(tag.getLong("controller")):null;try{kind=IcfLaserComponentBlock.Kind.valueOf(tag.getString("original"));}catch(IllegalArgumentException invalid){kind=null;}}
    /** Both initial chunk data and ordinary block updates need the actual source owner/kind. */
    @Override public CompoundTag getUpdateTag(){return saveWithoutMetadata();}
    @Override public void handleUpdateTag(CompoundTag tag){if(level==null||level.isClientSide)load(tag);}
    @Override public net.minecraft.network.protocol.Packet<net.minecraft.network.protocol.game.ClientGamePacketListener> getUpdatePacket(){return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);}
    @Override public void onDataPacket(net.minecraft.network.Connection connection,net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket packet){if(level!=null&&level.isClientSide){var tag=com.hbm_m.platform.PlatformHooks.getItemTag(packet);if(tag!=null)handleUpdateTag(tag);}}
}
