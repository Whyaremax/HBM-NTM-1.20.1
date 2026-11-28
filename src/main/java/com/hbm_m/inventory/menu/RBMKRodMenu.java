package com.hbm_m.inventory.menu;

import com.hbm_m.blockentity.machines.rbmk.RBMKRodBlockEntity;
import com.hbm_m.item.rbmk.RBMKRodItem;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;

public class RBMKRodMenu extends AbstractContainerMenu {

    private final RBMKRodBlockEntity blockEntity;

    public RBMKRodMenu(int id, Inventory inv, FriendlyByteBuf buf) {
        this(id, inv, getBlockEntity(inv, buf));
    }

    public RBMKRodMenu(int id, Inventory inv, RBMKRodBlockEntity be) {
        super(ModMenuTypes.RBMK_ROD_MENU.get(), id);
        this.blockEntity = be;

        // Fuel rod slot — centered in the info panel (slot 0)
        addSlot(new Slot(be.inventory, 0, 8, 35) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.getItem() instanceof RBMKRodItem;
            }
            @Override public boolean mayPickup(Player player) { return player.isCreative() || be.coldEnoughForManual(); }
        });
        for (int row = 0; row < 3; row++) for (int col = 0; col < 9; col++)
            addSlot(new Slot(inv, col + row * 9 + 9, 18 + col * 18, 118 + row * 18));
        for (int col = 0; col < 9; col++) addSlot(new Slot(inv, col, 18 + col * 18, 176));
    }

    private static RBMKRodBlockEntity getBlockEntity(Inventory inv, FriendlyByteBuf buf) {
        BlockPos pos = buf.readBlockPos();
        BlockEntity be = inv.player.level().getBlockEntity(pos);
        if (be instanceof RBMKRodBlockEntity rbmk) return rbmk;
        throw new IllegalStateException("No RBMKRodBlockEntity at " + pos);
    }

    public RBMKRodBlockEntity getBlockEntity() { return blockEntity; }

    @Override
    public boolean stillValid(Player player) {
        return !blockEntity.isRemoved() && blockEntity.getLevel() == player.level()
            && player.distanceToSqr(blockEntity.getBlockPos().getCenter()) <= 64;
    }

    // Prevent any manual interaction with the fuel slot when the rod is too hot to handle.
    @Override
    public void clicked(int slotId, int button, ClickType clickType, Player player) {
        if (slotId == 0 && !player.isCreative() && !blockEntity.coldEnoughForManual()) return;
        super.clicked(slotId, button, clickType, player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (!slot.hasItem() || !slot.mayPickup(player)) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem(), copy = stack.copy();
        if (!(index == 0 ? moveItemStackTo(stack, 1, slots.size(), true) : moveItemStackTo(stack, 0, 1, false))) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY); else slot.setChanged();
        return copy;
    }
}
