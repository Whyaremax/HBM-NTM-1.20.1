package com.hbm_m.inventory.menu;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.fusion.MachineFusionTorusBlockEntity;
import com.hbm_m.inventory.ModItemStackHandlerContainer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Original three machine slots, with only the six-pixel blank inventory spacer removed. */
public final class FusionTorusMenu extends AbstractContainerMenu {
    private final MachineFusionTorusBlockEntity be;private final ContainerData data;
    public FusionTorusMenu(int id,Inventory inventory,FriendlyByteBuf buffer){this(id,inventory,require(inventory,buffer),new SimpleContainerData(13));}
    public FusionTorusMenu(int id,Inventory inventory,MachineFusionTorusBlockEntity be){this(id,inventory,be,be.getData());}
    public FusionTorusMenu(int id,Inventory inventory,MachineFusionTorusBlockEntity be,ContainerData data){
        super(ModMenuTypes.FUSION_TORUS_MENU.get(),id);this.be=be;this.data=data;checkContainerDataCount(data,13);var container=new ModItemStackHandlerContainer(be.getInventory(),be::setChanged);int[][] positions={{8,82},{71,81},{130,36}};
        for(int i=0;i<3;i++){final int slot=i;addSlot(new Slot(container,i,positions[i][0],positions[i][1]){@Override public boolean mayPlace(ItemStack stack){return slot<2&&be.getInventory().isItemValid(slot,stack);}@Override public int getMaxStackSize(){return slot<2?1:super.getMaxStackSize();}});}
        for(int row=0;row<3;row++)for(int col=0;col<9;col++)addSlot(new Slot(inventory,9+row*9+col,35+col*18,156+row*18));for(int col=0;col<9;col++)addSlot(new Slot(inventory,col,35+col*18,214));addDataSlots(data);
    }
    private static MachineFusionTorusBlockEntity require(Inventory inventory,FriendlyByteBuf buffer){var pos=buffer.readBlockPos();if(inventory.player.level().getBlockEntity(pos) instanceof MachineFusionTorusBlockEntity be)return be;throw new IllegalStateException("Fusion torus missing at "+pos);}
    public MachineFusionTorusBlockEntity getBlockEntity(){return be;}public long getEnergyStored(){return ContainerDataCodec.readLong(data,0);}public long getMaxEnergyStored(){return ContainerDataCodec.readLong(data,4);}public double getProgress(){return(data.get(8)&65535)/10000D;}public double getBonus(){return(data.get(9)&65535)/10000D;}public double getFuelConsumption(){return(data.get(10)&65535)/10000D;}public boolean isActive(){return data.get(11)!=0;}public int getConnectionMask(){return data.get(12)&15;}
    @Override public boolean stillValid(Player player){var level=be.getLevel();var pos=be.getBlockPos();return level==player.level()&&!be.isRemoved()&&level.hasChunkAt(pos)&&level.getBlockEntity(pos)==be&&level.getBlockState(pos).is(ModBlocks.TORUS.get())&&player.distanceToSqr(pos.getX()+.5,pos.getY()+.5,pos.getZ()+.5)<=1024;}
    @Override public ItemStack quickMoveStack(Player player,int index){if(index<0||index>=slots.size())return ItemStack.EMPTY;var slot=slots.get(index);if(!slot.hasItem()||!slot.mayPickup(player))return ItemStack.EMPTY;var stack=slot.getItem();var copy=stack.copy();boolean moved=false;if(index<3)moved=moveItemStackTo(stack,3,slots.size(),true);else for(int target=0;target<2&&!moved;target++)if(be.getInventory().isItemValid(target,stack))moved=moveItemStackTo(stack,target,target+1,false);if(!moved||stack.getCount()==copy.getCount())return ItemStack.EMPTY;if(stack.isEmpty())slot.set(ItemStack.EMPTY);else slot.setChanged();slot.onTake(player,stack);return copy;}
}
