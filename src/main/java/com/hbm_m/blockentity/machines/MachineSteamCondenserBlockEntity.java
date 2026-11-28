package com.hbm_m.blockentity.machines;

import com.hbm_m.api.energy.LongEnergyWrapper;
import com.hbm_m.api.fluids.IFluidConnectorMK2;
import com.hbm_m.api.fluids.IFluidStandardReceiverMK2;
import com.hbm_m.api.fluids.IFluidStandardTransceiverMK2;
import com.hbm_m.api.fluids.VanillaFluidEquivalence;
import com.hbm_m.blockentity.BaseMachineBlockEntity;
import com.hbm_m.blockentity.ModBlockEntities;
import com.hbm_m.capability.ModCapabilities;
import com.hbm_m.interfaces.IEnergyProvider;
import com.hbm_m.interfaces.IEnergyReceiver;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.inventory.fluid.tank.FluidTank;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import org.jetbrains.annotations.Nullable;

/** Conserved spent-steam condensation, shared by passive and powered facilities. */
public class MachineSteamCondenserBlockEntity extends BaseMachineBlockEntity implements IFluidStandardTransceiverMK2 {
    public static final int POWER_PER_MB = 0;
    private final FluidTank[] tanks;
    private final long ratedCapacity;
    private final int powerPerMb;
    private boolean loading, dirty, capsLive = true;
    private int generation, age, waterTimer, throughput, syncTicks;
    private float fan, previousFan;
    private LazyOptional<IFluidHandler> fluidCapability = LazyOptional.empty();
    private LazyOptional<EnergyPort> energyCapability = LazyOptional.empty();
    private LazyOptional<IEnergyStorage> forgeEnergyCapability = LazyOptional.empty();

    public MachineSteamCondenserBlockEntity(BlockPos pos, BlockState state) {
        // Keep the published 8k buffers instead of shrinking old saves to 100mB.
        this(ModBlockEntities.STEAM_CONDENSER_BE.get(), pos, state, 8_000, 0, 0);
    }
    protected MachineSteamCondenserBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state,
            int tankCapacity, long energyCapacity, int powerPerMb) {
        super(type, pos, state, 0, energyCapacity, energyCapacity, 0);
        this.ratedCapacity = energyCapacity; this.powerPerMb = powerPerMb;
        tanks = new FluidTank[]{tank(ModFluids.SPENTSTEAM.getSource(), tankCapacity), tank(Fluids.WATER, tankCapacity)};
        rebuildCapabilities();
    }
    private FluidTank tank(Fluid fluid, int capacity) {
        return new FluidTank(fluid, capacity) {
            @Override public void onContentsChanged() { if (!loading) { dirty = true; setChanged(); } }
        };
    }
    public static void tick(Level level, BlockPos pos, BlockState state, MachineSteamCondenserBlockEntity be) {
        be.previousFan = be.fan;
        if (level.isClientSide) {
            if (be.waterTimer > 0) {
                be.fan += 30; be.waterTimer--;
                if (be.fan >= 360) { be.fan -= 360; be.previousFan -= 360; }
            }
            return;
        }
        if (!be.isLoaded()) return;
        if (be.isPowered()) be.ensureNetworkInitialized();
        int oldTimer = be.waterTimer, oldThroughput = be.throughput;
        be.age = (be.age + 1) % 2;
        if (be.waterTimer > 0) be.waterTimer--;
        be.throughput = 0;
        boolean ready = be.facilityReady();
        if (ready && be.validProcessTanks()) {
            int amount = Math.min(be.tanks[0].getFill(), be.tanks[1].getMaxFill() - be.tanks[1].getFill());
            if (be.powerPerMb > 0) amount = (int) Math.min(amount, be.energy / be.powerPerMb);
            if (amount > 0) {
                // Preflight both buffers and exact power. The old 95% unpaid
                // tolerance is not reproduced; partial paid work is allowed.
                be.tanks[0].drainMb(amount); be.tanks[1].fillMb(Fluids.WATER, amount);
                if (be.powerPerMb > 0) be.setEnergyStored(be.energy - (long) amount * be.powerPerMb);
                be.throughput = amount; be.waterTimer = 20;
            }
        }
        if (ready) for (var connection : be.connections()) {
            var target = connection.position();
            if (level.isOutsideBuildHeight(target) || !level.hasChunkAt(target)
                    || !(level.getBlockEntity(target) instanceof IFluidConnectorMK2)) continue;
            be.trySubscribe(ModFluids.SPENTSTEAM.getSource(), level, target, connection.outward());
            if (!be.tanks[1].isEmpty()) be.tryProvide(be.tanks[1], level, target, connection.outward());
        }
        be.dirty |= oldTimer != be.waterTimer || oldThroughput != be.throughput;
        if (be.dirty) be.setChanged();
        if (++be.syncTicks >= 5) {
            be.syncTicks = 0; if (be.dirty) be.sendUpdateToClient(); be.dirty = false;
        }
    }
    private boolean validProcessTanks() {
        return VanillaFluidEquivalence.sameSubstance(tanks[0].getTankType(), ModFluids.SPENTSTEAM.getSource())
                && VanillaFluidEquivalence.sameSubstance(tanks[1].getTankType(), Fluids.WATER)
                && (tanks[0].isEmpty() || VanillaFluidEquivalence.sameSubstance(tanks[0].getStoredFluid(), ModFluids.SPENTSTEAM.getSource()))
                && (tanks[1].isEmpty() || VanillaFluidEquivalence.sameSubstance(tanks[1].getStoredFluid(), Fluids.WATER))
                && tanks[0].getPressure() == 0 && tanks[1].getPressure() == 0;
    }
    public record Connection(BlockPos position, Direction outward) {}
    protected List<Connection> connections() {
        var connections = new ArrayList<Connection>();
        for (var direction : Direction.values()) connections.add(new Connection(worldPosition.relative(direction), direction));
        return connections;
    }
    protected boolean facilityReady() { return true; }
    protected boolean portSide(@Nullable Direction side) { return true; }
    public final boolean isPowered() { return powerPerMb > 0; }
    public int getPowerPerMb() { return powerPerMb; }
    public int getWaterTimer() { return waterTimer; }
    public int getThroughput() { return throughput; }
    @Override public void setEnergyStored(long amount) {
        long previous = energy;
        super.setEnergyStored(amount);
        if (!loading && previous != energy) dirty = true;
    }
    public boolean isActive() { return waterTimer > 0; }
    public float getFanRotation(float partial) { return previousFan + (fan - previousFan) * partial; }
    public FluidTank[] getTanks() { return tanks; }
    @Override public FluidTank[] getAllTanks() { return tanks; }
    @Override public FluidTank[] getReceivingTanks() { return new FluidTank[]{tanks[0]}; }
    @Override public FluidTank[] getSendingTanks() { return new FluidTank[]{tanks[1]}; }
    @Override public boolean isLoaded() { return capsLive && !isRemoved() && level != null && level.hasChunkAt(worldPosition); }
    @Override public boolean canConnectEnergy(Direction side) { return isPowered() && portSide(side); }
    @Override public boolean canConnect(Fluid fluid, Direction side) {
        return portSide(side) && (VanillaFluidEquivalence.sameSubstance(fluid, ModFluids.SPENTSTEAM.getSource())
                || VanillaFluidEquivalence.sameSubstance(fluid, Fluids.WATER));
    }
    @Override public long getDemand(Fluid fluid, int pressure) {
        return isLoaded() && facilityReady() && pressure == 0 && VanillaFluidEquivalence.sameSubstance(fluid, ModFluids.SPENTSTEAM.getSource())
                ? IFluidStandardTransceiverMK2.super.getDemand(fluid, pressure) : 0;
    }
    @Override public long transferFluid(Fluid fluid, int pressure, long amount) {
        return amount > 0 && getDemand(fluid, pressure) > 0 ? IFluidStandardTransceiverMK2.super.transferFluid(fluid, pressure, amount) : amount;
    }
    @Override public long getFluidAvailable(Fluid fluid, int pressure) {
        return isLoaded() && pressure == 0 ? IFluidStandardTransceiverMK2.super.getFluidAvailable(fluid, pressure) : 0;
    }
    @Override public void useUpFluid(Fluid fluid, int pressure, long amount) {
        if (amount > 0 && getFluidAvailable(fluid, pressure) > 0) IFluidStandardTransceiverMK2.super.useUpFluid(fluid, pressure, amount);
    }
    private final class FluidPort implements IFluidHandler {
        final int createdGeneration = generation;
        boolean live() { return createdGeneration == generation && isLoaded() && facilityReady(); }
        @Override public int getTanks() { return 2; }
        @Override public FluidStack getFluidInTank(int index) {
            return live() && index >= 0 && index < 2 && !tanks[index].isEmpty()
                    ? new FluidStack(VanillaFluidEquivalence.forVanillaContainerFill(tanks[index].getStoredFluid()), tanks[index].getFill()) : FluidStack.EMPTY;
        }
        @Override public int getTankCapacity(int index) { return index >= 0 && index < 2 ? tanks[index].getMaxFill() : 0; }
        @Override public boolean isFluidValid(int index, FluidStack stack) { return live() && index == 0 && !stack.isEmpty() && VanillaFluidEquivalence.sameSubstance(stack.getFluid(), ModFluids.SPENTSTEAM.getSource()); }
        @Override public int fill(FluidStack stack, FluidAction action) {
            if (!isFluidValid(0, stack) || !IFluidStandardReceiverMK2.receiverTankMatches(tanks[0], stack.getFluid(), 0)) return 0;
            int amount = Math.min(stack.getAmount(), Math.max(0, tanks[0].getMaxFill() - tanks[0].getFill()));
            return action.execute() ? tanks[0].fillMb(stack.getFluid(), amount) : amount;
        }
        @Override public FluidStack drain(FluidStack stack, FluidAction action) {
            return stack.isEmpty() || tanks[1].isEmpty() || !VanillaFluidEquivalence.sameSubstance(stack.getFluid(), tanks[1].getStoredFluid()) ? FluidStack.EMPTY : drain(stack.getAmount(), action);
        }
        @Override public FluidStack drain(int amount, FluidAction action) {
            if (!live() || amount <= 0 || tanks[1].isEmpty()) return FluidStack.EMPTY;
            Fluid fluid = VanillaFluidEquivalence.forVanillaContainerFill(tanks[1].getStoredFluid());
            int drained = Math.min(amount, tanks[1].getFill());
            return new FluidStack(fluid, action.execute() ? tanks[1].drainMb(drained) : drained);
        }
    }
    private final class EnergyPort implements IEnergyReceiver, IEnergyProvider {
        final int createdGeneration = generation;
        boolean live() { return createdGeneration == generation && isLoaded() && facilityReady(); }
        @Override public boolean canConnectEnergy(Direction side) { return live() && MachineSteamCondenserBlockEntity.this.canConnectEnergy(side); }
        @Override public long getEnergyStored() { return live() ? energy : 0; }
        @Override public long getMaxEnergyStored() { return live() ? capacity : 0; }
        @Override public void setEnergyStored(long amount) { if (live()) MachineSteamCondenserBlockEntity.this.setEnergyStored(amount); }
        @Override public long getReceiveSpeed() { return live() ? maxReceive : 0; }
        @Override public Priority getPriority() { return Priority.NORMAL; }
        @Override public boolean canReceive() { return live() && isPowered(); }
        @Override public long receiveEnergy(long amount, boolean simulate) { return live() ? MachineSteamCondenserBlockEntity.this.receiveEnergy(amount, simulate) : 0; }
        @Override public long getProvideSpeed() { return 0; }
        @Override public boolean canExtract() { return false; }
        @Override public long extractEnergy(long amount, boolean simulate) { return 0; }
    }
    private void rebuildCapabilities() {
        capsLive = true; generation++;
        fluidCapability = LazyOptional.of(FluidPort::new);
        var energy = new EnergyPort(); energyCapability = LazyOptional.of(() -> energy);
        forgeEnergyCapability = LazyOptional.of(() -> new LongEnergyWrapper(energy, null));
    }
    @Override public <T> LazyOptional<T> getMachineCapability(Capability<T> capability, @Nullable Direction side) {
        if (capability == ForgeCapabilities.ITEM_HANDLER) return LazyOptional.empty();
        if (capability == ForgeCapabilities.FLUID_HANDLER) return portSide(side) ? fluidCapability.cast() : LazyOptional.empty();
        if (capability == ForgeCapabilities.ENERGY) return isPowered() && portSide(side) ? forgeEnergyCapability.cast() : LazyOptional.empty();
        if (capability == ModCapabilities.HBM_ENERGY_RECEIVER || capability == ModCapabilities.HBM_ENERGY_CONNECTOR || capability == ModCapabilities.HBM_ENERGY_PROVIDER)
            return isPowered() && portSide(side) ? energyCapability.cast() : LazyOptional.empty();
        return super.getMachineCapability(capability, side);
    }
    @Override public void invalidateCaps() {
        capsLive = false; generation++; fluidCapability.invalidate(); energyCapability.invalidate(); forgeEnergyCapability.invalidate(); super.invalidateCaps();
    }
    @Override public void reviveCaps() { super.reviveCaps(); super.onLoad(); rebuildCapabilities(); }
    @Override public void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag); tag.putInt("condenser_version", 1);
        tanks[0].writeToNBT(tag, "input_steam"); tanks[1].writeToNBT(tag, "output_water");
        tag.putInt("age", age); tag.putInt("water_timer", waterTimer); tag.putInt("throughput", throughput);
    }
    @Override public void load(CompoundTag tag) {
        loading = true;
        try {
            super.load(tag); capacity = ratedCapacity; energy = Math.max(0, Math.min(energy, capacity));
            // FluidTank uses flattened prefix_amount/_max/_type/_p keys,
            // not a compound named after the prefix. Missing keys are already
            // guarded by readFromNBT, including old registry-only saves.
            tanks[0].readFromNBT(tag, "input_steam");
            tanks[1].readFromNBT(tag, "output_water");
            age = Math.floorMod(tag.getInt("age"), 2); waterTimer = Math.max(0, Math.min(20, tag.getInt("water_timer")));
            throughput = Math.max(0, tag.getInt("throughput"));
        } finally { loading = false; }
    }
    @Override protected Component getDefaultName() { return Component.translatable("container.hbm_m.steam_condenser"); }
    @Override public Component getDisplayName() { return getDefaultName(); }
    @Override protected boolean isItemValidForSlot(int slot, ItemStack stack) { return false; }
    @Override public @Nullable AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) { return null; }
}
