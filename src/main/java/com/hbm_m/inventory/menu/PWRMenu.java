package com.hbm_m.inventory.menu;

import com.hbm_m.blockentity.machines.pwr.PWRControllerBlockEntity;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Server-authoritative live vessel inventory. Button IDs fit the vanilla signed byte. */
public final class PWRMenu extends AbstractContainerMenu {
    public final PWRControllerBlockEntity reactor;
    public PWRMenu(int id, Inventory inv, FriendlyByteBuf buf) {
        this(id, inv, (PWRControllerBlockEntity) inv.player.level().getBlockEntity(buf.readBlockPos()));
    }
    public PWRMenu(int id, Inventory inv, PWRControllerBlockEntity reactor) {
        super(ModMenuTypes.PWR_MENU.get(), id);
        if (reactor == null) throw new IllegalArgumentException("Missing PWR controller");
        this.reactor = reactor;
        int[] x = {53, 89, 8}, y = {5, 32, 59};
        for (int i = 0; i < 3; i++) { int slot = i;
            addSlot(new Slot(reactor.inventory, slot, x[i], y[i]) {
                @Override public boolean mayPlace(ItemStack stack) { return (slot != 2 || reactor.canUnloadFuel()) && reactor.inventory.canPlaceItem(slot, stack); }
                @Override public boolean mayPickup(Player player) { return slot == 1 || reactor.canUnloadFuel(); }
                @Override public int getMaxStackSize() { return slot == 2 ? 1 : 64; }
            });
        }
        for (int row = 0; row < 3; row++) for (int col = 0; col < 9; col++)
            addSlot(new Slot(inv, col + row * 9 + 9, 8 + col * 18, 106 + row * 18));
        for (int col = 0; col < 9; col++) addSlot(new Slot(inv, col, 8 + col * 18, 164));
    }
    @Override public boolean stillValid(Player player) {
        return !reactor.isRemoved() && reactor.getLevel() == player.level()
                && player.level().hasChunkAt(reactor.getBlockPos())
                && player.level().getBlockEntity(reactor.getBlockPos()) == reactor
                && player.distanceToSqr(reactor.getBlockPos().getCenter()) <= 64;
    }
    @Override public boolean clickMenuButton(Player player, int button) {
        if (!stillValid(player) || player.level().isClientSide || player.containerMenu != this) return false;
        if (button >= 10 && button <= 110) { reactor.setRodTarget(button - 10); return true; }
        switch (button) {
            case 0 -> { return reactor.assemble(); }
            case 1 -> reactor.scram();
            case 2 -> reactor.clearScram();
            case 3 -> { return reactor.unloadFuel(); }
            case 4 -> { return reactor.setMaintenanceDrain(!reactor.isMaintenanceDrainEnabled()); }
            default -> { return false; }
        }
        return true;
    }
    @Override public ItemStack quickMoveStack(Player player, int index) {
        if (!stillValid(player) || index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        var slot = slots.get(index);
        if (!slot.hasItem() || !slot.mayPickup(player)) return ItemStack.EMPTY;
        var stack = slot.getItem(); var original = stack.copy();
        if (index < 3) { if (!moveItemStackTo(stack, 3, slots.size(), true)) return ItemStack.EMPTY; }
        else if (reactor.inventory.canPlaceItem(2, stack)) {
            if (!moveItemStackTo(stack, 2, 3, false)) return ItemStack.EMPTY;
        } else if (reactor.inventory.canPlaceItem(0, stack)) {
            if (!moveItemStackTo(stack, 0, 1, false)) return ItemStack.EMPTY;
        } else return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY); else slot.setChanged();
        slot.onTake(player, original); return original;
    }
}
