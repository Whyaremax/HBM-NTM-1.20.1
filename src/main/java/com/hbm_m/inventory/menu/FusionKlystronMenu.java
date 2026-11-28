package com.hbm_m.inventory.menu;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.fusion.MachineFusionKlystronBlockEntity;
import com.hbm_m.inventory.ModItemStackHandlerContainer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
public final class FusionKlystronMenu extends AbstractContainerMenu {
    private final MachineFusionKlystronBlockEntity be;private final ContainerData data;
    public FusionKlystronMenu(int id,Inventory inventory,FriendlyByteBuf buffer){this(id,inventory,require(inventory,buffer),new SimpleContainerData(16));}
    public FusionKlystronMenu(int id,Inventory inventory,MachineFusionKlystronBlockEntity be){this(id,inventory,be,be.getData());}
    public FusionKlystronMenu(int id,Inventory inventory,MachineFusionKlystronBlockEntity be,ContainerData data){super(ModMenuTypes.FUSION_KLYSTRON_MENU.get(),id);this.be=be;this.data=data;checkContainerDataCount(data,16);var container=new ModItemStackHandlerContainer(be.getInventory(),be::setChanged);addSlot(new Slot(container,0,8,72){@Override public boolean mayPlace(ItemStack stack){return be.getInventory().isItemValid(0,stack);}@Override public int getMaxStackSize(){return 1;}});for(int row=0;row<3;row++)for(int col=0;col<9;col++)addSlot(new Slot(inventory,9+row*9+col,17+col*18,118+row*18));for(int col=0;col<9;col++)addSlot(new Slot(inventory,col,17+col*18,176));addDataSlots(data);}
    private static MachineFusionKlystronBlockEntity require(Inventory inventory,FriendlyByteBuf buffer){var pos=buffer.readBlockPos();if(inventory.player.level().getBlockEntity(pos) instanceof MachineFusionKlystronBlockEntity be)return be;throw new IllegalStateException("Fusion klystron missing at "+pos);}
    public MachineFusionKlystronBlockEntity getBlockEntity(){return be;}public long getEnergyStored(){return ContainerDataCodec.readLong(data,0);}public long getMaxEnergyStored(){return ContainerDataCodec.readLong(data,4);}public long getOutputTarget(){return ContainerDataCodec.readLong(data,8);}public long getOutput(){return ContainerDataCodec.readLong(data,12);}
    @Override public boolean stillValid(Player player){var level=be.getLevel();var pos=be.getBlockPos();return level==player.level()&&!be.isRemoved()&&level.hasChunkAt(pos)&&level.getBlockEntity(pos)==be&&level.getBlockState(pos).is(ModBlocks.KLYSTRON.get())&&player.distanceToSqr(pos.getX()+.5,pos.getY()+.5,pos.getZ()+.5)<=64;}
    @Override public ItemStack quickMoveStack(Player player,int index){if(index<0||index>=slots.size())return ItemStack.EMPTY;var slot=slots.get(index);if(!slot.hasItem())return ItemStack.EMPTY;var stack=slot.getItem();var copy=stack.copy();boolean moved=index==0?moveItemStackTo(stack,1,slots.size(),true):be.getInventory().isItemValid(0,stack)&&moveItemStackTo(stack,0,1,false);if(!moved||stack.getCount()==copy.getCount())return ItemStack.EMPTY;if(stack.isEmpty())slot.set(ItemStack.EMPTY);else slot.setChanged();slot.onTake(player,stack);return copy;}
}
