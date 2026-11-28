package com.hbm_m.blockentity.machines.fusion;

import com.hbm_m.inventory.fluid.tank.FluidTank;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** Attachments have neither invented inventories nor FE conversion. */
public abstract class FusionAttachmentBlockEntity extends FusionMachineBlockEntity {
    private boolean connectedDisplay;
    protected FusionAttachmentBlockEntity(BlockEntityType<?> type,BlockPos pos,BlockState state){super(type,pos,state,0,0);}
    @Override public boolean isFacilityReady(){return checkUniversalStructure();}
    public boolean isConnected(){return level!=null&&(level.isClientSide?connectedDisplay:FusionNetworkCoordinator.isConnected(this));}
    @Override public void beginFusionTick(long time){
        boolean connected=FusionNetworkCoordinator.isConnected(this);
        if(connected!=connectedDisplay){connectedDisplay=connected;markFusionChanged();}
        if(networkDirty&&time%5==0){networkDirty=false;sendUpdateToClient();}
    }
    @Override public void saveAdditional(net.minecraft.nbt.CompoundTag tag){super.saveAdditional(tag);tag.putBoolean("fusionConnectedDisplay",connectedDisplay);}
    @Override public void load(net.minecraft.nbt.CompoundTag tag){super.load(tag);energy=capacity=0;connectedDisplay=tag.getBoolean("fusionConnectedDisplay");}
    @Override public <T> net.minecraftforge.common.util.LazyOptional<T> getMachineCapability(net.minecraftforge.common.capabilities.Capability<T> cap,net.minecraft.core.Direction side){
        if(cap==net.minecraftforge.common.capabilities.ForgeCapabilities.ENERGY
                ||cap==com.hbm_m.capability.ModCapabilities.HBM_ENERGY_CONNECTOR
                ||cap==com.hbm_m.capability.ModCapabilities.HBM_ENERGY_RECEIVER
                ||cap==com.hbm_m.capability.ModCapabilities.HBM_ENERGY_PROVIDER)return net.minecraftforge.common.util.LazyOptional.empty();
        return super.getMachineCapability(cap,side);
    }
    @Override protected Component getDefaultName(){return getBlockState().getBlock().getName();}
    @Override public Component getDisplayName(){return getDefaultName();}
    @Override protected boolean isItemValidForSlot(int slot,ItemStack stack){return false;}
    @Override public AbstractContainerMenu createMenu(int id,Inventory inventory,Player player){return null;}
    @Override public FluidTank[] getAllTanks(){return new FluidTank[0];}
    @Override public FluidTank[] getReceivingTanks(){return new FluidTank[0];}
    @Override public FluidTank[] getSendingTanks(){return new FluidTank[0];}
}
