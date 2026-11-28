package com.hbm_m.blockentity.crates;

import java.util.Arrays;
import java.util.stream.IntStream;

import org.jetbrains.annotations.Nullable;

import com.hbm_m.block.machines.crates.CrateType;
import com.hbm_m.blockentity.ModBlockEntities;
import com.hbm_m.blockentity.machines.MachineFelBlockEntity;
import com.hbm_m.inventory.menu.TungstenCrateMenu;
import com.hbm_m.item.ModItems;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

public class TungstenCrateBlockEntity extends BaseCrateBlockEntity {
    /** One crate load must receive strictly more than ten million units. */
    public static final int YHARONITE_EXPOSURE = 10_000_001;
    private static final String EXPOSURE = "hbm_fel_exposure";
    private static final String BATCH = "hbm_fel_polonium_batch";
    private int beamExposure;
    private int[] exposedSlots = new int[0];

    public TungstenCrateBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.TUNGSTEN_CRATE_BE.get(), pos, state, CrateType.TUNGSTEN.getSlotCount());
    }

    private int poloniumInSlot(int slot) {
        var stack = itemHandler.getStackInSlot(slot);
        return stack.is(ModItems.BILLET_POLONIUM.get()) && stack.getCount() <= stack.getMaxStackSize() ? stack.getCount() : 0;
    }

    private boolean matchesBatch(int[] slots) {
        if (slots.length != getSlotCount()) return false;
        boolean material = false;
        for (int slot = 0; slot < slots.length; slot++) {
            if (slots[slot] != poloniumInSlot(slot)) return false;
            material |= slots[slot] > 0;
        }
        return material;
    }

    private void resetExposure() {
        beamExposure = 0;
        exposedSlots = new int[0];
    }

    /** Only called synchronously from a traced, already paid FEL pulse. */
    public void acceptPaidFelPulse(MachineFelBlockEntity emitter) {
        if (!(level instanceof ServerLevel server) || isRemoved() || emitter.getLevel() != level) return;
        long paid = emitter.paidTungstenBeamUnits(this);
        if (paid <= 0) return;
        if (!matchesBatch(exposedSlots)) {
            beamExposure = 0;
            exposedSlots = IntStream.range(0, getSlotCount()).map(this::poloniumInSlot).toArray();
            if (Arrays.stream(exposedSlots).noneMatch(count -> count > 0)) {
                resetExposure();
                return;
            }
        }
        if ((long) beamExposure + paid >= YHARONITE_EXPOSURE) {
            int[] invoice = exposedSlots;
            resetExposure();
            for (int slot = 0; slot < invoice.length; slot++) {
                if (invoice[slot] > 0) {
                    itemHandler.setStackInSlot(slot, new ItemStack(ModItems.BILLET_YHARONITE.get(), invoice[slot]));
                }
            }
            server.sendParticles(ParticleTypes.SMOKE, worldPosition.getX() + .5,
                    worldPosition.getY() + 1.05, worldPosition.getZ() + .5, 8, .3, .08, .3, .02);
        } else {
            beamExposure += (int) paid;
        }
        setChanged();
    }

    public int getBeamExposure() {
        return beamExposure > 0 && matchesBatch(exposedSlots) ? beamExposure : 0;
    }

    @Override
    public void setChanged() {
        if (beamExposure > 0 && !matchesBatch(exposedSlots)) resetExposure();
        super.setChanged();
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (getBeamExposure() > 0) {
            tag.putInt(EXPOSURE, beamExposure);
            tag.putIntArray(BATCH, exposedSlots);
        }
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        resetExposure();
        int saved = tag.getInt(EXPOSURE);
        int[] batch = tag.getIntArray(BATCH);
        if (saved > 0 && saved < YHARONITE_EXPOSURE && matchesBatch(batch)) {
            beamExposure = saved;
            exposedSlots = batch;
        }
    }

    @Override
    public void saveToItem(ItemStack stack) {
        super.saveToItem(stack);
        var portable = stack.getTagElement("BlockEntityTag");
        if (portable != null) {
            portable.remove(EXPOSURE);
            portable.remove(BATCH);
        }
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.hbm_m.crate_tungsten");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        return new TungstenCrateMenu(containerId, playerInventory, this);
    }
}
