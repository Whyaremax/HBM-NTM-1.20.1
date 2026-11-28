package com.hbm_m.inventory.menu;

import com.hbm_m.api.energy.ItemEnergyAccess;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.MachinePurexBlockEntity;
import com.hbm_m.inventory.ModItemStackHandlerContainer;
import com.hbm_m.item.industrial.ItemBlueprintFolder;
import com.hbm_m.item.industrial.ItemMachineUpgrade;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Original 13 machine slots, six real isotope outputs and 16-bit-safe telemetry. */
public final class MachinePurexMenu extends AbstractContainerMenu {
    private final MachinePurexBlockEntity blockEntity;
    private final ContainerData data;

    public MachinePurexMenu(int id, Inventory inventory, FriendlyByteBuf extra) {
        this(id, inventory, requireBlockEntity(inventory, extra), new SimpleContainerData(PurexLayout.DATA_COUNT));
    }
    public MachinePurexMenu(int id, Inventory inventory, MachinePurexBlockEntity entity) {
        this(id, inventory, entity, entity.getContainerData());
    }
    public MachinePurexMenu(int id, Inventory inventory, MachinePurexBlockEntity entity, ContainerData data) {
        super(ModMenuTypes.PUREX_MENU.get(), id); blockEntity = entity; this.data = data;
        checkContainerDataCount(data, PurexLayout.DATA_COUNT);
        var handler = entity.getInventory(); var container = new ModItemStackHandlerContainer(handler, entity::setChanged);
        addSlot(new Slot(container, 0, 152, 81) {
            @Override public boolean mayPlace(ItemStack stack) { return battery(stack); }
        });
        addSlot(new Slot(container, 1, 35, 126) {
            @Override public boolean mayPlace(ItemStack stack) { return stack.getItem() instanceof ItemBlueprintFolder; }
            @Override public int getMaxStackSize() { return 1; }
        });
        for (int slot = 2; slot < 4; slot++) {
            final int index = slot;
            addSlot(new Slot(container, slot, 152, 108 + (slot - 2) * 18) {
                @Override public boolean mayPlace(ItemStack stack) { return handler.isItemValid(index, stack); }
                @Override public int getMaxStackSize() { return 1; }
            });
        }
        for (int slot = 4; slot < 7; slot++) {
            final int index = slot;
            addSlot(new Slot(container, slot, 8 + (slot - 4) * 18, 90) {
                @Override public boolean mayPlace(ItemStack stack) { return handler.isItemValid(index, stack); }
            });
        }
        for (int row = 0; row < 3; row++) for (int col = 0; col < 2; col++)
            addSlot(new Slot(container, 7 + row * 2 + col, 80 + col * 18, 36 + row * 18) {
                @Override public boolean mayPlace(ItemStack stack) { return false; }
            });
        for (int row = 0; row < 3; row++) for (int col = 0; col < 9; col++)
            addSlot(new Slot(inventory, 9 + row * 9 + col, 8 + col * 18, PurexLayout.INVENTORY_Y + row * 18));
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, 8 + col * 18, PurexLayout.HOTBAR_Y));
        addDataSlots(data);
    }
    private static MachinePurexBlockEntity requireBlockEntity(Inventory inventory, FriendlyByteBuf extra) {
        var be = inventory.player.level().getBlockEntity(extra.readBlockPos());
        if (be instanceof MachinePurexBlockEntity purex) return purex;
        throw new IllegalStateException("PUREX menu has no live controller");
    }
    private static boolean battery(ItemStack stack) {
        return ItemEnergyAccess.getHbmProvider(stack).map(provider -> provider.canExtract()).orElse(false)
                || ItemEnergyAccess.canForgeExtract(stack);
    }
    public MachinePurexBlockEntity getBlockEntity() { return blockEntity; }
    public int getProgress() { return ContainerDataCodec.readInt(data, 0); }
    public int getMaxProgress() { return ContainerDataCodec.readInt(data, 2); }
    public long getEnergyStored() { return ContainerDataCodec.readLong(data, 4); }
    public long getMaxEnergyStored() { return ContainerDataCodec.readLong(data, 8); }
    public boolean getDidProcess() { return data.get(12) != 0; }
    public int getProgressScaled(int width) {
        return getMaxProgress() <= 0 ? 0 : (int) Math.max(0, Math.min(width, (long) getProgress() * width / getMaxProgress()));
    }
    @Override public ItemStack quickMoveStack(Player player, int index) {
        if (index < 0 || index >= slots.size() || !slots.get(index).hasItem()) return ItemStack.EMPTY;
        var slot = slots.get(index); var stack = slot.getItem(); var original = stack.copy();
        boolean moved;
        if (index < PurexLayout.MACHINE_SLOTS) moved = moveItemStackTo(stack, PurexLayout.MACHINE_SLOTS, slots.size(), true);
        else if (battery(stack)) moved = moveItemStackTo(stack, 0, 1, false);
        else if (stack.getItem() instanceof ItemBlueprintFolder) moved = moveItemStackTo(stack, 1, 2, false);
        else if (stack.getItem() instanceof ItemMachineUpgrade) moved = moveItemStackTo(stack, 2, 4, false);
        else moved = moveItemStackTo(stack, 4, 7, false);
        if (!moved || stack.getCount() == original.getCount()) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY); else slot.setChanged();
        slot.onTake(player, stack); return original;
    }
    @Override public boolean stillValid(Player player) {
        var level = blockEntity.getLevel(); var pos = blockEntity.getBlockPos();
        return level != null && !blockEntity.isRemoved() && level.hasChunkAt(pos) && level.getBlockEntity(pos) == blockEntity
                && level.getBlockState(pos).is(ModBlocks.MACHINE_PUREX.get())
                && player.distanceToSqr(pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5) <= 64;
    }
}
