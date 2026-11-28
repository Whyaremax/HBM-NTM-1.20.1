package com.hbm_m.blockentity.machines;

import com.hbm_m.api.energy.LongEnergyWrapper;
import com.hbm_m.api.fluids.IFluidStandardTransceiverMK2;
import com.hbm_m.api.fluids.VanillaFluidEquivalence;
import com.hbm_m.block.machines.MachineChungusBlock;
import com.hbm_m.blockentity.BaseMachineBlockEntity;
import com.hbm_m.blockentity.ModBlockEntities;
import com.hbm_m.capability.ModCapabilities;
import com.hbm_m.interfaces.IEnergyModeHolder;
import com.hbm_m.interfaces.IEnergyProvider;
import com.hbm_m.interfaces.IEnergyReceiver;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.inventory.fluid.tank.FluidTank;
import com.hbm_m.recipe.SteamTurbineProcess;
import com.hbm_m.sound.ClientSoundBootstrap;
import com.hbm_m.sound.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import org.jetbrains.annotations.Nullable;

/**
 * Leviathan controller. The pressure selector gates new feed, never the identity
 * or processing of fluid already paid into the turbine.
 */
public class MachineChungusBlockEntity extends BaseMachineBlockEntity
        implements IEnergyModeHolder, IFluidStandardTransceiverMK2 {
    public static final double LOOP_SOUND_RANGE = 48.0;
    public static final long ENERGY_CAPACITY = 8_000_000L, ENERGY_EXTRACT_RATE = 160_000L;
    public static final int STEAM_CAPACITY = 1_024_000, SPENT_STEAM_CAPACITY = 1_024_000;
    public static final double EFFICIENCY = .85D;
    public static final long FLYWHEEL_MAX_ENERGY = ENERGY_CAPACITY * 4;
    private final FluidTank steamTank, spentSteamTank;
    private final FluidTank[] tanks, inputs, outputs;
    private long flywheelEnergy, maxPower;
    private double spin;
    private float anim, prevAnim;
    private SteamGrade selectedGrade = SteamGrade.AUTOMATIC;
    private boolean active, operational, loading, dirty, capsLive = true;
    private int capGeneration, packetTicks;
    private LazyOptional<IFluidHandler> combinedFluid = LazyOptional.empty();
    private LazyOptional<IFluidHandler> inputFluid = LazyOptional.empty();
    private LazyOptional<IFluidHandler> outputFluid = LazyOptional.empty();
    private LazyOptional<EnergyPort> nativeEnergy = LazyOptional.empty();
    private LazyOptional<IEnergyStorage> forgeEnergy = LazyOptional.empty();

    public MachineChungusBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.MACHINE_CHUNGUS_BE.get(), pos, state, 0,
                ENERGY_CAPACITY, 0, ENERGY_EXTRACT_RATE);
        steamTank = tank(ModFluids.STEAM.getSource(), STEAM_CAPACITY);
        spentSteamTank = tank(ModFluids.SPENTSTEAM.getSource(), SPENT_STEAM_CAPACITY);
        tanks = new FluidTank[]{steamTank, spentSteamTank};
        inputs = new FluidTank[]{steamTank}; outputs = new FluidTank[]{spentSteamTank};
        rebuildCaps();
    }
    private FluidTank tank(Fluid fluid, int capacity) {
        return new FluidTank(fluid, capacity) {
            @Override public void onContentsChanged() {
                if (!loading) { dirty = true; setChanged(); }
            }
        };
    }
    public static void tick(Level level, BlockPos pos, BlockState state, MachineChungusBlockEntity be) {
        be.prevAnim = be.anim;
        if (level.isClientSide) {
            if (be.active) {
                be.anim += 25F;
                if (be.anim >= 360F) { be.anim -= 360F; be.prevAnim -= 360F; }
            }
            ClientSoundBootstrap.updateTurbineSound(be, be.spin > .001D, LOOP_SOUND_RANGE,
                    () -> be.createLoopingSoundReflect(ModSounds.CHUNGUS_TURBINE.get()));
            return;
        }
        if (!be.isLoaded()) return;
        be.ensureNetworkInitialized(); be.processTurbine();
        if (++be.packetTicks >= 5) {
            be.packetTicks = 0;
            if (be.dirty) be.sendUpdateToClient();
            be.dirty = false;
        }
    }
    private void processTurbine() {
        if (operational) {
            var result = SteamTurbineProcess.process(steamTank, spentSteamTank, 1D, EFFICIENCY,
                    Math.max(0, FLYWHEEL_MAX_ENERGY - flywheelEnergy));
            if (result.operations() > 0) {
                flywheelEnergy += result.energyGenerated();
                maxPower = result.energyGenerated(); dirty = true;
            }
        }
        // Existing saved energy is never overwritten. Full electrical/flywheel
        // buffers backpressure the fluid transaction instead of wasting steam.
        double previousSpin = spin;
        spin = (double) flywheelEnergy / FLYWHEEL_MAX_ENERGY;
        long target = flywheelEnergy <= 0 ? 0 : Math.max(1,
                SteamTurbineProcess.saturatedFloor(Math.max(spin, .05D) * Math.max(1, maxPower)));
        long output = Math.min(Math.min(target, flywheelEnergy), Math.max(0, capacity - energy));
        if (output > 0) { flywheelEnergy -= output; setEnergyStored(energy + output); dirty = true; }
        boolean previousActive = active;
        active = output > 0 || flywheelEnergy > 0;
        dirty |= previousActive != active || previousSpin != spin;
        if (dirty) setChanged();
    }
    private boolean canAccept(Fluid fluid, int pressure) {
        var definition = SteamTurbineProcess.resolve(fluid, EFFICIENCY);
        return isLoaded() && pressure == 0 && steamTank.getPressure() == 0 && spentSteamTank.getPressure() == 0
                && definition != null && selectedGrade.accepts(fluid)
                && (steamTank.isEmpty() || VanillaFluidEquivalence.sameSubstance(steamTank.getStoredFluid(), fluid))
                && (spentSteamTank.isEmpty() || VanillaFluidEquivalence.sameSubstance(spentSteamTank.getStoredFluid(), definition.output()));
    }
    @Override public long getDemand(Fluid fluid, int pressure) {
        return canAccept(fluid, pressure) ? Math.max(0, steamTank.getCapacityMb() - steamTank.getFill()) : 0;
    }
    @Override public long transferFluid(Fluid fluid, int pressure, long amount) {
        if (amount <= 0 || !canAccept(fluid, pressure)) return amount;
        if (steamTank.isEmpty() && !VanillaFluidEquivalence.sameSubstance(steamTank.getTankType(), fluid)) steamTank.conform(fluid);
        return amount - steamTank.fillMb(fluid, (int) Math.min(Integer.MAX_VALUE, amount));
    }
    @Override public long getFluidAvailable(Fluid fluid, int pressure) {
        return isLoaded() ? IFluidStandardTransceiverMK2.super.getFluidAvailable(fluid, pressure) : 0;
    }
    @Override public void useUpFluid(Fluid fluid, int pressure, long amount) {
        if (isLoaded() && amount > 0) IFluidStandardTransceiverMK2.super.useUpFluid(fluid, pressure, amount);
    }
    @Override public boolean canConnect(Fluid fluid, Direction side) {
        return selectedGrade.accepts(fluid) && SteamTurbineProcess.resolve(fluid, EFFICIENCY) != null
                || VanillaFluidEquivalence.sameSubstance(fluid, spentSteamTank.getTankType());
    }
    @Override public boolean isLoaded() { return capsLive && !isRemoved() && level != null && level.hasChunkAt(worldPosition); }
    @Override public int getCurrentMode() { return 2; }
    @Override public FluidTank[] getAllTanks() { return tanks; }
    @Override public FluidTank[] getReceivingTanks() { return inputs; }
    @Override public FluidTank[] getSendingTanks() { return outputs; }
    public FluidTank getSteamTank() { return steamTank; }
    public FluidTank getSpentSteamTank() { return spentSteamTank; }
    public long getFlywheelEnergy() { return flywheelEnergy; }
    public long getFlywheelMaxEnergy() { return FLYWHEEL_MAX_ENERGY; }
    public boolean isActive() { return active; }
    public double getSpin() { return spin; }
    public float getAnim(float partial) { return prevAnim + (anim - prevAnim) * partial; }
    public SteamGrade getSelectedGrade() { return selectedGrade; }
    public boolean isGradeSwitchPending() {
        if (selectedGrade == SteamGrade.AUTOMATIC) return false;
        var rule = SteamTurbineProcess.resolve(selectedGrade.fluid(), EFFICIENCY);
        return !steamTank.isEmpty() && !selectedGrade.accepts(steamTank.getStoredFluid())
                || !spentSteamTank.isEmpty() && rule != null
                    && !VanillaFluidEquivalence.sameSubstance(spentSteamTank.getStoredFluid(), rule.output());
    }
    public boolean setAutomaticGrade() { return setSteamGrade(SteamGrade.AUTOMATIC); }
    public boolean cycleSteamGrade() { return setSteamGrade(selectedGrade.nextManual()); }

    private boolean setSteamGrade(SteamGrade grade) {
        if (level == null || level.isClientSide || selectedGrade == grade) return false;
        selectedGrade = grade;
        dirty = true;
        setChanged();
        sendUpdateToClient();
        return true;
    }

    public float getPressureLeverAngle() {
        SteamGrade showing = selectedGrade == SteamGrade.AUTOMATIC ? SteamGrade.ofFluid(steamTank.getTankType()) : selectedGrade;
        return 15F - Math.max(0, showing.ordinal() - 1) * 10F;
    }

    public enum SteamGrade {
        AUTOMATIC("automatic"), STEAM("steam"), HOT("hot"), SUPERHOT("superhot"), ULTRAHOT("ultrahot");

        private final String id;
        SteamGrade(String id) { this.id = id; }
        public @Nullable Fluid fluid() {
            return switch (this) {
                case AUTOMATIC -> null;
                case STEAM -> ModFluids.STEAM.getSource();
                case HOT -> ModFluids.HOTSTEAM.getSource();
                case SUPERHOT -> ModFluids.SUPERHOTSTEAM.getSource();
                case ULTRAHOT -> ModFluids.ULTRAHOTSTEAM.getSource();
            };
        }
        public boolean accepts(Fluid input) {
            return this == AUTOMATIC || VanillaFluidEquivalence.sameSubstance(fluid(), input);
        }
        public Component label() {
            return this == AUTOMATIC ? Component.translatable("gui.hbm_m.chungus.automatic") : fluid().getFluidType().getDescription();
        }
        private SteamGrade nextManual() { return this == ULTRAHOT ? STEAM : values()[ordinal() + 1]; }
        private static SteamGrade ofFluid(Fluid input) {
            for (var grade : values()) if (grade != AUTOMATIC && grade.accepts(input)) return grade;
            return STEAM;
        }
        private static SteamGrade fromId(String id) {
            for (var grade : values()) if (grade.id.equals(id)) return grade;
            return AUTOMATIC;
        }
    }
    public boolean toggleOperational() {
        operational = !operational; dirty = true; setChanged(); sendUpdateToClient(); return operational;
    }
    public boolean isOperational() { return operational; }
    @Override public void setEnergyStored(long amount) { super.setEnergyStored(amount); if (!loading) dirty = true; }
    public void drops() {}
    private Object createLoopingSoundReflect(SoundEvent sound) {
        try {
            return Class.forName("com.hbm_m.client.sound.ChungusLoopSoundFactory")
                    .getMethod("create", MachineChungusBlockEntity.class, SoundEvent.class).invoke(null, this, sound);
        } catch (ReflectiveOperationException error) { throw new IllegalStateException(error); }
    }
    private final class EnergyPort implements IEnergyProvider, IEnergyReceiver {
        final int generation = capGeneration;
        boolean live() { return generation == capGeneration && isLoaded(); }
        @Override public boolean canConnectEnergy(Direction side) { return live(); }
        @Override public long getEnergyStored() { return live() ? energy : 0; }
        @Override public long getMaxEnergyStored() { return live() ? capacity : 0; }
        @Override public void setEnergyStored(long amount) { if (live()) MachineChungusBlockEntity.this.setEnergyStored(amount); }
        @Override public long getProvideSpeed() { return live() ? maxExtract : 0; }
        @Override public long extractEnergy(long amount, boolean simulate) { return live() ? MachineChungusBlockEntity.this.extractEnergy(amount, simulate) : 0; }
        @Override public boolean canExtract() { return live() && MachineChungusBlockEntity.this.canExtract(); }
        @Override public long getReceiveSpeed() { return 0; }
        @Override public Priority getPriority() { return Priority.NORMAL; }
        @Override public long receiveEnergy(long amount, boolean simulate) { return 0; }
        @Override public boolean canReceive() { return false; }
    }
    /** Preserve explicit UP output/other-side input, but parts request a combined internal view. */
    private final class FluidPort implements IFluidHandler {
        final int generation = capGeneration;
        final boolean input, output;
        FluidPort(boolean input, boolean output) { this.input = input; this.output = output; }
        boolean live() { return generation == capGeneration && isLoaded(); }
        private FluidTank tankAt(int index) { return index < 0 || index >= getTanks() ? null : input ? tanks[index] : spentSteamTank; }
        @Override public int getTanks() { return input && output ? 2 : 1; }
        @Override public FluidStack getFluidInTank(int index) {
            var tank = tankAt(index);
            return !live() || tank == null || tank.isEmpty() ? FluidStack.EMPTY
                    : new FluidStack(VanillaFluidEquivalence.forVanillaContainerFill(tank.getStoredFluid()), tank.getFill());
        }
        @Override public int getTankCapacity(int index) { var tank = tankAt(index); return tank == null ? 0 : tank.getCapacityMb(); }
        @Override public boolean isFluidValid(int index, FluidStack stack) {
            return live() && input && index == 0 && !stack.isEmpty() && canAccept(stack.getFluid(), 0);
        }
        @Override public int fill(FluidStack stack, FluidAction action) {
            if (!isFluidValid(0, stack)) return 0;
            int amount = Math.min(stack.getAmount(), (int) getDemand(stack.getFluid(), 0));
            return action.execute() ? amount - (int) transferFluid(stack.getFluid(), 0, amount) : amount;
        }
        @Override public FluidStack drain(FluidStack stack, FluidAction action) {
            return stack.isEmpty() || !VanillaFluidEquivalence.sameSubstance(stack.getFluid(), spentSteamTank.getStoredFluid())
                    ? FluidStack.EMPTY : drain(stack.getAmount(), action);
        }
        @Override public FluidStack drain(int amount, FluidAction action) {
            if (!live() || !output || amount <= 0 || spentSteamTank.isEmpty()) return FluidStack.EMPTY;
            // Capture identity before draining the final mB.
            Fluid fluid = VanillaFluidEquivalence.forVanillaContainerFill(spentSteamTank.getStoredFluid());
            int drained = Math.min(amount, spentSteamTank.getFill());
            return new FluidStack(fluid, action.execute() ? spentSteamTank.drainMb(drained) : drained);
        }
    }
    private void rebuildCaps() {
        capsLive = true; capGeneration++;
        inputFluid = LazyOptional.of(() -> new FluidPort(true, false));
        outputFluid = LazyOptional.of(() -> new FluidPort(false, true));
        combinedFluid = LazyOptional.of(() -> new FluidPort(true, true));
        var energy = new EnergyPort();
        nativeEnergy = LazyOptional.of(() -> energy);
        forgeEnergy = LazyOptional.of(() -> new LongEnergyWrapper(energy, null));
    }
    @Override public <T> LazyOptional<T> getMachineCapability(Capability<T> capability, @Nullable Direction side) {
        if (capability == ForgeCapabilities.FLUID_HANDLER)
            return (side == null ? combinedFluid : side == Direction.UP ? outputFluid : inputFluid).cast();
        if (capability == ForgeCapabilities.ENERGY) return forgeEnergy.cast();
        if (capability == ModCapabilities.HBM_ENERGY_PROVIDER || capability == ModCapabilities.HBM_ENERGY_CONNECTOR) return nativeEnergy.cast();
        if (capability == ModCapabilities.HBM_ENERGY_RECEIVER || capability == ForgeCapabilities.ITEM_HANDLER) return LazyOptional.empty();
        return super.getMachineCapability(capability, side);
    }
    @Override public void invalidateCaps() {
        capsLive = false; capGeneration++;
        inputFluid.invalidate(); outputFluid.invalidate(); combinedFluid.invalidate(); nativeEnergy.invalidate(); forgeEnergy.invalidate();
        super.invalidateCaps();
    }
    @Override public void reviveCaps() { super.reviveCaps(); super.onLoad(); rebuildCaps(); }
    @Override public void setRemoved() {
        if (level != null && level.isClientSide) ClientSoundBootstrap.updateSound(this, false, null);
        super.setRemoved();
    }
    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag); tag.putInt("chungusSteamVersion", 2);
        steamTank.writeToNBT(tag, "steam"); spentSteamTank.writeToNBT(tag, "spent");
        tag.putBoolean("active", active); tag.putBoolean("operational", operational);
        tag.putString("steamGrade", selectedGrade.id);
        tag.putLong("flywheelEnergy", flywheelEnergy); tag.putLong("maxPower", maxPower); tag.putDouble("spin", spin);
    }
    @Override public void load(CompoundTag tag) {
        loading = true;
        try {
            super.load(tag); energy = Math.max(0, energy); capacity = Math.max(ENERGY_CAPACITY, Math.max(capacity, energy));
            steamTank.readFromNBT(tag, "steam"); spentSteamTank.readFromNBT(tag, "spent");
            active = tag.getBoolean("active"); operational = tag.getBoolean("operational");
            selectedGrade = SteamGrade.fromId(tag.getString("steamGrade"));
            flywheelEnergy = Math.max(0, tag.getLong("flywheelEnergy")); maxPower = Math.max(0, tag.getLong("maxPower"));
            spin = tag.getDouble("spin");
            if (!Double.isFinite(spin) || spin < 0) spin = (double) flywheelEnergy / FLYWHEEL_MAX_ENERGY;
        } finally { loading = false; }
    }
    @Override protected Component getDefaultName() { return Component.translatable("block.hbm_m.machine_chungus"); }
    @Override public Component getDisplayName() { return getDefaultName(); }
    @Override protected boolean isItemValidForSlot(int slot, ItemStack stack) { return false; }
    @Override public @Nullable AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) { return null; }
    @Override public AABB getRenderBoundingBox() {
        var state = getBlockState();
        if (state.getBlock() instanceof MachineChungusBlock block) {
            // The original lever just overhangs its physical case by 1/4 block.
            return block.getStructureHelper().getRenderBoundingBox(worldPosition, state.getValue(MachineChungusBlock.FACING), .25);
        }
        return new AABB(worldPosition);
    }
}
