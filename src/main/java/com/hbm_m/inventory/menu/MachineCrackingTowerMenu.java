package com.hbm_m.inventory.menu;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.MachineCrackingTowerBlockEntity;
import com.hbm_m.recipe.CrackingRecipes;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Passive five-tank catalytic cracker. There are no invented machine item slots or FE buffers. */
public final class MachineCrackingTowerMenu extends AbstractContainerMenu {
    private final MachineCrackingTowerBlockEntity blockEntity;
    private final ContainerData data;
    public MachineCrackingTowerMenu(int id, Inventory inventory, FriendlyByteBuf extra) {
        this(id, inventory, requireBlockEntity(inventory, extra), new SimpleContainerData(2));
    }
    public MachineCrackingTowerMenu(int id, Inventory inventory, MachineCrackingTowerBlockEntity entity) {
        this(id, inventory, entity, entity.getContainerData());
    }
    public MachineCrackingTowerMenu(int id, Inventory inventory, MachineCrackingTowerBlockEntity entity, ContainerData data) {
        super(ModMenuTypes.CRACKING_TOWER_MENU.get(), id); blockEntity = entity; this.data = data;
        checkContainerDataCount(data, 2); addDataSlots(data);
        for (int row = 0; row < 3; row++) for (int col = 0; col < 9; col++)
            addSlot(new Slot(inventory, 9 + row * 9 + col, 8 + col * 18, 122 + row * 18));
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, 8 + col * 18, 180));
    }
    public static MachineCrackingTowerMenu create(int id, Inventory inventory, MachineCrackingTowerBlockEntity entity) {
        return new MachineCrackingTowerMenu(id, inventory, entity);
    }
    private static MachineCrackingTowerBlockEntity requireBlockEntity(Inventory inventory, FriendlyByteBuf extra) {
        BlockPos pos = extra.readBlockPos();
        if (inventory.player.level().getBlockEntity(pos) instanceof MachineCrackingTowerBlockEntity tower) return tower;
        throw new IllegalStateException("Catalytic cracker menu has no controller at " + pos);
    }
    public MachineCrackingTowerBlockEntity getBlockEntity() { return blockEntity; }
    public int getProgress() { return data.get(0) & 0xffff; }
    public int getMaxProgress() { return 5; }
    public boolean isActive() { return data.get(1) != 0; }
    public int getProgressScaled(int width) { return Math.max(0, Math.min(width, getProgress() * width / getMaxProgress())); }
    @Override public boolean stillValid(Player player) {
        return blockEntity.canPlayerAccess(player);
    }
    @Override public ItemStack quickMoveStack(Player player, int index) {
        if (index < 0 || index >= slots.size() || !slots.get(index).hasItem()) return ItemStack.EMPTY;
        var slot = slots.get(index); var stack = slot.getItem(); var original = stack.copy();
        if (!(index < 27 ? moveItemStackTo(stack, 27, 36, false) : moveItemStackTo(stack, 0, 27, false))) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY); else slot.setChanged();
        slot.onTake(player, stack); return original;
    }
}
