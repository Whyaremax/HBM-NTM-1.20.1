package com.hbm_m.blockentity.machines;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.ModBlockEntities;
import com.hbm_m.inventory.menu.SatDockMenu;
import com.hbm_m.item.ISatChip;
import com.hbm_m.item.ModItems;
import com.hbm_m.platform.ModItemStackHandler;
import com.hbm_m.satellite.Satellite;
import com.hbm_m.satellite.SatelliteManager;
import com.hbm_m.satellite.SatelliteMiner;
import com.hbm_m.satellite.SatelliteScience;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

//? if forge {
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandler;
//?}

import java.util.ArrayList;
import java.util.List;

/** Fifteen output slots plus one frequency-chip slot, with hopper/mod automation. */
public final class SatDockBlockEntity extends BlockEntity implements MenuProvider {
    public static final int OUTPUT_START = 0;
    public static final int OUTPUT_END = 14;
    public static final int SLOT_CHIP = 15;
    public static final int SLOT_COUNT = 16;

    private final ModItemStackHandler inventory = new ModItemStackHandler(SLOT_COUNT) {
        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }

        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            return slot == SLOT_CHIP && stack.getItem() instanceof ISatChip;
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot == SLOT_CHIP ? 1 : super.getSlotLimit(slot);
        }
    };

    //? if forge {
    private LazyOptional<IItemHandler> itemHandler = LazyOptional.empty();
    //?}

    public SatDockBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SAT_DOCK_BE.get(), pos, state);
    }

    public ModItemStackHandler getInventory() {
        return inventory;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, SatDockBlockEntity dock) {
        if (!(level instanceof ServerLevel server) || (server.getGameTime() % 20L) != 0L) return;
        tryDelivery(server, dock);
    }

    /** One bounded delivery attempt, exposed for deterministic GameTests. */
    public static boolean tryDelivery(ServerLevel server, SatDockBlockEntity dock) {
        ItemStack chip = dock.inventory.getStackInSlot(SLOT_CHIP);
        if (!(chip.getItem() instanceof ISatChip)) return false;
        Satellite satellite = SatelliteManager.get(server).getSatFromFreq(ISatChip.getFreqS(chip));
        List<ItemStack> cargo;
        if (satellite instanceof SatelliteScience science) {
            if (!science.hasCircuitReady(server)) return false;
            cargo = List.of(new ItemStack(ModItems.CRYSTAL_CIRCUIT.get()));
            if (!dock.canFit(cargo) || !science.claimCircuit(server)) return false;
        } else if (satellite instanceof SatelliteMiner miner && miner.canDeliver(server)) {
            cargo = createCargo(server, miner.isLunar());
            if (!dock.canFit(cargo) || !miner.claimDelivery(server)) return false;
        } else {
            return false;
        }
        for (ItemStack stack : cargo) dock.insertOutput(stack);
        dock.setChanged();
        return true;
    }

    private static List<ItemStack> createCargo(ServerLevel level, boolean lunar) {
        Item[] pool = lunar
                ? new Item[] { ModBlocks.MOON_TURF.get().asItem(), Items.IRON_NUGGET,
                        Items.GOLD_NUGGET, Items.REDSTONE, Items.GLOWSTONE_DUST,
                        Items.QUARTZ, ModItems.LITHIUM_POWDER.get(), Items.DIAMOND }
                : new Item[] { Items.RAW_IRON, Items.RAW_COPPER, Items.RAW_GOLD,
                        Items.REDSTONE, Items.COAL, Items.LAPIS_LAZULI,
                        Items.QUARTZ, ModItems.FRAGMENT_METEORITE.get(), Items.DIAMOND };
        int rolls = 10 + level.random.nextInt(6);
        List<ItemStack> cargo = new ArrayList<>(rolls);
        for (int roll = 0; roll < rolls; roll++) {
            Item item = pool[level.random.nextInt(pool.length)];
            int count = item == Items.DIAMOND ? 1 : 1 + level.random.nextInt(4);
            cargo.add(new ItemStack(item, count));
        }
        return cargo;
    }

    private boolean canFit(List<ItemStack> cargo) {
        List<ItemStack> simulated = new ArrayList<>(OUTPUT_END + 1);
        for (int slot = OUTPUT_START; slot <= OUTPUT_END; slot++) {
            simulated.add(inventory.getStackInSlot(slot).copy());
        }
        for (ItemStack incoming : cargo) {
            ItemStack remaining = incoming.copy();
            for (ItemStack present : simulated) {
                if (remaining.isEmpty()) break;
                if (!present.isEmpty() && ItemStack.isSameItemSameTags(present, remaining)) {
                    int moved = Math.min(remaining.getCount(), present.getMaxStackSize() - present.getCount());
                    present.grow(moved);
                    remaining.shrink(moved);
                }
            }
            for (int slot = 0; slot < simulated.size() && !remaining.isEmpty(); slot++) {
                if (!simulated.get(slot).isEmpty()) continue;
                int moved = Math.min(remaining.getCount(), remaining.getMaxStackSize());
                simulated.set(slot, remaining.copyWithCount(moved));
                remaining.shrink(moved);
            }
            if (!remaining.isEmpty()) return false;
        }
        return true;
    }

    private void insertOutput(ItemStack incoming) {
        ItemStack remaining = incoming.copy();
        for (int slot = OUTPUT_START; slot <= OUTPUT_END && !remaining.isEmpty(); slot++) {
            ItemStack present = inventory.getStackInSlot(slot);
            if (!present.isEmpty() && ItemStack.isSameItemSameTags(present, remaining)) {
                int moved = Math.min(remaining.getCount(), present.getMaxStackSize() - present.getCount());
                if (moved > 0) {
                    present.grow(moved);
                    remaining.shrink(moved);
                }
            }
        }
        for (int slot = OUTPUT_START; slot <= OUTPUT_END && !remaining.isEmpty(); slot++) {
            if (!inventory.getStackInSlot(slot).isEmpty()) continue;
            int moved = Math.min(remaining.getCount(), remaining.getMaxStackSize());
            inventory.setStackInSlot(slot, remaining.copyWithCount(moved));
            remaining.shrink(moved);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.put("inventory", inventory.serializeNBT().copy());
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        inventory.deserializeNBT(tag.getCompound("inventory"));
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.hbm_m.sat_dock");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, @NotNull Inventory playerInventory,
                                            @NotNull Player player) {
        return new SatDockMenu(id, playerInventory, this);
    }

    //? if forge {
    @Override
    public void onLoad() {
        super.onLoad();
        itemHandler = LazyOptional.of(() -> inventory);
    }

    @Override
    public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> cap,
                                                      @Nullable Direction side) {
        if (cap == ForgeCapabilities.ITEM_HANDLER) return itemHandler.cast();
        return super.getCapability(cap, side);
    }

    @Override
    public void invalidateCaps() {
        itemHandler.invalidate();
        super.invalidateCaps();
    }
    //?}
}
