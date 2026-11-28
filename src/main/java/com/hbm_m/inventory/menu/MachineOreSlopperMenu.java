package com.hbm_m.inventory.menu;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.MachineOreSlopperBlockEntity;
import com.hbm_m.inventory.ModItemStackHandlerContainer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Exact original11 machine slots; vanilla signed-short packets carry13 unsigned16-bit words. */
public final class MachineOreSlopperMenu extends AbstractContainerMenu {
    private final MachineOreSlopperBlockEntity blockEntity;
    private final ContainerData data;
    private static final int MACHINE_SLOTS=11;
    public MachineOreSlopperMenu(int id,Inventory inventory,FriendlyByteBuf buffer){this(id,inventory,require(inventory,buffer),new SimpleContainerData(13));}
    public MachineOreSlopperMenu(int id,Inventory inventory,MachineOreSlopperBlockEntity be){this(id,inventory,be,be.getData());}
    public MachineOreSlopperMenu(int id,Inventory inventory,MachineOreSlopperBlockEntity be,ContainerData data){
        super(ModMenuTypes.ORE_SLOPPER_MENU.get(),id);this.blockEntity=be;this.data=data;checkContainerDataCount(data,13);
        var container=new ModItemStackHandlerContainer(be.getInventory(),be::setChanged);
        int[][] positions={{8,72},{26,72},{71,27},{134,18},{152,18},{134,36},{152,36},{134,54},{152,54},{62,72},{80,72}};
        for(int i=0;i<MACHINE_SLOTS;i++){
            final int slot=i;
            addSlot(new Slot(container,slot,positions[i][0],positions[i][1]){
                @Override public boolean mayPlace(ItemStack stack){return slot<3||slot>8?be.getInventory().isItemValid(slot,stack):false;}
                @Override public int getMaxStackSize(){return slot==0||slot==1||slot>=9?1:super.getMaxStackSize();}
            });
        }
        for(int row=0;row<3;row++)for(int col=0;col<9;col++)addSlot(new Slot(inventory,9+row*9+col,8+col*18,122+row*18));
        for(int col=0;col<9;col++)addSlot(new Slot(inventory,col,8+col*18,180));
        addDataSlots(data);
    }
    private static MachineOreSlopperBlockEntity require(Inventory inventory,FriendlyByteBuf buffer){var pos=buffer.readBlockPos();if(inventory.player.level().getBlockEntity(pos) instanceof MachineOreSlopperBlockEntity be)return be;throw new IllegalStateException("Ore Slopper missing at "+pos);}
    public MachineOreSlopperBlockEntity getBlockEntity(){return blockEntity;}
    public int getProgress(){return ContainerDataCodec.readInt(data,0);}
    public int getMaxProgress(){return ContainerDataCodec.readInt(data,2);}
    public long getEnergyStored(){return ContainerDataCodec.readLong(data,4);}
    public long getMaxEnergyStored(){return ContainerDataCodec.readLong(data,8);}
    public boolean isActive(){return data.get(12)!=0;}
    @Override public boolean stillValid(Player player){var level=blockEntity.getLevel();var pos=blockEntity.getBlockPos();return level==player.level()&&!blockEntity.isRemoved()&&level.hasChunkAt(pos)&&level.getBlockEntity(pos)==blockEntity&&level.getBlockState(pos).is(ModBlocks.ORE_SLOPPER.get())&&player.distanceToSqr(pos.getX()+.5,pos.getY()+.5,pos.getZ()+.5)<=64;}
    @Override public ItemStack quickMoveStack(Player player,int index){
        if(index<0||index>=slots.size())return ItemStack.EMPTY;var slot=slots.get(index);if(!slot.hasItem()||!slot.mayPickup(player))return ItemStack.EMPTY;
        var stack=slot.getItem();var original=stack.copy();boolean moved;
        if(index<MACHINE_SLOTS)moved=moveItemStackTo(stack,MACHINE_SLOTS,slots.size(),true);
        else if(blockEntity.getInventory().isItemValid(2,stack))moved=moveItemStackTo(stack,2,3,false);
        else if(blockEntity.getInventory().isItemValid(9,stack))moved=moveItemStackTo(stack,9,11,false);
        else if(blockEntity.getInventory().isItemValid(1,stack))moved=moveItemStackTo(stack,1,2,false);
        else if(blockEntity.getInventory().isItemValid(0,stack))moved=moveItemStackTo(stack,0,1,false);
        else return ItemStack.EMPTY;
        if(!moved||stack.getCount()==original.getCount())return ItemStack.EMPTY;if(stack.isEmpty())slot.set(ItemStack.EMPTY);else slot.setChanged();slot.onTake(player,stack);return original;
    }
}
