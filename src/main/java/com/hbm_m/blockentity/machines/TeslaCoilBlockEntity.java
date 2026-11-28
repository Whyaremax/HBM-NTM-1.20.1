package com.hbm_m.blockentity.machines;

import com.hbm_m.api.energy.EnergyNetworkManager;
import com.hbm_m.api.energy.PackedEnergyCapabilityProvider;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.ModBlockEntities;
import com.hbm_m.capability.ModCapabilities;
import com.hbm_m.config.ModClothConfig;
import com.hbm_m.interfaces.IEnergyReceiver;
import com.hbm_m.powerarmor.TeslaDischarge;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.util.LazyOptional;
import org.jetbrains.annotations.Nullable;

public final class TeslaCoilBlockEntity extends BlockEntity {
    public static final int CAPACITY = 100_000;
    public static final int TICK_COST = 5_000;
    private long energy;
    private int cooldown;
    private boolean registered;
    private int generation;
    private boolean capsLive = true;
    private LazyOptional<Port> receiver;
    private PackedEnergyCapabilityProvider forge;

    public TeslaCoilBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.TESLA_COIL.get(), pos, state);
        openPort();
    }

    public long energy() { return energy; }

    public static void tick(Level level, BlockPos pos, BlockState state, TeslaCoilBlockEntity coil) {
        if (!(level instanceof ServerLevel server) || coil.isRemoved()) return;
        if (!coil.registered) {
            EnergyNetworkManager.get(server).addNode(pos);
            coil.registered = true;
        }
        int cooldownBefore = coil.cooldown;
        if (coil.cooldown > 0) coil.cooldown--;
        if (server.getBlockState(pos.below()).is(ModBlocks.METEOR_BATTERY.get())) coil.energy = CAPACITY;
        if (coil.energy < TICK_COST) {
            if (coil.cooldown != cooldownBefore) coil.setChanged();
            return;
        }
        coil.energy -= TICK_COST;
        if (coil.cooldown == 0) {
            coil.cooldown = TeslaDischarge.PERIOD;
            TeslaDischarge.pulse(server, new Vec3(pos.getX() + .5, pos.getY() + 1.75, pos.getZ() + .5), 10, null);
        }
        coil.setChanged();
    }

    private final class Port implements IEnergyReceiver {
        private final int lease = generation;
        private boolean live() { return capsLive && generation == lease && !isRemoved() && level instanceof ServerLevel; }
        @Override public boolean canConnectEnergy(Direction side) { return live(); }
        @Override public long getEnergyStored() { return live() ? energy : 0; }
        @Override public long getMaxEnergyStored() { return live() ? CAPACITY : 0; }
        @Override public void setEnergyStored(long value) {
            if (live()) { energy = Math.max(0L, Math.min(value, CAPACITY)); setChanged(); }
        }
        @Override public long getReceiveSpeed() { return live() ? CAPACITY : 0; }
        @Override public Priority getPriority() { return Priority.NORMAL; }
        @Override public boolean canReceive() { return live() && energy < CAPACITY; }
        @Override public long receiveEnergy(long incoming, boolean simulate) {
            if (!canReceive() || incoming <= 0) return 0;
            long accepted = Math.min(incoming, CAPACITY - energy);
            if (!simulate) setEnergyStored(energy + accepted);
            return accepted;
        }
    }

    private void openPort() {
        var port = new Port();
        receiver = LazyOptional.of(() -> port);
        forge = new PackedEnergyCapabilityProvider(port);
    }

    @Override public <T> LazyOptional<T> getCapability(Capability<T> cap, @Nullable Direction side) {
        if (!capsLive || isRemoved()) return LazyOptional.empty();
        if (cap == ModCapabilities.HBM_ENERGY_RECEIVER || cap == ModCapabilities.HBM_ENERGY_CONNECTOR) return receiver.cast();
        if (ModClothConfig.get().enableExternalEnergy) {
            var external = forge.getCapability(cap, side);
            if (external.isPresent()) return external;
        }
        return super.getCapability(cap, side);
    }

    @Override public void invalidateCaps() {
        super.invalidateCaps();
        if (!capsLive) return;
        capsLive = false;
        generation++;
        receiver.invalidate();
        forge.invalidate();
    }

    @Override public void reviveCaps() {
        super.reviveCaps();
        if (!capsLive) { capsLive = true; openPort(); }
    }

    @Override public void setRemoved() { removeNode(); super.setRemoved(); }
    @Override public void onChunkUnloaded() { removeNode(); invalidateCaps(); super.onChunkUnloaded(); }

    private void removeNode() {
        if (registered && level instanceof ServerLevel server) {
            EnergyNetworkManager.get(server).removeNode(worldPosition);
            registered = false;
        }
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putLong("TeslaEnergy", energy);
        tag.putInt("TeslaCooldown", cooldown);
    }

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        energy = Math.max(0L, Math.min(tag.getLong("TeslaEnergy"), CAPACITY));
        cooldown = Mth.clamp(tag.getInt("TeslaCooldown"), 0, TeslaDischarge.PERIOD);
    }
}
