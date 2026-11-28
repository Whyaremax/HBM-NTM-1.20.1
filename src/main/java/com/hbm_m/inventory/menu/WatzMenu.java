package com.hbm_m.inventory.menu;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.MachineWatzPowerplantBlockEntity;
import com.hbm_m.inventory.ModItemStackHandlerContainer;
import com.hbm_m.item.industrial.WatzPelletItem;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
/** Original clipped-circle24-slot reactor inventory, lossless heat and IEEE754 flux transport. */
public final class WatzMenu extends AbstractContainerMenu {
    private final MachineWatzPowerplantBlockEntity be;
    private final ContainerData data;
    public WatzMenu(int id,Inventory inventory,FriendlyByteBuf buffer){this(id,inventory,require(inventory,buffer),new SimpleContainerData(8));}
    public WatzMenu(int id,Inventory inventory,MachineWatzPowerplantBlockEntity be){this(id,inventory,be,be.getContainerData());}
    public WatzMenu(int id,Inventory inventory,MachineWatzPowerplantBlockEntity be,ContainerData data){
        super(ModMenuTypes.WATZ_MENU.get(),id);this.be=be;this.data=data;checkContainerDataCount(data,8);var handler=be.getInventory();var container=new ModItemStackHandlerContainer(handler,be::setChanged);int index=0;
        for(int y=0;y<6;y++)for(int x=0;x<6;x++)if(StorageDrumLayout.isMachineSlot(x,y)){final int slot=index++;
            addSlot(new Slot(container,slot,17+x*18,8+y*18){
                @Override public int getMaxStackSize(){return 1;}
                @Override public boolean mayPlace(ItemStack stack){return handler.isItemValid(slot,stack);}
                @Override public boolean mayPickup(Player player){return be.getFailureId()==null&&(getItem().getItem() instanceof WatzPelletItem pellet && pellet.state()==WatzPelletItem.State.DEPLETED || be.safeRecovery());}
            });}
        if(index!=24)throw new IllegalStateException("WATZ original inventory layout changed");
        for(int y=0;y<3;y++)for(int x=0;x<9;x++)addSlot(new Slot(inventory,9+y*9+x,8+x*18,147+y*18));
        for(int x=0;x<9;x++)addSlot(new Slot(inventory,x,8+x*18,205));addDataSlots(data);
    }
    private static MachineWatzPowerplantBlockEntity require(Inventory inventory,FriendlyByteBuf buffer){var pos=buffer.readBlockPos();if(inventory.player.level().getBlockEntity(pos) instanceof MachineWatzPowerplantBlockEntity be)return be;throw new IllegalStateException("Missing WATZ controller at "+pos);}
    public MachineWatzPowerplantBlockEntity getBlockEntity(){return be;}
    public int getHeat(){return ContainerDataCodec.readInt(data,0);}
    public double getFlux(){double value=Double.longBitsToDouble(ContainerDataCodec.readLong(data,2));return Double.isFinite(value)?value:0;}
    public boolean isOn(){return data.get(6)!=0;} public boolean isLocked(){return data.get(7)!=0;}
    @Override public boolean stillValid(Player player){var level=be.getLevel();var pos=be.getBlockPos();return level!=null&&level==player.level()&&!be.isRemoved()&&level.hasChunkAt(pos)&&level.getBlockEntity(pos)==be&&level.getBlockState(pos).is(ModBlocks.WATZ_POWERPLANT.get())&&player.distanceToSqr(pos.getX()+.5,pos.getY()+.5,pos.getZ()+.5)<=64;}
    @Override public ItemStack quickMoveStack(Player player,int index){
        if(index<0||index>=slots.size()||!slots.get(index).hasItem()||!slots.get(index).mayPickup(player))return ItemStack.EMPTY;var slot=slots.get(index);var stack=slot.getItem();var original=stack.copy();
        boolean moved=index<24?moveItemStackTo(stack,24,slots.size(),true):moveItemStackTo(stack,0,24,false);if(!moved||stack.getCount()==original.getCount())return ItemStack.EMPTY;
        if(stack.isEmpty())slot.set(ItemStack.EMPTY);else slot.setChanged();slot.onTake(player,stack);return original;
    }
}
