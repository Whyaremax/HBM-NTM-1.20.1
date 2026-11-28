package com.hbm_m.inventory.menu;

import com.hbm_m.blockentity.machines.SolidFuelHeaterBlockEntity;
import com.hbm_m.inventory.ModItemStackHandlerContainer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;

/** Published menu shared by both source ContainerFirebox variants; every32-bit metric uses two wire shorts. */
public class HeatingOvenMenu extends AbstractContainerMenu {
    public final SolidFuelHeaterBlockEntity blockEntity;
    private final ContainerData data;

    public HeatingOvenMenu(int id, Inventory inventory, FriendlyByteBuf buffer) {
        this(id, inventory, inventory.player.level().getBlockEntity(buffer.readBlockPos()), new SimpleContainerData(SolidFuelHeaterBlockEntity.DATA_COUNT));
    }
    public HeatingOvenMenu(int id, Inventory inventory, SolidFuelHeaterBlockEntity entity, ContainerData data) {
        this(id, inventory, (BlockEntity) entity, data);
    }
    public HeatingOvenMenu(int id, Inventory inventory, BlockEntity entity, ContainerData data) {
        super(ModMenuTypes.HEATING_OVEN_MENU.get(), id);
        if (!(entity instanceof SolidFuelHeaterBlockEntity heater)) throw new IllegalStateException("Expected a loaded solid-fuel heater: " + entity);
        checkContainerDataCount(data, SolidFuelHeaterBlockEntity.DATA_COUNT);
        blockEntity = heater; this.data = data;
        var container = new ModItemStackHandlerContainer(heater.getInventory(), heater::setChanged);
        addSlot(new FuelSlot(container, 0, 44, 27)); addSlot(new FuelSlot(container, 1, 62, 27));
        for (int row = 0; row < 3; row++) for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 86 + row * 18));
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, 8 + col * 18, 144));
        addDataSlots(data); heater.openInventory(inventory.player);
    }
    private long wordPair(int index) { return Integer.toUnsignedLong((data.get(index) & 0xffff) | ((data.get(index+1) & 0xffff) << 16)); }
    public long getHeatStored() { return wordPair(0); }
    public long getMaxHeat() { return wordPair(2); }
    public int getBurnTime() { return (int) Math.min(Integer.MAX_VALUE, wordPair(4)); }
    public int getMaxBurnTime() { return (int) Math.min(Integer.MAX_VALUE, wordPair(6)); }
    public int getBurnHeat() { return (int) Math.min(Integer.MAX_VALUE, wordPair(8)); }
    public boolean isOn() { return data.get(10) != 0; }
    public boolean isBurning() { return getBurnTime() > 0; }
    public int getViewers() { return data.get(11) & 0xffff; }
    public int getHeatScaled(int scale) { return (int) Math.min(Math.max(scale, 0), getHeatStored() * Math.max(scale, 0) / Math.max(1, getMaxHeat())); }
    public int getBurnTimeScaled(int scale) { return (int) Math.min(Math.max(scale, 0), (long) getBurnTime() * Math.max(scale, 0) / Math.max(1, getMaxBurnTime())); }
    // Published compatibility names: this is thermal storage, never a Forge Energy receiver.
    public long getEnergyStored() { return getHeatStored(); }
    public long getMaxEnergyStored() { return getMaxHeat(); }
    public int getEnergyScaled(int scale) { return getHeatScaled(scale); }
    @Override public ItemStack quickMoveStack(Player player, int index) {
        if (index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        var slot = slots.get(index); if (!slot.hasItem()) return ItemStack.EMPTY;
        var stack = slot.getItem(); var original = stack.copy();
        if (index < 2) { if (!moveItemStackTo(stack, 2, slots.size(), true)) return ItemStack.EMPTY; }
        else if (!moveItemStackTo(stack, 0, 2, false)) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY); else slot.setChanged();
        slot.onTake(player, stack); return original;
    }
    @Override public boolean stillValid(Player player) { return !blockEntity.isRemoved() && blockEntity.canPlayerAccess(player); }
    @Override public void removed(Player player) { super.removed(player); blockEntity.closeInventory(player); }
    private final class FuelSlot extends Slot {
        private FuelSlot(net.minecraft.world.Container inventory, int index, int x, int y) { super(inventory, index, x, y); }
        @Override public boolean mayPlace(ItemStack stack) { return blockEntity.isProcessingStateValid() && blockEntity.isFacilityReady() && blockEntity.isFuel(stack); }
    }
}
