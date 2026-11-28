package com.hbm_m.blockentity.machines.rbmk;

import java.util.function.BiConsumer;
import java.util.function.BiPredicate;
import java.util.function.IntFunction;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;

/** Live slots shared by the simulation, menus and automation, never menu-owned copies. */
public class RBMKInventory extends SimpleContainer {
    private final IntFunction<ItemStack> read;
    private final BiConsumer<Integer, ItemStack> write;
    private final BiPredicate<Integer, ItemStack> accepts;
    private final Runnable changed;

    public RBMKInventory(int size, IntFunction<ItemStack> read, BiConsumer<Integer, ItemStack> write,
                         BiPredicate<Integer, ItemStack> accepts, Runnable changed) {
        super(size);
        this.read = read;
        this.write = write;
        this.accepts = accepts;
        this.changed = changed;
    }

    @Override public ItemStack getItem(int slot) { return read.apply(slot); }
    @Override public void setItem(int slot, ItemStack stack) { write.accept(slot, stack); setChanged(); }
    @Override public ItemStack removeItem(int slot, int count) {
        ItemStack result = getItem(slot).split(count);
        if (!result.isEmpty()) setChanged();
        return result;
    }
    @Override public ItemStack removeItemNoUpdate(int slot) {
        ItemStack stack = getItem(slot);
        write.accept(slot, ItemStack.EMPTY);
        return stack;
    }
    @Override public boolean isEmpty() {
        for (int i = 0; i < getContainerSize(); i++) if (!getItem(i).isEmpty()) return false;
        return true;
    }
    @Override public void clearContent() {
        for (int i = 0; i < getContainerSize(); i++) write.accept(i, ItemStack.EMPTY);
        setChanged();
    }
    @Override public boolean canPlaceItem(int slot, ItemStack stack) { return accepts.test(slot, stack); }
    @Override public void setChanged() { if (changed != null) changed.run(); }
}
