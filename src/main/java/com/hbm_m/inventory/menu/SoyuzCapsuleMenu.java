package com.hbm_m.inventory.menu;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.SoyuzCapsuleBlockEntity;
import com.hbm_m.inventory.ModItemStackHandlerContainer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

/** Legacy-compatible 6x3 return-cargo grid plus the recovered rocket slot. */
public final class SoyuzCapsuleMenu extends AbstractContainerMenu {
    private static final int MACHINE_SLOTS = SoyuzCapsuleBlockEntity.SLOT_COUNT;
    private final SoyuzCapsuleBlockEntity capsule;

    public SoyuzCapsuleMenu(int id, Inventory inventory, FriendlyByteBuf buffer) {
        this(id, inventory, (SoyuzCapsuleBlockEntity) inventory.player.level()
                .getBlockEntity(buffer.readBlockPos()));
    }

    public SoyuzCapsuleMenu(int id, Inventory playerInventory, SoyuzCapsuleBlockEntity capsule) {
        super(ModMenuTypes.SOYUZ_CAPSULE_MENU.get(), id);
        this.capsule = capsule;
        var container = new ModItemStackHandlerContainer(capsule.getInventory(), capsule::setChanged);

        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 6; column++) {
                addSlot(new Slot(container, column + row * 6,
                        62 + column * 18, 18 + row * 18));
            }
        }
        addSlot(new Slot(container, SoyuzCapsuleBlockEntity.SLOT_ROCKET, 17, 36));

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
        } else if (!moveItemStackTo(stack, 0, MACHINE_SLOTS, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }

    @Override
    public boolean stillValid(@NotNull Player player) {
        return stillValid(ContainerLevelAccess.create(capsule.getLevel(), capsule.getBlockPos()),
                player, ModBlocks.SOYUZ_CAPSULE.get());
    }
}
