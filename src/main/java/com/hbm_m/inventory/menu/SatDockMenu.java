package com.hbm_m.inventory.menu;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.SatDockBlockEntity;
import com.hbm_m.inventory.ModItemStackHandlerContainer;
import com.hbm_m.item.ISatChip;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

/** Legacy 5x3 cargo grid plus one frequency-chip slot. */
public final class SatDockMenu extends AbstractContainerMenu {
    private static final int MACHINE_SLOTS = SatDockBlockEntity.SLOT_COUNT;
    private final SatDockBlockEntity dock;

    public SatDockMenu(int id, Inventory inventory, FriendlyByteBuf buffer) {
        this(id, inventory, (SatDockBlockEntity) inventory.player.level()
                .getBlockEntity(buffer.readBlockPos()));
    }

    public SatDockMenu(int id, Inventory playerInventory, SatDockBlockEntity dock) {
        super(ModMenuTypes.SAT_DOCK_MENU.get(), id);
        this.dock = dock;
        var container = new ModItemStackHandlerContainer(dock.getInventory(), dock::setChanged);

        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 5; column++) {
                int slot = column + row * 5;
                addSlot(new Slot(container, slot, 71 + column * 18, 18 + row * 18) {
                    @Override public boolean mayPlace(@NotNull ItemStack stack) { return false; }
                });
            }
        }
        addSlot(new Slot(container, SatDockBlockEntity.SLOT_CHIP, 26, 36) {
            @Override
            public boolean mayPlace(@NotNull ItemStack stack) {
                return stack.getItem() instanceof ISatChip;
            }

            @Override public int getMaxStackSize() { return 1; }
        });

        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(playerInventory, column + row * 9 + 9,
                        8 + column * 18, 104 + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) {
            addSlot(new Slot(playerInventory, column, 8 + column * 18, 162));
        }
    }

    @Override
    public @NotNull ItemStack quickMoveStack(@NotNull Player player, int index) {
        Slot slot = slots.get(index);
        if (slot == null || !slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if (index < MACHINE_SLOTS) {
            if (!moveItemStackTo(stack, MACHINE_SLOTS, slots.size(), true)) return ItemStack.EMPTY;
        } else if (stack.getItem() instanceof ISatChip) {
            if (!moveItemStackTo(stack, SatDockBlockEntity.SLOT_CHIP,
                    SatDockBlockEntity.SLOT_CHIP + 1, false)) return ItemStack.EMPTY;
        } else {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }

    @Override
    public boolean stillValid(@NotNull Player player) {
        return stillValid(ContainerLevelAccess.create(dock.getLevel(), dock.getBlockPos()),
                player, ModBlocks.SAT_DOCK.get());
    }
}
