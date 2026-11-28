package com.hbm_m.inventory.menu;

import com.hbm_m.blockentity.machines.MachineLargeTurbineBlockEntity;
import com.hbm_m.inventory.ModItemStackHandlerContainer;
import com.hbm_m.lib.RefStrings;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;

public class MachineLargeTurbineMenu extends AbstractContainerMenu {

    private static final int MACHINE_SLOT_COUNT = MachineLargeTurbineBlockEntity.INVENTORY_SIZE;
    private static final int PLAYER_SLOT_START  = MACHINE_SLOT_COUNT;

    private final MachineLargeTurbineBlockEntity blockEntity;
    private final ModItemStackHandlerContainer machineContainer;
    private final ContainerData data;

    public MachineLargeTurbineMenu(int id, Inventory inventory, FriendlyByteBuf extraData) {
        this(id, inventory, getBlockEntity(inventory, extraData), new SimpleContainerData(8));
    }

    public MachineLargeTurbineMenu(int id, Inventory inventory, MachineLargeTurbineBlockEntity blockEntity) {
        this(id, inventory, blockEntity, blockEntity.getContainerData());
    }

    public MachineLargeTurbineMenu(int id, Inventory inventory, MachineLargeTurbineBlockEntity blockEntity, ContainerData data) {
        super(ModMenuTypes.LARGE_TURBINE_MENU.get(), id);
        checkContainerDataCount(data, 8); this.data = data; addDataSlots(data);
        this.blockEntity = blockEntity;
        this.machineContainer = new ModItemStackHandlerContainer(blockEntity.getInventory(), blockEntity::setChanged);

        this.addSlot(inputSlot(MachineLargeTurbineBlockEntity.SLOT_FLUID_ID_IN,   8,  17));
        this.addSlot(new TakeOnlySlot(machineContainer, MachineLargeTurbineBlockEntity.SLOT_FLUID_ID_OUT,  8,  53));
        this.addSlot(inputSlot(MachineLargeTurbineBlockEntity.SLOT_INPUT_IO_IN,  44,  17));
        this.addSlot(new TakeOnlySlot(machineContainer, MachineLargeTurbineBlockEntity.SLOT_INPUT_IO_OUT, 44,  53));
        this.addSlot(inputSlot(MachineLargeTurbineBlockEntity.SLOT_BATTERY,      98,  53));
        this.addSlot(inputSlot(MachineLargeTurbineBlockEntity.SLOT_OUTPUT_IO_IN, 152, 17));
        this.addSlot(new TakeOnlySlot(machineContainer, MachineLargeTurbineBlockEntity.SLOT_OUTPUT_IO_OUT, 152, 53));

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
            }
        }

        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(inventory, col, 8 + col * 18, 142));
        }
    }

    public static MachineLargeTurbineMenu create(int id, Inventory inventory, MachineLargeTurbineBlockEntity blockEntity) {
        return new MachineLargeTurbineMenu(id, inventory, blockEntity);
    }

    private static MachineLargeTurbineBlockEntity getBlockEntity(Inventory inventory, FriendlyByteBuf buffer) {
        BlockPos pos = buffer.readBlockPos();
        BlockEntity blockEntity = inventory.player.level().getBlockEntity(pos);
        if (blockEntity instanceof MachineLargeTurbineBlockEntity turbineBlockEntity) {
            return turbineBlockEntity;
        }
        throw new IllegalStateException("No MachineLargeTurbineBlockEntity found at " + pos + " for menu " + RefStrings.MODID + ":large_turbine_menu");
    }

    public MachineLargeTurbineBlockEntity getBlockEntity() {
        return blockEntity;
    }

    public long getEnergyStored() { return ContainerDataCodec.readLong(data, 0); }
    public long getMaxEnergyStored() { return ContainerDataCodec.readLong(data, 4); }
    public int getPowerScaled(int height) { long max = getMaxEnergyStored(); return max <= 0 ? 0 : (int) Math.max(0, Math.min(height, getEnergyStored() * (double) height / max)); }

    @Override
    public boolean stillValid(Player player) {
        if (blockEntity == null || blockEntity.getLevel() != player.level()) {
            return false;
        }
        BlockPos pos = blockEntity.getBlockPos();
        return !blockEntity.isRemoved() && player.level().hasChunkAt(pos) && player.level().getBlockEntity(pos) == blockEntity
                && player.distanceToSqr(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D) <= 64.0D;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        ItemStack result = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);

        if (slot != null && slot.hasItem()) {
            ItemStack stack = slot.getItem();
            result = stack.copy();

            if (index < MACHINE_SLOT_COUNT) {
                if (!this.moveItemStackTo(stack, PLAYER_SLOT_START, this.slots.size(), true)) {
                    return ItemStack.EMPTY;
                }
            } else if (!this.moveItemStackTo(stack, MachineLargeTurbineBlockEntity.SLOT_BATTERY, MachineLargeTurbineBlockEntity.SLOT_BATTERY + 1, false)
                    && !this.moveItemStackTo(stack, MachineLargeTurbineBlockEntity.SLOT_INPUT_IO_IN, MachineLargeTurbineBlockEntity.SLOT_INPUT_IO_IN + 1, false)
                    && !this.moveItemStackTo(stack, MachineLargeTurbineBlockEntity.SLOT_OUTPUT_IO_IN, MachineLargeTurbineBlockEntity.SLOT_OUTPUT_IO_IN + 1, false)
                    && !this.moveItemStackTo(stack, MachineLargeTurbineBlockEntity.SLOT_FLUID_ID_IN, MachineLargeTurbineBlockEntity.SLOT_FLUID_ID_IN + 1, false)) {
                return ItemStack.EMPTY;
            }

            if (stack.isEmpty()) {
                slot.set(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }

            slot.onTake(player, stack);
        }

        return result;
    }

    private Slot inputSlot(int slot, int x, int y) {
        return new Slot(machineContainer, slot, x, y) {
            @Override public boolean mayPlace(ItemStack stack) { return blockEntity.getInventory().isItemValid(slot, stack); }
        };
    }

    private static final class TakeOnlySlot extends Slot {
        private TakeOnlySlot(net.minecraft.world.Container container, int slot, int x, int y) {
            super(container, slot, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return false;
        }
    }
}
