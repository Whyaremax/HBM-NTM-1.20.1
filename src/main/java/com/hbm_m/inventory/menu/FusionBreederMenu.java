package com.hbm_m.inventory.menu;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.fusion.MachineFusionBreederBlockEntity;
import com.hbm_m.inventory.ModItemStackHandlerContainer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
/** Original three-slot fusion breeder with lossless double-word telemetry. */
public final class FusionBreederMenu extends AbstractContainerMenu{
    private final MachineFusionBreederBlockEntity be;private final ContainerData data;
    public FusionBreederMenu(int id,Inventory inventory,FriendlyByteBuf buffer){this(id,inventory,require(inventory,buffer),new SimpleContainerData(16));}
    public FusionBreederMenu(int id,Inventory inventory,MachineFusionBreederBlockEntity be){this(id,inventory,be,be.getData());}
    private FusionBreederMenu(int id,Inventory inventory,MachineFusionBreederBlockEntity be,ContainerData data){super(ModMenuTypes.FUSION_BREEDER_MENU.get(),id);checkContainerDataCount(data,16);this.be=be;this.data=data;var container=new ModItemStackHandlerContainer(be.getInventory(),be::setChanged);int[][] positions={{26,72},{48,45},{112,45}};for(int i=0;i<3;i++){final int slot=i;addSlot(new Slot(container,i,positions[i][0],positions[i][1]){@Override public boolean mayPlace(ItemStack stack){return slot<2&&be.getInventory().isItemValid(slot,stack);}@Override public int getMaxStackSize(){return slot==0?1:super.getMaxStackSize();}});}for(int row=0;row<3;row++)for(int col=0;col<9;col++)addSlot(new Slot(inventory,9+row*9+col,8+18*col,118+18*row));for(int col=0;col<9;col++)addSlot(new Slot(inventory,col,8+18*col,176));addDataSlots(data);}
    private static MachineFusionBreederBlockEntity require(Inventory inventory,FriendlyByteBuf buffer){var pos=buffer.readBlockPos();if(inventory.player.level().getBlockEntity(pos) instanceof MachineFusionBreederBlockEntity be)return be;throw new IllegalStateException("Fusion breeder missing at "+pos);}
    public MachineFusionBreederBlockEntity getBlockEntity(){return be;}public double getProgress(){return Double.longBitsToDouble(ContainerDataCodec.readLong(data,0));}public double getNeutronEnergy(){return Double.longBitsToDouble(ContainerDataCodec.readLong(data,4));}public double getCapacity(){return Double.longBitsToDouble(ContainerDataCodec.readLong(data,8));}public boolean isActive(){return data.get(12)!=0;}public boolean isRecoveryPaused(){return data.get(13)!=0;}public boolean isConnected(){return data.get(14)!=0;}public int getRecipeMode(){return data.get(15);}
    @Override public boolean stillValid(Player player){var level=be.getLevel();var pos=be.getBlockPos();return level==player.level()&&!be.isRemoved()&&level.hasChunkAt(pos)&&level.getBlockEntity(pos)==be&&level.getBlockState(pos).is(ModBlocks.BREEDER_FUSION.get())&&player.distanceToSqr(pos.getCenter())<=64;}
    @Override public ItemStack quickMoveStack(Player player,int index){if(!stillValid(player)||index<0||index>=slots.size())return ItemStack.EMPTY;var slot=slots.get(index);if(!slot.hasItem()||!slot.mayPickup(player))return ItemStack.EMPTY;var stack=slot.getItem();var copy=stack.copy();boolean moved=false;if(index<3)moved=moveItemStackTo(stack,3,slots.size(),true);else for(int target=0;target<2&&!moved;target++)if(be.getInventory().isItemValid(target,stack))moved=moveItemStackTo(stack,target,target+1,false);if(!moved||copy.getCount()==stack.getCount())return ItemStack.EMPTY;if(stack.isEmpty())slot.set(ItemStack.EMPTY);else slot.setChanged();slot.onTake(player,stack);return copy;}
}
