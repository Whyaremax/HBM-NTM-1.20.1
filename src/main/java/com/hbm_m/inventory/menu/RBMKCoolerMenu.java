package com.hbm_m.inventory.menu;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.rbmk.RBMKCoolerBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Read-only reactor telemetry; the cooler's coolant is handled through fluid ports. */
public final class RBMKCoolerMenu extends AbstractContainerMenu {
    public static final int DATA_COUNT = 6;
    public static final int TANK_CAPACITY = 4_000;
    private final RBMKCoolerBlockEntity blockEntity;
    private final ContainerData data;

    public RBMKCoolerMenu(int id, Inventory inventory, FriendlyByteBuf buffer) {
        this(id, inventory, require(inventory, buffer), new SimpleContainerData(DATA_COUNT));
    }

    public RBMKCoolerMenu(int id, Inventory inventory, RBMKCoolerBlockEntity blockEntity) {
        this(id, inventory, blockEntity, serverData(blockEntity));
    }

    private RBMKCoolerMenu(int id, Inventory inventory, RBMKCoolerBlockEntity blockEntity, ContainerData data) {
        super(ModMenuTypes.RBMK_COOLER_MENU.get(), id);
        checkContainerDataCount(data, DATA_COUNT);
        this.blockEntity = blockEntity;
        this.data = data;
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(inventory, 9 + row * 9 + column, 8 + column * 18, 84 + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) {
            addSlot(new Slot(inventory, column, 8 + column * 18, 142));
        }
        addDataSlots(data);
    }

    private static RBMKCoolerBlockEntity require(Inventory inventory, FriendlyByteBuf buffer) {
        BlockPos pos = buffer.readBlockPos();
        if (inventory.player.level().getBlockEntity(pos) instanceof RBMKCoolerBlockEntity cooler) return cooler;
        throw new IllegalStateException("No RBMK cooler at " + pos);
    }

    private static ContainerData serverData(RBMKCoolerBlockEntity cooler) {
        return new ContainerData() {
            @Override public int get(int index) {
                return switch (index) {
                    case 0 -> cooler.coldTank.getFill();
                    case 1 -> cooler.hotTank.getFill();
                    case 2, 3, 4, 5 -> ContainerDataCodec.word(Double.doubleToLongBits(cooler.heat), index - 2);
                    default -> 0;
                };
            }
            @Override public void set(int index, int value) { /* Server-side telemetry is never client writable. */ }
            @Override public int getCount() { return DATA_COUNT; }
        };
    }

    public RBMKCoolerBlockEntity getBlockEntity() { return blockEntity; }
    public int getColdAmount() { return Math.min(TANK_CAPACITY, Math.max(0, data.get(0))); }
    public int getWarmAmount() { return Math.min(TANK_CAPACITY, Math.max(0, data.get(1))); }
    public double getHeat() { return Double.longBitsToDouble(ContainerDataCodec.readLong(data, 2)); }

    @Override public boolean stillValid(Player player) {
        var level = blockEntity.getLevel();
        var pos = blockEntity.getBlockPos();
        return level == player.level() && !blockEntity.isRemoved() && level.hasChunkAt(pos)
                && level.getBlockEntity(pos) == blockEntity && level.getBlockState(pos).is(ModBlocks.RBMK_COOLER.get())
                && player.distanceToSqr(pos.getCenter()) <= 64;
    }

    @Override public ItemStack quickMoveStack(Player player, int index) {
        if (!stillValid(player) || index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (!slot.hasItem() || !slot.mayPickup(player)) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        boolean moved = index < 27 ? moveItemStackTo(stack, 27, 36, false) : moveItemStackTo(stack, 0, 27, false);
        if (!moved || original.getCount() == stack.getCount()) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }
}
