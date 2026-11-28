package com.hbm_m.inventory.menu;
import com.hbm_m.blockentity.machines.MachineCokerBlockEntity;
import com.hbm_m.inventory.ModItemStackHandlerContainer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
/** Exact two original machine slots and36player positions, with lossless32bit TU telemetry. */
public final class MachineCokerMenu extends AbstractContainerMenu{
    private final MachineCokerBlockEntity be;private final ContainerData data;
    public MachineCokerMenu(int id,Inventory inv,FriendlyByteBuf buf){this(id,inv,require(inv,buf),new SimpleContainerData(8));}
    public MachineCokerMenu(int id,Inventory inv,MachineCokerBlockEntity be){this(id,inv,be,be.getData());}
    private MachineCokerMenu(int id,Inventory inv,MachineCokerBlockEntity be,ContainerData data){super(ModMenuTypes.COKER_MENU.get(),id);this.be=be;this.data=data;checkContainerDataCount(data,8);var handler=new ModItemStackHandlerContainer(be.getInventory(),be::setChanged);addSlot(new Slot(handler,0,35,72){@Override public boolean mayPlace(ItemStack s){return be.getInventory().isItemValid(0,s);}@Override public int getMaxStackSize(){return 1;}});addSlot(new Slot(handler,1,97,27){@Override public boolean mayPlace(ItemStack s){return false;}});for(int r=0;r<3;r++)for(int c=0;c<9;c++)addSlot(new Slot(inv,9+r*9+c,8+c*18,122+r*18));for(int c=0;c<9;c++)addSlot(new Slot(inv,c,8+c*18,180));addDataSlots(data);}
    private static MachineCokerBlockEntity require(Inventory inv,FriendlyByteBuf buf){var p=buf.readBlockPos();if(inv.player.level().getBlockEntity(p) instanceof MachineCokerBlockEntity be)return be;throw new IllegalStateException("Coker missing at "+p);}
    public MachineCokerBlockEntity getBlockEntity(){return be;}public int getProgress(){return ContainerDataCodec.readInt(data,0);}public int getMaxProgress(){return ContainerDataCodec.readInt(data,2);}public int getHeat(){return ContainerDataCodec.readInt(data,4);}public boolean isActive(){return data.get(6)!=0;}public boolean isRecoveryPaused(){return data.get(7)!=0;}
    @Override public boolean stillValid(Player p){return be.canPlayerAccess(p);}
    @Override public ItemStack quickMoveStack(Player p,int i){if(i<0||i>=slots.size())return ItemStack.EMPTY;var slot=slots.get(i);if(!slot.hasItem()||!slot.mayPickup(p))return ItemStack.EMPTY;var s=slot.getItem();var old=s.copy();boolean moved=i<2?moveItemStackTo(s,2,slots.size(),true):be.getInventory().isItemValid(0,s)&&moveItemStackTo(s,0,1,false);if(!moved||old.getCount()==s.getCount())return ItemStack.EMPTY;if(s.isEmpty())slot.set(ItemStack.EMPTY);else slot.setChanged();slot.onTake(p,s);return old;}
}
