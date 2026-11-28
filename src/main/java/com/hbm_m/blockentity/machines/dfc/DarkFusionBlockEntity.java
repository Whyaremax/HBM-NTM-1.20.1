package com.hbm_m.blockentity.machines.dfc;

import com.hbm_m.advancement.GenerationStreak;
import com.hbm_m.advancement.Milestones;
import com.hbm_m.api.energy.LongEnergyWrapper;
import com.hbm_m.block.machines.dfc.DarkFusionBlock;
import com.hbm_m.block.machines.dfc.DarkFusionBlock.Role;
import com.hbm_m.blockentity.BaseMachineBlockEntity;
import com.hbm_m.blockentity.ModBlockEntities;
import com.hbm_m.capability.ModCapabilities;
import com.hbm_m.config.ModClothConfig;
import com.hbm_m.interfaces.IEnergyProvider;
import com.hbm_m.interfaces.IEnergyReceiver;
import com.hbm_m.explosion.service.ExplosionService;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.inventory.menu.DarkFusionMenu;
import com.hbm_m.item.ModItems;
import com.hbm_m.lib.RefStrings;
import com.hbm_m.radiation.ChunkRadiationManager;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidUtil;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.templates.FluidTank;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class DarkFusionBlockEntity extends BaseMachineBlockEntity {
    public static final long OUTPUT_PER_TICK = 1_000_000_000_000_000L;
    public static final long STARTUP_ENERGY = 400_000_000_000_000L;
    public static final long SUSTAIN_ENERGY = 100_000_000_000_000L;
    public static final long EMITTER_STARTUP = STARTUP_ENERGY * 3 / 4;
    public static final long STABILIZER_STARTUP = STARTUP_ENERGY - EMITTER_STARTUP;
    public static final long EMITTER_SUSTAIN = SUSTAIN_ENERGY * 3 / 4;
    public static final long STABILIZER_SUSTAIN = SUSTAIN_ENERGY - EMITTER_SUSTAIN;

    private static final int BEAM_RANGE = 50;
    private static final int INJECTOR_RANGE = 15;
    private static final int CRYOGEL_PER_PULSE = 20;
    private static final int MELTDOWN_INSTABILITY = 100;
    private static final int LENS_MAX_DAMAGE = 432_000_000;

    public enum Status {
        OFFLINE, SETUP, INSERTS, FUEL, COOLANT, STARTUP_ENERGY, SUSTAIN_ENERGY, OUTPUT_FULL, RUNNING, UNSTABLE
    }

    private record Beam(DarkFusionBlockEntity emitter, DarkFusionBlockEntity receiver, int length) {}
    private record Layout(List<Beam> beams, List<DarkFusionBlockEntity> injectors, List<DarkFusionBlockEntity> stabilizers) {
        boolean ready() {
            return !beams.isEmpty() && !injectors.isEmpty() && !stabilizers.isEmpty();
        }
    }

    private final Role role;
    private final FluidTank[] tanks;
    private final Fluid[] injectorFuel;
    private final @Nullable GenerationStreak peak;
    private boolean armed;
    private boolean standaloneEmitter;
    private long queuedBeamEnergy;
    private boolean running;
    private int setting = 100;
    private int field;
    private int heat;
    private int instability;
    private int color;
    private int beamLength;
    private final int[] beamColors = new int[2];
    private long lastGenerated;
    private long lastBeamTick = Long.MIN_VALUE;
    private long lastCoreTick = Long.MIN_VALUE;
    private Status status = Status.OFFLINE;
    private boolean loading;
    private boolean telemetryDirty;
    private boolean capsLive = true;
    private int portGeneration;
    private LazyOptional<IFluidHandler> fluidPort = LazyOptional.of(FluidPort::new);
    private LazyOptional<PowerPort> nativePower = LazyOptional.of(() -> new PowerPort(null));
    private LazyOptional<IEnergyStorage> unsidedForgePower = LazyOptional.of(() -> new ForgePowerPort(null));
    private final EnumMap<Direction, LazyOptional<IEnergyStorage>> sidedForgePower = new EnumMap<>(Direction.class);

    public DarkFusionBlockEntity(BlockPos pos, BlockState state) {
        this(pos, state, ((DarkFusionBlock) state.getBlock()).role());
    }

    private DarkFusionBlockEntity(BlockPos pos, BlockState state, Role role) {
        super(ModBlockEntities.DARK_FUSION_BE.get(), pos, state, slotCount(role), capacity(role),
                switch (role) {
                    case EMITTER -> EMITTER_STARTUP;
                    case STABILIZER -> STABILIZER_STARTUP;
                    default -> 0;
                }, role == Role.RECEIVER ? OUTPUT_PER_TICK : 0);
        this.role = role;
        armed = role == Role.EMITTER;
        peak = role == Role.CORE ? new GenerationStreak("dfc_peak", OUTPUT_PER_TICK, 1_200) : null;
        injectorFuel = role == Role.INJECTOR ? new Fluid[] {Fluids.EMPTY, Fluids.EMPTY} : new Fluid[0];
        tanks = switch (role) {
            case CORE, INJECTOR -> new FluidTank[] {makeTank(128_000, true, 0), makeTank(128_000, true, 1)};
            case EMITTER, RECEIVER -> new FluidTank[] {makeTank(64_000, false, 0)};
            case STABILIZER -> new FluidTank[0];
        };
    }

    private static int slotCount(Role role) {
        return switch (role) {
            case CORE -> 3;
            case STABILIZER -> 1;
            case INJECTOR -> 4;
            default -> 0;
        };
    }

    private static long capacity(Role role) {
        return switch (role) {
            case EMITTER -> EMITTER_STARTUP;
            case STABILIZER -> STABILIZER_STARTUP;
            case RECEIVER -> 2 * OUTPUT_PER_TICK;
            default -> 0;
        };
    }

    private FluidTank makeTank(int room, boolean fuel, int index) {
        return new FluidTank(room, stack -> {
            var fluid = stack.getFluid();
            if (!fuel) return fluid.isSame(ModFluids.CRYOGEL.getSource());
            if (DarkFusionMaterials.fuelEfficiency(fluid) == 0) return false;
            return role != Role.INJECTOR || injectorFuel[index] == Fluids.EMPTY || injectorFuel[index].isSame(fluid);
        }) {
            @Override
            protected void onContentsChanged() {
                if (loading) return;
                if (role == Role.INJECTOR && !isEmpty()) injectorFuel[index] = getFluid().getFluid();
                telemetryDirty = true;
                setChanged();
            }
        };
    }

    public Role role() { return role; }
    public Direction facing() { return getBlockState().getValue(BlockStateProperties.FACING); }
    public boolean armed() { return armed; }
    public boolean running() { return running; }
    public int setting() { return setting; }
    public int heat() { return heat; }
    public int field() { return field; }
    public int catalystColor() { return color; }
    public int beamLength() { return beamLength; }
    public int beamColor(int index) { return beamColors[index]; }
    public long lastGenerated() { return lastGenerated; }
    public Status status() { return status; }
    public int tankCount() { return tanks.length; }
    public int tankFill(int index) { return tanks[index].getFluidAmount(); }
    public int tankCapacity(int index) { return tanks[index].getCapacity(); }
    public ResourceLocation tankFluidId(int index) {
        var fluid = role == Role.INJECTOR ? injectorFuel[index] : tanks[index].getFluid().getFluid();
        return BuiltInRegistries.FLUID.getKey(fluid);
    }

    @Override
    public AABB getRenderBoundingBox() {
        if (role == Role.CORE) return new AABB(worldPosition).inflate(8);
        return new AABB(worldPosition).minmax(new AABB(worldPosition.relative(facing(), beamLength))).inflate(1);
    }

    @Override
    public Component getDisplayName() { return getDefaultName(); }

    @Override
    protected Component getDefaultName() { return getBlockState().getBlock().getName(); }

    @Override
    protected boolean isItemValidForSlot(int slot, ItemStack stack) {
        return switch (role) {
            case CORE -> slot == 1 ? DarkFusionMaterials.coreStrength(stack) > 0 : DarkFusionMaterials.catalystColor(stack) != 0;
            case STABILIZER -> stack.is(ModItems.AMS_LENS.get());
            case INJECTOR -> slot % 2 == 0
                    && FluidUtil.getFluidContained(stack).filter(tanks[slot / 2]::isFluidValid).isPresent();
            default -> false;
        };
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new DarkFusionMenu(id, inventory, this);
    }

    public boolean control(Player player, int action) {
        if (level == null || level.isClientSide || player.isSpectator() || isRemoved()) return false;
        if (action == 0 && (role == Role.CORE || role == Role.EMITTER)) {
            armed = !armed;
            if (role == Role.CORE) {
                if (armed) Milestones.rememberOperator(this, player);
                else shutDown(Status.OFFLINE);
            } else {
                standaloneEmitter = armed;
            }
        } else if ((role == Role.EMITTER || role == Role.STABILIZER) && action >= 101 && action <= 200) {
            setting = action - 100;
        } else if ((role == Role.EMITTER || role == Role.STABILIZER) && action >= 1 && action <= 4) {
            int delta = switch (action) {
                case 1 -> -1;
                case 2 -> 1;
                case 3 -> -10;
                default -> 10;
            };
            setting = Mth.clamp(setting + delta, 1, 100);
        } else if ((role == Role.INJECTOR || role == Role.CORE && !armed) && (action == 5 || action == 6)) {
            int index = action - 5;
            tanks[index].setFluid(FluidStack.EMPTY);
            if (role == Role.INJECTOR) injectorFuel[index] = Fluids.EMPTY;
        } else {
            return false;
        }
        setChanged();
        sendUpdateToClient();
        return true;
    }

    @Override
    public boolean canConnectEnergy(Direction side) {
        return !isRemoved() && capsLive && (side == null || side != facing())
                && (role == Role.EMITTER || role == Role.STABILIZER || role == Role.RECEIVER);
    }

    @Override
    public void setEnergyStored(long value) {
        long previous = energy;
        super.setEnergyStored(value);
        if (energy != previous && !loading) telemetryDirty = true;
    }

    @Override
    public boolean canReceive() { return canConnectEnergy(null) && super.canReceive(); }

    @Override
    public boolean canExtract() { return canConnectEnergy(null) && super.canExtract(); }

    @Override
    public long receiveEnergy(long amount, boolean simulate) {
        return amount > 0 ? super.receiveEnergy(amount, simulate) : 0;
    }

    @Override
    public long extractEnergy(long amount, boolean simulate) {
        return amount > 0 ? super.extractEnergy(amount, simulate) : 0;
    }

    @Override
    public <T> @NotNull LazyOptional<T> getMachineCapability(@NotNull Capability<T> capability, @Nullable Direction side) {
        if (!capsLive || isRemoved()) return LazyOptional.empty();
        if (capability == ForgeCapabilities.FLUID_HANDLER) {
            return role != Role.CORE && tanks.length != 0 && (side == null || side != facing())
                    ? fluidPort.cast() : LazyOptional.empty();
        }
        if (capability == ForgeCapabilities.ENERGY || capability == ModCapabilities.HBM_ENERGY_CONNECTOR
                || capability == ModCapabilities.HBM_ENERGY_PROVIDER || capability == ModCapabilities.HBM_ENERGY_RECEIVER) {
            if (!canConnectEnergy(side) || capability == ModCapabilities.HBM_ENERGY_PROVIDER && maxExtract == 0
                    || capability == ModCapabilities.HBM_ENERGY_RECEIVER && maxReceive == 0) return LazyOptional.empty();
            if (capability != ForgeCapabilities.ENERGY) return nativePower.cast();
            return side == null ? unsidedForgePower.cast() : sidedForgePower
                    .computeIfAbsent(side, direction -> LazyOptional.of(() -> new ForgePowerPort(direction))).cast();
        }
        if (capability == ForgeCapabilities.ITEM_HANDLER && (inventory.getSlots() == 0 || side != null && role != Role.CORE && side == facing())) {
            return LazyOptional.empty();
        }
        return super.getMachineCapability(capability, side);
    }

    @Override
    public void invalidateCaps() {
        capsLive = false;
        portGeneration++;
        fluidPort.invalidate();
        nativePower.invalidate();
        unsidedForgePower.invalidate();
        sidedForgePower.values().forEach(LazyOptional::invalidate);
        sidedForgePower.clear();
        super.invalidateCaps();
    }

    @Override
    public void reviveCaps() {
        super.reviveCaps();
        capsLive = true;
        fluidPort = LazyOptional.of(FluidPort::new);
        nativePower = LazyOptional.of(() -> new PowerPort(null));
        unsidedForgePower = LazyOptional.of(() -> new ForgePowerPort(null));
    }

    @Override
    public void onChunkUnloaded() {
        invalidateCaps();
        super.onChunkUnloaded();
    }

    @Override
    public Priority getPriority() { return Priority.HIGH; }

    private final class PowerPort implements IEnergyProvider, IEnergyReceiver {
        private final int generation = portGeneration;
        private final @Nullable Direction side;

        private PowerPort(@Nullable Direction side) { this.side = side; }
        private boolean live() { return generation == portGeneration && DarkFusionBlockEntity.this.canConnectEnergy(side); }
        @Override public Object energyStorageIdentity() { return DarkFusionBlockEntity.this; }
        @Override public boolean canConnectEnergy(Direction query) { return live() && DarkFusionBlockEntity.this.canConnectEnergy(query); }
        @Override public long getEnergyStored() { return live() ? energy : 0; }
        @Override public long getMaxEnergyStored() { return live() ? capacity : 0; }
        @Override public void setEnergyStored(long value) { if (live()) DarkFusionBlockEntity.this.setEnergyStored(value); }
        @Override public long getReceiveSpeed() { return live() ? maxReceive : 0; }
        @Override public long getProvideSpeed() { return live() ? maxExtract : 0; }
        @Override public Priority getPriority() { return DarkFusionBlockEntity.this.getPriority(); }
        @Override public boolean canReceive() { return live() && DarkFusionBlockEntity.this.canReceive(); }
        @Override public boolean canExtract() { return live() && DarkFusionBlockEntity.this.canExtract(); }
        @Override public long receiveEnergy(long amount, boolean simulate) {
            return canReceive() ? DarkFusionBlockEntity.this.receiveEnergy(amount, simulate) : 0;
        }
        @Override public long extractEnergy(long amount, boolean simulate) {
            return canExtract() ? DarkFusionBlockEntity.this.extractEnergy(amount, simulate) : 0;
        }
    }

    private final class ForgePowerPort implements IEnergyStorage {
        private final PowerPort power;
        private final LongEnergyWrapper output;

        private ForgePowerPort(@Nullable Direction side) {
            power = new PowerPort(side);
            output = new LongEnergyWrapper(power, side);
        }

        @Override public boolean canReceive() { return ModClothConfig.get().enableExternalEnergy && power.canReceive(); }
        @Override public boolean canExtract() { return output.canExtract(); }

        @Override
        public int receiveEnergy(int amount, boolean simulate) {
            if (amount <= 0 || !canReceive()) return 0;
            return (int) power.receiveEnergy(Math.min(amount, Math.max(1L, ModClothConfig.get().externalEnergyTransferLimit)), simulate);
        }

        @Override public int extractEnergy(int amount, boolean simulate) { return output.extractEnergy(amount, simulate); }
        // A standard Forge inlet advertises the remaining space in the internal long-backed capacitor.
        @Override public int getEnergyStored() { return maxReceive > 0 ? 0 : output.getEnergyStored(); }
        @Override public int getMaxEnergyStored() {
            return maxReceive > 0 ? (int) Math.min(Integer.MAX_VALUE, power.getMaxEnergyStored() - power.getEnergyStored())
                    : output.getMaxEnergyStored();
        }
    }

    private final class FluidPort implements IFluidHandler {
        private final int generation = portGeneration;

        private boolean live() {
            return capsLive && !isRemoved() && generation == portGeneration;
        }

        @Override public int getTanks() { return tanks.length; }
        @Override public FluidStack getFluidInTank(int index) { return live() ? tanks[index].getFluid().copy() : FluidStack.EMPTY; }
        @Override public int getTankCapacity(int index) { return tanks[index].getCapacity(); }
        @Override public boolean isFluidValid(int index, FluidStack stack) { return live() && tanks[index].isFluidValid(stack); }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            if (!live() || resource.isEmpty()) return 0;
            // Top up a matching tank first. A single fuel can also occupy both tanks.
            var remaining = resource.copy();
            for (var tank : tanks) {
                if (!tank.isEmpty() && tank.getFluid().isFluidEqual(resource)) {
                    remaining.shrink(tank.fill(remaining, action));
                }
            }
            for (var tank : tanks) {
                if (tank.isEmpty()) remaining.shrink(tank.fill(remaining, action));
            }
            return resource.getAmount() - remaining.getAmount();
        }

        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            if (!live() || resource.isEmpty()) return FluidStack.EMPTY;
            var remaining = resource.copy();
            for (var tank : tanks) remaining.shrink(tank.drain(remaining, action).getAmount());
            var drained = resource.copy();
            drained.setAmount(resource.getAmount() - remaining.getAmount());
            return drained;
        }

        @Override
        public FluidStack drain(int amount, FluidAction action) {
            if (!live() || amount <= 0) return FluidStack.EMPTY;
            for (var tank : tanks) {
                if (tank.isEmpty()) continue;
                var request = tank.getFluid().copy();
                request.setAmount(amount);
                return drain(request, action);
            }
            return FluidStack.EMPTY;
        }
    }

    public static void tick(Level level, BlockPos pos, BlockState state, DarkFusionBlockEntity machine) {
        if (!(level instanceof ServerLevel server)) return;
        if (machine.canConnectEnergy(null)) machine.ensureNetworkInitialized();
        if (machine.role == Role.INJECTOR) machine.emptyFuelContainers();
        if (machine.role == Role.CORE) {
            machine.tickCore(server);
        } else {
            if (machine.role == Role.EMITTER && machine.standaloneEmitter) {
                var core = machine.connectedCore();
                if (core == null || !core.armed && !core.isFacilityReady()) machine.fireStandaloneBeam(server);
            }
            if (!machine.isRemoved() && machine.lastBeamTick < server.getGameTime() - 1 && machine.beamLength != 0) {
                machine.showBeam(server, 0, 0, 0, 0);
            }
        }
        if (machine.telemetryDirty && server.getGameTime() % 10 == 0) {
            machine.telemetryDirty = false;
            machine.sendUpdateToClient();
        }
    }

    private void fireStandaloneBeam(ServerLevel level) {
        long cost = EMITTER_SUSTAIN * setting / 100;
        long beamEnergy = queuedBeamEnergy;
        if (energy >= cost) beamEnergy += cost;
        if (beamEnergy <= 0) return;
        if (tankFill(0) < CRYOGEL_PER_PULSE) {
            meltOptic(level, this);
            return;
        }
        queuedBeamEnergy = 0;
        if (energy >= cost) setEnergyStored(energy - cost);
        tanks[0].drain(CRYOGEL_PER_PULSE, IFluidHandler.FluidAction.EXECUTE);
        beamEnergy = beamEnergy * 95 / 100;
        var dir = facing();
        var hit = worldPosition.mutable();
        int length = 0;
        for (int step = 1; step <= BEAM_RANGE; step++) {
            hit.move(dir);
            if (level.isOutsideBuildHeight(hit) || !level.hasChunkAt(hit)) break;
            length = step;
            var state = level.getBlockState(hit);
            if (state.isAir()) continue;
            if (state.getBlock() instanceof DarkFusionBlock && level.getBlockEntity(hit) instanceof DarkFusionBlockEntity target) {
                if (target.role == Role.CORE && !target.armed) continue;
                target.receiveStandaloneBeam(level, dir, step, beamEnergy);
            } else if (!state.getFluidState().isEmpty() && state.liquid()) {
                level.playSound(null, hit, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 1.0F, 0.8F);
                level.removeBlock(hit, false);
            } else if (state.getBlock().getExplosionResistance() < 6_000 && state.getDestroySpeed(level, hit) >= 0
                    && level.random.nextInt(20) == 0) {
                level.destroyBlock(hit, false);
            }
            break;
        }
        if (length > 0) {
            showBeam(level, length, 0, 0, 0);
            DarkFusionHazards.beam(level, worldPosition, worldPosition.relative(dir, length));
        }
        setChanged();
    }

    private void receiveStandaloneBeam(ServerLevel level, Direction incoming, int length, long pulse) {
        if (role == Role.EMITTER && facing() != incoming.getOpposite() && standaloneEmitter) {
            queuedBeamEnergy += Math.min(EMITTER_STARTUP - queuedBeamEnergy, pulse);
            setChanged();
        } else if (role == Role.RECEIVER) {
            if (facing() != incoming.getOpposite()) {
                level.destroyBlock(worldPosition, false);
                var center = net.minecraft.world.phys.Vec3.atCenterOf(worldPosition);
                level.explode(null, center.x, center.y, center.z, 2.5F, true, Level.ExplosionInteraction.BLOCK);
            } else if (tankFill(0) < CRYOGEL_PER_PULSE) {
                meltOptic(level, this);
            } else {
                tanks[0].drain(CRYOGEL_PER_PULSE, IFluidHandler.FluidAction.EXECUTE);
                long stored = Math.min(pulse, capacity - energy);
                setEnergyStored(energy + stored);
                showBeam(level, length, stored, 0, 0);
            }
        }
    }

    private void emptyFuelContainers() {
        for (int tankIndex = 0; tankIndex < tanks.length; tankIndex++) {
            int slot = tankIndex * 2;
            ItemStack stack = inventory.getStackInSlot(slot);
            if (stack.isEmpty()) continue;
            ItemStack single = stack.copyWithCount(1);
            var tank = tanks[tankIndex];
            var simulated = FluidUtil.tryEmptyContainer(single, tank, tank.getCapacity(), null, false);
            if (!simulated.isSuccess() || !canStoreContainer(slot + 1, simulated.getResult())) continue;
            var emptied = FluidUtil.tryEmptyContainer(single, tank, tank.getCapacity(), null, true);
            if (!emptied.isSuccess()) continue;
            inventory.extractItem(slot, 1, false);
            var remainder = emptied.getResult();
            if (!remainder.isEmpty()) {
                int previous = inventory.getStackInSlot(slot + 1).getCount();
                inventory.setStackInSlot(slot + 1, remainder.copyWithCount(previous + remainder.getCount()));
            }
        }
    }

    private boolean canStoreContainer(int slot, ItemStack container) {
        if (container.isEmpty()) return true;
        var existing = inventory.getStackInSlot(slot);
        return existing.isEmpty() || ItemStack.isSameItemSameTags(existing, container)
                && existing.getCount() + container.getCount() <= existing.getMaxStackSize();
    }

    private void tickCore(ServerLevel level) {
        long now = level.getGameTime();
        if (lastCoreTick == now) return;
        lastCoreTick = now;
        long oldOutput = lastGenerated;
        int oldField = field, oldHeat = heat, oldColor = color;
        Status oldStatus = status;
        lastGenerated = 0;
        heat = 0;
        field = Math.max(0, field - 1);
        color = DarkFusionMaterials.combineColors(DarkFusionMaterials.catalystColor(inventory.getStackInSlot(0)),
                DarkFusionMaterials.catalystColor(inventory.getStackInSlot(2)));

        if (armed || now % 10 == 0) {
            Layout layout = scanLayout(level);
            for (var injector : layout.injectors) takeFuel(level, injector);
            if (armed) runReaction(level, layout);
        }
        if (!isRemoved() && (oldOutput != lastGenerated || oldHeat != heat || oldField != field
                || oldStatus != status || oldColor != color)) {
            setChanged();
            sendUpdateToClient();
        }
    }

    private void takeFuel(ServerLevel level, DarkFusionBlockEntity injector) {
        int[] colors = new int[2];
        boolean pushed = false;
        for (int i = 0; i < tanks.length; i++) {
            FluidStack source = injector.tanks[i].getFluid();
            if (source.isEmpty()) continue;
            int filled = tanks[i].fill(source, IFluidHandler.FluidAction.EXECUTE);
            if (filled == 0) continue;
            colors[i] = com.hbm_m.api.fluids.HbmFluidRegistry.getTintColor(source.getFluid());
            injector.tanks[i].drain(filled, IFluidHandler.FluidAction.EXECUTE);
            pushed = true;
        }
        if (pushed) injector.showBeam(level, distanceTo(injector), 0, colors[0], colors[1]);
    }

    private void runReaction(ServerLevel level, Layout layout) {
        long emitterCost = running ? EMITTER_SUSTAIN : EMITTER_STARTUP;
        long stabilizerCost = running ? STABILIZER_SUSTAIN : STABILIZER_STARTUP;
        var beam = selectBeam(layout.beams, emitterCost);
        if (beam == null || !running && !layout.ready()) {
            shutDown(Status.SETUP);
            return;
        }
        int strength = DarkFusionMaterials.coreStrength(inventory.getStackInSlot(1));
        if (strength == 0 || DarkFusionMaterials.catalystColor(inventory.getStackInSlot(0)) == 0
                || DarkFusionMaterials.catalystColor(inventory.getStackInSlot(2)) == 0
                || !running && layout.stabilizers.stream().noneMatch(DarkFusionBlockEntity::hasWorkingLens)) {
            shutDown(Status.INSERTS);
            return;
        }
        var emitter = beam.emitter;
        var receiver = beam.receiver;
        int fuelAmount = Math.max(1, (emitter.setting + 9) / 10);
        int efficiencyA = DarkFusionMaterials.fuelEfficiency(tanks[0].getFluid().getFluid());
        int efficiencyB = DarkFusionMaterials.fuelEfficiency(tanks[1].getFluid().getFluid());
        if (efficiencyA == 0 || efficiencyB == 0 || tankFill(0) < fuelAmount || tankFill(1) < fuelAmount) {
            shutDown(Status.FUEL);
            return;
        }

        long output = powerForPulse(emitter.setting, strength, efficiencyA, efficiencyB);
        if (receiver.capacity - receiver.energy < output) {
            status = Status.OUTPUT_FULL;
            return;
        }
        var stabilizer = selectStabilizer(layout.stabilizers, stabilizerCost);
        if (emitter.energy < emitterCost || !running && stabilizer == null) {
            shutDown(running ? Status.SUSTAIN_ENERGY : Status.STARTUP_ENERGY);
            return;
        }
        if (emitter.tankFill(0) < CRYOGEL_PER_PULSE || receiver.tankFill(0) < CRYOGEL_PER_PULSE) {
            if (running) {
                if (emitter.tankFill(0) < CRYOGEL_PER_PULSE) meltOptic(level, emitter);
                if (receiver.tankFill(0) < CRYOGEL_PER_PULSE) meltOptic(level, receiver);
            }
            shutDown(Status.COOLANT);
            return;
        }

        running = true;
        heat = (emitter.setting * 4 + 4) / 5;
        if (stabilizer != null) {
            stabilizer.setEnergyStored(stabilizer.energy - stabilizerCost);
            field = Math.max(field, stabilizer.setting);
            wearLens(stabilizer);
            stabilizer.showBeam(level, distanceTo(stabilizer), 0, 0, 0);
        }
        emitter.setEnergyStored(emitter.energy - emitterCost);
        emitter.tanks[0].drain(CRYOGEL_PER_PULSE, IFluidHandler.FluidAction.EXECUTE);
        receiver.tanks[0].drain(CRYOGEL_PER_PULSE, IFluidHandler.FluidAction.EXECUTE);
        for (var tank : tanks) tank.drain(fuelAmount, IFluidHandler.FluidAction.EXECUTE);

        emitter.showBeam(level, beam.length, 0, 0, 0);
        receiver.showBeam(level, distanceTo(receiver), stabilizer != null && field > heat ? output : 0, 0, 0);
        if (level.getGameTime() % 10 == 0) DarkFusionHazards.pulse(level, worldPosition, emitter.worldPosition, receiver.worldPosition);
        if (field <= heat) {
            status = Status.UNSTABLE;
            instability = Math.min(MELTDOWN_INSTABILITY, instability + 1 + (heat - field) / 5);
            if (instability == MELTDOWN_INSTABILITY) meltdown(level);
            setChanged();
            return;
        }

        instability = Math.max(0, instability - 5);
        if (stabilizer == null) {
            // A decaying field persists briefly. A full containment payment is required for usable power.
            status = Status.UNSTABLE;
            setChanged();
            return;
        }
        receiver.setEnergyStored(receiver.energy + output);
        lastGenerated = output;
        status = Status.RUNNING;
        Milestones.award(this, "dfc");
        if (peak != null) peak.record(this, level.getGameTime(), output);
        setChanged();
    }

    private static long powerForPulse(int setting, int strength, int efficiencyA, int efficiencyB) {
        long reference = 100L * 500 * 15 * 17;
        long pulse = (long) setting * strength * efficiencyA * efficiencyB;
        // Reduce before multiplying to retain an exact calibrated peak without a long overflow.
        return pulse >= reference ? OUTPUT_PER_TICK : (OUTPUT_PER_TICK / 50_000L) * pulse / (reference / 50_000L);
    }

    private static @Nullable Beam selectBeam(List<Beam> beams, long emitterCost) {
        Beam fallback = null;
        for (var beam : beams) {
            if (!beam.emitter.armed) continue;
            if (fallback == null) fallback = beam;
            if (beam.emitter.energy >= emitterCost && beam.receiver.energy <= beam.receiver.capacity - OUTPUT_PER_TICK
                    && beam.emitter.tankFill(0) >= CRYOGEL_PER_PULSE && beam.receiver.tankFill(0) >= CRYOGEL_PER_PULSE) return beam;
        }
        return fallback;
    }

    private static @Nullable DarkFusionBlockEntity selectStabilizer(List<DarkFusionBlockEntity> stabilizers, long cost) {
        DarkFusionBlockEntity best = null;
        for (var part : stabilizers) {
            if (part.energy < cost || !part.hasWorkingLens()) continue;
            if (best == null || part.setting > best.setting) best = part;
        }
        return best;
    }

    private boolean hasWorkingLens() {
        ItemStack lens = inventory.getStackInSlot(0);
        return lens.is(ModItems.AMS_LENS.get()) && lens.getDamageValue() < LENS_MAX_DAMAGE;
    }

    private static void wearLens(DarkFusionBlockEntity stabilizer) {
        ItemStack lens = stabilizer.inventory.getStackInSlot(0);
        int damage = lens.getDamageValue() + stabilizer.setting;
        if (damage >= LENS_MAX_DAMAGE) stabilizer.inventory.setStackInSlot(0, ItemStack.EMPTY);
        else lens.setDamageValue(damage);
        stabilizer.setChanged();
    }

    private void showBeam(ServerLevel level, int length, long output, int firstColor, int secondColor) {
        boolean visualChanged = beamLength != length || beamColors[0] != firstColor || beamColors[1] != secondColor;
        beamLength = length;
        beamColors[0] = firstColor;
        beamColors[1] = secondColor;
        if (lastGenerated != output) telemetryDirty = true;
        lastGenerated = output;
        lastBeamTick = level.getGameTime();
        if (visualChanged) sendUpdateToClient();
    }

    private void shutDown(Status reason) {
        running = false;
        instability = 0;
        status = reason;
    }

    private static void meltOptic(ServerLevel level, DarkFusionBlockEntity optic) {
        level.playSound(null, optic.worldPosition, SoundEvents.LAVA_EXTINGUISH, SoundSource.BLOCKS, 1.0F, 0.8F);
        level.setBlockAndUpdate(optic.worldPosition, Blocks.LAVA.defaultBlockState());
    }

    private void meltdown(ServerLevel level) {
        var blasts = ExplosionService.get(level.getServer());
        if (blasts.hasActiveNuclearBlastNear(level, worldPosition, 300)) {
            if (ModClothConfig.get().enableRadiation && ModClothConfig.get().enableChunkRads) {
                ChunkRadiationManager.incrementRad(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), 100);
            }
            if (level.getGameTime() % 10 == 0) DarkFusionHazards.expose(level, worldPosition, 5, 50);
            return;
        }
        int storedFuel = tankFill(0) + tankFill(1);
        int radius = Mth.clamp(storedFuel * heat * 10 / (tankCapacity(0) + tankCapacity(1)), 50, 1_000);
        blasts.enqueueScenario(level, RefStrings.resourceLocation("dfc_meltdown"),
                worldPosition, radius, true, false, true, false,
                ExplosionService.DARK_FUSION_CLOUD, true, true, true);
        for (int i = 0; i < inventory.getSlots(); i++) inventory.setStackInSlot(i, ItemStack.EMPTY);
        level.removeBlock(worldPosition, false);
        Milestones.award(this, "dfc_meltdown");
        Milestones.fusionBlownUp(this, null);
    }

    private int distanceTo(DarkFusionBlockEntity part) {
        return worldPosition.distManhattan(part.worldPosition);
    }

    public boolean isFacilityReady() {
        if (isRemoved() || level == null || role != Role.CORE) return false;
        return scanLayout(level).ready();
    }

    public @Nullable DarkFusionBlockEntity connectedCore() {
        if (isRemoved() || level == null) return null;
        if (role == Role.CORE) return this;
        int range = role == Role.EMITTER || role == Role.RECEIVER ? BEAM_RANGE : INJECTOR_RANGE;
        var hit = firstMachine(level, worldPosition, facing(), range);
        return hit != null && hit.role == Role.CORE ? hit : null;
    }

    private Layout scanLayout(Level level) {
        var beams = new ArrayList<Beam>();
        var injectors = new ArrayList<DarkFusionBlockEntity>();
        var stabilizers = new ArrayList<DarkFusionBlockEntity>();
        var directions = Direction.values();
        var parts = new DarkFusionBlockEntity[directions.length];
        for (var direction : directions) {
            var part = firstMachine(level, worldPosition, direction, BEAM_RANGE - 1);
            if (part == null || part.facing() != direction.getOpposite()) continue;
            parts[direction.ordinal()] = part;
            if (distanceTo(part) > INJECTOR_RANGE) continue;
            if (part.role == Role.INJECTOR) injectors.add(part);
            if (part.role == Role.STABILIZER) stabilizers.add(part);
        }
        for (var direction : directions) {
            var emitter = parts[direction.ordinal()];
            var receiver = parts[direction.getOpposite().ordinal()];
            if (emitter == null || receiver == null || emitter.role != Role.EMITTER || receiver.role != Role.RECEIVER) continue;
            int length = distanceTo(emitter) + distanceTo(receiver);
            if (length <= BEAM_RANGE) beams.add(new Beam(emitter, receiver, length));
        }
        return new Layout(beams, injectors, stabilizers);
    }

    private static @Nullable DarkFusionBlockEntity firstMachine(Level level, BlockPos start, Direction direction, int range) {
        var cursor = start.mutable();
        for (int i = 0; i < range; i++) {
            cursor.move(direction);
            if (level.isOutsideBuildHeight(cursor) || !level.hasChunkAt(cursor)) break;
            BlockState state = level.getBlockState(cursor);
            if (state.isAir()) continue;
            if (state.getBlock() instanceof DarkFusionBlock && level.getBlockEntity(cursor) instanceof DarkFusionBlockEntity part
                    && !part.isRemoved()) return part;
            break;
        }
        return null;
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putBoolean("armed", armed);
        tag.putBoolean("running", running);
        tag.putBoolean("standaloneEmitter", standaloneEmitter);
        tag.putLong("queuedBeamEnergy", queuedBeamEnergy);
        tag.putInt("setting", setting);
        tag.putInt("field", field);
        tag.putInt("instability", instability);
        for (int i = 0; i < tanks.length; i++) tag.put("tank" + i, tanks[i].writeToNBT(new CompoundTag()).copy());
        for (int i = 0; i < injectorFuel.length; i++) {
            tag.putString("injectorFuel" + i, BuiltInRegistries.FLUID.getKey(injectorFuel[i]).toString());
        }
    }

    @Override
    public CompoundTag getUpdateTag() {
        var tag = super.getUpdateTag();
        tag.putInt("heat", heat);
        tag.putInt("color", color);
        tag.putInt("beam", beamLength);
        tag.putIntArray("beamColors", beamColors);
        tag.putLong("lastGenerated", lastGenerated);
        tag.putInt("status", status.ordinal());
        return tag;
    }

    @Override
    public void load(CompoundTag tag) {
        loading = true;
        try {
            super.load(tag);
            capacity = capacity(role);
            energy = Math.min(capacity, Math.max(0L, energy));
            setting = tag.contains("setting") ? Mth.clamp(tag.getInt("setting"), 1, 100) : 100;
            armed = tag.contains("armed") ? tag.getBoolean("armed") : role == Role.EMITTER;
            running = role == Role.CORE && armed && tag.getBoolean("running");
            standaloneEmitter = role == Role.EMITTER && armed && tag.getBoolean("standaloneEmitter");
            queuedBeamEnergy = role == Role.EMITTER ? Math.min(EMITTER_STARTUP, Math.max(0L, tag.getLong("queuedBeamEnergy"))) : 0;
            field = Mth.clamp(tag.getInt("field"), 0, 100);
            instability = Mth.clamp(tag.getInt("instability"), 0, MELTDOWN_INSTABILITY);
            heat = Mth.clamp(tag.getInt("heat"), 0, 100);
            color = tag.getInt("color") & 0xFFFFFF;
            beamLength = Mth.clamp(tag.getInt("beam"), 0, BEAM_RANGE);
            var colors = tag.getIntArray("beamColors");
            for (int i = 0; i < beamColors.length; i++) beamColors[i] = colors.length > i ? colors[i] : 0;
            lastGenerated = Math.min(OUTPUT_PER_TICK, Math.max(0L, tag.getLong("lastGenerated")));
            int storedStatus = tag.getInt("status");
            status = storedStatus >= 0 && storedStatus < Status.values().length ? Status.values()[storedStatus] : Status.OFFLINE;
            for (int i = 0; i < tanks.length; i++) {
                var tank = tanks[i];
                if (role == Role.INJECTOR) injectorFuel[i] = Fluids.EMPTY;
                tank.readFromNBT(tag.getCompound("tank" + i));
                if (!tank.isFluidValid(tank.getFluid())) tank.setFluid(FluidStack.EMPTY);
                else if (tank.getFluidAmount() > tank.getCapacity()) tank.getFluid().setAmount(tank.getCapacity());
                if (role == Role.INJECTOR) {
                    var id = ResourceLocation.tryParse(tag.getString("injectorFuel" + i));
                    var configured = id == null ? Fluids.EMPTY : BuiltInRegistries.FLUID.get(id);
                    injectorFuel[i] = !tank.isEmpty() ? tank.getFluid().getFluid()
                            : DarkFusionMaterials.fuelEfficiency(configured) > 0 ? configured : Fluids.EMPTY;
                }
            }
        } finally {
            loading = false;
        }
    }
}
