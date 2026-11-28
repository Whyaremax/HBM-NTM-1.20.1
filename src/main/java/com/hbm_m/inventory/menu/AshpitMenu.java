package com.hbm_m.inventory.menu;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.MachineAshpitBlockEntity;
import com.hbm_m.inventory.ModItemStackHandlerContainer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
/** Original five take-only outputs; opening/closing the actual menu drives the source drawer animation. */
public final class AshpitMenu extends AbstractContainerMenu{
 private final MachineAshpitBlockEntity be;private final ContainerData data;
 public AshpitMenu(int id,Inventory inv,FriendlyByteBuf buf){this(id,inv,require(inv,buf),new SimpleContainerData(6));}
 public AshpitMenu(int id,Inventory inv,MachineAshpitBlockEntity be){this(id,inv,be,be.getData());}
 private AshpitMenu(int id,Inventory inv,MachineAshpitBlockEntity be,ContainerData data){super(ModMenuTypes.ASHPIT_MENU.get(),id);this.be=be;this.data=data;checkContainerDataCount(data,6);var handler=new ModItemStackHandlerContainer(be.getInventory(),be::setChanged);for(int i=0;i<5;i++)addSlot(new Slot(handler,i,AshpitLayout.outputX(i),AshpitLayout.OUTPUT_Y){@Override public boolean mayPlace(ItemStack stack){return false;}});for(int row=0;row<3;row++)for(int col=0;col<9;col++)addSlot(new Slot(inv,9+row*9+col,8+col*18,AshpitLayout.INVENTORY_Y+row*18));for(int col=0;col<9;col++)addSlot(new Slot(inv,col,8+col*18,AshpitLayout.HOTBAR_Y));addDataSlots(data);if(!inv.player.level().isClientSide)be.startOpen(inv.player);}
 private static MachineAshpitBlockEntity require(Inventory inv,FriendlyByteBuf buf){var pos=buf.readBlockPos();if(inv.player.level().getBlockEntity(pos) instanceof MachineAshpitBlockEntity be)return be;throw new IllegalStateException("Ashpit missing at "+pos);}
 public MachineAshpitBlockEntity getBlockEntity(){return be;}public int getPlayersUsing(){return data.get(0);}public boolean isFull(){return data.get(1)!=0;}public int getFlyRemainder(){return ContainerDataCodec.readInt(data,2);}public int getSootRemainder(){return ContainerDataCodec.readInt(data,4);}
 @Override public void removed(Player player){super.removed(player);if(!player.level().isClientSide)be.stopOpen(player);}
 @Override public boolean stillValid(Player player){var level=be.getLevel();var p=be.getBlockPos();return level==player.level()&&!player.isSpectator()&&!be.isRemoved()&&level.hasChunkAt(p)&&level.getBlockEntity(p)==be&&level.getBlockState(p).is(ModBlocks.ASHPIT.get())&&player.distanceToSqr(p.getX()+.5,p.getY()+.5,p.getZ()+.5)<=64;}
 @Override public ItemStack quickMoveStack(Player player,int index){if(index<0||index>=5)return ItemStack.EMPTY;var slot=slots.get(index);if(!slot.hasItem()||!slot.mayPickup(player))return ItemStack.EMPTY;var stack=slot.getItem();var copy=stack.copy();if(!moveItemStackTo(stack,5,slots.size(),true)||stack.getCount()==copy.getCount())return ItemStack.EMPTY;if(stack.isEmpty())slot.set(ItemStack.EMPTY);else slot.setChanged();slot.onTake(player,stack);return copy;}
}
