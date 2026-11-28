package com.hbm_m.inventory.menu;

import com.hbm_m.blockentity.machines.MachineIndustrialBoilerBlockEntity;
import com.hbm_m.inventory.ModItemStackHandlerContainer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Boiler telemetry uses the actual 16-bit vanilla transport, including long HE storage. */
public final class IndustrialBoilerMenu extends AbstractContainerMenu {
    public static final int DATA_COUNT = 19;
    public final MachineIndustrialBoilerBlockEntity boiler;
    private final ContainerData data;
    public IndustrialBoilerMenu(int id, Inventory inv, FriendlyByteBuf buf) {
        this(id, inv, (MachineIndustrialBoilerBlockEntity) inv.player.level().getBlockEntity(buf.readBlockPos()), new SimpleContainerData(DATA_COUNT));
    }
    public IndustrialBoilerMenu(int id, Inventory inv, MachineIndustrialBoilerBlockEntity be) {
        this(id, inv, be, serverData(be));
    }
    private IndustrialBoilerMenu(int id, Inventory inv, MachineIndustrialBoilerBlockEntity be, ContainerData data) {
        super(ModMenuTypes.INDUSTRIAL_BOILER_MENU.get(), id);
        if (be == null) throw new IllegalArgumentException("Missing Industrial Boiler");
        boiler = be; this.data = data;
        var container = new ModItemStackHandlerContainer(be.getInventory(), be::setChanged);
        int[] x = {43, 43, 151, 151}, y = {17, 53, 17, 53};
        for (int i = 0; i < 4; i++) { int slot = i;
            addSlot(new Slot(container, slot, x[i], y[i]) {
                @Override public boolean mayPlace(ItemStack stack) { return boiler.getInventory().isItemValid(slot, stack); }
            });
        }
        for (int row = 0; row < 3; row++) for (int col = 0; col < 9; col++) addSlot(new Slot(inv, col + row * 9 + 9, 8 + col * 18, 83 + row * 18));
        for (int col = 0; col < 9; col++) addSlot(new Slot(inv, col, 8 + col * 18, 141));
        addDataSlots(data);
    }
    public static ContainerData serverData(MachineIndustrialBoilerBlockEntity be) {
        return new ContainerData() {
            @Override public int get(int index) {
                if (index < 0 || index >= DATA_COUNT) return 0;
                if (index < 10) {
                    int value = switch (index / 2) { case 0 -> be.getWaterAmount(); case 1 -> be.getWaterCapacity(); case 2 -> be.getSteamAmount(); case 3 -> be.getSteamCapacity(); default -> be.getThermalUnits(); };
                    return ContainerDataCodec.word(value, index % 2);
                }
                if (index < 14) return ContainerDataCodec.word(be.getEnergyStored(), index - 10);
                if (index < 18) return ContainerDataCodec.word(be.getMaxEnergyStored(), index - 14);
                return be.isActive() ? 1 : 0;
            }
            @Override public void set(int index, int value) {}
            @Override public int getCount() { return DATA_COUNT; }
        };
    }
    public int getWaterAmount() { return ContainerDataCodec.readInt(data, 0); }
    public int getWaterCapacity() { return ContainerDataCodec.readInt(data, 2); }
    public int getSteamAmount() { return ContainerDataCodec.readInt(data, 4); }
    public int getSteamCapacity() { return ContainerDataCodec.readInt(data, 6); }
    public int getHeat() { return ContainerDataCodec.readInt(data, 8); }
    public long getEnergy() { return ContainerDataCodec.readLong(data, 10); }
    public long getEnergyCapacity() { return ContainerDataCodec.readLong(data, 14); }
    @Override public boolean stillValid(Player player) {
        return !boiler.isRemoved() && boiler.getLevel() == player.level() && player.level().hasChunkAt(boiler.getBlockPos())
                && player.level().getBlockEntity(boiler.getBlockPos()) == boiler && player.distanceToSqr(boiler.getBlockPos().getCenter()) <= 64;
    }
    @Override public ItemStack quickMoveStack(Player player, int index) {
        if (!stillValid(player) || index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        var slot = slots.get(index); if (!slot.hasItem()) return ItemStack.EMPTY;
        var stack = slot.getItem(); var original = stack.copy();
        if (index < 4) { if (!moveItemStackTo(stack, 4, slots.size(), true)) return ItemStack.EMPTY; }
        else if (boiler.getInventory().isItemValid(0, stack)) { if (!moveItemStackTo(stack, 0, 1, false)) return ItemStack.EMPTY; }
        else if (boiler.getInventory().isItemValid(2, stack)) { if (!moveItemStackTo(stack, 2, 3, false)) return ItemStack.EMPTY; }
        else return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY); else slot.setChanged(); slot.onTake(player, original); return original;
    }
}
