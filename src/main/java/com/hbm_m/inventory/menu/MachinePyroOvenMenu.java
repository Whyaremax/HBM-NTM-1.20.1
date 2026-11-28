package com.hbm_m.inventory.menu;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.MachinePyroOvenBlockEntity;
import com.hbm_m.inventory.ModItemStackHandlerContainer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
/** Original six machine slots and 36 player slots; sixteen lossless short transport words. */
public final class MachinePyroOvenMenu extends AbstractContainerMenu {
 private final MachinePyroOvenBlockEntity be;private final ContainerData data;
 public MachinePyroOvenMenu(int id,Inventory inv,FriendlyByteBuf buf){this(id,inv,require(inv,buf),new SimpleContainerData(16));}
 public MachinePyroOvenMenu(int id,Inventory inv,MachinePyroOvenBlockEntity be){this(id,inv,be,be.getData());}
 private MachinePyroOvenMenu(int id,Inventory inv,MachinePyroOvenBlockEntity be,ContainerData data){super(ModMenuTypes.PYROOVEN_MENU.get(),id);this.be=be;this.data=data;checkContainerDataCount(data,16);var handler=new ModItemStackHandlerContainer(be.getInventory(),be::setChanged);int[][] xy={{152,72},{35,45},{89,45},{8,72},{71,72},{89,72}};for(int i=0;i<6;i++){final int slot=i;addSlot(new Slot(handler,i,xy[i][0],xy[i][1]){@Override public boolean mayPlace(ItemStack s){return slot!=2&&be.getInventory().isItemValid(slot,s);}@Override public int getMaxStackSize(){return slot==0||slot==3?1:super.getMaxStackSize();}});}for(int r=0;r<3;r++)for(int c=0;c<9;c++)addSlot(new Slot(inv,9+r*9+c,8+c*18,122+r*18));for(int c=0;c<9;c++)addSlot(new Slot(inv,c,8+c*18,180));addDataSlots(data);}
 private static MachinePyroOvenBlockEntity require(Inventory inv,FriendlyByteBuf buf){var pos=buf.readBlockPos();if(inv.player.level().getBlockEntity(pos) instanceof MachinePyroOvenBlockEntity be)return be;throw new IllegalStateException("Missing Pyro Oven at "+pos);}
 public MachinePyroOvenBlockEntity getBlockEntity(){return be;}public long getEnergyLong(){return ContainerDataCodec.readLong(data,0);}public long getMaxEnergyLong(){return ContainerDataCodec.readLong(data,4);}public int getProgressTicks(){return ContainerDataCodec.readInt(data,8);}public int getMaxProgress(){return ContainerDataCodec.readInt(data,10);}public long getConsumption(){return ContainerDataCodec.readLong(data,12);}
 @Override public boolean stillValid(Player player){var at=be.getBlockPos();var level=be.getLevel();return level==player.level()&&!player.isSpectator()&&!be.isRemoved()&&level.hasChunkAt(at)&&level.getBlockEntity(at)==be&&level.getBlockState(at).is(ModBlocks.PYROOVEN.get())&&player.distanceToSqr(at.getX()+.5,at.getY()+.5,at.getZ()+.5)<=64;}
 @Override public ItemStack quickMoveStack(Player player,int i){if(i<0||i>=slots.size())return ItemStack.EMPTY;var slot=slots.get(i);if(!slot.hasItem()||!slot.mayPickup(player))return ItemStack.EMPTY;var stack=slot.getItem();var old=stack.copy();boolean moved=false;if(i<6)moved=moveItemStackTo(stack,6,slots.size(),true);else for(int target:new int[]{0,3,4,5,1})if(!moved&&be.getInventory().isItemValid(target,stack))moved=moveItemStackTo(stack,target,target+1,false);if(!moved||old.getCount()==stack.getCount())return ItemStack.EMPTY;if(stack.isEmpty())slot.set(ItemStack.EMPTY);else slot.setChanged();slot.onTake(player,stack);return old;}
}
