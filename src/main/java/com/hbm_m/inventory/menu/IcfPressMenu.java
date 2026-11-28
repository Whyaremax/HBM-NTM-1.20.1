package com.hbm_m.inventory.menu;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.MachineIcfPressBlockEntity;
import com.hbm_m.inventory.ModItemStackHandlerContainer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
/** Source8machine+36player slots; no fictional battery or electrical power. */
public final class IcfPressMenu extends AbstractContainerMenu{
    private final MachineIcfPressBlockEntity be;private final ContainerData data;
    public IcfPressMenu(int id,Inventory inventory,FriendlyByteBuf buffer){this(id,inventory,require(inventory,buffer),new SimpleContainerData(MachineIcfPressBlockEntity.DATA_COUNT));}
    public IcfPressMenu(int id,Inventory inventory,MachineIcfPressBlockEntity be){this(id,inventory,be,be.getData());}
    public IcfPressMenu(int id,Inventory inventory,MachineIcfPressBlockEntity be,ContainerData data){super(ModMenuTypes.ICF_PRESS_MENU.get(),id);this.be=be;this.data=data;checkContainerDataCount(data,MachineIcfPressBlockEntity.DATA_COUNT);var handler=new ModItemStackHandlerContainer(be.getInventory(),be::setChanged);int[][] positions={{98,18},{98,54},{8,18},{8,54},{62,54},{134,54},{62,18},{134,18}};for(int i=0;i<8;i++){final int slot=i;addSlot(new Slot(handler,i,positions[i][0],positions[i][1]){@Override public boolean mayPlace(ItemStack stack){return slot!=1&&slot!=3&&be.getInventory().isItemValid(slot,stack);}@Override public int getMaxStackSize(){return slot>=6?1:super.getMaxStackSize();}});}for(int row=0;row<3;row++)for(int col=0;col<9;col++)addSlot(new Slot(inventory,9+row*9+col,8+col*18,97+row*18));for(int col=0;col<9;col++)addSlot(new Slot(inventory,col,8+col*18,155));addDataSlots(data);}
    private static MachineIcfPressBlockEntity require(Inventory inventory,FriendlyByteBuf buffer){var pos=buffer.readBlockPos();if(inventory.player.level().getBlockEntity(pos) instanceof MachineIcfPressBlockEntity be)return be;throw new IllegalStateException("ICF pellet press missing at "+pos);}
    public MachineIcfPressBlockEntity getBlockEntity(){return be;}public int getMuon(){return data.get(0)&65535;}
    @Override public boolean stillValid(Player player){var level=be.getLevel();var pos=be.getBlockPos();return level==player.level()&&!player.isSpectator()&&!be.isRemoved()&&level.hasChunkAt(pos)&&level.getBlockEntity(pos)==be&&level.getBlockState(pos).is(ModBlocks.MACHINE_ICF_PRESS.get())&&player.distanceToSqr(pos.getX()+.5,pos.getY()+.5,pos.getZ()+.5)<=64;}
    @Override public ItemStack quickMoveStack(Player player,int index){if(index<0||index>=slots.size())return ItemStack.EMPTY;var slot=slots.get(index);if(!slot.hasItem()||!slot.mayPickup(player))return ItemStack.EMPTY;var stack=slot.getItem();var copy=stack.copy();boolean moved=false;if(index<8)moved=moveItemStackTo(stack,8,slots.size(),true);else for(int target:new int[]{0,6,7,2,4,5})if(!moved&&be.getInventory().isItemValid(target,stack))moved=moveItemStackTo(stack,target,target+1,false);if(!moved||stack.getCount()==copy.getCount())return ItemStack.EMPTY;if(stack.isEmpty())slot.set(ItemStack.EMPTY);else slot.setChanged();slot.onTake(player,stack);return copy;}
}
