package com.hbm_m.inventory.menu;

import com.hbm_m.blockentity.machines.ExposureChamberBlockEntity;
import com.hbm_m.blockentity.machines.ExposureChamberBlockEntity.Status;
import com.hbm_m.inventory.ModItemStackHandlerContainer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import static com.hbm_m.blockentity.machines.ExposureChamberBlockEntity.*;

public final class ExposureChamberMenu extends AbstractContainerMenu {
    private final ExposureChamberBlockEntity machine;
    private final ContainerData data;

    public ExposureChamberMenu(int id, Inventory inv, FriendlyByteBuf buf) {
        this(id, inv, requireMachine(inv, buf), new SimpleContainerData(DATA_COUNT));
    }

    public ExposureChamberMenu(int id, Inventory inv, ExposureChamberBlockEntity machine) {
        this(id, inv, machine, machine.data);
    }

    private ExposureChamberMenu(int id, Inventory inv, ExposureChamberBlockEntity machine, ContainerData data) {
        super(ModMenuTypes.EXPOSURE_CHAMBER_MENU.get(), id);
        this.machine = machine;
        this.data = data;
        var container = new ModItemStackHandlerContainer(machine.getInventory(), machine::setChanged);
        int[] x = {8, 8, 80, 116, 152, 44, 62};
        int[] y = {18, 54, 36, 36, 54, 54, 54};
        for (int i = 0; i < SLOTS; i++) {
            int slot = i;
            addSlot(new Slot(container, i, x[i], y[i]) {
                @Override public boolean mayPlace(ItemStack stack) { return container.canPlaceItem(slot, stack); }
                @Override public int getMaxStackSize() { return slot >= BATTERY ? 1 : super.getMaxStackSize(); }
            });
        }
        for (int row = 0; row < 3; row++) for (int col = 0; col < 9; col++)
            addSlot(new Slot(inv, 9 + row * 9 + col, 8 + 18 * col, 104 + 18 * row));
        for (int col = 0; col < 9; col++) addSlot(new Slot(inv, col, 8 + 18 * col, 162));
        addDataSlots(data);
    }

    private static ExposureChamberBlockEntity requireMachine(Inventory inv, FriendlyByteBuf buf) {
        var pos = buf.readBlockPos();
        if (inv.player.level().getBlockEntity(pos) instanceof ExposureChamberBlockEntity be) return be;
        throw new IllegalStateException("Missing Exposure Chamber at " + pos);
    }

    public int energy() { return ContainerDataCodec.readInt(data, 0); }
    public int progress() { return data.get(2); }
    public int duration() { return data.get(3); }
    public int doses() { return data.get(4); }
    public Status status() { return Status.values()[Mth.clamp(data.get(5), 0, Status.values().length - 1)]; }
    public int cost() { return ContainerDataCodec.readInt(data, 6); }

    @Override public boolean stillValid(Player player) {
        var pos = machine.getBlockPos();
        var level = player.level();
        return level == machine.getLevel() && !machine.isRemoved() && level.hasChunkAt(pos)
                && level.getBlockEntity(pos) == machine && machine.getRenderBoundingBox().distanceToSqr(player.position()) <= 64;
    }

    @Override public ItemStack quickMoveStack(Player player, int index) {
        if (index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        var slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        var stack = slot.getItem();
        var before = stack.copy();
        boolean moved = index < SLOTS && moveItemStackTo(stack, SLOTS, slots.size(), true);
        if (index >= SLOTS) for (int target : new int[]{CAPSULE, FEED, BATTERY, UPGRADE_A, UPGRADE_B}) {
            if (slots.get(target).mayPlace(stack) && moveItemStackTo(stack, target, target + 1, false)) {
                moved = true;
                break;
            }
        }
        if (!moved || stack.getCount() == before.getCount()) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY); else slot.setChanged();
        slot.onTake(player, stack);
        return before;
    }
}
