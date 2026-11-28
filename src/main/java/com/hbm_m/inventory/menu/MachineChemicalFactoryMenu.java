package com.hbm_m.inventory.menu;

import com.hbm_m.blockentity.machines.MachineChemicalFactoryBlockEntity;
import com.hbm_m.inventory.ModItemStackHandlerContainer;
import com.hbm_m.item.industrial.ItemBlueprintFolder;
import com.hbm_m.item.industrial.ItemMachineUpgrade;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** One live inventory, with four independent legacy-style processing rows. */
public final class MachineChemicalFactoryMenu extends AbstractContainerMenu {
    public static final int MACHINE_SLOTS = 32;
    public static final int DATA_COUNT = 28;
    private final MachineChemicalFactoryBlockEntity blockEntity;
    private final ContainerData data;

    public MachineChemicalFactoryMenu(int id, Inventory inv, FriendlyByteBuf buf) {
        this(id, inv, (MachineChemicalFactoryBlockEntity) inv.player.level().getBlockEntity(buf.readBlockPos()),
                new SimpleContainerData(DATA_COUNT));
    }

    public MachineChemicalFactoryMenu(int id, Inventory inv, MachineChemicalFactoryBlockEntity be, ContainerData data) {
        super(ModMenuTypes.CHEMICAL_FACTORY_MENU.get(), id);
        if (be == null || data.getCount() != DATA_COUNT) throw new IllegalArgumentException("Missing factory or malformed menu data");
        blockEntity = be; this.data = data;
        var container = new ModItemStackHandlerContainer(be.getInventory(), be::setChanged);
        addSlot(machineSlot(container, 0, 224, 88, false, false));
        for (int i = 1; i <= 3; i++) addSlot(machineSlot(container, i, 206, 125 + (i - 1) * 18, false, true));
        for (int lane = 0; lane < 4; lane++) {
            int y = 20 + lane * 22;
            addSlot(machineSlot(container, 4 + lane * 7, 93, y, false, true));
            for (int i = 0; i < 3; i++) addSlot(machineSlot(container, 5 + lane * 7 + i, 10 + i * 16, y, false, false));
            for (int i = 0; i < 3; i++) addSlot(machineSlot(container, 8 + lane * 7 + i, 139 + i * 16, y, true, false));
        }
        for (int row = 0; row < 3; row++) for (int col = 0; col < 9; col++)
            addSlot(new Slot(inv, col + row * 9 + 9, 26 + col * 18, 134 + row * 18));
        for (int col = 0; col < 9; col++) addSlot(new Slot(inv, col, 26 + col * 18, 192));
        addDataSlots(data);
    }

    private Slot machineSlot(ModItemStackHandlerContainer container, int index, int x, int y, boolean output, boolean single) {
        return new Slot(container, index, x, y) {
            @Override public boolean mayPlace(ItemStack stack) { return !output && blockEntity.getInventory().isItemValid(index, stack); }
            @Override public int getMaxStackSize() { return single ? 1 : super.getMaxStackSize(); }
        };
    }

    public MachineChemicalFactoryBlockEntity getBlockEntity() { return blockEntity; }
    public int getProgress(int lane) { return ContainerDataCodec.readInt(data, lane * 2); }
    public int getMaxProgress(int lane) { return ContainerDataCodec.readInt(data, 8 + lane * 2); }
    public boolean getDidProcess(int lane) { return data.get(16 + lane) != 0; }
    public long getEnergyStored() { return ContainerDataCodec.readLong(data, 20); }
    public long getMaxEnergyStored() { return ContainerDataCodec.readLong(data, 24); }

    @Override public boolean stillValid(Player player) {
        return !blockEntity.isRemoved() && blockEntity.getLevel() == player.level()
                && player.level().getBlockEntity(blockEntity.getBlockPos()) == blockEntity
                && player.distanceToSqr(blockEntity.getBlockPos().getCenter()) <= 64;
    }

    @Override public ItemStack quickMoveStack(Player player, int index) {
        if (index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (!slot.hasItem() || !slot.mayPickup(player)) return ItemStack.EMPTY;
        var stack = slot.getItem(); var original = stack.copy();
        boolean moved = false;
        if (index < MACHINE_SLOTS) moved = moveItemStackTo(stack, MACHINE_SLOTS, slots.size(), true);
        else if (stack.getItem() instanceof ItemMachineUpgrade) moved = moveItemStackTo(stack, 1, 4, false);
        else if (stack.getItem() instanceof ItemBlueprintFolder) {
            for (int lane = 0; lane < 4 && !stack.isEmpty(); lane++) moved |= moveItemStackTo(stack, 4 + lane * 7, 5 + lane * 7, false);
        } else if (getSlot(0).mayPlace(stack)) moved = moveItemStackTo(stack, 0, 1, false);
        else for (int lane = 0; lane < 4 && !stack.isEmpty(); lane++) moved |= moveItemStackTo(stack, 5 + lane * 7, 8 + lane * 7, false);
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY); else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }
}
