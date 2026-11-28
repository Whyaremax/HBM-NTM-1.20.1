package com.hbm_m.blockentity.machines;

import com.hbm_m.blockentity.ModBlockEntities;
import com.hbm_m.inventory.menu.SpentFuelPoolMenu;
import com.hbm_m.item.rbmk.RBMKRodItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** Passive, shielded 12-rod inventory. It removes heat without fission or burnup. */
public final class SpentFuelPoolBlockEntity extends BlockEntity implements MenuProvider {
    public static final int CAPACITY = 12;
    private static final double COOLING_STEP = .025;
    private int warmSlots;
    private long capabilityEpoch;
    private final ItemStackHandler rods = new ItemStackHandler(CAPACITY) {
        @Override public int getSlotLimit(int slot) { return 1; }
        @Override public boolean isItemValid(int slot, @NotNull ItemStack stack) { return stack.getItem() instanceof RBMKRodItem; }
        @Override public ItemStack extractItem(int slot, int count, boolean simulate) {
            if (!isCold(getStackInSlot(slot))) return ItemStack.EMPTY;
            return super.extractItem(slot, count, simulate);
        }
        @Override protected void onContentsChanged(int slot) {
            markTemperature(slot);
            setChanged();
        }
    };
    private LazyOptional<IItemHandler> itemCap = newPort();

    public SpentFuelPoolBlockEntity(BlockPos pos, BlockState state) { super(ModBlockEntities.SPENT_FUEL_POOL.get(), pos, state); }

    public static boolean isCold(ItemStack stack) {
        return RBMKRodItem.getCoreHeat(stack) < 50 && RBMKRodItem.getHullHeat(stack) < 50;
    }
    public IItemHandler inventory() { return rods; }
    private void markTemperature(int i) {
        boolean hot = rods.getStackInSlot(i).getItem() instanceof RBMKRodItem && !isCold(rods.getStackInSlot(i));
        if (hot) warmSlots |= 1 << i;
        else warmSlots &= ~(1 << i);
    }

    public int waterSides() {
        if (level == null) return 0;
        int faces = 0;
        for (Direction direction : Direction.values()) {
            var nearby = worldPosition.relative(direction);
            if (level.hasChunkAt(nearby) && level.getFluidState(nearby).is(FluidTags.WATER)) faces++;
        }
        return faces;
    }

    public static void tick(Level level, BlockPos pos, BlockState state, SpentFuelPoolBlockEntity pool) {
        if (level.isClientSide || pool.warmSlots == 0 || pool.waterSides() == 0) return;
        for (int i = 0; i < CAPACITY; i++) {
            if ((pool.warmSlots & (1 << i)) == 0) continue;
            var stack = pool.rods.getStackInSlot(i);
            if (stack.getItem() instanceof RBMKRodItem rod) {
                rod.updateHeat(level, stack, COOLING_STEP);
                rod.provideHeat(level, stack, 20, COOLING_STEP);
            }
            pool.markTemperature(i);
        }
        pool.setChanged();
    }

    public void dropInventory() {
        for (int i = 0; i < CAPACITY; i++) {
            var stack = rods.getStackInSlot(i);
            if (stack.isEmpty()) continue;
            rods.setStackInSlot(i, ItemStack.EMPTY);
            Block.popResource(level, worldPosition, stack);
        }
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.put("Rods", rods.serializeNBT());
    }
    @Override public void load(CompoundTag tag) {
        super.load(tag);
        resetPort();
        var saved = tag.getCompound("Rods").copy();
        saved.putInt("Size", CAPACITY);
        rods.deserializeNBT(saved);
        warmSlots = 0;
        for (int i = 0; i < CAPACITY; i++) markTemperature(i);
    }

    @Override public Component getDisplayName() { return Component.translatable("block.hbm_m.machine_waste_drum"); }
    @Override public AbstractContainerMenu createMenu(int id, Inventory playerInventory, Player player) {
        return new SpentFuelPoolMenu(id, playerInventory, this);
    }
    @Override public <T> @NotNull LazyOptional<T> getCapability(@NotNull Capability<T> cap, @Nullable Direction side) {
        if (cap != ForgeCapabilities.ITEM_HANDLER) return super.getCapability(cap, side);
        return live(capabilityEpoch) ? itemCap.cast() : LazyOptional.empty();
    }
    private boolean live(long epoch) {
        return epoch == capabilityEpoch && level != null && !level.isClientSide && !isRemoved()
                && level.hasChunkAt(worldPosition) && level.getBlockEntity(worldPosition) == this;
    }
    private LazyOptional<IItemHandler> newPort() {
        long epoch = capabilityEpoch;
        return LazyOptional.of(() -> new IItemHandler() {
            @Override public int getSlots() { return CAPACITY; }
            @Override public @NotNull ItemStack getStackInSlot(int slot) { return live(epoch) ? rods.getStackInSlot(slot) : ItemStack.EMPTY; }
            @Override public @NotNull ItemStack insertItem(int slot, @NotNull ItemStack stack, boolean simulate) {
                return live(epoch) ? rods.insertItem(slot, stack, simulate) : stack;
            }
            @Override public @NotNull ItemStack extractItem(int slot, int count, boolean simulate) {
                return live(epoch) ? rods.extractItem(slot, count, simulate) : ItemStack.EMPTY;
            }
            @Override public int getSlotLimit(int slot) { return live(epoch) ? rods.getSlotLimit(slot) : 0; }
            @Override public boolean isItemValid(int slot, @NotNull ItemStack stack) {
                return live(epoch) && rods.isItemValid(slot, stack);
            }
        });
    }
    private void resetPort() { itemCap.invalidate(); capabilityEpoch++; itemCap = newPort(); }
    @Override public void invalidateCaps() { super.invalidateCaps(); itemCap.invalidate(); capabilityEpoch++; }
    @Override public void reviveCaps() { super.reviveCaps(); resetPort(); }
}
