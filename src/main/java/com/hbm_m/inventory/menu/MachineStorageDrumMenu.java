package com.hbm_m.inventory.menu;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.MachineStorageDrumBlockEntity;
import com.hbm_m.inventory.ModItemStackHandlerContainer;
import com.hbm_m.recipe.StorageDrumDecay;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
/**24 real single-item waste slots, two output fluids and lossless long-duration progress. */
public final class MachineStorageDrumMenu extends AbstractContainerMenu {
    private final MachineStorageDrumBlockEntity blockEntity;
    private final ContainerData data;
    public MachineStorageDrumMenu(int id, Inventory inventory, FriendlyByteBuf extra) { this(id, inventory, require(inventory, extra), new SimpleContainerData(StorageDrumLayout.DATA_COUNT)); }
    public MachineStorageDrumMenu(int id, Inventory inventory, MachineStorageDrumBlockEntity be) { this(id, inventory, be, be.getContainerData()); }
    public MachineStorageDrumMenu(int id, Inventory inventory, MachineStorageDrumBlockEntity be, ContainerData data) {
        super(ModMenuTypes.STORAGE_DRUM_MENU.get(), id); blockEntity = be; this.data = data; checkContainerDataCount(data, StorageDrumLayout.DATA_COUNT);
        var handler = be.getInventory(); var container = new ModItemStackHandlerContainer(handler, be::setChanged); int index = 0;
        for (int y = 0; y < 6; y++) for (int x = 0; x < 6; x++) if (StorageDrumLayout.isMachineSlot(x, y)) {
            final int slot = index++;
            addSlot(new Slot(container, slot, 35 + x * 18, 24 + y * 18) {
                @Override public boolean mayPlace(ItemStack stack) { return handler.isItemValid(slot, stack); }
                @Override public int getMaxStackSize() { return 1; }
            });
        }
        if (index != StorageDrumLayout.MACHINE_SLOTS) throw new IllegalStateException("Original drum slot geometry changed");
        for (int row = 0; row < 3; row++) for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, 9 + row * 9 + col, 8 + col * 18, 152 + row * 18));
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, 8 + col * 18, 210)); addDataSlots(data);
    }
    private static MachineStorageDrumBlockEntity require(Inventory inventory, FriendlyByteBuf extra) {
        var pos = extra.readBlockPos(); if (inventory.player.level().getBlockEntity(pos) instanceof MachineStorageDrumBlockEntity be) return be;
        throw new IllegalStateException("Missing storage drum at " + pos);
    }
    public MachineStorageDrumBlockEntity getBlockEntity() { return blockEntity; }
    public int getProgress(int slot) { return slot >= 0 && slot < StorageDrumLayout.MACHINE_SLOTS ? ContainerDataCodec.readInt(data, slot * 2) : 0; }
    public int getDuration(int slot) { var rule = StorageDrumDecay.find(blockEntity.getInventory().getStackInSlot(slot)); return rule == null ? 0 : rule.durationTicks(); }
    @Override public boolean stillValid(Player player) {
        var level = blockEntity.getLevel(); var pos = blockEntity.getBlockPos();
        return level != null && level == player.level() && !blockEntity.isRemoved() && level.hasChunkAt(pos) && level.getBlockEntity(pos) == blockEntity
                && level.getBlockState(pos).is(ModBlocks.MACHINE_STORAGE_DRUM.get()) && player.distanceToSqr(pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5) <= 64;
    }
    @Override public ItemStack quickMoveStack(Player player, int index) {
        if (index < 0 || index >= slots.size() || !slots.get(index).hasItem()) return ItemStack.EMPTY;
        var slot = slots.get(index); var stack = slot.getItem(); var original = stack.copy();
        boolean moved = index < StorageDrumLayout.MACHINE_SLOTS ? moveItemStackTo(stack, StorageDrumLayout.MACHINE_SLOTS, slots.size(), true)
                : moveItemStackTo(stack, 0, StorageDrumLayout.MACHINE_SLOTS, false);
        if (!moved || original.getCount() == stack.getCount()) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY); else slot.setChanged(); slot.onTake(player, stack); return original;
    }
}
