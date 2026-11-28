package com.hbm_m.blockentity.machines;

import com.hbm_m.blockentity.BaseMachineBlockEntity;
import com.hbm_m.capability.ModCapabilities;
import com.hbm_m.interfaces.IMultiblockController;
import com.hbm_m.multiblock.PartRole;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import org.jetbrains.annotations.Nullable;

/** Shared cached physical ownership/lifetime rules, not a global pollution or inventory-hazard scanner. */
public abstract class AshFacilityBlockEntity extends BaseMachineBlockEntity {
    private record Member(BlockPos pos,PartRole role){}
    private BlockState checkedState;private long checkedAt=Long.MIN_VALUE;
    private List<Member> members=List.of();private List<BlockPos> chunks=List.of();
    protected boolean capsLive=true,loading,telemetryDirty;
    protected int capabilityGeneration;
    private boolean formed;
    private PortView root;
    private final Map<BlockPos,PortView> parts=new HashMap<>();
    protected AshFacilityBlockEntity(BlockEntityType<?> type,BlockPos pos,BlockState state,int slots){super(type,pos,state,slots,0,0,0);}
    protected abstract PortView newPortView(@Nullable UniversalMachinePartBlockEntity part);
    protected abstract boolean automationRole(PartRole role);
    protected abstract boolean partAllows(UniversalMachinePartBlockEntity part,@Nullable Direction side);
    protected abstract boolean coreAllows(@Nullable Direction side);
    protected final void rebuildPortViews(){capsLive=true;capabilityGeneration++;root=newPortView(null);parts.clear();}
    protected abstract class PortView {
        protected final int born=capabilityGeneration,partGeneration;
        protected final @Nullable UniversalMachinePartBlockEntity part;
        protected PortView(@Nullable UniversalMachinePartBlockEntity part){this.part=part;partGeneration=part==null?0:part.getCapabilityGeneration();}
        protected final boolean live(){return born==capabilityGeneration&&isFacilityReady()&&(part==null||!part.isRemoved()&&partGeneration==part.getCapabilityGeneration()&&level.hasChunkAt(part.getBlockPos())&&level.getBlockEntity(part.getBlockPos())==part&&worldPosition.equals(part.getControllerPos())&&automationRole(part.getPartRole()));}
        protected abstract <T> LazyOptional<T> capability(Capability<T> type);
        protected abstract void invalidate();
    }
    public final <T> LazyOptional<T> getCapabilityForPart(UniversalMachinePartBlockEntity part,Capability<T> type,@Nullable Direction side){
        if(!automationRole(part.getPartRole())||!worldPosition.equals(part.getControllerPos())||!partAllows(part,side))return LazyOptional.empty();
        var view=parts.get(part.getBlockPos());
        if(view==null||view.part!=part||view.partGeneration!=part.getCapabilityGeneration()){if(view!=null)view.invalidate();view=newPortView(part);parts.put(part.getBlockPos(),view);}
        return view.capability(type);
    }
    @Override public <T> LazyOptional<T> getMachineCapability(Capability<T> type,@Nullable Direction side){
        if(type==ForgeCapabilities.ENERGY||type==ModCapabilities.HBM_ENERGY_CONNECTOR||type==ModCapabilities.HBM_ENERGY_RECEIVER||type==ModCapabilities.HBM_ENERGY_PROVIDER)return LazyOptional.empty();
        if(type==ForgeCapabilities.ITEM_HANDLER||type==ForgeCapabilities.FLUID_HANDLER)return root!=null&&coreAllows(side)?root.capability(type):LazyOptional.empty();
        return super.getMachineCapability(type,side);
    }
    public final boolean isLoaded(){return capsLive&&!isRemoved()&&level!=null&&level.hasChunkAt(worldPosition)&&level.getBlockEntity(worldPosition)==this;}
    public final Direction getFacing(){return getBlockState().getValue(HorizontalDirectionalBlock.FACING);}
    public final boolean isFacilityReady(){
        if(!isLoaded()||!(getBlockState().getBlock() instanceof IMultiblockController block))return false;
        var state=getBlockState();
        if(checkedState!=state){checkedState=state;var helper=block.getStructureHelper();var facing=getFacing();
            members=helper.getStructureMap().keySet().stream().map(offset->new Member(helper.getRotatedPos(worldPosition,offset,facing),helper.resolvePartRole(offset,block))).toList();
            chunks=members.stream().map(m->new ChunkPos(m.pos())).distinct().map(p->new BlockPos(p.x<<4,worldPosition.getY(),p.z<<4)).toList();checkedAt=Long.MIN_VALUE;
        }
        for(var chunk:chunks)if(!level.hasChunkAt(chunk)){formed=false;checkedAt=Long.MIN_VALUE;return false;}
        long now=level.getGameTime();if(checkedAt==Long.MIN_VALUE||now<checkedAt||now-checkedAt>=20){checkedAt=now;formed=true;for(var member:members)if(!(level.getBlockEntity(member.pos()) instanceof UniversalMachinePartBlockEntity part)||!worldPosition.equals(part.getControllerPos())||part.getPartRole()!=member.role()){formed=false;break;}}
        return formed;
    }
    public final void refreshStructure(){checkedState=null;checkedAt=Long.MIN_VALUE;formed=false;}
    @Override public void setChanged(){super.setChanged();if(!loading)telemetryDirty=true;}
    @Override protected void setupFluidCapability(){}
    @Override public boolean canReceive(){return false;}@Override public boolean canExtract(){return false;}
    @Override public boolean canConnectEnergy(@Nullable Direction side){return false;}
    @Override public long receiveEnergy(long amount,boolean simulate){return 0;}@Override public long extractEnergy(long amount,boolean simulate){return 0;}
    @Override public void setEnergyStored(long amount){energy=capacity=0;}
    @Override public void invalidateCaps(){capsLive=false;capabilityGeneration++;if(root!=null)root.invalidate();for(var view:parts.values())view.invalidate();parts.clear();super.invalidateCaps();}
    @Override public void reviveCaps(){super.reviveCaps();rebuildPortViews();}
    @Override public void onChunkUnloaded(){invalidateCaps();super.onChunkUnloaded();}
    @Override public void dropInventoryContents(){if(level==null)return;for(int slot=0;slot<inventory.getSlots();slot++){var stack=inventory.getStackInSlot(slot);if(!stack.isEmpty()){var paid=stack.copy();inventory.setStackInSlot(slot,ItemStack.EMPTY);net.minecraft.world.Containers.dropItemStack(level,worldPosition.getX()+.5,worldPosition.getY()+.5,worldPosition.getZ()+.5,paid);}}}
    public net.minecraft.nbt.CompoundTag portableState(){var tag=saveWithoutMetadata();tag.remove("inventory");tag.putLong("energy",0);tag.putLong("capacity",0);return tag;}
}

