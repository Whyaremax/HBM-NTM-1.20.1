package com.hbm_m.inventory.menu;
import com.hbm_m.blockentity.machines.MachineHydrotreaterBlockEntity;
import com.hbm_m.inventory.ModItemStackHandlerContainer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
/** Source 11+36 positions; retired pressure-canister slots cannot accept new items. */
public final class MachineHydrotreaterMenu extends AbstractContainerMenu{
 private final MachineHydrotreaterBlockEntity be;private final ContainerData data;
 private static final int[][] POS={{17,90},{35,90},{35,108},{53,90},{53,108},{125,90},{125,108},{143,90},{143,108},{17,108},{89,36}};
 private static final int[] ROUTING={0,9,10,1,5,7};
 public MachineHydrotreaterMenu(int id,Inventory inv,FriendlyByteBuf buf){this(id,inv,require(inv,buf),new SimpleContainerData(10));}
 public MachineHydrotreaterMenu(int id,Inventory inv,MachineHydrotreaterBlockEntity be){this(id,inv,be,be.getData());}
 private MachineHydrotreaterMenu(int id,Inventory inv,MachineHydrotreaterBlockEntity be,ContainerData data){super(ModMenuTypes.HYDROTREATER_MENU.get(),id);this.be=be;this.data=data;checkContainerDataCount(data,10);var handler=new ModItemStackHandlerContainer(be.getInventory(),be::setChanged);for(int i=0;i<11;i++){final int index=i;addSlot(new Slot(handler,i,POS[i][0],POS[i][1]){@Override public boolean mayPlace(ItemStack stack){return be.getInventory().isItemValid(index,stack);}@Override public int getMaxStackSize(){return index==9||index==10?1:super.getMaxStackSize();}});}for(int r=0;r<3;r++)for(int c=0;c<9;c++)addSlot(new Slot(inv,9+r*9+c,8+c*18,156+r*18));for(int c=0;c<9;c++)addSlot(new Slot(inv,c,8+c*18,214));addDataSlots(data);}
 private static MachineHydrotreaterBlockEntity require(Inventory inv,FriendlyByteBuf buf){var pos=buf.readBlockPos();if(inv.player.level().getBlockEntity(pos) instanceof MachineHydrotreaterBlockEntity be)return be;throw new IllegalStateException("Hydrotreater missing at "+pos);}
 public MachineHydrotreaterBlockEntity getBlockEntity(){return be;}public long getEnergyLong(){return ContainerDataCodec.readLong(data,0);}public long getMaxEnergyLong(){return ContainerDataCodec.readLong(data,4);}public boolean isActive(){return data.get(8)!=0;}public boolean isRecoveryPaused(){return data.get(9)!=0;}
 @Override public boolean stillValid(Player player){return be.canPlayerAccess(player);}
 @Override public ItemStack quickMoveStack(Player player,int index){if(index<0||index>=slots.size())return ItemStack.EMPTY;var slot=slots.get(index);if(!slot.hasItem()||!slot.mayPickup(player))return ItemStack.EMPTY;var stack=slot.getItem();var original=stack.copy();boolean moved=false;if(index<11)moved=moveItemStackTo(stack,11,slots.size(),true);else for(int target:ROUTING)if(slots.get(target).mayPlace(stack)&&moveItemStackTo(stack,target,target+1,false)){moved=true;break;}if(!moved||original.getCount()==stack.getCount())return ItemStack.EMPTY;if(stack.isEmpty())slot.set(ItemStack.EMPTY);else slot.setChanged();slot.onTake(player,stack);return original;}
 public static boolean deprecated(int index){return index==3||index==4;}
}

