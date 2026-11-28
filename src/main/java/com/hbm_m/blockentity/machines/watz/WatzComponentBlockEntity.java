package com.hbm_m.blockentity.machines.watz;

import com.hbm_m.blockentity.ExternalMachineBlockEntity;

import com.hbm_m.api.fluids.IFluidConnectorMK2;
import com.hbm_m.block.machines.WatzComponentBlock;
import com.hbm_m.blockentity.ModBlockEntities;
import com.hbm_m.blockentity.machines.MachineWatzPowerplantBlockEntity;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.IItemHandler;
import org.jetbrains.annotations.Nullable;

/** Non-ticking ownership/paid-bolt record; only original outward ports expose automation. */
public final class WatzComponentBlockEntity extends ExternalMachineBlockEntity implements IFluidConnectorMK2 {
    private @Nullable BlockPos controller;
    private int paidBolts,generation;
    private boolean capsLive=true;
    private @Nullable MachineWatzPowerplantBlockEntity cachedOwner;
    private int ownerGeneration=-1;
    private LazyOptional<IFluidHandler> fluids=LazyOptional.empty();
    private LazyOptional<IItemHandler> items=LazyOptional.empty();
    public WatzComponentBlockEntity(BlockPos pos,BlockState state){super(ModBlockEntities.WATZ_COMPONENT_BE.get(),pos,state);rebuild();}
    public @Nullable BlockPos getControllerPos(){return controller;}
    public void setControllerPos(@Nullable BlockPos pos){if(java.util.Objects.equals(controller,pos))return;controller=pos==null?null:pos.immutable();refresh();setChanged();}
    public int getPaidBolts(){return paidBolts;}
    public void setPaidBolts(int amount){paidBolts=Math.max(0,Math.min(4,amount));setChanged();}
    public int takePaidBolts(){int amount=paidBolts;paidBolts=0;setChanged();return amount;}
    public @Nullable MachineWatzPowerplantBlockEntity getController(){
        return controller!=null&&level!=null&&level.hasChunkAt(controller)&&level.getBlockEntity(controller) instanceof MachineWatzPowerplantBlockEntity be?be:null;
    }
    private @Nullable Direction outward(){
        if(controller==null)return null;var local=worldPosition.subtract(controller);
        boolean radial=local.getX()==0&&local.getZ()==0||Math.abs(local.getX())==2&&local.getZ()==0||Math.abs(local.getZ())==2&&local.getX()==0;
        return !radial?null:local.getY()==2?Direction.UP:local.getY()==0?Direction.DOWN:null;
    }
    private boolean live(int created,MachineWatzPowerplantBlockEntity owner,int rootGeneration){
        return capsLive&&created==generation&&!isRemoved()&&level!=null&&level.hasChunkAt(worldPosition)
                &&getController()==owner&&owner.getCapabilityGeneration()==rootGeneration&&owner.isAssembled()&&owner.getFailureId()==null;
    }
    @Override public boolean canConnect(Fluid fluid,Direction side){var direction=outward();var owner=getController();return direction!=null&&(side==null||side==direction)&&owner!=null&&owner.canConnect(fluid,side);}
    private void checkOwner(){var owner=getController();int next=owner==null?-1:owner.getCapabilityGeneration();if(owner!=cachedOwner||next!=ownerGeneration){refresh();cachedOwner=owner;ownerGeneration=next;}}
    private void refresh(){generation++;fluids.invalidate();items.invalidate();rebuild();}
    private void rebuild(){fluids=LazyOptional.of(FluidPort::new);items=LazyOptional.of(ItemPort::new);}
    private abstract class Port {
        final int created=generation;
        final MachineWatzPowerplantBlockEntity owner=getController();
        final int rootGeneration=owner==null?-1:owner.getCapabilityGeneration();
        boolean live(){return owner!=null&&WatzComponentBlockEntity.this.live(created,owner,rootGeneration);}
    }
    private final class ItemPort extends Port implements IItemHandler {
        private IItemHandler handler(){return owner.getAutomationItems();}
        @Override public int getSlots(){return 24;}
        @Override public ItemStack getStackInSlot(int slot){return live()?handler().getStackInSlot(slot):ItemStack.EMPTY;}
        @Override public int getSlotLimit(int slot){return 1;}
        @Override public boolean isItemValid(int slot,ItemStack stack){return live()&&handler().isItemValid(slot,stack);}
        @Override public ItemStack insertItem(int slot,ItemStack stack,boolean simulate){return live()?handler().insertItem(slot,stack,simulate):stack;}
        @Override public ItemStack extractItem(int slot,int amount,boolean simulate){return live()?handler().extractItem(slot,amount,simulate):ItemStack.EMPTY;}
    }
    private final class FluidPort extends Port implements IFluidHandler {
        final boolean top=outward()==Direction.UP;
        private IFluidHandler handler(){return owner.getPortFluids(top);}
        @Override public int getTanks(){return live()?handler().getTanks():0;}
        @Override public FluidStack getFluidInTank(int tank){return live()?handler().getFluidInTank(tank):FluidStack.EMPTY;}
        @Override public int getTankCapacity(int tank){return live()?handler().getTankCapacity(tank):0;}
        @Override public boolean isFluidValid(int tank,FluidStack stack){return live()&&handler().isFluidValid(tank,stack);}
        @Override public int fill(FluidStack stack,FluidAction action){return live()?handler().fill(stack,action):0;}
        @Override public FluidStack drain(FluidStack stack,FluidAction action){return live()?handler().drain(stack,action):FluidStack.EMPTY;}
        @Override public FluidStack drain(int amount,FluidAction action){return live()?handler().drain(amount,action):FluidStack.EMPTY;}
    }
    @Override public <T> LazyOptional<T> getMachineCapability(Capability<T> capability,@Nullable Direction side){
        var direction=outward();if(direction==null||side!=null&&side!=direction)return LazyOptional.empty();checkOwner();
        if(capability==ForgeCapabilities.FLUID_HANDLER)return fluids.cast();if(capability==ForgeCapabilities.ITEM_HANDLER)return items.cast();return LazyOptional.empty();
    }
    @Override public void invalidateCaps(){capsLive=false;generation++;fluids.invalidate();items.invalidate();super.invalidateCaps();}
    @Override public void reviveCaps(){super.reviveCaps();capsLive=true;refresh();}
    /** Called only by the saved failure product cursor, never by ordinary dismantling. */
    public void detachForFailure(UUID id){
        var owner=getController();if(owner!=null&&owner.getFailureId()!=null&&!id.equals(owner.getFailureId()))return;
        setControllerPos(null);
        if(level!=null&&getBlockState().hasProperty(WatzComponentBlock.ASSEMBLED))level.setBlock(worldPosition,getBlockState().setValue(WatzComponentBlock.ASSEMBLED,false),3);
    }
    @Override protected void saveAdditional(CompoundTag tag){super.saveAdditional(tag);if(controller!=null)tag.putLong("WatzOwner",controller.asLong());tag.putInt("PaidWatzBolts",paidBolts);}
    @Override public void load(CompoundTag tag){super.load(tag);controller=tag.contains("WatzOwner")?BlockPos.of(tag.getLong("WatzOwner")):null;paidBolts=Math.max(0,Math.min(4,tag.getInt("PaidWatzBolts")));refresh();}
    @Override public CompoundTag getUpdateTag(){return saveWithoutMetadata();}
    @Override public @Nullable ClientboundBlockEntityDataPacket getUpdatePacket(){return ClientboundBlockEntityDataPacket.create(this);}
}
