package com.hbm_m.blockentity.machines;

import com.hbm_m.advancement.Milestones;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;

import com.hbm_m.api.fluids.IFluidStandardTransceiverMK2;
import com.hbm_m.block.machines.ParticleAcceleratorBlock;
import com.hbm_m.block.machines.ParticleAcceleratorBlock.Kind;
import com.hbm_m.blockentity.BaseMachineBlockEntity;
import com.hbm_m.blockentity.ModBlockEntities;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.inventory.fluid.tank.FluidTank;
import com.hbm_m.inventory.menu.ParticleAcceleratorMenu;
import com.hbm_m.item.ModItems;
import com.hbm_m.recipe.ParticleAcceleratorProcess;
import com.hbm_m.recipe.ParticleAcceleratorProcess.Beam;
import com.hbm_m.recipe.ParticleAcceleratorProcess.Coil;
import com.hbm_m.recipe.ParticleAcceleratorProcess.Status;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.IItemHandler;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** Each source owns exactly one persistent beam. Only the source may advance and commit it. */
public final class ParticleAcceleratorBlockEntity extends BaseMachineBlockEntity implements IFluidStandardTransceiverMK2 {
    public static final int A = 0, B = 1, OUT_A = 2, OUT_B = 3, BATTERY = 4, SLOTS = 5;
    private static final int STEP_LIMIT = 100_000;
    private static final int LHC_LENGTH = 2_700;
    public enum State { IDLE, DISABLED, IN_FLIGHT, WAITING_CHUNK, GAP, WRONG_DIRECTION, FAILED, WAITING_OUTPUT, SUCCESS, STEP_LIMIT }

    private final FluidTank cold = tank(true);
    private final FluidTank warm = tank(false);
    private final FluidTank[] inputs = {cold}, outputs = {warm}, tanks = {cold, warm};
    private LazyOptional<IFluidHandler> fluidCap = LazyOptional.empty();
    private LazyOptional<IItemHandler> ioCap = LazyOptional.empty();
    private float kelvin = ParticleAcceleratorProcess.ROOM_KELVIN;
    private boolean enabled = true;
    private int threshold, lower, upper, powered, lastMomentum, lastDefocus;
    private State state = State.IDLE;
    private Status status = Status.OK;
    private Shot shot;

    private record Shot(ItemStack first, ItemStack second, BlockPos cursor, Beam beam, int steps, LongSet beamline) {
        void recordSection(BlockPos center, Direction incoming, Direction outgoing, int radius) {
            if (beamline.size() == LHC_LENGTH) return;
            beamline.add(center.asLong());
            for (int distance = 1; distance <= radius && beamline.size() < LHC_LENGTH; distance++) {
                beamline.add(center.relative(incoming.getOpposite(), distance).asLong());
                if (beamline.size() < LHC_LENGTH) beamline.add(center.relative(outgoing, distance).asLong());
            }
        }
    }

    public ParticleAcceleratorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.PARTICLE_ACCELERATOR.get(), pos, state, SLOTS,
                ((ParticleAcceleratorBlock) state.getBlock()).kind().capacity, 250_000);
    }

    private FluidTank tank(boolean chilled) {
        return new FluidTank((chilled ? ModFluids.PERFLUOROMETHYL_COLD : ModFluids.PERFLUOROMETHYL).getSource(),
                ParticleAcceleratorProcess.COOLANT_TANK_MB) {
            @Override public void onContentsChanged() { setChanged(); }
        };
    }

    public ParticleAcceleratorBlock partBlock() { return (ParticleAcceleratorBlock) getBlockState().getBlock(); }
    public Kind kind() { return partBlock().kind(); }
    public Direction facing() { return getBlockState().getValue(ParticleAcceleratorBlock.FACING); }
    public boolean hasShot() { return shot != null; }
    public int momentum() { return lastMomentum; }
    public State operation() { return state; }
    public Status result() { return status; }
    public float temperature() { return kelvin; }

    public static void tick(Level level, BlockPos pos, BlockState state, ParticleAcceleratorBlockEntity node) {
        if (!(level instanceof ServerLevel server) || node.isRemoved()) return;
        node.ensureNetworkInitialized();
        node.chargeFromBatterySlot(BATTERY);
        node.cool();
        if ((server.getGameTime() & 7) == 0) node.exchangeCoolant(server);
        if (node.kind() != Kind.SOURCE) return;
        if (node.shot == null) {
            if (node.enabled) node.inject(server);
            return;
        }
        int steps = 1 + Math.min(9, node.shot.beam.momentum() / 1_000);
        for (int index = 0; node.shot != null && index < steps; index++) {
            if (!node.advance(server)) break;
        }
    }

    private void cool() {
        var tick = ParticleAcceleratorProcess.cool(kelvin, cold.getFill(), warm.getMaxFill() - warm.getFill());
        if (kelvin != tick.kelvin() || tick.consumedColdMb() != 0) {
            kelvin = tick.kelvin();
            cold.drainMb(tick.consumedColdMb());
            warm.fillMb(ModFluids.PERFLUOROMETHYL.getSource(), tick.producedWarmMb());
            setChanged();
        }
    }

    private void exchangeCoolant(ServerLevel server) {
        var facing = facing();
        var helper = partBlock().getStructureHelper();
        for (var port : partBlock().ports().entrySet()) {
            var at = helper.getRotatedPos(worldPosition, port.getKey(), facing);
            var outward = rotate(port.getValue(), facing);
            var adjacent = at.relative(outward);
            if (!server.hasChunkAt(at) || !server.hasChunkAt(adjacent)) continue;
            if (!(server.getBlockEntity(at) instanceof UniversalMachinePartBlockEntity proxy) || !worldPosition.equals(proxy.getControllerPos())) continue;
            if (cold.getFill() < cold.getMaxFill()) trySubscribe(cold.getTankType(), server, adjacent, outward);
            if (warm.getFill() > 0) tryProvide(warm, server, adjacent, outward);
        }
    }

    private static Direction rotate(Direction local, Direction facing) {
        if (!local.getAxis().isHorizontal()) return local;
        for (Direction at = Direction.NORTH; at != facing; at = at.getClockWise()) local = local.getClockWise();
        return local;
    }

    private void inject(ServerLevel server) {
        var a = inventory.getStackInSlot(A);
        var b = inventory.getStackInSlot(B);
        if (a.isEmpty() || b.isEmpty()) return;
        var assembly = assembly(server);
        if (assembly != State.IN_FLIGHT) { update(assembly, Status.OK); return; }
        if (kelvin > ParticleAcceleratorProcess.OPERATING_KELVIN) { update(State.FAILED, Status.NO_COOLING); return; }
        if (energy < ParticleAcceleratorProcess.SOURCE_POWER) { update(State.FAILED, Status.NO_POWER); return; }
        var shellA = a.getCraftingRemainingItem();
        var shellB = b.getCraftingRemainingItem();
        if (!canMerge(OUT_A, shellA) || !canMerge(OUT_B, shellB)) { update(State.WAITING_OUTPUT, Status.OUTPUT_BLOCKED); return; }
        BlockPos exit = worldPosition.relative(facing(), kind().radius + 1);
        if (!server.hasChunkAt(exit)) { update(State.WAITING_CHUNK, Status.OK); return; }
        shot = new Shot(a.copyWithCount(1), b.copyWithCount(1), exit, Beam.injected(facing()), 0, new LongOpenHashSet());
        shot.recordSection(worldPosition, facing(), facing(), kind().radius);
        inventory.extractItem(A, 1, false);
        inventory.extractItem(B, 1, false);
        merge(OUT_A, shellA);
        merge(OUT_B, shellB);
        setEnergyStored(energy - ParticleAcceleratorProcess.SOURCE_POWER);
        lastMomentum = lastDefocus = 0;
        update(State.IN_FLIGHT, Status.OK);
        setChanged();
    }

    private boolean advance(ServerLevel server) {
        if (shot.steps >= STEP_LIMIT) return stop(State.STEP_LIMIT, Status.OK);
        var at = shot.cursor;
        if (!server.hasChunkAt(at)) { update(State.WAITING_CHUNK, Status.OK); return false; }
        var found = server.getBlockEntity(at);
        if (found instanceof UniversalMachinePartBlockEntity proxy) {
            var controller = proxy.getControllerPos();
            if (controller == null) return stop(State.GAP, Status.OK);
            if (!server.hasChunkAt(controller)) { update(State.WAITING_CHUNK, Status.OK); return false; }
            found = server.getBlockEntity(controller);
        }
        if (!(found instanceof ParticleAcceleratorBlockEntity target) || target.kind() == Kind.SOURCE || target.isRemoved())
            return stop(State.GAP, Status.OK);
        Direction travel = shot.beam.direction();
        if (!target.worldPosition.relative(travel.getOpposite(), target.kind().radius).equals(at)
                || target.kind() != Kind.DIPOLE && target.facing() != travel)
            return stop(State.WRONG_DIRECTION, Status.OK);
        var assembly = target.assembly(server);
        if (assembly == State.WAITING_CHUNK) { update(assembly, Status.OK); return false; }
        if (assembly != State.IN_FLIGHT) return stop(assembly, Status.OK);
        boolean cooled = target.kelvin <= ParticleAcceleratorProcess.OPERATING_KELVIN;
        if (target.kind() == Kind.DETECTOR) {
            shot.recordSection(target.worldPosition, travel, travel, target.kind().radius);
            if (shot.beamline.size() >= LHC_LENGTH) Milestones.award(this, "lhc");
            return detect(target, cooled);
        }

        var beam = shot.beam;
        var step = switch (target.kind()) {
            case RF -> ParticleAcceleratorProcess.rf(beam, cooled, target.energy);
            case QUADRUPOLE -> ParticleAcceleratorProcess.quadrupole(beam, target.coil(), cooled, target.energy);
            case DIPOLE -> ParticleAcceleratorProcess.dipole(beam, target.coil(), Direction.from2DDataValue(target.lower),
                    Direction.from2DDataValue(target.upper), Direction.from2DDataValue(target.powered), target.threshold,
                    target.redstone(server), cooled, target.energy);
            default -> new ParticleAcceleratorProcess.Step(ParticleAcceleratorProcess.drift(beam), Status.OK, 0);
        };
        if (step.paidEnergy() != 0) target.setEnergyStored(target.energy - step.paidEnergy());
        lastMomentum = step.beam().momentum();
        lastDefocus = step.beam().defocus();
        if (step.status() != Status.OK) return stop(State.FAILED, step.status());
        if ((server.getGameTime() & 3) == 0) {
            server.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.getX() + .5, at.getY() + .5, at.getZ() + .5,
                    1, 0, 0, 0, .01);
        }
        shot.recordSection(target.worldPosition, travel, step.beam().direction(), target.kind().radius);
        shot = new Shot(shot.first, shot.second, target.worldPosition.relative(step.beam().direction(), target.kind().radius + 1),
                step.beam(), shot.steps + 1, shot.beamline);
        setChanged();
        update(State.IN_FLIGHT, Status.OK);
        return true;
    }

    private boolean detect(ParticleAcceleratorBlockEntity target, boolean cooled) {
        var detection = ParticleAcceleratorProcess.detect(shot.beam, shot.first, shot.second, cooled, target.energy);
        var plan = ParticleAcceleratorProcess.planCollection(detection, target.inventory.getStackInSlot(A), target.inventory.getStackInSlot(B),
                target.inventory.getStackInSlot(OUT_A), target.inventory.getStackInSlot(OUT_B));
        if (plan.status() == Status.NO_CONTAINER || plan.status() == Status.OUTPUT_BLOCKED) {
            update(State.WAITING_OUTPUT, plan.status());
            target.update(State.WAITING_OUTPUT, plan.status());
            return false;
        }
        if (detection.paidEnergy() != 0) target.setEnergyStored(target.energy - detection.paidEnergy());
        if (plan.status() != Status.OK) {
            target.update(State.FAILED, plan.status());
            return stop(State.FAILED, plan.status());
        }
        target.inventory.extractItem(A, plan.shellsA(), false);
        target.inventory.extractItem(B, plan.shellsB(), false);
        target.merge(OUT_A, plan.outputA());
        target.merge(OUT_B, plan.outputB());
        target.lastMomentum = lastMomentum;
        target.update(State.SUCCESS, Status.OK);
        return stop(State.SUCCESS, Status.OK);
    }

    private State assembly(ServerLevel world) {
        var helper = partBlock().getStructureHelper();
        for (var offset : helper.getStructureMap().keySet()) {
            if (offset.equals(BlockPos.ZERO)) continue;
            var at = helper.getRotatedPos(worldPosition, offset, facing());
            if (!world.hasChunkAt(at)) return State.WAITING_CHUNK;
            if (!(world.getBlockEntity(at) instanceof UniversalMachinePartBlockEntity part) || !worldPosition.equals(part.getControllerPos()))
                return State.GAP;
        }
        return State.IN_FLIGHT;
    }

    private boolean redstone(ServerLevel world) {
        return world.hasNeighborSignal(worldPosition) || partBlock().ports().keySet().stream()
                .map(pos -> partBlock().getStructureHelper().getRotatedPos(worldPosition, pos, facing()))
                .anyMatch(world::hasNeighborSignal);
    }

    private void update(State next, Status reason) {
        if (state != next || status != reason) { state = next; status = reason; setChanged(); }
    }
    private boolean stop(State next, Status reason) {
        shot = null;
        update(next, reason);
        setChanged();
        return false;
    }
    private boolean canMerge(int slot, ItemStack add) {
        if (add.isEmpty()) return true;
        var old = inventory.getStackInSlot(slot);
        return old.isEmpty() || (ItemStack.isSameItemSameTags(old, add) && old.getCount() + add.getCount() <= old.getMaxStackSize());
    }
    private void merge(int slot, ItemStack add) {
        if (!add.isEmpty()) inventory.setStackInSlot(slot, add.copyWithCount(inventory.getStackInSlot(slot).getCount() + add.getCount()));
    }

    @Nullable private Coil coil() {
        return coil(inventory.getStackInSlot(A));
    }
    private static @Nullable Coil coil(ItemStack stack) {
        if (stack.is(ModItems.PA_COIL_GOLD.get())) return Coil.GOLD;
        if (stack.is(ModItems.PA_COIL_NIOBIUM.get())) return Coil.NIOBIUM;
        if (stack.is(ModItems.PA_COIL_BSCCO.get())) return Coil.BSCCO;
        if (stack.is(ModItems.PA_COIL_CHLOROPHYTE.get())) return Coil.CHLOROPHYTE;
        return null;
    }

    public boolean control(int id) {
        if (level == null || level.isClientSide) return false;
        if (kind() == Kind.SOURCE && id == 0) {
            enabled = !enabled;
            if (!enabled) stop(State.DISABLED, Status.OK);
            else update(State.IDLE, Status.OK);
        } else if (kind() == Kind.DIPOLE) {
            switch (id) {
                case 1 -> lower = (lower + 1) & 3;
                case 2 -> upper = (upper + 1) & 3;
                case 3 -> powered = (powered + 1) & 3;
                case 4, 5, 6, 7 -> threshold = Mth.clamp(threshold + switch (id) {
                    case 4 -> -100; case 5 -> 100; case 6 -> -1_000; default -> 1_000;
                }, 0, 75_000);
                default -> { return false; }
            }
        } else return false;
        setChanged();
        return true;
    }

    @Override protected Component getDefaultName() { return getBlockState().getBlock().getName(); }
    @Override public Component getDisplayName() { return getDefaultName(); }
    @Override public AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
        if (kind() == Kind.SOURCE) Milestones.rememberOperatorIfAbsent(this, player);
        return new ParticleAcceleratorMenu(id, inv, this);
    }
    @Override protected boolean isItemValidForSlot(int slot, ItemStack stack) {
        if (slot == BATTERY) return kind().cooled() && isEnergyProviderItem(stack);
        if (slot != A && slot != B) return false;
        return switch (kind()) {
            case SOURCE -> ParticleAcceleratorProcess.isFeedstock(stack);
            case DETECTOR -> stack.is(ModItems.PARTICLE_EMPTY.get()) && !stack.hasTag();
            case QUADRUPOLE, DIPOLE -> slot == A && coil(stack) != null;
            default -> false;
        };
    }

    public final ContainerData data = new ContainerData() {
        @Override public int getCount() { return 16; }
        @Override public void set(int index, int value) {}
        @Override public int get(int i) {
            return switch (i) {
                case 0 -> (int) energy & 65535; case 1 -> (int) (energy >>> 16);
                case 2 -> cold.getFill(); case 3 -> warm.getFill(); case 4 -> (int) (kelvin * 2F);
                case 5 -> state.ordinal(); case 6 -> status.ordinal(); case 7 -> lastMomentum & 65535;
                case 8 -> lastMomentum >>> 16; case 9 -> lastDefocus; case 10 -> enabled ? 1 : 0;
                case 11 -> lower; case 12 -> upper; case 13 -> powered; case 14 -> threshold & 65535; case 15 -> threshold >>> 16;
                default -> 0;
            };
        }
    };

    @Override public FluidTank[] getAllTanks() { return kind().cooled() ? tanks : FluidTank.EMPTY_ARRAY; }
    @Override public FluidTank[] getReceivingTanks() { return kind().cooled() ? inputs : FluidTank.EMPTY_ARRAY; }
    @Override public FluidTank[] getSendingTanks() { return kind().cooled() ? outputs : FluidTank.EMPTY_ARRAY; }
    @Override public boolean isLoaded() { return level != null && !isRemoved() && level.hasChunkAt(worldPosition); }

    @Override public void onLoad() {
        super.onLoad();
        fluidCap = LazyOptional.of(() -> new IFluidHandler() {
            @Override public int getTanks() { return 2; }
            @Override public FluidStack getFluidInTank(int slot) {
                var tank = slot == 0 ? cold : warm;
                return new FluidStack(tank.getStoredFluid(), tank.getFill());
            }
            @Override public int getTankCapacity(int slot) { return ParticleAcceleratorProcess.COOLANT_TANK_MB; }
            @Override public boolean isFluidValid(int slot, FluidStack stack) {
                return slot == 0 && stack.getFluid() == ModFluids.PERFLUOROMETHYL_COLD.getSource();
            }
            @Override public int fill(FluidStack stack, FluidAction act) {
                if (isRemoved() || !isFluidValid(0, stack)) return 0;
                return act.execute() ? cold.fillMb(stack.getFluid(), stack.getAmount()) : Math.min(stack.getAmount(), cold.getMaxFill() - cold.getFill());
            }
            @Override public FluidStack drain(FluidStack stack, FluidAction act) {
                return stack.getFluid() == ModFluids.PERFLUOROMETHYL.getSource() ? drain(stack.getAmount(), act) : FluidStack.EMPTY;
            }
            @Override public FluidStack drain(int max, FluidAction act) {
                if (isRemoved() || max <= 0) return FluidStack.EMPTY;
                int amount = act.execute() ? warm.drainMb(max) : Math.min(max, warm.getFill());
                return new FluidStack(ModFluids.PERFLUOROMETHYL.getSource(), amount);
            }
        });
        ioCap = LazyOptional.of(() -> new IItemHandler() {
            @Override public int getSlots() { return SLOTS; }
            @Override public ItemStack getStackInSlot(int slot) { return inventory.getStackInSlot(slot).copy(); }
            @Override public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
                return isRemoved() ? stack : inventory.insertItem(slot, stack, simulate);
            }
            @Override public ItemStack extractItem(int slot, int amount, boolean simulate) {
                return isRemoved() || slot != OUT_A && slot != OUT_B ? ItemStack.EMPTY : inventory.extractItem(slot, amount, simulate);
            }
            @Override public int getSlotLimit(int slot) { return inventory.getSlotLimit(slot); }
            @Override public boolean isItemValid(int slot, ItemStack stack) { return isItemValidForSlot(slot, stack); }
        });
    }

    @Override public void invalidateCaps() {
        super.invalidateCaps();
        fluidCap.invalidate();
        ioCap.invalidate();
    }

    @Override public <T> @NotNull LazyOptional<T> getMachineCapability(@NotNull Capability<T> cap, @Nullable Direction direction) {
        if (!kind().cooled() || direction != null) return LazyOptional.empty();
        if (cap == ForgeCapabilities.FLUID_HANDLER) return kind().cooled() ? fluidCap.cast() : LazyOptional.empty();
        if (cap == ForgeCapabilities.ITEM_HANDLER) return kind().cooled() ? ioCap.cast() : LazyOptional.empty();
        return super.getMachineCapability(cap, direction);
    }

    public <T> LazyOptional<T> getCapabilityForPart(UniversalMachinePartBlockEntity port, Capability<T> cap, @Nullable Direction side) {
        if (isRemoved() || port.isRemoved() || !worldPosition.equals(port.getControllerPos())
                || !kind().cooled() || port.getPartRole() != com.hbm_m.multiblock.PartRole.UNIVERSAL_CONNECTOR) return LazyOptional.empty();
        Direction facing = facing();
        for (var entry : partBlock().ports().entrySet()) {
            if (partBlock().getStructureHelper().getRotatedPos(worldPosition, entry.getKey(), facing).equals(port.getBlockPos())) {
                return side == null || side == rotate(entry.getValue(), facing) ? getCapability(cap, null) : LazyOptional.empty();
            }
        }
        return LazyOptional.empty();
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        cold.writeToNBT(tag, "Cold");
        warm.writeToNBT(tag, "Warm");
        tag.putFloat("Kelvin", kelvin);
        tag.putBoolean("Enabled", enabled);
        tag.putIntArray("Route", new int[]{lower, upper, powered, threshold});
        tag.putIntArray("Report", new int[]{state.ordinal(), status.ordinal(), lastMomentum, lastDefocus});
        if (shot != null) {
            var flight = new CompoundTag();
            flight.putInt("Version", 1);
            flight.putLong("Cursor", shot.cursor.asLong());
            flight.putIntArray("Beam", new int[]{shot.beam.direction().get2DDataValue(), shot.beam.momentum(), shot.beam.defocus(),
                    shot.beam.distance(), shot.steps});
            flight.putLongArray("Beamline", shot.beamline.toLongArray());
            flight.put("First", shot.first.save(new CompoundTag()));
            flight.put("Second", shot.second.save(new CompoundTag()));
            tag.put("Shot", flight);
        }
    }

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        restoreCoolant(tag, cold, "Cold");
        restoreCoolant(tag, warm, "Warm");
        capacity = kind().capacity;
        energy = Math.max(0, Math.min(energy, capacity));
        kelvin = tag.contains("Kelvin", Tag.TAG_FLOAT) && Float.isFinite(tag.getFloat("Kelvin"))
                ? Mth.clamp(tag.getFloat("Kelvin"), 0F, ParticleAcceleratorProcess.ROOM_KELVIN) : ParticleAcceleratorProcess.ROOM_KELVIN;
        enabled = !tag.contains("Enabled") || tag.getBoolean("Enabled");
        var route = tag.getIntArray("Route");
        if (route.length == 4) { lower = route[0] & 3; upper = route[1] & 3; powered = route[2] & 3; threshold = Mth.clamp(route[3], 0, 75_000); }
        var report = tag.getIntArray("Report");
        if (report.length == 4) {
            state = State.values()[Mth.clamp(report[0], 0, State.values().length - 1)];
            status = Status.values()[Mth.clamp(report[1], 0, Status.values().length - 1)];
            lastMomentum = Math.max(0, report[2]); lastDefocus = Math.max(0, report[3]);
        }
        shot = null;
        if (kind() != Kind.SOURCE || !enabled || !tag.contains("Shot", Tag.TAG_COMPOUND)) return;
        var flight = tag.getCompound("Shot");
        var data = flight.getIntArray("Beam");
        var first = ItemStack.of(flight.getCompound("First"));
        var second = ItemStack.of(flight.getCompound("Second"));
        if (flight.getInt("Version") == 1 && data.length == 5 && data[1] >= 0 && data[2] >= 0
                && data[2] <= ParticleAcceleratorProcess.MAX_DEFOCUS && data[3] >= 0
                && data[4] >= 0 && data[4] < STEP_LIMIT && flight.contains("Cursor", Tag.TAG_LONG)
                && ParticleAcceleratorProcess.isFeedstock(first) && ParticleAcceleratorProcess.isFeedstock(second)) {
            var beamline = flight.getLongArray("Beamline");
            shot = new Shot(first.copyWithCount(1), second.copyWithCount(1), BlockPos.of(flight.getLong("Cursor")),
                    new Beam(Direction.from2DDataValue(data[0]), data[1], data[2], data[3]), data[4],
                    beamline.length <= LHC_LENGTH ? new LongOpenHashSet(beamline) : new LongOpenHashSet());
        }
    }

    private static void restoreCoolant(CompoundTag tag, FluidTank tank, String key) {
        var expected = tank.getTankType();
        int fill = Mth.clamp(tag.getInt(key + "_amount"), 0, tank.getMaxFill());
        String expectedId = net.minecraft.core.registries.BuiltInRegistries.FLUID.getKey(expected).toString();
        tank.setFluid(expected, tag.getShort(key + "_p") == 0 && expectedId.equals(tag.getString(key + "_type")) ? fill : 0);
    }
}
