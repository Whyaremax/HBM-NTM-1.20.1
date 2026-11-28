package com.hbm_m.blockentity.machines;

import com.hbm_m.blockentity.ExternalMachineBlockEntity;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import com.hbm_m.blockentity.ModBlockEntities;
import com.hbm_m.inventory.menu.MachineSatLinkerMenu;
import com.hbm_m.item.ISatChip;
import com.hbm_m.platform.ModItemStackHandler;
import com.hbm_m.satellite.SatelliteManager;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

//? if forge {
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandler;
//?}

/**
 * Port of legacy {@code TileEntityMachineSatLinker}: slot 0+1 copies slot 0's satellite chip
 * frequency onto slot 1 (so a designator can be matched to a payload before launch); slot 2
 * assigns a fresh random unused frequency to whatever chip is placed there.
 */
public class MachineSatLinkerBlockEntity extends ExternalMachineBlockEntity implements MenuProvider {

    private static final String RANDOMIZED_TAG = "hbm_m_satlinker_randomized";

    public static final int SLOT_COPY_SOURCE = 0;
    public static final int SLOT_COPY_TARGET = 1;
    public static final int SLOT_RANDOMIZE = 2;
    public static final int SLOT_COUNT = 3;

    private final ModItemStackHandler inventory = new ModItemStackHandler(SLOT_COUNT) {
        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }

        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            return stack.getItem() instanceof ISatChip;
        }

        @Override
        public int getSlotLimit(int slot) {
            return 1;
        }
    };

    //? if forge {
    private LazyOptional<IItemHandler> itemHandler = LazyOptional.empty();
    //?}

    public MachineSatLinkerBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.MACHINE_SATLINKER_BE.get(), pos, state);
    }

    public ModItemStackHandler getInventory() {
        return inventory;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, MachineSatLinkerBlockEntity be) {
        if (!(level instanceof ServerLevel server)) {
            return;
        }

        ItemStack source = be.inventory.getStackInSlot(SLOT_COPY_SOURCE);
        ItemStack target = be.inventory.getStackInSlot(SLOT_COPY_TARGET);
        if (source.getItem() instanceof ISatChip && target.getItem() instanceof ISatChip) {
            int sourceFrequency = ISatChip.getFreqS(source);
            if (ISatChip.getFreqS(target) != sourceFrequency) {
                ISatChip.setFreqS(target, sourceFrequency);
                be.setChanged();
            }
        }

        ItemStack toRandomize = be.inventory.getStackInSlot(SLOT_RANDOMIZE);
        if (toRandomize.getItem() instanceof ISatChip
                && !toRandomize.getOrCreateTag().getBoolean(RANDOMIZED_TAG)) {
            SatelliteManager manager = SatelliteManager.get(server);
            for (int attempt = 0; attempt < 128; attempt++) {
                int freq = server.getRandom().nextInt(SatelliteManager.MAX_FREQUENCY + 1);
                if (manager.isFreqTaken(freq)) continue;
                ISatChip.setFreqS(toRandomize, freq);
                toRandomize.getOrCreateTag().putBoolean(RANDOMIZED_TAG, true);
                be.setChanged();
                break;
            }
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.put("inventory", inventory.serializeNBT());
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        if (tag.contains("inventory")) {
            inventory.deserializeNBT(tag.getCompound("inventory"));
        }
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.hbm_m.machine_satlinker");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int containerId, @NotNull Inventory playerInventory, @NotNull Player player) {
        return new MachineSatLinkerMenu(containerId, playerInventory, this);
    }

    //? if forge {
    @Override
    public void onLoad() {
        super.onLoad();
        itemHandler = LazyOptional.of(() -> inventory);
    }

    @Override
    public @NotNull <T> LazyOptional<T> getMachineCapability(@NotNull Capability<T> cap,
                                                      @Nullable Direction side) {
        if (cap == ForgeCapabilities.ITEM_HANDLER) return itemHandler.cast();
        return super.getMachineCapability(cap, side);
    }

    @Override
    public void invalidateCaps() {
        itemHandler.invalidate();
        super.invalidateCaps();
    }
    //?}
}
