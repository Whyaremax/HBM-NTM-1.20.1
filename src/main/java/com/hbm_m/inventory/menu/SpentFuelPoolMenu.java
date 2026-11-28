package com.hbm_m.inventory.menu;

import com.hbm_m.blockentity.machines.SpentFuelPoolBlockEntity;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.SlotItemHandler;

public final class SpentFuelPoolMenu extends AbstractContainerMenu {
    private static final int SLOTS = SpentFuelPoolBlockEntity.CAPACITY;
    private static final int[] X = {71,89,53,71,89,107,53,71,89,107,71,89};
    private static final int[] Y = {21,21,39,39,39,39,57,57,57,57,75,75};
    private final SpentFuelPoolBlockEntity pool;
    private int synchronizedFaces;

    public SpentFuelPoolMenu(int id, Inventory inventory, FriendlyByteBuf buffer) {
        this(id, inventory, (SpentFuelPoolBlockEntity) inventory.player.level().getBlockEntity(buffer.readBlockPos()));
    }

    public SpentFuelPoolMenu(int id, Inventory inventory, SpentFuelPoolBlockEntity pool) {
        super(ModMenuTypes.SPENT_FUEL_POOL.get(), id);
        this.pool = pool;
        if (pool == null) throw new IllegalArgumentException("Spent Fuel Pool menu requires its installed block");
        for (int i = 0; i < SLOTS; i++) addSlot(new SlotItemHandler(pool.inventory(), i, X[i], Y[i]));
        for (int i = 0; i < 27; i++) addSlot(new Slot(inventory, i + 9, 8 + i % 9 * 18, 107 + i / 9 * 18));
        for (int i = 0; i < 9; i++) addSlot(new Slot(inventory, i, 8 + i * 18, 165));
        addDataSlot(new DataSlot() {
            @Override public int get() { return pool.getLevel().isClientSide ? synchronizedFaces : pool.waterSides(); }
            @Override public void set(int value) { synchronizedFaces = value; }
        });
    }

    public int waterSides() { return synchronizedFaces; }

    @Override public boolean stillValid(Player player) {
        return player.level().getBlockEntity(pool.getBlockPos()) == pool
                && player.distanceToSqr(pool.getBlockPos().getCenter()) <= 64;
    }

    @Override public ItemStack quickMoveStack(Player player, int index) {
        if (index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        var slot = getSlot(index);
        if (!slot.hasItem() || !slot.mayPickup(player)) return ItemStack.EMPTY;
        var stack = slot.getItem();
        var before = stack.copy();
        if (!(index < SLOTS ? moveItemStackTo(stack, SLOTS, slots.size(), true)
                : moveItemStackTo(stack, 0, SLOTS, false))) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        return before;
    }
}
