package com.hbm_m.blockentity.machines.fusion;

import com.hbm_m.advancement.Milestones;
import com.hbm_m.api.energy.LongEnergyWrapper;
import com.hbm_m.blockentity.BaseMachineBlockEntity;
import com.hbm_m.blockentity.ModBlockEntities;
import com.hbm_m.config.ModClothConfig;
import com.hbm_m.interfaces.IEnergyModeHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.IEnergyStorage;
import org.jetbrains.annotations.Nullable;

public final class MachineIterBlockEntity extends BaseMachineBlockEntity implements IEnergyModeHolder {
    public static final long STARTUP_ENERGY = FusionMhdtPower.MAX_OUTPUT * 3 / 4;
    public static final long OUTPUT_PER_TICK = 50_000_000_000L;
    private static final long LEGACY_OUTPUT_BUFFER = 20_000_000_000_000L;

    private enum Phase { CHARGING, RUNNING, DRAINING }

    private Phase phase = Phase.CHARGING;
    private int portGeneration;
    private LazyOptional<IEnergyStorage> forgePort = LazyOptional.of(ForgePort::new);

    public MachineIterBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ITER_BE.get(), pos, state, 0, STARTUP_ENERGY, STARTUP_ENERGY, OUTPUT_PER_TICK);
    }

    public static void tick(Level level, BlockPos pos, BlockState state, MachineIterBlockEntity reactor) {
        reactor.ensureNetworkInitialized();
        if (reactor.phase == Phase.RUNNING && reactor.energy < OUTPUT_PER_TICK) {
            reactor.setEnergyStored(OUTPUT_PER_TICK);
            Milestones.award(reactor, "iter");
        } else if (reactor.phase == Phase.DRAINING && reactor.energy == 0) {
            reactor.setPhase(Phase.CHARGING);
        }
    }

    public Component toggle() {
        if (phase == Phase.RUNNING) {
            setPhase(energy > 0 ? Phase.DRAINING : Phase.CHARGING);
            return Component.translatable("gui.hbm_m.iter.stopped");
        }
        if (phase == Phase.DRAINING) {
            return Component.translatable("gui.hbm_m.iter.draining", energy);
        }
        if (energy < STARTUP_ENERGY) {
            return Component.translatable("gui.hbm_m.iter.charging", energy, STARTUP_ENERGY);
        }

        setEnergyStored(energy - STARTUP_ENERGY);
        setPhase(Phase.RUNNING);
        return Component.translatable("gui.hbm_m.iter.started");
    }

    private void setPhase(Phase next) {
        boolean runningChanged = isRunning() != (next == Phase.RUNNING);
        phase = next;
        capacity = next == Phase.CHARGING ? STARTUP_ENERGY : Math.max(OUTPUT_PER_TICK, energy);
        setChanged();
        if (runningChanged) sendUpdateToClient();
    }

    public boolean isRunning() {
        return phase == Phase.RUNNING;
    }

    @Override
    public void setEnergyStored(long value) {
        super.setEnergyStored(value);
        if (phase != Phase.CHARGING && capacity > OUTPUT_PER_TICK) {
            capacity = Math.max(OUTPUT_PER_TICK, energy);
        }
    }

    @Override
    public net.minecraft.world.phys.AABB getRenderBoundingBox() {
        return new net.minecraft.world.phys.AABB(worldPosition.offset(-7, 0, -7), worldPosition.offset(8, 6, 8));
    }

    @Override
    public int getCurrentMode() {
        // The same cable connection charges the reactor or carries the generated power.
        return phase == Phase.CHARGING ? 1 : 2;
    }

    @Override
    public boolean canReceive() {
        return !isRemoved() && phase == Phase.CHARGING && super.canReceive();
    }

    @Override
    public boolean canExtract() {
        return !isRemoved() && phase != Phase.CHARGING && super.canExtract();
    }

    @Override
    public long receiveEnergy(long amount, boolean simulate) {
        return amount > 0 ? super.receiveEnergy(amount, simulate) : 0;
    }

    @Override
    public long extractEnergy(long amount, boolean simulate) {
        return amount > 0 ? super.extractEnergy(amount, simulate) : 0;
    }

    @Override
    public <T> LazyOptional<T> getMachineCapability(Capability<T> cap, @Nullable Direction side) {
        return cap == ForgeCapabilities.ENERGY ? forgePort.cast() : super.getMachineCapability(cap, side);
    }

    @Override
    public void invalidateCaps() {
        portGeneration++;
        forgePort.invalidate();
        super.invalidateCaps();
    }

    @Override
    public void reviveCaps() {
        super.reviveCaps();
        forgePort.invalidate();
        forgePort = LazyOptional.of(ForgePort::new);
    }

    private final class ForgePort implements IEnergyStorage {
        private final int generation = portGeneration;
        private final LongEnergyWrapper output = new LongEnergyWrapper(MachineIterBlockEntity.this, null);

        @Override
        public int receiveEnergy(int amount, boolean simulate) {
            if (amount <= 0 || !canReceive()) return 0;
            long limit = Math.max(1L, ModClothConfig.get().externalEnergyTransferLimit);
            return (int) MachineIterBlockEntity.this.receiveEnergy(Math.min(amount, limit), simulate);
        }

        @Override
        public int extractEnergy(int amount, boolean simulate) {
            return canExtract() ? output.extractEnergy(amount, simulate) : 0;
        }

        @Override
        public int getEnergyStored() {
            // Input feeds the ignition capacitor directly. Forge sees the input face's remaining acceptance.
            return phase == Phase.CHARGING ? 0 : output.getEnergyStored();
        }

        @Override
        public int getMaxEnergyStored() {
            return phase == Phase.CHARGING ? (int) Math.min(Integer.MAX_VALUE, capacity - energy)
                    : output.getMaxEnergyStored();
        }

        @Override
        public boolean canExtract() {
            return generation == portGeneration && output.canExtract();
        }

        @Override
        public boolean canReceive() {
            return generation == portGeneration && ModClothConfig.get().enableExternalEnergy
                    && MachineIterBlockEntity.this.canReceive();
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putString("iterPhase", phase.name());
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        phase = switch (tag.getString("iterPhase")) {
            case "RUNNING" -> Phase.RUNNING;
            case "DRAINING" -> Phase.DRAINING;
            default -> Phase.CHARGING;
        };
        // Preserve energy already generated at the old rate. It drains at the new export limit.
        long savedLimit = phase == Phase.CHARGING ? STARTUP_ENERGY : LEGACY_OUTPUT_BUFFER;
        energy = Math.max(0L, Math.min(savedLimit, energy));
        capacity = phase == Phase.CHARGING ? STARTUP_ENERGY : Math.max(OUTPUT_PER_TICK, energy);
    }

    @Override
    protected Component getDefaultName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public Component getDisplayName() {
        return getDefaultName();
    }

    @Override
    protected boolean isItemValidForSlot(int slot, ItemStack stack) {
        return false;
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return null;
    }
}
