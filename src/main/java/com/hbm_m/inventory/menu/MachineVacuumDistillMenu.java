package com.hbm_m.inventory.menu;
import com.hbm_m.blockentity.machines.MachineVacuumDistillBlockEntity;
import com.hbm_m.inventory.ModItemStackHandlerContainer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
/** Source 12+36 positions; retired pressure-canister slots cannot accept new items. */
public final class MachineVacuumDistillMenu extends AbstractContainerMenu{
 private final MachineVacuumDistillBlockEntity be;private final ContainerData data;
 private static final int[][] POS={{26,90},{44,90},{44,108},{80,90},{80,108},{98,90},{98,108},{116,90},{116,108},{134,90},{134,108},{26,108}};
 private static final int[] ROUTING={0,11,3,5,7,9};
 public MachineVacuumDistillMenu(int id,Inventory inv,FriendlyByteBuf buf){this(id,inv,require(inv,buf),new SimpleContainerData(10));}
 public MachineVacuumDistillMenu(int id,Inventory inv,MachineVacuumDistillBlockEntity be){this(id,inv,be,be.getData());}
 private MachineVacuumDistillMenu(int id,Inventory inv,MachineVacuumDistillBlockEntity be,ContainerData data){super(ModMenuTypes.VACUUM_DISTILL_MENU.get(),id);this.be=be;this.data=data;checkContainerDataCount(data,10);var handler=new ModItemStackHandlerContainer(be.getInventory(),be::setChanged);for(int i=0;i<12;i++){final int index=i;addSlot(new Slot(handler,i,POS[i][0],POS[i][1]){@Override public boolean mayPlace(ItemStack stack){return be.getInventory().isItemValid(index,stack);}@Override public int getMaxStackSize(){return index==11?1:super.getMaxStackSize();}});}for(int r=0;r<3;r++)for(int c=0;c<9;c++)addSlot(new Slot(inv,9+r*9+c,8+c*18,156+r*18));for(int c=0;c<9;c++)addSlot(new Slot(inv,c,8+c*18,214));addDataSlots(data);}
 private static MachineVacuumDistillBlockEntity require(Inventory inv,FriendlyByteBuf buf){var pos=buf.readBlockPos();if(inv.player.level().getBlockEntity(pos) instanceof MachineVacuumDistillBlockEntity be)return be;throw new IllegalStateException("VacuumDistill missing at "+pos);}
 public MachineVacuumDistillBlockEntity getBlockEntity(){return be;}public long getEnergyLong(){return ContainerDataCodec.readLong(data,0);}public long getMaxEnergyLong(){return ContainerDataCodec.readLong(data,4);}public boolean isActive(){return data.get(8)!=0;}public boolean isRecoveryPaused(){return data.get(9)!=0;}
 @Override public boolean stillValid(Player player){return be.canPlayerAccess(player);}
 @Override public ItemStack quickMoveStack(Player player,int index){if(index<0||index>=slots.size())return ItemStack.EMPTY;var slot=slots.get(index);if(!slot.hasItem()||!slot.mayPickup(player))return ItemStack.EMPTY;var stack=slot.getItem();var original=stack.copy();boolean moved=false;if(index<12)moved=moveItemStackTo(stack,12,slots.size(),true);else for(int target:ROUTING)if(slots.get(target).mayPlace(stack)&&moveItemStackTo(stack,target,target+1,false)){moved=true;break;}if(!moved||original.getCount()==stack.getCount())return ItemStack.EMPTY;if(stack.isEmpty())slot.set(ItemStack.EMPTY);else slot.setChanged();slot.onTake(player,stack);return original;}
 public static boolean deprecated(int index){return index==1||index==2;}
}

