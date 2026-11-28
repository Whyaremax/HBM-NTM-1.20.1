package com.hbm_m.inventory.menu;

import com.hbm_m.blockentity.machines.MachineCatalyticReformerBlockEntity;
import com.hbm_m.inventory.ModItemStackHandlerContainer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;

/** Original eleven machine slots and thirty-six player slots, with lossless 1MHE transport. */
public final class MachineCatalyticReformerMenu extends AbstractContainerMenu {
    public static final int[][] SLOT_XY={{17,90},{35,90},{35,108},{107,90},{107,108},{125,90},{125,108},{143,90},{143,108},{17,108},{71,36}};
    private final MachineCatalyticReformerBlockEntity be;private final ContainerData data;
    public MachineCatalyticReformerMenu(int id,Inventory inv,FriendlyByteBuf buf){this(id,inv,require(inv,buf),new SimpleContainerData(10));}
    public MachineCatalyticReformerMenu(int id,Inventory inv,MachineCatalyticReformerBlockEntity be){this(id,inv,be,be.getData());}
    private MachineCatalyticReformerMenu(int id,Inventory inv,MachineCatalyticReformerBlockEntity be,ContainerData data){
        super(ModMenuTypes.CATALYTIC_REFORMER_MENU.get(),id);this.be=be;this.data=data;checkContainerDataCount(data,10);
        var handler=new ModItemStackHandlerContainer(be.getInventory(),be::setChanged);
        for(int i=0;i<11;i++){final int slot=i;addSlot(new Slot(handler,i,SLOT_XY[i][0],SLOT_XY[i][1]){
            @Override public boolean mayPlace(ItemStack stack){return be.getInventory().isItemValid(slot,stack);}
            @Override public int getMaxStackSize(){return slot==0||slot==9||slot==10?1:Math.min(super.getMaxStackSize(),be.getInventory().getSlotLimit(slot));}
        });}
        for(int row=0;row<3;row++)for(int col=0;col<9;col++)addSlot(new Slot(inv,9+row*9+col,8+col*18,156+row*18));
        for(int col=0;col<9;col++)addSlot(new Slot(inv,col,8+col*18,214));addDataSlots(data);
    }
    private static MachineCatalyticReformerBlockEntity require(Inventory inv,FriendlyByteBuf buf){var pos=buf.readBlockPos();if(inv.player.level().getBlockEntity(pos) instanceof MachineCatalyticReformerBlockEntity be)return be;throw new IllegalStateException("Missing Catalytic Reformer at "+pos);}
    public MachineCatalyticReformerBlockEntity getBlockEntity(){return be;}
    public long getEnergyLong(){return ContainerDataCodec.readLong(data,0);}public long getMaxEnergyLong(){return ContainerDataCodec.readLong(data,4);}
    public boolean isActive(){return data.get(8)!=0;}public boolean isRecoveryPaused(){return data.get(9)!=0;}
    @Override public boolean stillValid(Player player){return be.canPlayerAccess(player);}
    @Override public ItemStack quickMoveStack(Player player,int index){
        if(index<0||index>=slots.size())return ItemStack.EMPTY;var slot=slots.get(index);if(!slot.hasItem()||!slot.mayPickup(player))return ItemStack.EMPTY;var stack=slot.getItem();var before=stack.copy();boolean moved=false;
        if(index<11)moved=moveItemStackTo(stack,11,slots.size(),true);else for(int target:new int[]{0,9,10,1,3,5,7})if(!moved&&be.getInventory().isItemValid(target,stack))moved=moveItemStackTo(stack,target,target+1,false);
        if(!moved||before.getCount()==stack.getCount())return ItemStack.EMPTY;if(stack.isEmpty())slot.set(ItemStack.EMPTY);else slot.setChanged();slot.onTake(player,stack);return before;
    }
}
