package com.hbm_m.inventory.menu;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.rbmk.RBMKHeaterBlockEntity;
import com.hbm_m.interfaces.IItemFluidIdentifier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

/** Original one-identifier inventory and source geometry, with synchronized read-only process telemetry. */
public final class RBMKHeaterMenu extends AbstractContainerMenu {
    public static final int DATA_COUNT = 14, TANK_CAPACITY = 16_000, RECOVERY_BUTTON = 0;
    private final RBMKHeaterBlockEntity blockEntity;
    private final ContainerData data;

    public RBMKHeaterMenu(int id, Inventory inventory, FriendlyByteBuf buffer) {
        this(id, inventory, require(inventory, buffer), new SimpleContainerData(DATA_COUNT));
    }
    public RBMKHeaterMenu(int id, Inventory inventory, RBMKHeaterBlockEntity blockEntity) {
        this(id, inventory, blockEntity, serverData(blockEntity));
    }
    private RBMKHeaterMenu(int id, Inventory inventory, RBMKHeaterBlockEntity blockEntity, ContainerData data) {
        super(ModMenuTypes.RBMK_HEATER_MENU.get(), id);
        checkContainerDataCount(data, DATA_COUNT);
        this.blockEntity = blockEntity;
        this.data = data;
        addSlot(new Slot(blockEntity.inventory, 0, 41, 45) {
            @Override public boolean mayPlace(ItemStack stack) {
                return !blockEntity.isStateQuarantined() && stack.getItem() instanceof IItemFluidIdentifier
                        && blockEntity.inventory.canPlaceItem(0, stack);
            }
            @Override public boolean mayPickup(Player player) { return RBMKHeaterMenu.this.stillValid(player); }
            @Override public int getMaxStackSize() { return 1; }
        });
        for (int row = 0; row < 3; row++) for (int column = 0; column < 9; column++)
            addSlot(new Slot(inventory, 9 + row * 9 + column, 8 + column * 18, 104 + row * 18));
        for (int column = 0; column < 9; column++)
            addSlot(new Slot(inventory, column, 8 + column * 18, 162));
        addDataSlots(data);
    }
    private static RBMKHeaterBlockEntity require(Inventory inventory, FriendlyByteBuf buffer) {
        BlockPos pos = buffer.readBlockPos();
        if (inventory.player.level().getBlockEntity(pos) instanceof RBMKHeaterBlockEntity heater) return heater;
        throw new IllegalStateException("No RBMK heater at " + pos);
    }
    private static int fluidId(Fluid fluid) {
        return fluid == null ? 0 : Math.max(0, BuiltInRegistries.FLUID.getId(fluid));
    }
    private static ContainerData serverData(RBMKHeaterBlockEntity heater) {
        return new ContainerData() {
            @Override public int get(int index) {
                return switch (index) {
                    case 0 -> heater.inputTank.getFill();
                    case 1 -> heater.outputTank.getFill();
                    case 2, 3, 4, 5 -> ContainerDataCodec.word(Double.doubleToLongBits(heater.heat), index - 2);
                    case 6, 7 -> ContainerDataCodec.word(heater.getLastOperations(), index - 6);
                    case 8, 9 -> ContainerDataCodec.word(fluidId(heater.getSelectedFluid()), index - 8);
                    case 10, 11 -> ContainerDataCodec.word(fluidId(heater.getOutputFluid()), index - 10);
                    case 12 -> heater.isStateQuarantined() ? 1 : 0;
                    case 13 -> heater.isRecoveryPaused() ? 1 : 0;
                    default -> 0;
                };
            }
            @Override public void set(int index, int value) { /* Never apply client data to server state. */ }
            @Override public int getCount() { return DATA_COUNT; }
        };
    }
    public RBMKHeaterBlockEntity getBlockEntity() { return blockEntity; }
    public int getInputAmount() { return Math.max(0, Math.min(TANK_CAPACITY, data.get(0))); }
    public int getOutputAmount() { return Math.max(0, Math.min(TANK_CAPACITY, data.get(1))); }
    public double getHeat() { return Double.longBitsToDouble(ContainerDataCodec.readLong(data, 2)); }
    public int getLastOperations() { return Math.max(0, ContainerDataCodec.readInt(data, 6)); }
    private Fluid fluid(int start) {
        Fluid fluid = BuiltInRegistries.FLUID.byId(ContainerDataCodec.readInt(data, start));
        return fluid == null ? Fluids.EMPTY : fluid;
    }
    public Fluid getInputFluid() { return fluid(8); }
    public Fluid getOutputFluid() { return fluid(10); }
    public boolean isStateQuarantined() { return data.get(12) != 0; }
    public boolean isRecoveryPaused() { return data.get(13) != 0; }
    @Override public boolean stillValid(Player player) {
        var level = blockEntity.getLevel();
        var pos = blockEntity.getBlockPos();
        return level != null && level == player.level() && !blockEntity.isRemoved() && level.hasChunkAt(pos)
                && level.getBlockEntity(pos) == blockEntity && level.getBlockState(pos).is(ModBlocks.RBMK_HEATER.get())
                && player.distanceToSqr(pos.getCenter()) <= 64;
    }
    @Override public boolean clickMenuButton(Player player, int button) {
        return stillValid(player) && button == RECOVERY_BUTTON
                && blockEntity.setRecoveryPaused(!blockEntity.isRecoveryPaused());
    }
    @Override public ItemStack quickMoveStack(Player player, int index) {
        if (!stillValid(player) || index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (!slot.hasItem() || !slot.mayPickup(player)) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem(), original = stack.copy();
        boolean moved;
        if (index == 0) moved = moveItemStackTo(stack, 1, slots.size(), true);
        else if (getSlot(0).mayPlace(stack) && moveItemStackTo(stack, 0, 1, false)) moved = true;
        else moved = index < 28 ? moveItemStackTo(stack, 28, 37, false) : moveItemStackTo(stack, 1, 28, false);
        if (!moved || original.getCount() == stack.getCount()) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY); else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }
}
