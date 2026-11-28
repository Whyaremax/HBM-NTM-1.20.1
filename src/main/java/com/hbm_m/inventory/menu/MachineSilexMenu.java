package com.hbm_m.inventory.menu;
import com.hbm_m.api.fluids.FluidItemAccess;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.MachineSilexBlockEntity;
import com.hbm_m.inventory.ModItemStackHandlerContainer;
import com.hbm_m.item.liquids.FluidIdentifierItem;
import com.hbm_m.recipe.SilexWavelength;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Original feed/identifier/container/output/queue slots: 11 machine slots, 47 total. */
public final class MachineSilexMenu extends AbstractContainerMenu {
    private final MachineSilexBlockEntity blockEntity;
    private final ContainerData data;
    public MachineSilexMenu(int id, Inventory inventory, FriendlyByteBuf extra) {
        this(id, inventory, require(inventory, extra), new SimpleContainerData(SilexFelLayout.SILEX_DATA));
    }
    public MachineSilexMenu(int id, Inventory inventory, MachineSilexBlockEntity be) { this(id, inventory, be, be.getContainerData()); }
    public MachineSilexMenu(int id, Inventory inventory, MachineSilexBlockEntity be, ContainerData data) {
        super(ModMenuTypes.SILEX_MENU.get(), id); blockEntity = be; this.data = data; checkContainerDataCount(data, SilexFelLayout.SILEX_DATA);
        var handler = be.getInventory(); var container = new ModItemStackHandlerContainer(handler, be::setChanged);
        int[][] positions = {{80,12},{8,24},{26,24},{44,24},{116,90},{134,72},{152,72},{134,90},{152,90},{134,108},{152,108}};
        for (int i = 0; i < positions.length; i++) {
            final int slot = i;
            addSlot(new Slot(container, slot, positions[i][0], positions[i][1]) {
                @Override public boolean mayPlace(ItemStack stack) { return slot < 3 && handler.isItemValid(slot, stack); }
                @Override public int getMaxStackSize() { return slot == 1 ? 1 : super.getMaxStackSize(); }
            });
        }
        for (int row = 0; row < 3; row++) for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, 9 + row * 9 + col, 8 + col * 18, 140 + row * 18));
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, 8 + col * 18, 198));
        addDataSlots(data);
    }
    private static MachineSilexBlockEntity require(Inventory inventory, FriendlyByteBuf extra) {
        var pos = extra.readBlockPos();
        if (inventory.player.level().getBlockEntity(pos) instanceof MachineSilexBlockEntity be) return be;
        throw new IllegalStateException("Missing SILEX controller at " + pos);
    }
    public static MachineSilexMenu create(int id, Inventory inventory, MachineSilexBlockEntity be) { return new MachineSilexMenu(id, inventory, be); }
    public MachineSilexBlockEntity getBlockEntity() { return blockEntity; }
    public int getProgress() { return data.get(0) & 0xffff; }
    public int getCurrentFill() { return data.get(1) & 0xffff; }
    public SilexWavelength getMode() { return SilexWavelength.values()[Math.max(0, Math.min(SilexWavelength.values().length - 1, data.get(2)))]; }
    public boolean hasLaser() { return data.get(3) != 0; }
    public boolean isActive() { return data.get(4) != 0; }
    public boolean isRecoveryPaused() { return data.get(5) != 0; }
    @Override public boolean stillValid(Player player) {
        var level = blockEntity.getLevel(); var pos = blockEntity.getBlockPos();
        return level != null && level == player.level() && !blockEntity.isRemoved() && level.hasChunkAt(pos)
                && level.getBlockEntity(pos) == blockEntity && level.getBlockState(pos).is(ModBlocks.SILEX.get())
                && player.distanceToSqr(pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5) <= 64;
    }
    @Override public ItemStack quickMoveStack(Player player, int index) {
        if (index < 0 || index >= slots.size() || !slots.get(index).hasItem()) return ItemStack.EMPTY;
        var slot = slots.get(index); var stack = slot.getItem(); var original = stack.copy(); boolean moved;
        if (index < 11) moved = moveItemStackTo(stack, 11, slots.size(), true);
        else if (stack.getItem() instanceof FluidIdentifierItem) moved = moveItemStackTo(stack, 1, 2, false);
        else if (FluidItemAccess.hasFluidHandler(stack)) moved = moveItemStackTo(stack, 2, 3, false);
        else moved = moveItemStackTo(stack, 0, 1, false);
        if (!moved || stack.getCount() == original.getCount()) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY); else slot.setChanged(); slot.onTake(player, stack); return original;
    }
}
