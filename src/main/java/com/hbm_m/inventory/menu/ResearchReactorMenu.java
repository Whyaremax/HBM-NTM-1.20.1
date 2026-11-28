package com.hbm_m.inventory.menu;

import com.hbm_m.blockentity.machines.ResearchReactorBlockEntity;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public final class ResearchReactorMenu extends AbstractContainerMenu {
    private static final int[] FUEL_X = {26,62,8,44,80,26,62,8,44,80,26,62};
    private static final int[] FUEL_Y = {26,26,44,44,44,62,62,80,80,80,98,98};
    public final ResearchReactorBlockEntity reactor;
    public ResearchReactorMenu(int id, Inventory inv, FriendlyByteBuf buf) {
        this(id, inv, (ResearchReactorBlockEntity) inv.player.level().getBlockEntity(buf.readBlockPos()));
    }
    public ResearchReactorMenu(int id, Inventory inv, ResearchReactorBlockEntity reactor) {
        super(ModMenuTypes.RESEARCH_REACTOR_MENU.get(), id); this.reactor = reactor;
        for (int i = 0; i < ResearchReactorBlockEntity.SIZE; i++) {
            int index = i;
            addSlot(new Slot(reactor.inventory, i, i < 12 ? FUEL_X[i] : i == 12 ? 116 : 152,
                    i < 12 ? FUEL_Y[i] : 62) {
                @Override public boolean mayPlace(ItemStack stack) { return reactor.accepts(index, stack); }
                @Override public boolean mayPickup(Player player) { return index >= 12 || reactor.canUnloadFuel(); }
                @Override public int getMaxStackSize() { return index < 12 ? 1 : 64; }
            });
        }
        for (int row = 0; row < 3; row++) for (int col = 0; col < 9; col++)
            addSlot(new Slot(inv, col + row * 9 + 9, 8 + col * 18, 157 + row * 18));
        for (int col = 0; col < 9; col++) addSlot(new Slot(inv, col, 8 + col * 18, 215));
    }
    @Override public boolean stillValid(Player player) {
        return !reactor.isRemoved() && reactor.getLevel() == player.level()
                && player.distanceToSqr(reactor.getBlockPos().getCenter()) <= 64;
    }
    @Override public boolean clickMenuButton(Player player, int button) {
        if (!stillValid(player) || player.level().isClientSide || button < 0 || button > 2) return false;
        reactor.setTarget(button * 0.5); return true;
    }
    @Override public ItemStack quickMoveStack(Player player, int index) {
        if (!stillValid(player) || index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        var slot = slots.get(index);
        if (!slot.hasItem() || !slot.mayPickup(player)) return ItemStack.EMPTY;
        var stack = slot.getItem(); var original = stack.copy();
        if (index < ResearchReactorBlockEntity.SIZE) {
            if (!moveItemStackTo(stack, ResearchReactorBlockEntity.SIZE, slots.size(), true)) return ItemStack.EMPTY;
        } else if (reactor.accepts(0, stack)) {
            if (!moveItemStackTo(stack, 0, 12, false)) return ItemStack.EMPTY;
        } else if (reactor.accepts(12, stack)) {
            if (!moveItemStackTo(stack, 12, 13, false)) return ItemStack.EMPTY;
        } else return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY); else slot.setChanged();
        slot.onTake(player, original); return original;
    }
}
