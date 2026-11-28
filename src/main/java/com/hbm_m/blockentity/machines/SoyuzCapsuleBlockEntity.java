package com.hbm_m.blockentity.machines;

import com.hbm_m.blockentity.ModBlockEntities;
import com.hbm_m.inventory.menu.SoyuzCapsuleMenu;
import com.hbm_m.platform.ModItemStackHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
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

import java.util.List;

/**
 * Persistent inventory left by a Soyuz cargo return. The first eighteen slots
 * preserve the launcher's cargo layout and slot 18 contains the recovered
 * launch vehicle, matching the legacy capsule contract.
 */
public final class SoyuzCapsuleBlockEntity extends BlockEntity implements MenuProvider {
    public static final int CARGO_START = 0;
    public static final int CARGO_END = 17;
    public static final int SLOT_ROCKET = 18;
    public static final int SLOT_COUNT = 19;

    private final ModItemStackHandler inventory = new ModItemStackHandler(SLOT_COUNT) {
        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };

    //? if forge {
    private LazyOptional<IItemHandler> itemHandler = LazyOptional.empty();
    //?}

    public SoyuzCapsuleBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SOYUZ_CAPSULE_BE.get(), pos, state);
    }

    public ModItemStackHandler getInventory() {
        return inventory;
    }

    /** Installs one landing payload without merging or reordering its slots. */
    public void storeLandingCargo(List<ItemStack> cargo) {
        for (int slot = CARGO_START; slot <= CARGO_END; slot++) {
            ItemStack stack = slot < cargo.size() ? cargo.get(slot) : ItemStack.EMPTY;
            inventory.setStackInSlot(slot, stack.copy());
        }
        inventory.setStackInSlot(SLOT_ROCKET,
                new ItemStack(SoyuzLauncherBlockEntity.rocketItem()));
        setChanged();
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
        return Component.translatable("container.hbm_m.soyuz_capsule");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, @NotNull Inventory playerInventory,
                                            @NotNull Player player) {
        return new SoyuzCapsuleMenu(id, playerInventory, this);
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
