package com.hbm_m.inventory.menu;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.icf.MachineIcfBlockEntity;
import com.hbm_m.inventory.ModItemStackHandlerContainer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
/** Original12machine+36player slots and16-block interaction range; lossless 64-bit telemetry. */
public final class IcfMenu extends AbstractContainerMenu{
    private final MachineIcfBlockEntity be;private final ContainerData data;
    public IcfMenu(int id,Inventory inventory,FriendlyByteBuf buffer){this(id,inventory,require(inventory,buffer),new SimpleContainerData(MachineIcfBlockEntity.DATA_COUNT));}
    public IcfMenu(int id,Inventory inventory,MachineIcfBlockEntity be){this(id,inventory,be,be.getData());}
    public IcfMenu(int id,Inventory inventory,MachineIcfBlockEntity be,ContainerData data){super(ModMenuTypes.ICF_MENU.get(),id);this.be=be;this.data=data;checkContainerDataCount(data,MachineIcfBlockEntity.DATA_COUNT);var handler=new ModItemStackHandlerContainer(be.getInventory(),be::setChanged);
        for(int i=0;i<12;i++){final int slot=i;int x=i<5?80+i*18:i==5?116:i==11?44:80+(i-6)*18,y=i<5?18:i==5?54:90;addSlot(new Slot(handler,i,x,y){@Override public boolean mayPlace(ItemStack stack){return slot!=5&&(slot<5||slot==11)&&be.getInventory().isItemValid(slot,stack);}@Override public int getMaxStackSize(){return slot==11?1:super.getMaxStackSize();}});}
        for(int row=0;row<3;row++)for(int col=0;col<9;col++)addSlot(new Slot(inventory,9+row*9+col,44+col*18,140+row*18));for(int col=0;col<9;col++)addSlot(new Slot(inventory,col,44+col*18,198));addDataSlots(data);
    }
    private static MachineIcfBlockEntity require(Inventory inventory,FriendlyByteBuf buffer){var pos=buffer.readBlockPos();if(inventory.player.level().getBlockEntity(pos) instanceof MachineIcfBlockEntity be)return be;throw new IllegalStateException("ICF vessel missing at "+pos);}
    public MachineIcfBlockEntity getBlockEntity(){return be;}public long getLaser(){return ContainerDataCodec.readLong(data,0);}public long getMaxLaser(){return ContainerDataCodec.readLong(data,4);}public long getHeat(){return ContainerDataCodec.readLong(data,8);}public long getHeatup(){return ContainerDataCodec.readLong(data,12);}public long getConsumption(){return ContainerDataCodec.readLong(data,16);}public long getOutput(){return ContainerDataCodec.readLong(data,20);}
    public long getGeneratedPower() { return ContainerDataCodec.readLong(data, 24); }
    public long getStoredPower() { return ContainerDataCodec.readLong(data, 28); }
    @Override public boolean stillValid(Player player){var level=be.getLevel();var pos=be.getBlockPos();return level==player.level()&&!player.isSpectator()&&!be.isRemoved()&&level.hasChunkAt(pos)&&level.getBlockEntity(pos)==be&&level.getBlockState(pos).is(ModBlocks.ICF.get())&&player.distanceToSqr(pos.getX()+.5,pos.getY()+.5,pos.getZ()+.5)<=256;}
    @Override public ItemStack quickMoveStack(Player player,int index){if(index<0||index>=slots.size())return ItemStack.EMPTY;var slot=slots.get(index);if(!slot.hasItem()||!slot.mayPickup(player))return ItemStack.EMPTY;var stack=slot.getItem();var copy=stack.copy();boolean moved=false;if(index<12)moved=moveItemStackTo(stack,12,slots.size(),true);else if(be.getInventory().isItemValid(11,stack))moved=moveItemStackTo(stack,11,12,false);else for(int target=0;target<5&&!moved;target++)if(be.getInventory().isItemValid(target,stack))moved=moveItemStackTo(stack,target,target+1,false);if(!moved||stack.getCount()==copy.getCount())return ItemStack.EMPTY;if(stack.isEmpty())slot.set(ItemStack.EMPTY);else slot.setChanged();slot.onTake(player,stack);return copy;}
}
