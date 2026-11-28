package com.hbm_m.blockentity.machines;

import com.hbm_m.advancement.Milestones;
import org.jetbrains.annotations.NotNull;

import com.hbm_m.api.item.IDesignatorItem;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.BaseMachineBlockEntity;
import com.hbm_m.blockentity.ModBlockEntities;
import com.hbm_m.entity.ModEntities;
import com.hbm_m.entity.missile.SoyuzEntity;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.inventory.fluid.tank.FluidTank;
import com.hbm_m.inventory.menu.SoyuzLauncherMenu;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.ISatChip;
import com.hbm_m.item.fekal_electric.ItemCreativeBattery;
import com.hbm_m.satellite.Satellite;
import com.hbm_m.satellite.SatelliteManager;
import com.hbm_m.sound.ClientSoundBootstrap;
import com.hbm_m.sound.ModSounds;
import com.hbm_m.server.soyuz.SoyuzFlightSavedData;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

//? if forge {
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
//?}

/**
 * Port of legacy {@code TileEntitySoyuzLauncher}: two fuel tanks (kerosene/oxygen),
 * energy storage, 4 dedicated item slots (rocket/designator/satellite/lander) + 18
 * cargo slots, a Satellite/Cargo mode switch, and a launch countdown that spawns a
 * {@link SoyuzEntity}.
 * <p>Launch readiness and resource consumption are server-authoritative. Both
 * tanks expose Forge fluid input, and energy is inherited from
 * {@link BaseMachineBlockEntity}, allowing FE/RF/Joules/Mekanism cables through
 * the standard capability contract.
 */
public class SoyuzLauncherBlockEntity extends BaseMachineBlockEntity
        implements com.hbm_m.api.fluids.IFluidStandardReceiverMK2 {
    private static final int RAIL_MOVEMENT_TICKS = 480;
    private static final int RAIL_READY_TICKS = RAIL_MOVEMENT_TICKS + 300;
    private static final int RAIL_FUEL = 100_000;

    public static final int SLOT_ROCKET = 0;
    public static final int SLOT_DESIGNATOR = 1;
    public static final int SLOT_SATELLITE = 2;
    public static final int SLOT_LANDER = 3;
    public static final int SLOT_FUEL_IN = 4;
    public static final int SLOT_FUEL_OUT = 5;
    public static final int SLOT_OXIDIZER_IN = 6;
    public static final int SLOT_OXIDIZER_OUT = 7;
    public static final int SLOT_BATTERY = 8;
    public static final int CARGO_START = 9;
    public static final int CARGO_END = 26;
    public static final int SLOT_COUNT = 27;

    public static final int MODE_SATELLITE = 0;
    public static final int MODE_CARGO = 1;

    private static final long MAX_POWER = 1_000_000L;
    private static final long MAX_RECEIVE = 10_000L;
    private static final int TANK_CAPACITY_MB = 128_000;
    public static final int MAX_COUNTDOWN = 600;
    private static final String READY_SOUND_CLASS = "com.hbm_m.sound.SoyuzReadySoundInstance";

    private final FluidTank[] tanks;

    private int mode = MODE_SATELLITE;
    private boolean starting = false;
    private int countdown = MAX_COUNTDOWN;
    private boolean railPadBuilt;
    private int railPreparation;

    //? if forge {
    private LazyOptional<IFluidHandler> forgeFluidHandler = LazyOptional.empty();
    //?}

    protected final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case 0 -> (int) (energy & 0xFFFFFFFFL);
                case 1 -> (int) (energy >>> 32);
                case 2 -> mode;
                case 3 -> countdown;
                case 4 -> starting ? 1 : 0;
                case 5 -> satellite();
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
            // Client-side read-only; server owns the state.
        }

        @Override
        public int getCount() {
            return 6;
        }
    };

    public SoyuzLauncherBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SOYUZ_LAUNCHER_BE.get(), pos, state, SLOT_COUNT, MAX_POWER, MAX_RECEIVE);
        var fuel = isRailPad() ? ModFluids.KEROSENE_REFORM : ModFluids.KEROSENE;
        tanks = new FluidTank[] {
                fuelTank(fuel.getSource()),
                fuelTank(ModFluids.OXYGEN.getSource())
        };
    }

    private FluidTank fuelTank(net.minecraft.world.level.material.Fluid fluid) {
        return new FluidTank(fluid, TANK_CAPACITY_MB) {
            @Override public void onContentsChanged() { setChanged(); }
        };
    }

    @Override public FluidTank[] getAllTanks() { return tanks; }
    @Override public FluidTank[] getReceivingTanks() {
        return isRailPad() && !railPadBuilt ? FluidTank.EMPTY_ARRAY : tanks;
    }
    @Override public boolean canConnect(net.minecraft.world.level.material.Fluid fluid, Direction side) {
        return side == null || side.getAxis().isHorizontal();
    }
    @Override public boolean isLoaded() {
        return !isRemoved() && level != null && level.hasChunkAt(worldPosition)
                && level.getBlockEntity(worldPosition) == this;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, SoyuzLauncherBlockEntity be) {
        if (level.isClientSide) {
            be.clientTick();
            return;
        }

        // Both loaders must mutate the same snapshot. The previous code passed
        // two temporary arrays and then wrote back a third fresh array, losing
        // every container mutation while still filling the internal tanks.
        ItemStack[] slots = be.slotArray();
        boolean fuelChanged = be.tanks[0].loadTank(SLOT_FUEL_IN, SLOT_FUEL_OUT, slots);
        boolean oxyChanged = be.tanks[1].loadTank(SLOT_OXIDIZER_IN, SLOT_OXIDIZER_OUT, slots);
        if (fuelChanged || oxyChanged) be.writeBackSlots(slots);

        be.chargeBattery();

        if (be.isRailPad()) {
            be.ensureNetworkInitialized();
            be.tickRailPad();
            if (fuelChanged || oxyChanged) be.setChanged();
            be.sendUpdateToClient();
            return;
        }

        if (!be.starting || !be.canLaunch()) {
            be.countdown = MAX_COUNTDOWN;
            be.starting = false;
        } else if (be.countdown > 0) {
            be.countdown--;
            if (be.countdown % 100 == 0 && be.countdown > 0) {
                level.playSound(null, pos, ModSounds.SOYUZ_COUNTDOWN.get(), SoundSource.BLOCKS, 1.0F, 1.1F);
            }
        } else {
            be.liftOff();
        }
        if (fuelChanged || oxyChanged) {
            be.setChanged();
        }
        be.sendUpdateToClient();
    }

    private void clientTick() {
        ClientSoundBootstrap.updateSound(this, starting && countdown > 0, this::newReadySound);
    }

    private Object newReadySound() {
        try {
            return Class.forName(READY_SOUND_CLASS).getConstructor(BlockPos.class).newInstance(worldPosition);
        } catch (ReflectiveOperationException exception) {
            throw new RuntimeException("Unable to create Soyuz countdown loop sound", exception);
        }
    }

    private ItemStack[] slotArray() {
        ItemStack[] slots = new ItemStack[SLOT_COUNT];
        for (int i = 0; i < SLOT_COUNT; i++) {
            slots[i] = inventory.getStackInSlot(i);
        }
        return slots;
    }

    private void writeBackSlots(ItemStack[] slots) {
        // loadTank() mutates the array in place for the in/out slot pair; push both back.
        inventory.setStackInSlot(SLOT_FUEL_IN, slots[SLOT_FUEL_IN]);
        inventory.setStackInSlot(SLOT_FUEL_OUT, slots[SLOT_FUEL_OUT]);
        inventory.setStackInSlot(SLOT_OXIDIZER_IN, slots[SLOT_OXIDIZER_IN]);
        inventory.setStackInSlot(SLOT_OXIDIZER_OUT, slots[SLOT_OXIDIZER_OUT]);
    }

    private void chargeBattery() {
        ItemStack battery = inventory.getStackInSlot(SLOT_BATTERY);
        if (!battery.isEmpty() && battery.getItem() instanceof ItemCreativeBattery) {
            setEnergyStored(getMaxEnergyStored());
            return;
        }
        chargeFromBatterySlot(SLOT_BATTERY);
    }

    // ─── Legacy TileEntitySoyuzLauncher API ────────────────────────────────────

    public void startCountdown() {
        startCountdown(null);
    }

    public void startCountdown(@org.jetbrains.annotations.Nullable Player player) {
        if (canLaunch() && !starting) {
            Milestones.rememberOperator(this, player);
            starting = true;
            setChanged();
        }
    }

    public void setMode(int mode) {
        int next = mode == MODE_CARGO ? MODE_CARGO : MODE_SATELLITE;
        if (isRailPad() && this.mode != next && starting) {
            starting = false;
            countdown = MAX_COUNTDOWN;
        }
        this.mode = next;
        setChanged();
        sendUpdateToClient();
    }

    public int getMode() {
        return mode;
    }

    public boolean isStarting() {
        return starting;
    }

    public int getCountdown() {
        return countdown;
    }

    public boolean isRailPad() {
        return getBlockState().getBlock() instanceof com.hbm_m.block.machines.SoyuzRailPadBlock;
    }

    public void markRailPadBuilt() {
        railPadBuilt = true;
        setChanged();
    }

    public boolean isRailPadBuilt() { return railPadBuilt; }
    public int getRailPreparation() { return railPreparation; }
    public boolean isRailReady() { return railPreparation == RAIL_READY_TICKS; }
    public String railStatusKey() {
        if (!railPadBuilt || !hasRocket()) return "empty";
        if (starting) return "countdown";
        if (railPreparation < RAIL_MOVEMENT_TICKS) return "loading";
        if (!hasFuel() || !hasOxy()) return "awaiting_fuel";
        return isRailReady() ? "ready" : "fueling";
    }

    private void tickRailPad() {
        if (!railPadBuilt) return;
        var bounds = getRenderBoundingBox();
        if (!level.hasChunksAt(BlockPos.containing(bounds.minX, bounds.minY, bounds.minZ),
                BlockPos.containing(bounds.maxX - 1, bounds.maxY - 1, bounds.maxZ - 1))) return;
        if (!hasRocket()) {
            if (railPreparation != 0 || starting || countdown != MAX_COUNTDOWN) {
                railPreparation = 0;
                starting = false;
                countdown = MAX_COUNTDOWN;
                setChanged();
            }
            return;
        }

        boolean supplied = hasFuel() && hasOxy();
        if (!supplied && railPreparation > RAIL_MOVEMENT_TICKS) {
            railPreparation = RAIL_MOVEMENT_TICKS;
            setChanged();
        }
        if (starting && (!supplied || !validPayload())) {
            starting = false;
            countdown = MAX_COUNTDOWN;
            setChanged();
        }
        if (!hasPower()) return;

        if (starting) {
            if (countdown == 0) {
                liftOff();
            } else {
                countdown--;
                setEnergyStored(getEnergyStored() - getPowerRequired());
                if (countdown % 100 == 0 && countdown > 0) {
                    level.playSound(null, worldPosition, ModSounds.SOYUZ_COUNTDOWN.get(), SoundSource.BLOCKS, 1.0F, 1.1F);
                }
            }
        } else if (railPreparation < RAIL_READY_TICKS && (supplied || railPreparation < RAIL_MOVEMENT_TICKS)) {
            railPreparation++;
            setEnergyStored(getEnergyStored() - getPowerRequired());
        }
    }

    private void liftOff() {
        starting = false;
        if (isRailPad()) {
            countdown = MAX_COUNTDOWN;
            setChanged();
        }

        if (level == null || level.isClientSide) {
            return;
        }

        int fuelReq = getFuelRequired();
        long powerReq = getPowerRequired();

        SoyuzEntity soyuz = ModEntities.SOYUZ.get().create(level);
        if (soyuz == null) {
            return;
        }
        var origin = worldPosition;
        if (isRailPad()) {
            var facing = getBlockState().getValue(com.hbm_m.block.decorations.SoyuzLauncherBlock.FACING);
            origin = origin.relative(facing, -4).relative(facing.getClockWise(), -4).above(3);
        }
        soyuz.initLaunch(origin.getX() + 0.5, origin.getY() + 1, origin.getZ() + 0.5, mode);

        if (mode == MODE_SATELLITE) {
            java.util.List<ItemStack> satPayload = new java.util.ArrayList<>();
            satPayload.add(inventory.getStackInSlot(SLOT_SATELLITE).copyWithCount(1));
            soyuz.setPayload(satPayload);
        } else {
            java.util.List<ItemStack> cargo = new java.util.ArrayList<>();
            for (int i = CARGO_START; i <= CARGO_END; i++) {
                cargo.add(inventory.getStackInSlot(i).copy());
            }
            soyuz.setPayload(cargo);

            ItemStack designatorStack = inventory.getStackInSlot(SLOT_DESIGNATOR);
            int targetX = worldPosition.getX();
            int targetZ = worldPosition.getZ();
            if (designatorStack.getItem() instanceof IDesignatorItem designator
                    && designator.isReady(level, designatorStack, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ())) {
                Vec3 coords = designator.getCoords(level, designatorStack, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ());
                targetX = (int) Math.floor(coords.x);
                targetZ = (int) Math.floor(coords.z);
            }
            soyuz.setTarget(targetX, targetZ);
        }

        // Configure the entire entity before making it visible, and consume
        // resources only if the server accepted the spawn.
        ServerLevel server = (ServerLevel) level;
        SoyuzFlightSavedData flights = SoyuzFlightSavedData.get(server.getServer());
        if (!flights.beginAscent(server, soyuz)) return;
        if (!level.addFreshEntity(soyuz)) {
            flights.abort(server, soyuz.getUUID());
            return;
        }
        flights.snapshot(server, soyuz.getUUID(), soyuz);
        Milestones.award(this, "soyuz");
        level.playSound(null, worldPosition, ModSounds.SOYUZ_TAKEOFF.get(), SoundSource.BLOCKS, 1.0F, 1.1F);

        tanks[0].drainMb(fuelReq);
        tanks[1].drainMb(fuelReq);
        setEnergyStored(getEnergyStored() - powerReq);

        if (mode == MODE_SATELLITE) {
            if (orbital() == 2) inventory.setStackInSlot(SLOT_LANDER, ItemStack.EMPTY);
            inventory.setStackInSlot(SLOT_SATELLITE, ItemStack.EMPTY);
        } else {
            for (int i = CARGO_START; i <= CARGO_END; i++) inventory.setStackInSlot(i, ItemStack.EMPTY);
        }

        inventory.setStackInSlot(SLOT_ROCKET, ItemStack.EMPTY);
        if (isRailPad()) {
            railPreparation = 0;
            countdown = MAX_COUNTDOWN;
        }
        setChanged();
    }

    public boolean canLaunch() {
        return hasRocket() && hasFuel() && hasOxy() && hasPower() && validPayload()
                && (!isRailPad() || railPadBuilt && isRailReady());
    }

    private boolean validPayload() {
        if (designator() == 1 || orbital() == 1 || satellite() == 1) return false;
        if (isRailPad() && mode == MODE_CARGO) {
            for (int slot = CARGO_START; slot <= CARGO_END; slot++) {
                if (!inventory.getStackInSlot(slot).isEmpty()) return true;
            }
            return false;
        }
        return true;
    }

    public boolean hasFuel() {
        return tanks[0].getFill() >= getFuelRequired();
    }

    public boolean hasOxy() {
        return tanks[1].getFill() >= getFuelRequired();
    }

    public int getFuelRequired() {
        if (isRailPad()) return RAIL_FUEL;
        if (mode == MODE_CARGO) {
            return Math.min(5000 + getDist(), TANK_CAPACITY_MB);
        }
        return TANK_CAPACITY_MB;
    }

    private int getDist() {
        if (designator() != 2 || level == null) {
            return 0;
        }
        ItemStack designatorStack = inventory.getStackInSlot(SLOT_DESIGNATOR);
        if (!(designatorStack.getItem() instanceof IDesignatorItem designator)) {
            return 0;
        }
        Vec3 coords = designator.getCoords(level, designatorStack, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ());
        double dx = worldPosition.getX() - coords.x;
        double dz = worldPosition.getZ() - coords.z;
        return (int) Math.sqrt(dx * dx + dz * dz);
    }

    public boolean hasPower() {
        return getEnergyStored() >= getPowerRequired();
    }

    public long getPowerRequired() {
        if (isRailPad()) return MAX_RECEIVE;
        return (long) (MAX_POWER * 0.75);
    }

    public long getPowerScaled(long scale) {
        return (getEnergyStored() * scale) / MAX_POWER;
    }

    /** The launcher accepts the existing decorative Soyuz rocket item (no separate "missile_soyuz" item). */
    public static net.minecraft.world.item.Item rocketItem() {
        return ModBlocks.DECO_SOYUZ_ROCKET.get().asItem();
    }

    public boolean hasRocket() {
        return inventory.getStackInSlot(SLOT_ROCKET).is(rocketItem());
    }

    /** 0 = not required (satellite mode), 1 = required but missing/not-ready, 2 = present & ready. */
    public int designator() {
        if (mode == MODE_SATELLITE) {
            return 0;
        }
        ItemStack stack = inventory.getStackInSlot(SLOT_DESIGNATOR);
        if (level != null && stack.getItem() instanceof IDesignatorItem designator
                && designator.isReady(level, stack, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ())) {
            return 2;
        }
        return 1;
    }

    /** 0 = not required (cargo mode), 1 = required but missing, 2 = present. */
    public int satellite() {
        if (mode == MODE_CARGO) {
            return 0;
        }
        ItemStack stack = inventory.getStackInSlot(SLOT_SATELLITE);
        if (!(stack.getItem() instanceof ISatChip)
                || !SatelliteManager.isLaunchPayload(stack.getItem())) return 1;
        if (level instanceof ServerLevel server
                && !SatelliteManager.get(server).canOrbit(ISatChip.getFreqS(stack), stack.getItem())) return 1;
        return 2;
    }

    /** 0 = no lander needed, 1 = needed but missing, 2 = present. */
    public int orbital() {
        if (mode == MODE_CARGO) {
            return 0;
        }
        ItemStack sat = inventory.getStackInSlot(SLOT_SATELLITE);
        if (!sat.isEmpty() && Satellite.requiresLander(sat.getItem())) {
            ItemStack lander = inventory.getStackInSlot(SLOT_LANDER);
            return lander.is(ModItems.MISSILE_SOYUZ_LANDER.get()) ? 2 : 1;
        }
        return 0;
    }

    public FluidTank[] getTanks() {
        return tanks;
    }

    // ─── BaseMachineBlockEntity ─────────────────────────────────────────────────

    @Override
    protected Component getDefaultName() {
        return Component.translatable(isRailPad() ? "block.hbm_m.launchpad_soyuz" : "container.hbm_m.soyuz_launcher");
    }

    public Component getDisplayName() {
        return getDefaultName();
    }

    @Override
    protected boolean isItemValidForSlot(int slot, @NotNull ItemStack stack) {
        if (slot == SLOT_ROCKET) return stack.is(rocketItem());
        if (slot == SLOT_DESIGNATOR) return stack.getItem() instanceof IDesignatorItem;
        if (slot == SLOT_SATELLITE) return SatelliteManager.isLaunchPayload(stack.getItem());
        if (slot == SLOT_LANDER) return stack.is(ModItems.MISSILE_SOYUZ_LANDER.get());
        if (slot == SLOT_BATTERY) return isEnergyProviderItem(stack) || stack.getItem() instanceof ItemCreativeBattery;
        return slot >= 0 && slot < SLOT_COUNT;
    }

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory inv, Player player) {
        return new SoyuzLauncherMenu(containerId, inv, this, data);
    }

    @Override
    public AABB getRenderBoundingBox() {
        BlockPos p = this.getBlockPos();
        if (getBlockState().getBlock() instanceof com.hbm_m.block.machines.SoyuzRailPadBlock pad) {
            return pad.getStructureHelper().getLocalRenderBoundingBox(
                    getBlockState().getValue(com.hbm_m.block.decorations.SoyuzLauncherBlock.FACING)).move(p);
        }
        return new AABB(p.getX() - 8, p.getY() - 1, p.getZ() - 8,
                         p.getX() + 9, p.getY() + 66, p.getZ() + 9);
    }

    //? if forge {
    @Override
    protected void setupFluidCapability() {
        forgeFluidHandler = LazyOptional.of(SoyuzFluidHandler::new);
    }

    @Override
    public @NotNull <T> LazyOptional<T> getMachineCapability(@NotNull Capability<T> cap,
                                                      @org.jetbrains.annotations.Nullable Direction side) {
        if (cap == ForgeCapabilities.FLUID_HANDLER && side != Direction.UP && side != Direction.DOWN) {
            return forgeFluidHandler.cast();
        }
        return super.getMachineCapability(cap, side);
    }

    @Override
    public void invalidateCaps() {
        forgeFluidHandler.invalidate();
        super.invalidateCaps();
    }

    private final class SoyuzFluidHandler implements IFluidHandler {
        @Override public int getTanks() { return tanks.length; }

        @Override
        public @NotNull FluidStack getFluidInTank(int tank) {
            if (tank < 0 || tank >= tanks.length || tanks[tank].isEmpty()) return FluidStack.EMPTY;
            return new FluidStack(tanks[tank].getStoredFluid(), tanks[tank].getFluidAmountMb());
        }

        @Override
        public int getTankCapacity(int tank) {
            return tank >= 0 && tank < tanks.length ? tanks[tank].getCapacityMb() : 0;
        }

        @Override
        public boolean isFluidValid(int tank, @NotNull FluidStack stack) {
            return tank >= 0 && tank < tanks.length && tanks[tank].isFluidValid(stack.getFluid());
        }

        @Override
        public int fill(@NotNull FluidStack resource, FluidAction action) {
            if (resource.isEmpty()) return 0;
            for (FluidTank tank : tanks) {
                if (!tank.isFluidValid(resource.getFluid())) continue;
                int accepted = Math.min(resource.getAmount(), tank.getSpaceMb());
                if (accepted <= 0) continue;
                if (action.execute()) {
                    accepted = tank.fillMb(resource.getFluid(), accepted);
                    setChanged();
                    sendUpdateToClient();
                }
                return accepted;
            }
            return 0;
        }

        /** Fuel automation is input-only so pipes cannot disarm an active countdown. */
        @Override public @NotNull FluidStack drain(@NotNull FluidStack resource, FluidAction action) {
            return FluidStack.EMPTY;
        }
        @Override public @NotNull FluidStack drain(int maxDrain, FluidAction action) {
            return FluidStack.EMPTY;
        }
    }
    //?}

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("soyuz_mode", mode);
        tag.putBoolean("soyuz_starting", starting);
        tag.putInt("soyuz_countdown", countdown);
        if (isRailPad()) {
            tag.putBoolean("railPadBuilt", railPadBuilt);
            tag.putInt("railPreparation", railPreparation);
        }
        tanks[0].writeToNBT(tag, "fuel");
        tanks[1].writeToNBT(tag, "oxidizer");
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        mode = tag.getInt("soyuz_mode");
        starting = tag.getBoolean("soyuz_starting");
        countdown = tag.getInt("soyuz_countdown");
        if (isRailPad()) {
            railPadBuilt = tag.getBoolean("railPadBuilt");
            railPreparation = Math.max(0, Math.min(RAIL_READY_TICKS, tag.getInt("railPreparation")));
            countdown = Math.max(0, Math.min(MAX_COUNTDOWN, countdown));
        }
        tanks[0].readFromNBT(tag, "fuel");
        tanks[1].readFromNBT(tag, "oxidizer");
    }

    @Override
    public void setRemoved() {
        ClientSoundBootstrap.stopSound(level, worldPosition);
        super.setRemoved();
    }
}
