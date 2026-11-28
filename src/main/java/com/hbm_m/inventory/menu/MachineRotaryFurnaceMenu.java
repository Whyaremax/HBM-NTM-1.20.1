package com.hbm_m.inventory.menu;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.MachineRotaryFurnaceBlockEntity;
import com.hbm_m.inventory.ModItemStackHandlerContainer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
/** Original three inputs, fluid identifier and solid-fuel slot; no invented electric battery. */
public final class MachineRotaryFurnaceMenu extends AbstractContainerMenu {
    private final MachineRotaryFurnaceBlockEntity be;private final ContainerData data;
    public MachineRotaryFurnaceMenu(int id,Inventory inventory,FriendlyByteBuf buffer){this(id,inventory,require(inventory,buffer),new SimpleContainerData(12));}
    public MachineRotaryFurnaceMenu(int id,Inventory inventory,MachineRotaryFurnaceBlockEntity be){this(id,inventory,be,be.getContainerData());}
    public MachineRotaryFurnaceMenu(int id,Inventory inventory,MachineRotaryFurnaceBlockEntity be,ContainerData data){
        super(ModMenuTypes.ROTARY_FURNACE_MENU.get(),id);this.be=be;this.data=data;checkContainerDataCount(data,12);var container=new ModItemStackHandlerContainer(be.getInventory(),be::setChanged);
        for(int i=0;i<5;i++){final int slot=i;int x=i<3?8+i*18:i==3?8:44,y=i<3?18:54;addSlot(new Slot(container,slot,x,y){@Override public boolean mayPlace(ItemStack stack){return be.getInventory().isItemValid(slot,stack);}@Override public int getMaxStackSize(){return slot==3?1:super.getMaxStackSize();}});}
        for(int y=0;y<3;y++)for(int x=0;x<9;x++)addSlot(new Slot(inventory,9+y*9+x,8+x*18,104+y*18));for(int x=0;x<9;x++)addSlot(new Slot(inventory,x,8+x*18,162));addDataSlots(data);
    }
    private static MachineRotaryFurnaceBlockEntity require(Inventory inventory,FriendlyByteBuf buffer){var pos=buffer.readBlockPos();if(inventory.player.level().getBlockEntity(pos) instanceof MachineRotaryFurnaceBlockEntity be)return be;throw new IllegalStateException("Missing rotary furnace at "+pos);}
    public MachineRotaryFurnaceBlockEntity getBlockEntity(){return be;}
    public int getProgress(){return data.get(0)&65535;}public int getMaxProgress(){return 10000;}public boolean isActive(){return data.get(1)!=0;}
    public int getBurnTime(){return ContainerDataCodec.readInt(data,2);}public int getMaxBurnTime(){return ContainerDataCodec.readInt(data,4);}public int getOutputAmount(){return ContainerDataCodec.readInt(data,8);}public boolean isRecoveryPaused(){return data.get(11)!=0;}
    public int getSteamRemainder(){return data.get(6)&65535;}public double getBurnHeat(){return(data.get(10)&65535)/1000D;}
    public com.hbm_m.inventory.material.MaterialType getOutputMaterial(){int id=data.get(7);return id==-1?null:com.hbm_m.inventory.material.MaterialType.byId(id&65535);}
    @Override public boolean stillValid(Player player){var level=be.getLevel();var pos=be.getBlockPos();return level==player.level()&&!be.isRemoved()&&level.hasChunkAt(pos)&&level.getBlockEntity(pos)==be&&level.getBlockState(pos).is(ModBlocks.ROTARY_FURNACE.get())&&player.distanceToSqr(pos.getX()+.5,pos.getY()+.5,pos.getZ()+.5)<=64;}
    @Override public ItemStack quickMoveStack(Player player,int index){if(index<0||index>=slots.size()||!slots.get(index).hasItem())return ItemStack.EMPTY;var slot=slots.get(index);var stack=slot.getItem();var original=stack.copy();
        boolean moved=index<5?moveItemStackTo(stack,5,slots.size(),true):be.getInventory().isItemValid(4,stack)?moveItemStackTo(stack,4,5,false):be.getInventory().isItemValid(3,stack)?moveItemStackTo(stack,3,4,false):moveItemStackTo(stack,0,3,false);
        if(!moved||stack.getCount()==original.getCount())return ItemStack.EMPTY;if(stack.isEmpty())slot.set(ItemStack.EMPTY);else slot.setChanged();slot.onTake(player,stack);return original;
    }
}
