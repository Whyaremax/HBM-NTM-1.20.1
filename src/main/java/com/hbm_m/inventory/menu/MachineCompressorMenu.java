package com.hbm_m.inventory.menu;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.MachineCompressorBlockEntity;
import com.hbm_m.inventory.ModItemStackHandlerContainer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Source four machine slots and all36 player slots; thirteen unsigned-short telemetry words. */
public final class MachineCompressorMenu extends AbstractContainerMenu {
    private final MachineCompressorBlockEntity be;
    private final ContainerData data;
    public MachineCompressorMenu(int id,Inventory inventory,FriendlyByteBuf buffer){this(id,inventory,require(inventory,buffer),new SimpleContainerData(13));}
    public MachineCompressorMenu(int id,Inventory inventory,MachineCompressorBlockEntity be){this(id,inventory,be,be.getData());}
    public MachineCompressorMenu(int id,Inventory inventory,MachineCompressorBlockEntity be,ContainerData data){
        super(ModMenuTypes.COMPRESSOR_MENU.get(),id);this.be=be;this.data=data;checkContainerDataCount(data,13);
        var container=new ModItemStackHandlerContainer(be.getInventory(),be::setChanged);int[][] positions={{17,72},{152,72},{52,72},{70,72}};
        for(int i=0;i<4;i++){final int slot=i;addSlot(new Slot(container,slot,positions[i][0],positions[i][1]){
            @Override public boolean mayPlace(ItemStack stack){return be.getInventory().isItemValid(slot,stack);}
            @Override public int getMaxStackSize(){return 1;}
        });}
        for(int row=0;row<3;row++)for(int col=0;col<9;col++)addSlot(new Slot(inventory,9+row*9+col,8+col*18,122+row*18));
        for(int col=0;col<9;col++)addSlot(new Slot(inventory,col,8+col*18,180));addDataSlots(data);
    }
    private static MachineCompressorBlockEntity require(Inventory inventory,FriendlyByteBuf buffer){var pos=buffer.readBlockPos();if(inventory.player.level().getBlockEntity(pos) instanceof MachineCompressorBlockEntity be)return be;throw new IllegalStateException("Compressor missing at "+pos);}
    public MachineCompressorBlockEntity getBlockEntity(){return be;}
    public int getProgress(){return ContainerDataCodec.readInt(data,0);}
    public int getMaxProgress(){return ContainerDataCodec.readInt(data,2);}
    public long getEnergyStored(){return ContainerDataCodec.readLong(data,4);}
    public long getMaxEnergyStored(){return ContainerDataCodec.readLong(data,8);}
    public boolean isActive(){return data.get(12)!=0;}
    @Override public boolean stillValid(Player player){var level=be.getLevel();var pos=be.getBlockPos();return level==player.level()&&!be.isRemoved()&&level.hasChunkAt(pos)&&level.getBlockEntity(pos)==be&&level.getBlockState(pos).is(ModBlocks.COMPRESSOR.get())&&player.distanceToSqr(pos.getX()+.5,pos.getY()+.5,pos.getZ()+.5)<=64;}
    @Override public ItemStack quickMoveStack(Player player,int index){
        if(index<0||index>=slots.size())return ItemStack.EMPTY;var slot=slots.get(index);if(!slot.hasItem()||!slot.mayPickup(player))return ItemStack.EMPTY;var stack=slot.getItem();var before=stack.copy();boolean moved=false;
        if(index<4)moved=moveItemStackTo(stack,4,slots.size(),true);else for(int target=0;target<4&&!moved;target++)if(be.getInventory().isItemValid(target,stack))moved=moveItemStackTo(stack,target,target+1,false);
        if(!moved||stack.getCount()==before.getCount())return ItemStack.EMPTY;if(stack.isEmpty())slot.set(ItemStack.EMPTY);else slot.setChanged();slot.onTake(player,stack);return before;
    }
}
