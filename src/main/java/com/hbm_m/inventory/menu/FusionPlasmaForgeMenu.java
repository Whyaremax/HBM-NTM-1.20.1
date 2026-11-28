package com.hbm_m.inventory.menu;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.fusion.MachineFusionPlasmaForgeBlockEntity;
import com.hbm_m.inventory.ModItemStackHandlerContainer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Original sixteen slots; four transparent pre-inventory pixels and two unused hotbar-gap pixels are omitted. */
public final class FusionPlasmaForgeMenu extends AbstractContainerMenu {
    private final MachineFusionPlasmaForgeBlockEntity be;
    private final ContainerData data;
    public FusionPlasmaForgeMenu(int id,Inventory inventory,FriendlyByteBuf buffer){this(id,inventory,require(inventory,buffer),new SimpleContainerData(16));}
    public FusionPlasmaForgeMenu(int id,Inventory inventory,MachineFusionPlasmaForgeBlockEntity be){this(id,inventory,be,be.getData());}
    public FusionPlasmaForgeMenu(int id,Inventory inventory,MachineFusionPlasmaForgeBlockEntity be,ContainerData data){
        super(ModMenuTypes.FUSION_PLASMA_FORGE_MENU.get(),id);this.be=be;this.data=data;checkContainerDataCount(data,16);
        var container=new ModItemStackHandlerContainer(be.getInventory(),be::setChanged);
        int[][] special={{152,82},{35,81},{98,116}};
        for(int index=0;index<16;index++){
            final int slot=index;int x=index<3?special[index][0]:index==15?116:8+(index-3)%3*18;int y=index<3?special[index][1]:index==15?36:18+(index-3)/3*18;
            addSlot(new Slot(container,index,x,y){@Override public boolean mayPlace(ItemStack stack){return slot!=15&&be.getInventory().isItemValid(slot,stack);}@Override public int getMaxStackSize(){return slot<2?1:super.getMaxStackSize();}});
        }
        for(int row=0;row<3;row++)for(int col=0;col<9;col++)addSlot(new Slot(inventory,9+row*9+col,8+col*18,158+row*18));
        for(int col=0;col<9;col++)addSlot(new Slot(inventory,col,8+col*18,214));addDataSlots(data);
    }
    private static MachineFusionPlasmaForgeBlockEntity require(Inventory inventory,FriendlyByteBuf buffer){var pos=buffer.readBlockPos();if(inventory.player.level().getBlockEntity(pos) instanceof MachineFusionPlasmaForgeBlockEntity be)return be;throw new IllegalStateException("Plasma forge missing at "+pos);}
    public MachineFusionPlasmaForgeBlockEntity getBlockEntity(){return be;}
    public long getEnergyStored(){return ContainerDataCodec.readLong(data,0);}
    public long getMaxEnergyStored(){return ContainerDataCodec.readLong(data,4);}
    public double getProgress(){return(data.get(8)&65535)/10000D;}
    public int getBooster(){return data.get(9)&65535;}
    public int getMaxBooster(){return data.get(10)&65535;}
    public boolean isActive(){return data.get(11)!=0;}
    public long getPlasma(){return ContainerDataCodec.readLong(data,12);}
    @Override public boolean stillValid(Player player){var level=be.getLevel();var pos=be.getBlockPos();return level==player.level()&&!be.isRemoved()&&level.hasChunkAt(pos)&&level.getBlockEntity(pos)==be&&level.getBlockState(pos).is(ModBlocks.PLASMA_FORGE.get())&&player.distanceToSqr(pos.getX()+.5,pos.getY()+.5,pos.getZ()+.5)<=1024;}
    @Override public ItemStack quickMoveStack(Player player,int index){
        if(index<0||index>=slots.size())return ItemStack.EMPTY;var slot=slots.get(index);if(!slot.hasItem()||!slot.mayPickup(player))return ItemStack.EMPTY;var stack=slot.getItem();var copy=stack.copy();boolean moved=false;
        if(index<16)moved=moveItemStackTo(stack,16,slots.size(),true);else for(int target=0;target<15&&!moved;target++)if(be.getInventory().isItemValid(target,stack))moved=moveItemStackTo(stack,target,target+1,false);
        if(!moved||stack.getCount()==copy.getCount())return ItemStack.EMPTY;if(stack.isEmpty())slot.set(ItemStack.EMPTY);else slot.setChanged();slot.onTake(player,stack);return copy;
    }
}
