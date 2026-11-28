package com.hbm_m.inventory.menu;

import com.hbm_m.blockentity.machines.HeatExBlockEntity;
import com.hbm_m.inventory.ModItemStackHandlerContainer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Original 37-slot panel; settings are authenticated by the matching menu. */
public final class HeatExMenu extends AbstractContainerMenu {
    public static final int AMOUNT_SETTING = 0, DELAY_SETTING = 1;
    private final HeatExBlockEntity be;
    private final ContainerData data;
    public HeatExMenu(int id, Inventory inv, FriendlyByteBuf buf) {
        this(id, inv, (HeatExBlockEntity) inv.player.level().getBlockEntity(buf.readBlockPos()), new SimpleContainerData(HeatExBlockEntity.DATA_COUNT));
    }
    public HeatExMenu(int id, Inventory inv, HeatExBlockEntity be, ContainerData data) {
        super(ModMenuTypes.HEATEX_MENU.get(), id);
        if (be == null || data.getCount() != HeatExBlockEntity.DATA_COUNT) throw new IllegalArgumentException("Missing heat exchanger menu state");
        this.be = be; this.data = data;
        var container = new ModItemStackHandlerContainer(be.getInventory(), be::setChanged);
        addSlot(new Slot(container, 0, 80, 72) {
            @Override public boolean mayPlace(ItemStack stack) { return be.getInventory().isItemValid(0, stack); }
            @Override public int getMaxStackSize() { return 1; }
        });
        for (int row = 0; row < 3; row++) for (int col = 0; col < 9; col++) addSlot(new Slot(inv, col + row * 9 + 9, 8 + col * 18, 122 + row * 18));
        for (int col = 0; col < 9; col++) addSlot(new Slot(inv, col, 8 + col * 18, 180));
        addDataSlots(data);
    }
    public HeatExBlockEntity getBlockEntity() { return be; }
    public long getHeatStored() { return ContainerDataCodec.readLong(data, 0); }
    public int getAmountToCool() { return ContainerDataCodec.readInt(data, 4); }
    public int getTickDelay() { return data.get(6); }
    @Override public boolean stillValid(Player player) {
        return !be.isRemoved() && be.getLevel() == player.level() && player.level().getBlockEntity(be.getBlockPos()) == be
                && player.distanceToSqr(be.getBlockPos().getCenter()) <= 64;
    }
    public boolean applySetting(Player player, int setting, int value) {
        if (!stillValid(player) || player.level().isClientSide) return false;
        return setting == AMOUNT_SETTING ? be.configure(value, be.getTickDelay()) : setting == DELAY_SETTING && be.configure(be.getAmountToCool(), value);
    }
    @Override public ItemStack quickMoveStack(Player player, int index) {
        if (!stillValid(player) || index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        Slot slot = slots.get(index); if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem(), previous = stack.copy();
        if (!(index == 0 ? moveItemStackTo(stack, 1, slots.size(), true) : moveItemStackTo(stack, 0, 1, false))) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY); else slot.setChanged();
        slot.onTake(player, stack); return previous;
    }
}
