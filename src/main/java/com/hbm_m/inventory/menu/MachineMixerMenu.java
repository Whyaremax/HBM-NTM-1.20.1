package com.hbm_m.inventory.menu;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.MachineMixerBlockEntity;
import com.hbm_m.inventory.ModItemStackHandlerContainer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
/** Original5machine+36player slots; reserved upgrades recover legacy items without claiming effects. */
public final class MachineMixerMenu extends AbstractContainerMenu{
    private final MachineMixerBlockEntity be;private final ContainerData data;
    public MachineMixerMenu(int id,Inventory inventory,FriendlyByteBuf buffer){this(id,inventory,require(inventory,buffer),new SimpleContainerData(12));}
    public MachineMixerMenu(int id,Inventory inventory,MachineMixerBlockEntity be){this(id,inventory,be,be.getContainerData());}
    public MachineMixerMenu(int id,Inventory inventory,MachineMixerBlockEntity be,ContainerData data){super(ModMenuTypes.MIXER_MENU.get(),id);this.be=be;this.data=data;checkContainerDataCount(data,12);var handler=new ModItemStackHandlerContainer(be.getInventory(),be::setChanged);var positions=MixerLayout.SLOTS;for(int i=0;i<5;i++){final int slot=i;addSlot(new Slot(handler,i,positions.get(i).x(),positions.get(i).y()){@Override public boolean mayPlace(ItemStack stack){return slot<3&&be.getInventory().isItemValid(slot,stack);}@Override public int getMaxStackSize(){return slot==0||slot==2?1:super.getMaxStackSize();}});}for(int row=0;row<3;row++)for(int col=0;col<9;col++)addSlot(new Slot(inventory,9+row*9+col,8+col*18,122+row*18));for(int col=0;col<9;col++)addSlot(new Slot(inventory,col,8+col*18,180));addDataSlots(data);}
    public static MachineMixerMenu create(int id,Inventory inventory,MachineMixerBlockEntity be){return new MachineMixerMenu(id,inventory,be);}
    private static MachineMixerBlockEntity require(Inventory inventory,FriendlyByteBuf buffer){var at=buffer.readBlockPos();if(inventory.player.level().getBlockEntity(at) instanceof MachineMixerBlockEntity be)return be;throw new IllegalStateException("Mixer missing at "+at);}
    public MachineMixerBlockEntity getBlockEntity(){return be;}public int getProgress(){return ContainerDataCodec.readInt(data,0);}public int getMaxProgress(){return ContainerDataCodec.readInt(data,2);}public long getEnergyLong(){return ContainerDataCodec.readLong(data,4);}public long getMaxEnergyLong(){return ContainerDataCodec.readLong(data,8);}public int getScaledProgress(int scale){return getMaxProgress()<=0?0:(int)Math.min(scale,(long)getProgress()*scale/getMaxProgress());}
    @Override public boolean stillValid(Player player){var level=be.getLevel();var at=be.getBlockPos();return level==player.level()&&!player.isSpectator()&&!be.isRemoved()&&level.hasChunkAt(at)&&level.getBlockEntity(at)==be&&level.getBlockState(at).is(ModBlocks.MIXER.get())&&player.distanceToSqr(at.getX()+.5,at.getY()+.5,at.getZ()+.5)<=64;}
    @Override public ItemStack quickMoveStack(Player player,int index){if(index<0||index>=slots.size())return ItemStack.EMPTY;var slot=slots.get(index);if(!slot.hasItem()||!slot.mayPickup(player))return ItemStack.EMPTY;var stack=slot.getItem();var copy=stack.copy();boolean moved=false;if(index<5)moved=moveItemStackTo(stack,5,slots.size(),true);else for(int target:new int[]{0,2,1})if(!moved&&be.getInventory().isItemValid(target,stack))moved=moveItemStackTo(stack,target,target+1,false);if(!moved||stack.getCount()==copy.getCount())return ItemStack.EMPTY;if(stack.isEmpty())slot.set(ItemStack.EMPTY);else slot.setChanged();slot.onTake(player,stack);return copy;}
}
