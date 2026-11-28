package com.hbm_m.inventory.menu;

import com.hbm_m.block.machines.ParticleAcceleratorBlock.Kind;
import com.hbm_m.blockentity.machines.ParticleAcceleratorBlockEntity;
import com.hbm_m.blockentity.machines.ParticleAcceleratorBlockEntity.State;
import com.hbm_m.inventory.ModItemStackHandlerContainer;
import com.hbm_m.recipe.ParticleAcceleratorProcess.Status;
import net.minecraft.core.Direction;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import static com.hbm_m.blockentity.machines.ParticleAcceleratorBlockEntity.*;

public final class ParticleAcceleratorMenu extends AbstractContainerMenu {
    private final ParticleAcceleratorBlockEntity machine;
    private final ContainerData data;

    public ParticleAcceleratorMenu(int id, Inventory inv, FriendlyByteBuf buffer) {
        this(id, inv, requireMachine(inv, buffer), new SimpleContainerData(16));
    }

    public ParticleAcceleratorMenu(int id, Inventory inv, ParticleAcceleratorBlockEntity machine) {
        this(id, inv, machine, machine.data);
    }

    private ParticleAcceleratorMenu(int id, Inventory inv, ParticleAcceleratorBlockEntity machine, ContainerData data) {
        super(ModMenuTypes.PARTICLE_ACCELERATOR_MENU.get(), id);
        this.machine = machine;
        this.data = data;
        checkContainerDataCount(data, 16);
        var container = new ModItemStackHandlerContainer(machine.getInventory(), machine::setChanged);
        int[] positions = {26, 46, 114, 134, 152};
        for (int i = 0; i < SLOTS; i++) {
            int slot = i;
            addSlot(new Slot(container, i, positions[i], i == BATTERY || i == A && kind() == Kind.DIPOLE ? 70 : 96) {
                @Override public boolean isActive() { return slotVisible(slot); }
                @Override public boolean mayPlace(ItemStack item) { return isActive() && container.canPlaceItem(slot, item); }
                @Override public boolean mayPickup(Player player) { return isActive(); }
                @Override public int getMaxStackSize() {
                    return slot == BATTERY || slot == A && (kind() == Kind.DIPOLE || kind() == Kind.QUADRUPOLE)
                            ? 1 : super.getMaxStackSize();
                }
            });
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) addSlot(new Slot(inv, 9 + row * 9 + col, 8 + col * 18, 147 + row * 18));
        }
        for (int col = 0; col < 9; col++) addSlot(new Slot(inv, col, 8 + col * 18, 205));
        addDataSlots(data);
    }

    private static ParticleAcceleratorBlockEntity requireMachine(Inventory inv, FriendlyByteBuf buffer) {
        var pos = buffer.readBlockPos();
        if (inv.player.level().getBlockEntity(pos) instanceof ParticleAcceleratorBlockEntity machine) return machine;
        throw new IllegalStateException("Missing particle accelerator at " + pos);
    }

    public Kind kind() { return machine.kind(); }
    public boolean slotVisible(int index) {
        if (index == BATTERY) return kind().cooled();
        return kind() == Kind.SOURCE || kind() == Kind.DETECTOR
                || index == A && (kind() == Kind.QUADRUPOLE || kind() == Kind.DIPOLE);
    }
    public int energy() { return ContainerDataCodec.readInt(data, 0); }
    public int cold() { return data.get(2); }
    public int warm() { return data.get(3); }
    public float kelvin() { return data.get(4) / 2F; }
    public State state() { return State.values()[Math.max(0, Math.min(State.values().length - 1, data.get(5)))]; }
    public Status reason() { return Status.values()[Math.max(0, Math.min(Status.values().length - 1, data.get(6)))]; }
    public int momentum() { return ContainerDataCodec.readInt(data, 7); }
    public int defocus() { return data.get(9); }
    public boolean enabled() { return data.get(10) == 1; }
    public Direction route(int index) { return Direction.from2DDataValue(data.get(11 + index)); }
    public int threshold() { return ContainerDataCodec.readInt(data, 14); }

    @Override public boolean stillValid(Player player) {
        var level = machine.getLevel();
        var pos = machine.getBlockPos();
        return level != null && level == player.level() && !player.isSpectator() && !machine.isRemoved()
                && level.hasChunkAt(pos) && level.getBlockEntity(pos) == machine
                && player.distanceToSqr(pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5) <= 64;
    }

    @Override public boolean clickMenuButton(Player player, int button) {
        return stillValid(player) && machine.control(button);
    }

    @Override public ItemStack quickMoveStack(Player player, int index) {
        if (index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        var slot = slots.get(index);
        if (!slot.hasItem() || !slot.mayPickup(player)) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem(), before = stack.copy();
        boolean moved = index < SLOTS && moveItemStackTo(stack, SLOTS, slots.size(), true);
        if (index >= SLOTS) {
            for (int target : new int[]{A, B, BATTERY}) {
                if (slots.get(target).mayPlace(stack) && moveItemStackTo(stack, target, target + 1, false)) {
                    moved = true;
                    break;
                }
            }
        }
        if (!moved || before.getCount() == stack.getCount()) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY); else slot.setChanged();
        slot.onTake(player, stack);
        return before;
    }
}
