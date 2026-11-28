package com.hbm_m.inventory.menu;

import com.hbm_m.blockentity.machines.MachineCombinationOvenBlockEntity;
import com.hbm_m.inventory.ModItemStackHandlerContainer;
import com.hbm_m.lib.RefStrings;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;

public class MachineCombinationOvenMenu extends AbstractContainerMenu {

    private final MachineCombinationOvenBlockEntity blockEntity;

    private static final int SLOT_INPUT = MachineCombinationOvenBlockEntity.SLOT_INPUT;
    private static final int SLOT_OUTPUT = MachineCombinationOvenBlockEntity.SLOT_OUTPUT;
    private static final int MACHINE_SLOT_COUNT = 4;
    private static final int PLAYER_INV_START = MACHINE_SLOT_COUNT;
    private static final int PLAYER_INV_END = MACHINE_SLOT_COUNT + 36;

    public MachineCombinationOvenMenu(int id, Inventory inventory, FriendlyByteBuf extraData) {
        this(id, inventory, getBlockEntity(inventory, extraData));
    }

    public MachineCombinationOvenMenu(int id, Inventory inventory, MachineCombinationOvenBlockEntity blockEntity) {
        super(ModMenuTypes.COMBINATION_OVEN_MENU.get(), id);
        this.blockEntity = blockEntity;

        var container = new ModItemStackHandlerContainer(blockEntity.getInventory(), blockEntity::setChanged);

        // Eingangsslot - Koordinaten aus dem 1.7.10-Original (ContainerFurnaceCombo, Slot 0).
        this.addSlot(new Slot(container, SLOT_INPUT, 26, 36) {
            @Override public boolean mayPlace(ItemStack stack){return blockEntity.getInventory().isItemValid(SLOT_INPUT,stack);}
        });

        // Ausgabeslot - Koordinaten aus dem 1.7.10-Original (ContainerFurnaceCombo, SlotSmelting 1).
        this.addSlot(new Slot(container, SLOT_OUTPUT, 89, 36) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false; // Nur Entnahme - wird von der Maschine befuellt.
            }
        });

        this.addSlot(new Slot(container,MachineCombinationOvenBlockEntity.SLOT_CONTAINER_INPUT,136,18){
            @Override public boolean mayPlace(ItemStack stack){return blockEntity.getInventory().isItemValid(MachineCombinationOvenBlockEntity.SLOT_CONTAINER_INPUT,stack);}
        });
        this.addSlot(new Slot(container,MachineCombinationOvenBlockEntity.SLOT_CONTAINER_OUTPUT,136,54){
            @Override public boolean mayPlace(ItemStack stack){return false;}
        });

        int playerInvX = 8;
        int playerInvY = 104;
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(inventory, col + row * 9 + 9, playerInvX + col * 18, playerInvY + row * 18));
            }
        }
        int hotbarY = playerInvY + 58;
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(inventory, col, playerInvX + col * 18, hotbarY));
        }
    }

    private static MachineCombinationOvenBlockEntity getBlockEntity(Inventory inventory, FriendlyByteBuf buffer) {
        BlockPos pos = buffer.readBlockPos();
        BlockEntity blockEntity = inventory.player.level().getBlockEntity(pos);
        if (blockEntity instanceof MachineCombinationOvenBlockEntity combinationOven) {
            return combinationOven;
        }
        throw new IllegalStateException("No MachineCombinationOvenBlockEntity found at " + pos + " for menu " + RefStrings.MODID + ":combination_oven_menu");
    }

    public MachineCombinationOvenBlockEntity getBlockEntity() {
        return blockEntity;
    }

    @Override
    public boolean stillValid(Player player) {
        return blockEntity!=null&&blockEntity.canPlayerAccess(player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack result = ItemStack.EMPTY;
        if(index<0||index>=slots.size())return result;
        Slot slot = this.slots.get(index);

        if (slot != null && slot.hasItem()) {
            ItemStack slotStack = slot.getItem();
            result = slotStack.copy();

            if (index < MACHINE_SLOT_COUNT) {
                if (!this.moveItemStackTo(slotStack, PLAYER_INV_START, PLAYER_INV_END, true)) {
                    return ItemStack.EMPTY;
                }
            } else {
                boolean moved=false;
                if(slots.get(SLOT_INPUT).mayPlace(slotStack))moved=moveItemStackTo(slotStack,SLOT_INPUT,SLOT_INPUT+1,false);
                if(!moved&&slots.get(MachineCombinationOvenBlockEntity.SLOT_CONTAINER_INPUT).mayPlace(slotStack))moved=moveItemStackTo(slotStack,MachineCombinationOvenBlockEntity.SLOT_CONTAINER_INPUT,MachineCombinationOvenBlockEntity.SLOT_CONTAINER_INPUT+1,false);
                if (!moved) {
                    return ItemStack.EMPTY;
                }
            }

            if (slotStack.isEmpty()) {
                slot.set(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }

            if (slotStack.getCount() == result.getCount()) {
                return ItemStack.EMPTY;
            }
            slot.onTake(player, slotStack);
        }
        return result;
    }
}
