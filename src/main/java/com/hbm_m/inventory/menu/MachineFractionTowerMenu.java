package com.hbm_m.inventory.menu;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.MachineFractionTowerBlockEntity;
import com.hbm_m.recipe.FractionRecipes;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Passive three-tank tower. There are no invented machine item slots or FE buffers. */
public final class MachineFractionTowerMenu extends AbstractContainerMenu {
    private final MachineFractionTowerBlockEntity blockEntity;
    private final ContainerData data;
    public MachineFractionTowerMenu(int id, Inventory inventory, FriendlyByteBuf extra) {
        this(id, inventory, requireBlockEntity(inventory, extra), new SimpleContainerData(2));
    }
    public MachineFractionTowerMenu(int id, Inventory inventory, MachineFractionTowerBlockEntity entity) {
        this(id, inventory, entity, entity.getContainerData());
    }
    public MachineFractionTowerMenu(int id, Inventory inventory, MachineFractionTowerBlockEntity entity, ContainerData data) {
        super(ModMenuTypes.FRACTION_TOWER_MENU.get(), id); blockEntity = entity; this.data = data;
        checkContainerDataCount(data, 2); addDataSlots(data);
        for (int row = 0; row < 3; row++) for (int col = 0; col < 9; col++)
            addSlot(new Slot(inventory, 9 + row * 9 + col, 8 + col * 18, 122 + row * 18));
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, 8 + col * 18, 180));
    }
    public static MachineFractionTowerMenu create(int id, Inventory inventory, MachineFractionTowerBlockEntity entity) {
        return new MachineFractionTowerMenu(id, inventory, entity);
    }
    private static MachineFractionTowerBlockEntity requireBlockEntity(Inventory inventory, FriendlyByteBuf extra) {
        BlockPos pos = extra.readBlockPos();
        if (inventory.player.level().getBlockEntity(pos) instanceof MachineFractionTowerBlockEntity tower) return tower;
        throw new IllegalStateException("Fractionating tower menu has no controller at " + pos);
    }
    public MachineFractionTowerBlockEntity getBlockEntity() { return blockEntity; }
    public int getProgress() { return data.get(0) & 0xffff; }
    public int getMaxProgress() { return FractionRecipes.DURATION; }
    public boolean isActive() { return data.get(1) != 0; }
    public int getProgressScaled(int width) { return Math.max(0, Math.min(width, getProgress() * width / getMaxProgress())); }
    @Override public boolean stillValid(Player player) {
        var level = blockEntity.getLevel(); var pos = blockEntity.getBlockPos();
        return level != null && level == player.level() && !blockEntity.isRemoved() && level.hasChunkAt(pos)
                && level.getBlockEntity(pos) == blockEntity && level.getBlockState(pos).is(ModBlocks.FRACTION_TOWER.get())
                && player.distanceToSqr(pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5) <= 64;
    }
    @Override public ItemStack quickMoveStack(Player player, int index) {
        if (index < 0 || index >= slots.size() || !slots.get(index).hasItem()) return ItemStack.EMPTY;
        var slot = slots.get(index); var stack = slot.getItem(); var original = stack.copy();
        if (!(index < 27 ? moveItemStackTo(stack, 27, 36, false) : moveItemStackTo(stack, 0, 27, false))) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY); else slot.setChanged();
        slot.onTake(player, stack); return original;
    }
}
