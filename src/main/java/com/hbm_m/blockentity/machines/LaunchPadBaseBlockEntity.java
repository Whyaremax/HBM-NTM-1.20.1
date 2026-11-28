package com.hbm_m.blockentity.machines;

import com.hbm_m.advancement.Milestones;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import com.hbm_m.api.energy.EnergyNetworkManager;
import com.hbm_m.api.energy.ItemEnergyAccess;
import com.hbm_m.api.fluids.VanillaFluidEquivalence;
import com.hbm_m.api.fluids.IFluidConnectorMK2;
import com.hbm_m.api.fluids.IFluidStandardReceiverMK2;
import com.hbm_m.api.item.IDesignatorItem;
import com.hbm_m.api.network.NodeDirPos;
import com.hbm_m.blockentity.BaseMachineBlockEntity;
import com.hbm_m.blockentity.IRadarCommandReceiver;
import com.hbm_m.interfaces.IEnergyConnector;
import com.hbm_m.interfaces.IEnergyProvider;
import com.hbm_m.interfaces.IEnergyReceiver;
import com.hbm_m.interfaces.IMultiblockController;
import com.hbm_m.multiblock.MultiblockStructureHelper;
import com.hbm_m.entity.ModEntities;
import com.hbm_m.entity.missile.MissileBaseEntity;
import com.hbm_m.explosion.MissileWarheadEffects;
import com.hbm_m.particle.ModParticleTypes;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.inventory.fluid.tank.FluidTank;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.tags_and_tiers.ModTags;
import com.hbm_m.item.fekal_electric.ItemCreativeBattery;
import com.hbm_m.item.missile.MissileItem;
import com.hbm_m.entity.missile.CustomMissileEntity;
import com.hbm_m.item.missile.CustomMissileItem;
import com.hbm_m.missile.CustomMissileData;
import com.hbm_m.missile.SiloLaunchClearance;
import com.hbm_m.server.missile.MissileFlightSavedData;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

//? if forge {
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandlerItem;
//?}

/**
 * Базовый BlockEntity для всех пусковых площадок.
 *
 * Инвентарь (7 слотов), энергия, жидкостные баки, пуск ракет и подписка
 * на энерго-/жидкостные сети через {@link #getConPos()} (угловые коннекторы мультиблока).
 */
public abstract class LaunchPadBaseBlockEntity extends BaseMachineBlockEntity
        implements IRadarCommandReceiver, IFluidStandardReceiverMK2 {

    public static final int TANK_CAPACITY_MB = 24_000;
    public static final int SOLID_FUEL_CAPACITY = 100_000;
    public static final int SOLID_FUEL_PER_ITEM = 250;

    // Слоты как в старом контейнере:
    // 0 – ракета
    // 1 – дизайнатор
    // 2 – батарея
    // 3 – топливо (вход)
    // 4 – топливо (выход)
    // 5 – окислитель (вход)
    // 6 – окислитель (выход)
    public static final int SLOT_MISSILE = 0;
    public static final int SLOT_DESIGNATOR = 1;

    /** Missile slot index; rusted pad overrides (same index 0). */
    public int getMissileSlot() {
        return SLOT_MISSILE;
    }

    /** Designator slot index; rusted pad uses slot 3. */
    public int getDesignatorSlot() {
        return SLOT_DESIGNATOR;
    }
    public static final int SLOT_BATTERY = 2;
    public static final int SLOT_FUEL_IN = 3;
    public static final int SLOT_FUEL_OUT = 4;
    public static final int SLOT_OXIDIZER_IN = 5;
    public static final int SLOT_OXIDIZER_OUT = 6;
    public static final int SLOT_COUNT = 7;

    public static final int STATE_MISSING = 0;
    public static final int STATE_LOADING = 1;
    public static final int STATE_READY = 2;

    protected static final long MAX_POWER = 100_000L;
    protected static final long MAX_RECEIVE = 1_000L;

    /** Регистрация ракет: Item -> тип сущности (заполняется в {@link #registerLaunchables()}). */
    protected static final Map<Item, EntityType<? extends MissileBaseEntity>> MISSILES = new HashMap<>();

    /**
     * Связывает предметы ракет с типами сущностей. Вызывается из {@code MainRegistry.commonSetup}.
     */
    public static void registerLaunchables() {
        MISSILES.clear();

        MISSILES.put(ModItems.MISSILE_TEST.get(), ModEntities.MISSILE_TEST.get());
        MISSILES.put(ModItems.MISSILE_ABM.get(), ModEntities.MISSILE_ABM.get());
        MISSILES.put(ModItems.MISSILE_ANTI_BALLISTIC.get(), ModEntities.MISSILE_ABM.get());
        MISSILES.put(ModItems.MISSILE_CUSTOM.get(), ModEntities.MISSILE_CUSTOM.get());

        // Tier 0
        MISSILES.put(ModItems.MISSILE_MICRO.get(), ModEntities.MISSILE_MICRO.get());
        MISSILES.put(ModItems.MISSILE_SCHRABIDIUM.get(), ModEntities.MISSILE_SCHRABIDIUM.get());
        MISSILES.put(ModItems.MISSILE_BHOLE.get(), ModEntities.MISSILE_BHOLE.get());
        MISSILES.put(ModItems.MISSILE_TAINT.get(), ModEntities.MISSILE_TAINT.get());
        MISSILES.put(ModItems.MISSILE_EMP.get(), ModEntities.MISSILE_EMP.get());

        // Tier 1
        MISSILES.put(ModItems.MISSILE_GENERIC.get(), ModEntities.MISSILE_GENERIC.get());
        MISSILES.put(ModItems.MISSILE_INCENDIARY.get(), ModEntities.MISSILE_INCENDIARY.get());
        MISSILES.put(ModItems.MISSILE_CLUSTER.get(), ModEntities.MISSILE_CLUSTER.get());
        MISSILES.put(ModItems.MISSILE_BUSTER.get(), ModEntities.MISSILE_BUSTER.get());
        MISSILES.put(ModItems.MISSILE_DECOY.get(), ModEntities.MISSILE_DECOY.get());
        MISSILES.put(ModItems.MISSILE_STEALTH.get(), ModEntities.MISSILE_STEALTH.get());

        MISSILES.put(ModItems.MISSILE_STRONG.get(), ModEntities.MISSILE_STRONG.get());
        MISSILES.put(ModItems.MISSILE_INCENDIARY_STRONG.get(), ModEntities.MISSILE_INCENDIARY_STRONG.get());
        MISSILES.put(ModItems.MISSILE_CLUSTER_STRONG.get(), ModEntities.MISSILE_CLUSTER_STRONG.get());
        MISSILES.put(ModItems.MISSILE_BUSTER_STRONG.get(), ModEntities.MISSILE_BUSTER_STRONG.get());
        MISSILES.put(ModItems.MISSILE_EMP_STRONG.get(), ModEntities.MISSILE_EMP_STRONG.get());

        MISSILES.put(ModItems.MISSILE_BURST.get(), ModEntities.MISSILE_BURST.get());
        MISSILES.put(ModItems.MISSILE_INFERNO.get(), ModEntities.MISSILE_INFERNO.get());
        MISSILES.put(ModItems.MISSILE_RAIN.get(), ModEntities.MISSILE_RAIN.get());
        MISSILES.put(ModItems.MISSILE_DRILL.get(), ModEntities.MISSILE_DRILL.get());
        MISSILES.put(ModItems.MISSILE_SHUTTLE.get(), ModEntities.MISSILE_SHUTTLE.get());

        MISSILES.put(ModItems.MISSILE_NUCLEAR.get(), ModEntities.MISSILE_NUCLEAR.get());
        MISSILES.put(ModItems.MISSILE_NUCLEAR_CLUSTER.get(), ModEntities.MISSILE_NUCLEAR_CLUSTER.get());
        MISSILES.put(ModItems.MISSILE_VOLCANO.get(), ModEntities.MISSILE_VOLCANO.get());
        MISSILES.put(ModItems.MISSILE_DOOMSDAY.get(), ModEntities.MISSILE_DOOMSDAY.get());
        MISSILES.put(ModItems.MISSILE_DOOMSDAY_RUSTED.get(), ModEntities.MISSILE_DOOMSDAY_RUSTED.get());
    }

    @Nullable
    public static Item getLaunchItemFor(EntityType<?> entityType) {
        for (Map.Entry<Item, EntityType<? extends MissileBaseEntity>> entry : MISSILES.entrySet()) {
            if (entry.getValue() == entityType) {
                return entry.getKey();
            }
        }
        return null;
    }

    /** Immutable registry view used by runtime audits and dedicated-server tests. */
    public static Map<Item, EntityType<? extends MissileBaseEntity>> registeredLaunchables() {
        return Map.copyOf(MISSILES);
    }

    /**
     * Текущее логическое состояние площадки (для GUI).
     */
    protected int state = STATE_MISSING;

    protected int redstonePower = 0;
    protected int prevRedstonePower = 0;

    protected ItemStack clientMissilePreview = ItemStack.EMPTY;
    private ItemStack lastSyncedMissile = ItemStack.EMPTY;

    /**
     * Кулдаун перед следующим пуском. Уменьшается каждый серверный тик.
     * Когда > 0 — площадка считается «загружающейся» (STATE_LOADING).
     */
    protected int delay = 0;

    /** Топливный и окислительный баки (как в оригинале — по 24k mB). */
    protected final FluidTank[] tanks = new FluidTank[] {
            new FluidTank(TANK_CAPACITY_MB),
            new FluidTank(TANK_CAPACITY_MB)
    };

    /** Legacy launch-table solid propellant buffer, used only by custom SOLID fuselages. */
    protected int solidFuel;

    //? if forge {
    private LazyOptional<IFluidHandler> forgeFluidHandler = LazyOptional.empty();
    //?}

    private record FuelRequirement(@Nullable Fluid fuel, @Nullable Fluid oxidizer, int amount,
                                   boolean loadedSolid, boolean prefueledSolid) {
        boolean hasFluidFuel() {
            return fuel != null && fuel != Fluids.EMPTY;
        }
    }

    protected LaunchPadBaseBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state, SLOT_COUNT, MAX_POWER, MAX_RECEIVE);
        tanks[0].setTankType(ModFluids.NONE.getSource());
        tanks[1].setTankType(ModFluids.NONE.getSource());
    }

    protected static NodeDirPos[] buildStandardConPos(BlockPos controller) {
        int x = controller.getX();
        int y = controller.getY();
        int z = controller.getZ();
        return new NodeDirPos[] {
                new NodeDirPos(x + 2, y, z - 1, Direction.EAST),
                new NodeDirPos(x + 2, y, z + 1, Direction.EAST),
                new NodeDirPos(x - 2, y, z - 1, Direction.WEST),
                new NodeDirPos(x - 2, y, z + 1, Direction.WEST),
                new NodeDirPos(x - 1, y, z + 2, Direction.SOUTH),
                new NodeDirPos(x + 1, y, z + 2, Direction.SOUTH),
                new NodeDirPos(x - 1, y, z - 2, Direction.NORTH),
                new NodeDirPos(x + 1, y, z - 2, Direction.NORTH),
        };
    }

    /** Угловые коннекторы мультиблока для подписки в энерго-/жидкостные сети. */
    public abstract NodeDirPos[] getConPos();

    public static void clientLaunchPadSmokeTick(Level level, BlockPos pos, BlockState state) {
        int x = pos.getX();
        int y = pos.getY();
        int z = pos.getZ();
        List<MissileBaseEntity> entities = level.getEntitiesOfClass(MissileBaseEntity.class,
                new AABB(x - 0.5, y, z - 0.5, x + 1.5, y + 10, z + 1.5));

        if (entities.isEmpty()) {
            return;
        }

        SimpleParticleType smoke = ModParticleTypes.SMOKE_COLUMN.get();
        for (int i = 0; i < 15; i++) {
            Direction dir = state.getValue(HorizontalDirectionalBlock.FACING);
            if (level.random.nextBoolean()) {
                dir = dir.getOpposite();
            }
            if (level.random.nextBoolean()) {
                dir = dir.getClockWise();
            }
            float moX = (float) (level.random.nextGaussian() * 0.15F + 0.75) * dir.getStepX();
            float moZ = (float) (level.random.nextGaussian() * 0.15F + 0.75) * dir.getStepZ();
            level.addParticle(smoke, x + 0.5, y + 0.25, z + 0.5, moX, 0.0D, moZ);
        }
    }

    /**
     * Общий server‑tick для всех пусковых площадок.
     */
    protected static void commonServerTick(Level level, BlockPos pos, BlockState state,
                                           LaunchPadBaseBlockEntity be) {
        if (level.isClientSide) {
            return;
        }
        be.ensureNetworkInitialized();

        if (level.getGameTime() % 20 == 0) {
            be.subscribeToCornerNetworks(level);
        }

        // 0. Подзарядка из батарейки в слоте 2 (как в оригинале Library.chargeTEFromItems).
        be.chargeLaunchPadBattery();

        boolean tanksChanged = false;
        if (be.isMissileValid()) {
            ItemStack missileStack = be.inventory.getStackInSlot(SLOT_MISSILE);
            tanksChanged = be.setFuel(missileStack);
        }

        // Configure the pad from the installed missile before inspecting
        // portable tanks. This makes the fuel and oxidizer slots deterministic.
        boolean fluidsChanged = be.loadSolidFuelItem();
        fluidsChanged |= be.transferFluidContainers();

        // 1. Кулдаун перезарядки.
        if (be.delay > 0) {
            be.delay--;
        }

        // 2. Пересчёт состояния для GUI.
        // Шкала топлива (getFuelState) и hasFuel — разные вещи: SOLID не имеет gauge, но считается заправленным.
        boolean ready = be.isMissileValid() && be.hasFuel();
        if (!ready) {
            be.state = STATE_MISSING;
            // Если ракета снята или нет топлива — сбрасываем кулдаун с запасом,
            // как в оригинале (предотвращает мгновенный пуск свежепоставленной ракеты).
            be.delay = Math.max(be.delay, 100);
        } else if (be.delay > 0 || !be.isReadyForLaunch()) {
            be.state = STATE_LOADING;
        } else {
            be.state = STATE_READY;
        }

        // 3. Триггер по фронту редстоуна: 0 → положительный.
        if (be.redstonePower > 0 && be.prevRedstonePower <= 0) {
            be.launchFromDesignator();
        }
        be.prevRedstonePower = be.redstonePower;

        ItemStack missileNow = be.inventory.getStackInSlot(SLOT_MISSILE);
        boolean missileChanged = !ItemStack.matches(missileNow, be.lastSyncedMissile);
        if (missileChanged) {
            be.lastSyncedMissile = missileNow.copy();
        }
        if (missileChanged || tanksChanged || fluidsChanged) {
            be.setChanged();
            be.sendUpdateToClient();
        } else if (level.getGameTime() % 10 == 0) {
            be.setChanged();
            be.sendUpdateToClient();
        }
    }

    /** Креативная батарея мгновенно заполняет буфер; обычные — через {@link #chargeFromBatterySlot}. */
    protected void chargeLaunchPadBattery() {
        ItemStack batteryStack = inventory.getStackInSlot(SLOT_BATTERY);
        if (!batteryStack.isEmpty() && batteryStack.getItem() instanceof ItemCreativeBattery) {
            setEnergyStored(getMaxEnergyStored());
            return;
        }
        chargeFromBatterySlot(SLOT_BATTERY);
    }

    /**
     * Заливка бочек в баки. Мутации слотов пишутся обратно в инвентарь
     * (как в {@link MachineChemicalPlantBlockEntity#transferFluidsFromItems}).
     */
    protected boolean transferFluidContainers() {
        ItemStack[] slots = new ItemStack[SLOT_COUNT];
        for (int i = 0; i < SLOT_COUNT; i++) {
            slots[i] = inventory.getStackInSlot(i);
        }
        FuelRequirement requirement = fuelRequirement(inventory.getStackInSlot(SLOT_MISSILE));
        if (requirement == null || requirement.loadedSolid() || requirement.prefueledSolid()) return false;
        boolean changed = transferFluidContainerToDemand(
                SLOT_FUEL_IN, SLOT_FUEL_OUT, tanks[0], requirement.amount(), slots);
        if (requirement.oxidizer() != null) {
            changed |= transferFluidContainerToDemand(
                    SLOT_OXIDIZER_IN, SLOT_OXIDIZER_OUT, tanks[1], requirement.amount(), slots);
        }
        return changed;
    }

    private boolean transferFluidContainerToDemand(int inputSlot, int outputSlot, FluidTank tank,
                                                    int targetAmount, ItemStack[] slots) {
        int remaining = Math.min(tank.getSpaceMb(), Math.max(0, targetAmount - tank.getFill()));
        if (remaining <= 0) return false;
        if (tryPartiallyDrainContainer(inputSlot, tank, remaining)) return true;
        if (!tank.loadTank(inputSlot, outputSlot, slots)) return false;
        inventory.setStackInSlot(inputSlot, slots[inputSlot]);
        inventory.setStackInSlot(outputSlot, slots[outputSlot]);
        return true;
    }

    protected boolean loadSolidFuelItem() {
        ItemStack stack = inventory.getStackInSlot(SLOT_FUEL_IN);
        if (!canLoadSolidFuelItem(stack)
                || solidFuel + SOLID_FUEL_PER_ITEM > SOLID_FUEL_CAPACITY) {
            return false;
        }
        inventory.extractItem(SLOT_FUEL_IN, 1, false);
        solidFuel += SOLID_FUEL_PER_ITEM;
        setChanged();
        return true;
    }

    private boolean canLoadSolidFuelItem(ItemStack stack) {
        FuelRequirement requirement = fuelRequirement(inventory.getStackInSlot(SLOT_MISSILE));
        return requirement != null && requirement.loadedSolid()
                && requirement.amount() <= SOLID_FUEL_CAPACITY
                && solidFuel < requirement.amount()
                && solidFuel + SOLID_FUEL_PER_ITEM <= SOLID_FUEL_CAPACITY
                && stack.is(ModTags.Items.MISSILE_SOLID_FUELS);
    }

    /**
     * Portable tanks (including Mekanism Fluid Tanks and HBM barrels) can hold
     * more than the installed missile still needs. Drain only the requested
     * amount and leave the remainder in the source container.
     */
    private boolean tryPartiallyDrainContainer(int inputSlot, FluidTank tank, int requestedAmount) {
        //? if forge {
        ItemStack input = inventory.getStackInSlot(inputSlot);
        if (input.isEmpty() || input.getCount() != 1 || requestedAmount <= 0) return false;

        IFluidHandlerItem itemHandler = input.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).orElse(null);
        IFluidHandler tankHandler = tank.getCapability().orElse(null);
        if (itemHandler == null || tankHandler == null) return false;

        FluidStack available = itemHandler.drain(Integer.MAX_VALUE, IFluidHandler.FluidAction.SIMULATE);
        int transfer = Math.min(requestedAmount, tank.getSpaceMb());
        if (available.isEmpty() || available.getAmount() <= transfer
                || !tank.isFluidValid(available.getFluid())) return false;

        FluidStack request = new FluidStack(available.getFluid(), transfer);
        FluidStack drainable = itemHandler.drain(request, IFluidHandler.FluidAction.SIMULATE);
        if (drainable.isEmpty() || drainable.getAmount() != transfer
                || !VanillaFluidEquivalence.sameSubstance(drainable.getFluid(), available.getFluid())) return false;
        if (tankHandler.fill(request, IFluidHandler.FluidAction.SIMULATE) != transfer) return false;

        FluidStack drained = itemHandler.drain(request, IFluidHandler.FluidAction.EXECUTE);
        if (drained.isEmpty() || drained.getAmount() != transfer) return false;
        int filled = tankHandler.fill(drained, IFluidHandler.FluidAction.EXECUTE);
        if (filled != drained.getAmount()) {
            int remainder = drained.getAmount() - Math.max(0, filled);
            if (remainder > 0) {
                itemHandler.fill(new FluidStack(drained.getFluid(), remainder), IFluidHandler.FluidAction.EXECUTE);
            }
        }
        if (filled <= 0) return false;
        inventory.setStackInSlot(inputSlot, itemHandler.getContainer());
        setChanged();
        return true;
        //?} else {
        /*return false;
        *///?}
    }

    /** True when a portable tank contains the correct liquid for this slot. */
    public boolean canLoadFluidContainer(ItemStack stack, int tankIndex) {
        if (stack.isEmpty() || tankIndex < 0 || tankIndex >= tanks.length) return false;
        FuelRequirement requirement = fuelRequirement(inventory.getStackInSlot(SLOT_MISSILE));
        if (requirement == null || requirement.loadedSolid() || requirement.prefueledSolid()) return false;
        Fluid expected = tankIndex == 0 ? requirement.fuel() : requirement.oxidizer();
        if (expected == null || expected == Fluids.EMPTY) return false;
        //? if forge {
        IFluidHandlerItem handler = stack.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).orElse(null);
        if (handler == null) return false;
        FluidStack available = handler.drain(Integer.MAX_VALUE, IFluidHandler.FluidAction.SIMULATE);
        return !available.isEmpty() && VanillaFluidEquivalence.sameSubstance(expected, available.getFluid());
        //?} else {
        /*return false;
        *///?}
    }

    /** Tall missiles extend above the 1-block pad; default BE AABB would cull the BER. */
    @Override
    public AABB getRenderBoundingBox() {
        return new AABB(worldPosition).inflate(1.0D, 7.0D, 1.0D);
    }

    /**
     * Missile stack for BER / client preview. On client uses synced copy when GUI is closed.
     */
    public ItemStack getMissilePreviewStack() {
        ItemStack missile = inventory.getStackInSlot(getMissileSlot());
        if (level != null && level.isClientSide) {
            if (!missile.isEmpty()) {
                return missile;
            }
            if (!clientMissilePreview.isEmpty()) {
                return clientMissilePreview;
            }
        }
        return missile;
    }

    /**
     *
     * @return {@code true}, если тип хотя бы одного бака изменился (для клиентской синхронизации)
     */
    protected boolean setFuel(MissileItem missile) {
        Fluid prevFuel = tanks[0].getTankType();
        Fluid prevOxidizer = tanks[1].getTankType();
        switch (missile.fuel) {
            case ETHANOL_PEROXIDE -> {
                tanks[0].setTankType(ModFluids.ETHANOL.getSource());
                tanks[1].setTankType(ModFluids.PEROXIDE.getSource());
            }
            case KEROSENE_PEROXIDE -> {
                tanks[0].setTankType(ModFluids.KEROSENE.getSource());
                tanks[1].setTankType(ModFluids.PEROXIDE.getSource());
            }
            case KEROSENE_LOXY -> {
                tanks[0].setTankType(ModFluids.KEROSENE.getSource());
                tanks[1].setTankType(ModFluids.OXYGEN.getSource());
            }
            case JETFUEL_LOXY -> {
                tanks[0].setTankType(ModFluids.KEROSENE_REFORM.getSource());
                tanks[1].setTankType(ModFluids.OXYGEN.getSource());
            }
            case SOLID -> { /* предзаправленные — баки не используются */ }
        }
        return tanks[0].getTankType() != prevFuel || tanks[1].getTankType() != prevOxidizer;
    }

    protected boolean setFuel(ItemStack stack) {
        FuelRequirement requirement = fuelRequirement(stack);
        if (requirement == null || !requirement.hasFluidFuel()) return false;
        Fluid previousFuel = tanks[0].getTankType();
        Fluid previousOxidizer = tanks[1].getTankType();
        // FluidTank.conform deletes incompatible contents. A missile change
        // must not discard paid fuel or silently re-label it as another liquid.
        if (tanks[0].isEmpty()) tanks[0].setTankType(requirement.fuel());
        if (requirement.oxidizer() != null && tanks[1].isEmpty()) tanks[1].setTankType(requirement.oxidizer());
        return tanks[0].getTankType() != previousFuel || tanks[1].getTankType() != previousOxidizer;
    }

    @Nullable
    private FuelRequirement fuelRequirement(ItemStack stack) {
        if (!(stack.getItem() instanceof MissileItem missile)) return null;
        if (stack.getItem() instanceof CustomMissileItem) {
            CustomMissileData data = CustomMissileData.fromStack(stack).orElse(null);
            if (data == null) return null;
            CustomMissileData.ValidationResult validation = data.resolve();
            if (!validation.valid()) return null;
            int amount = Math.max(1, (int) Math.ceil(validation.resolved().fuelCapacity()));
            return switch (validation.resolved().fuel()) {
                case KEROSENE -> new FuelRequirement(ModFluids.KEROSENE.getSource(), ModFluids.PEROXIDE.getSource(), amount, false, false);
                case HYDROGEN -> new FuelRequirement(ModFluids.HYDROGEN.getSource(), ModFluids.OXYGEN.getSource(), amount, false, false);
                case XENON -> new FuelRequirement(ModFluids.XENON.getSource(), null, amount, false, false);
                case BALEFIRE -> new FuelRequirement(ModFluids.BALEFIRE.getSource(), ModFluids.PEROXIDE.getSource(), amount, false, false);
                case SOLID -> new FuelRequirement(null, null, amount, true, false);
                case NONE -> null;
            };
        }
        if (missile.fuel == MissileItem.MissileFuel.SOLID) {
            return new FuelRequirement(null, null, 0, false, true);
        }
        return switch (missile.fuel) {
            case ETHANOL_PEROXIDE -> new FuelRequirement(ModFluids.ETHANOL.getSource(), ModFluids.PEROXIDE.getSource(), missile.fuelCap, false, false);
            case KEROSENE_PEROXIDE -> new FuelRequirement(ModFluids.KEROSENE.getSource(), ModFluids.PEROXIDE.getSource(), missile.fuelCap, false, false);
            case KEROSENE_LOXY -> new FuelRequirement(ModFluids.KEROSENE.getSource(), ModFluids.OXYGEN.getSource(), missile.fuelCap, false, false);
            case JETFUEL_LOXY -> new FuelRequirement(ModFluids.KEROSENE_REFORM.getSource(), ModFluids.OXYGEN.getSource(), missile.fuelCap, false, false);
            case SOLID -> new FuelRequirement(null, null, 0, false, true);
        };
    }

    protected int getGaugeState(int tankIndex) {
        ItemStack missileStack = inventory.getStackInSlot(SLOT_MISSILE);
        FuelRequirement requirement = fuelRequirement(missileStack);
        if (requirement == null || requirement.prefueledSolid()) return 0;
        if (requirement.loadedSolid()) return tankIndex == 0
                ? (solidFuel >= requirement.amount() ? 1 : -1) : 0;
        if (tankIndex == 1 && requirement.oxidizer() == null) return 0;
        return hasRequiredFluid(tankIndex, requirement) ? 1 : -1;
    }

    // -----------------------
    // API для GUI / меню
    // -----------------------

    public int getState() {
        return state;
    }

    /**
     * 0  — нет шкалы (твердотопливные ракеты, отсутствует/неверная ракета)
     * 1  — бак полон (топлива хватает для пуска)
     * -1 — топливо есть, но недостаточно
     */
    public int getFuelState() {
        ItemStack missileStack = inventory.getStackInSlot(SLOT_MISSILE);
        if (!isMissileValid(missileStack)) {
            return 0;
        }
        MissileItem missile = (MissileItem) missileStack.getItem();
        return getGaugeState(0);
    }

    public int getOxidizerState() {
        return getGaugeState(1);
    }

    public boolean hasFuel() {
        if (this.energy < 75_000L) {
            return false;
        }
        FuelRequirement requirement = fuelRequirement(inventory.getStackInSlot(SLOT_MISSILE));
        if (requirement == null) return false;
        if (requirement.prefueledSolid()) return true;
        if (requirement.loadedSolid()) return solidFuel >= requirement.amount();
        return hasRequiredFluid(0, requirement)
                && (requirement.oxidizer() == null || hasRequiredFluid(1, requirement));
    }

    private boolean hasRequiredFluid(int index, FuelRequirement requirement) {
        Fluid expected = index == 0 ? requirement.fuel() : requirement.oxidizer();
        FluidTank tank = tanks[index];
        return expected != null && tank.getPressure() == 0 && tank.getFill() >= requirement.amount()
                && VanillaFluidEquivalence.sameSubstance(tank.getStoredFluid(), expected);
    }

    public int getSolidFuelRequired() {
        var requirement = fuelRequirement(inventory.getStackInSlot(SLOT_MISSILE));
        return requirement != null && requirement.loadedSolid() ? requirement.amount() : 0;
    }

    public boolean hasIncompatibleFluid(int index) {
        var requirement = fuelRequirement(inventory.getStackInSlot(SLOT_MISSILE));
        if (requirement == null || !requirement.hasFluidFuel()) return false;
        Fluid expected = index == 0 ? requirement.fuel() : requirement.oxidizer();
        var tank = tanks[index];
        return expected != null && !tank.isEmpty() && (tank.getPressure() != 0
                || !VanillaFluidEquivalence.sameSubstance(tank.getStoredFluid(), expected));
    }

    public boolean isMissileValid() {
        ItemStack stack = inventory.getStackInSlot(SLOT_MISSILE);
        return isMissileValid(stack);
    }

    public boolean isMissileValid(@NotNull net.minecraft.world.item.ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        if (!(stack.getItem() instanceof MissileItem missile)) {
            return false;
        }
        if (stack.getItem() instanceof CustomMissileItem) {
            CustomMissileData data = CustomMissileData.fromStack(stack).orElse(null);
            if (data == null || !data.resolve().valid()) return false;
        }
        return missile.launchable && MISSILES.containsKey(stack.getItem());
    }

    public boolean canLaunch() {
        return isMissileValid() && hasFuel() && isReadyForLaunch();
    }

    /** Дополнительные условия в конкретной площадке (задержка, анимации и т.п.). */
    protected abstract boolean isReadyForLaunch();

    /**
     * Запуск по координатам (X/Z). Возвращает true, если ракета реально запущена.
     */
    public boolean launchToCoordinate(int targetX, int targetZ) {
        if (!canLaunch() || level == null || level.isClientSide) {
            return false;
        }

        Entity missile = instantiateMissile(targetX, targetZ);
        if (missile != null) {
            return finalizeLaunch(missile);
        }
        return false;
    }

    /**
     * Запуск по дизайнатору (слот 1).
     * Если {@link #needsDesignator(Item)} == true (по умолчанию для всех баллистических ракет),
     * требуется заряженный/валидный дизайнатор; иначе пуск отменяется.
     */
    public boolean launchFromDesignator() {
        if (!canLaunch() || level == null || level.isClientSide) {
            return false;
        }

        ItemStack designatorStack = inventory.getStackInSlot(getDesignatorSlot());
        ItemStack missileStack = inventory.getStackInSlot(getMissileSlot());
        boolean needsDesignator = needsDesignator(missileStack.getItem());

        int targetX = worldPosition.getX();
        int targetZ = worldPosition.getZ();

        if (designatorStack.getItem() instanceof IDesignatorItem designator) {
            if (designator.isReady(level, designatorStack, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ())) {
                net.minecraft.world.phys.Vec3 coords = designator.getCoords(level, designatorStack,
                        worldPosition.getX(), worldPosition.getY(), worldPosition.getZ());
                targetX = (int) Math.floor(coords.x);
                targetZ = (int) Math.floor(coords.z);
            } else if (needsDesignator) {
                return false;
            }
        } else if (needsDesignator) {
            return false;
        }

        return launchToCoordinate(targetX, targetZ);
    }

    /**
     * Пуск по сущности-цели (радар, сопровождение).
     */
    public boolean launchToEntity(Entity entity) {
        if (!canLaunch() || level == null || level.isClientSide) {
            return false;
        }
        Entity missile = instantiateMissile((int) Math.floor(entity.getX()), (int) Math.floor(entity.getZ()));
        if (missile != null) {
            if (missile instanceof com.hbm_m.entity.missile.MissileABMEntity interceptor
                    && !interceptor.assignTarget(entity)) return false;
            return finalizeLaunch(missile);
        }
        return false;
    }

    @Override
    public boolean sendCommandPosition(BlockPos pos) {
        return launchToCoordinate(pos.getX(), pos.getZ());
    }

    @Override
    public boolean sendCommandEntity(Entity target) {
        return launchToEntity(target);
    }

    /**
     * Нужен ли дизайнатор для запуска данной ракеты.
     * По умолчанию — да, как в оригинале (баллистические ракеты не летают «в никуда»).
     * Подклассы могут переопределить (например, для FOB‑шаттлов).
     */
    public boolean needsDesignator(Item item) {
        // ABM запускается без дизайнатора (порт TileEntityLaunchPadBase.needsDesignator:
        // return item != ModItems.missile_anti_ballistic).
        return item != com.hbm_m.item.ModItems.MISSILE_ABM.get()
                && item != com.hbm_m.item.ModItems.MISSILE_ANTI_BALLISTIC.get();
    }

    /**
     * Создание сущности ракеты из текущего слота.
     */
    protected Entity instantiateMissile(int targetX, int targetZ) {
        if (level == null) {
            return null;
        }
        ItemStack stack = inventory.getStackInSlot(SLOT_MISSILE);
        if (!isMissileValid(stack)) {
            return null;
        }

        EntityType<? extends MissileBaseEntity> type = MISSILES.get(stack.getItem());
        if (type == null) {
            return null;
        }

        MissileBaseEntity missile = type.create(level);
        if (missile == null) return null;

        int actualTargetX = targetX;
        int actualTargetZ = targetZ;
        if (missile instanceof CustomMissileEntity custom) {
            CustomMissileData data = CustomMissileData.fromStack(stack).orElse(null);
            if (data == null || !custom.configure(data)) return null;
            CustomMissileData.ValidationResult validation = data.resolve();
            double inaccuracy = validation.resolved().inaccuracy();
            double dx = worldPosition.getX() - targetX;
            double dz = worldPosition.getZ() - targetZ;
            double angle = level.random.nextDouble() * Math.PI * 2D;
            double errorX = (dx * Math.cos(angle) - dz * Math.sin(angle)) * inaccuracy;
            double errorZ = (dx * Math.sin(angle) + dz * Math.cos(angle)) * inaccuracy;
            actualTargetX += (int) errorX;
            actualTargetZ += (int) errorZ;
        }
        missile.initLaunch(
                worldPosition.getX() + 0.5D,
                worldPosition.getY() + getLaunchOffset(),
                worldPosition.getZ() + 0.5D,
                actualTargetX, actualTargetZ
        );
        BlockState padState = level.getBlockState(worldPosition);
        if (padState.hasProperty(HorizontalDirectionalBlock.FACING)) {
            missile.setLaunchFacing(padState.getValue(HorizontalDirectionalBlock.FACING));
        }
        return missile;
    }

    /**
     * Финализация пуска: спавн entity, звук, расход ресурсов.
     */
    private @Nullable Player launchOperator;

    protected boolean finalizeLaunch(Entity missile) {
        if (level == null || level.isClientSide) {
            return false;
        }

        if (!(level instanceof ServerLevel server) || !(missile instanceof MissileBaseEntity ballistic)) {
            return false;
        }
        if (!SiloLaunchClearance.hasClearHatch(server, worldPosition, net.minecraft.util.Mth.floor(missile.getY()))) {
            if (launchOperator != null) launchOperator.displayClientMessage(
                    net.minecraft.network.chat.Component.translatable("gui.hbm_m.silo_hatch.blocked"), true);
            return false;
        }

        ItemStack stack = inventory.getStackInSlot(SLOT_MISSILE);
        ItemStack launchSnapshot = stack.copyWithCount(1);
        MissileFlightSavedData flights = MissileFlightSavedData.get(server.getServer());
        Milestones.rememberMissileOperator(ballistic, this, launchOperator);
        if (!flights.beginLaunch(server, ballistic, launchSnapshot)) return false;

        if (!level.addFreshEntity(missile)) {
            flights.abort(server, ballistic.getUUID());
            return false;
        }
        if (launchSnapshot.getItem() instanceof MissileItem item && item.tier == MissileItem.MissileTier.TIER4) {
            Milestones.rememberOperator(this, launchOperator);
            Milestones.award(this, "mass_destruction_missile");
        }
        MissileWarheadEffects.spawnLaunchSmoke(server,
                worldPosition.getX() + 0.5D,
                worldPosition.getY() + getLaunchOffset(),
                worldPosition.getZ() + 0.5D);
        level.playSound(null,
                worldPosition.getX() + 0.5D,
                worldPosition.getY(),
                worldPosition.getZ() + 0.5D,
                com.hbm_m.sound.ModSounds.MISSILE_TAKEOFF.get(),
                SoundSource.PLAYERS,
                // volume = радиус рассылки пакета: 16 × volume = 512 бл. = attenuation_distance
                // в sounds.json. Громкость рассеивания на клиенте считается локально (линейно),
                // поэтому дальние игроки получают тихий «рохот», а близкие — полную силу.
                15.0F, 1.0F);

        this.energy = Math.max(0, this.energy - 75_000L);
        consumeFuel(stack);
        stack.shrink(1);
        // Кулдаун до следующего пуска
        this.delay = 100;
        setChanged();
        return true;
    }

    private void consumeFuel(ItemStack stack) {
        FuelRequirement requirement = fuelRequirement(stack);
        if (requirement == null || requirement.prefueledSolid()) return;
        if (requirement.loadedSolid()) {
            solidFuel = Math.max(0, solidFuel - requirement.amount());
            return;
        }
        tanks[0].drainMb(requirement.amount());
        if (requirement.oxidizer() != null) tanks[1].drainMb(requirement.amount());
    }

    // -----------------------
    // IBomb‑совместимый запуск
    // -----------------------

    /**
     * Пуск, инициируемый внешним триггером (например, IBomb.explode).
     * Возвращает совместимый с системой бомб код результата.
     */
    public com.hbm_m.api.bomb.IBomb.BombReturnCode triggerLaunch() {
        return triggerLaunch(null);
    }

    public com.hbm_m.api.bomb.IBomb.BombReturnCode triggerLaunch(@Nullable Player player) {
        if (!canLaunch() || level == null || level.isClientSide) {
            return com.hbm_m.api.bomb.IBomb.BombReturnCode.ERROR_MISSING_COMPONENT;
        }
        launchOperator = player;
        boolean launched;
        try {
            launched = launchFromDesignator();
        } finally {
            launchOperator = null;
        }
        return launched
                ? com.hbm_m.api.bomb.IBomb.BombReturnCode.LAUNCHED
                : com.hbm_m.api.bomb.IBomb.BombReturnCode.ERROR_MISSING_COMPONENT;
    }

    /**
     * Агрегирует редстоун с контроллера и всех частей мультиблока (как у дверей).
     */
    public void checkRedstonePower() {
        if (level == null || level.isClientSide) {
            return;
        }

        BlockState blockState = getBlockState();
        if (!(blockState.getBlock() instanceof IMultiblockController controller)) {
            return;
        }

        MultiblockStructureHelper helper = controller.getStructureHelper();
        Direction facing = blockState.getValue(HorizontalDirectionalBlock.FACING);

        boolean isPowered = level.hasNeighborSignal(worldPosition);
        if (!isPowered) {
            for (BlockPos partPos : helper.getAllPartPositions(worldPosition, facing)) {
                if (level.hasNeighborSignal(partPos)) {
                    isPowered = true;
                    break;
                }
            }
        }

        setControllerRedstone(isPowered);
    }

    public void setControllerRedstone(boolean powered) {
        this.redstonePower = powered ? 1 : -1;
    }

    /** Смещение точки старта ракеты относительно верха блока. */
    protected double getLaunchOffset() {
        return 1.0D;
    }

    // -----------------------
    // NBT
    // -----------------------

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("launchpad_state", state);
        tag.putInt("launchpad_redstone", redstonePower);
        tag.putInt("launchpad_prev_redstone", prevRedstonePower);
        tag.putInt("launchpad_delay", delay);
        tag.putInt("launchpad_solid_fuel", solidFuel);
        ItemStack missile = inventory.getStackInSlot(SLOT_MISSILE);
        tag.putInt("missile_preview_id", missile.isEmpty() ? -1 : BuiltInRegistries.ITEM.getId(missile.getItem()));
        if (!missile.isEmpty()) {
            CompoundTag missileTag = new CompoundTag();
            missile.copyWithCount(1).save(missileTag);
            tag.put("missile_preview_stack", missileTag);
        }
        tanks[0].writeToNBT(tag, "T0");
        tanks[1].writeToNBT(tag, "T1");
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        state = tag.getInt("launchpad_state");
        redstonePower = tag.getInt("launchpad_redstone");
        prevRedstonePower = tag.getInt("launchpad_prev_redstone");
        delay = tag.getInt("launchpad_delay");
        solidFuel = Math.max(0, Math.min(SOLID_FUEL_CAPACITY, tag.getInt("launchpad_solid_fuel")));
        // FluidTank uses flat prefixed fields, not a compound named T0 or T1.
        // readFromNBT already checks for the corresponding *_amount field.
        tanks[0].readFromNBT(tag, "T0");
        tanks[1].readFromNBT(tag, "T1");
        readMissilePreviewFromTag(tag);
    }

    private void readMissilePreviewFromTag(CompoundTag tag) {
        if (tag.contains("missile_preview_stack", CompoundTag.TAG_COMPOUND)) {
            clientMissilePreview = ItemStack.of(tag.getCompound("missile_preview_stack"));
            return;
        }
        int itemId = tag.getInt("missile_preview_id");
        if (itemId >= 0 && itemId < BuiltInRegistries.ITEM.size()) {
            clientMissilePreview = new ItemStack(BuiltInRegistries.ITEM.byId(itemId));
        } else {
            clientMissilePreview = ItemStack.EMPTY;
        }
    }

    @Override
    public CompoundTag getUpdateTag() {
        CompoundTag tag = new CompoundTag();
        saveAdditional(tag);
        return tag;
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    //? if forge {
    @Override
    public void handleUpdateTag(CompoundTag tag) {
        load(tag);
    }
    //?}

    // -----------------------
    // BaseMachineBlockEntity overrides
    // -----------------------

    @Override
    protected boolean isItemValidForSlot(int slot, net.minecraft.world.item.ItemStack stack) {
        if (stack.isEmpty()) return false;
        return switch (slot) {
            case SLOT_MISSILE -> isMissileValid(stack);
            case SLOT_DESIGNATOR -> stack.getItem() instanceof IDesignatorItem;
            case SLOT_BATTERY -> stack.getItem() instanceof ItemCreativeBattery
                    || ItemEnergyAccess.isEnergySource(stack);
            case SLOT_FUEL_IN -> canLoadSolidFuelItem(stack) || canLoadFluidContainer(stack, 0);
            case SLOT_OXIDIZER_IN -> canLoadFluidContainer(stack, 1);
            case SLOT_FUEL_OUT, SLOT_OXIDIZER_OUT -> false;
            default -> false;
        };
    }

    /** Shared validator for menus and automation wrappers. */
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return isItemValidForSlot(slot, stack);
    }

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory inv, Player player) {
        // Конкретное меню зависит от типа площадки (обычная / большая / ржавая),
        // поэтому реализацию оставляем в подклассах.
        throw new UnsupportedOperationException("LaunchPadBaseBlockEntity is abstract; createMenu must be implemented in subclasses.");
    }

    @Override
    public boolean canConnectEnergy(Direction side) {
        return side != Direction.UP && side != Direction.DOWN;
    }

    public FluidTank[] getTanks() {
        return tanks;
    }

    public int getSolidFuel() {
        return solidFuel;
    }

    //? if forge {
    @Override
    protected void setupFluidCapability() {
        forgeFluidHandler = LazyOptional.of(LaunchPadFluidHandler::new);
    }

    @Override
    public @NotNull <T> LazyOptional<T> getMachineCapability(@NotNull Capability<T> cap, @Nullable Direction side) {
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

    private final class LaunchPadFluidHandler implements IFluidHandler {
        @Override public int getTanks() { return tanks.length; }

        @Override
        public @NotNull FluidStack getFluidInTank(int tank) {
            if (tank < 0 || tank >= tanks.length || tanks[tank].isEmpty()) return FluidStack.EMPTY;
            return new FluidStack(tanks[tank].getStoredFluid(), tanks[tank].getFill());
        }

        @Override public int getTankCapacity(int tank) { return tank >= 0 && tank < tanks.length ? tanks[tank].getMaxFill() : 0; }

        @Override
        public boolean isFluidValid(int tank, @NotNull FluidStack stack) {
            if (!isLiveServerPad() || tank < 0 || tank >= tanks.length || stack.isEmpty() || stack.hasTag()) return false;
            FuelRequirement requirement = fuelRequirement(inventory.getStackInSlot(SLOT_MISSILE));
            return acceptingAmount(tank, requirement, stack.getFluid(), 0) > 0;
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            if (resource.isEmpty() || resource.hasTag()) return 0;
            return action.execute()
                    ? (int) (resource.getAmount() - transferFluid(resource.getFluid(), 0, resource.getAmount()))
                    : (int) Math.min(resource.getAmount(), getDemand(resource.getFluid(), 0));
        }

        // With no missile installed the operator can recover leftovers using
        // an external Forge fluid pipe/tank. An installed missile locks stock.
        @Override public @NotNull FluidStack drain(FluidStack resource, FluidAction action) {
            if (resource.isEmpty() || resource.hasTag()) return FluidStack.EMPTY;
            return recoverFluid(resource.getFluid(), resource.getAmount(), action);
        }
        @Override public @NotNull FluidStack drain(int maxDrain, FluidAction action) {
            return recoverFluid(null, maxDrain, action);
        }
        private FluidStack recoverFluid(@Nullable Fluid wanted, int max, FluidAction action) {
            if (max <= 0 || !isLiveServerPad() || !inventory.getStackInSlot(SLOT_MISSILE).isEmpty()) return FluidStack.EMPTY;
            for (var tank : tanks) {
                Fluid fluid = tank.getStoredFluid();
                if (tank.isEmpty() || tank.getPressure() != 0
                        || wanted != null && !VanillaFluidEquivalence.sameSubstance(wanted, fluid)) continue;
                int amount = Math.min(max, tank.getFill());
                if (action.execute()) {
                    tank.drainMb(amount);
                    setChanged();
                    sendUpdateToClient();
                }
                return new FluidStack(fluid, amount);
            }
            return FluidStack.EMPTY;
        }
    }
    //?}

    private boolean isLiveServerPad() {
        return level instanceof ServerLevel && !isRemoved() && level.hasChunkAt(worldPosition)
                && level.getBlockEntity(worldPosition) == this;
    }

    private int acceptingAmount(int index, @Nullable FuelRequirement requirement, Fluid offered, int pressure) {
        if (requirement == null || pressure != 0) return 0;
        Fluid expected = index == 0 ? requirement.fuel() : requirement.oxidizer();
        var tank = tanks[index];
        if (expected == null || offered == null || !VanillaFluidEquivalence.sameSubstance(expected, offered)
                || tank.getPressure() != pressure
                || !tank.isEmpty() && !VanillaFluidEquivalence.sameSubstance(tank.getStoredFluid(), expected)) return 0;
        return Math.max(0, Math.min(tank.getSpaceMb(), requirement.amount() - tank.getFill()));
    }

    @Override public long getDemand(Fluid fluid, int pressure) {
        if (!isLiveServerPad()) return 0;
        var requirement = fuelRequirement(inventory.getStackInSlot(SLOT_MISSILE));
        return (long) acceptingAmount(0, requirement, fluid, pressure) + acceptingAmount(1, requirement, fluid, pressure);
    }

    @Override public long transferFluid(Fluid fluid, int pressure, long amount) {
        if (!isLiveServerPad() || amount <= 0) return amount;
        var requirement = fuelRequirement(inventory.getStackInSlot(SLOT_MISSILE));
        long remaining = amount;
        for (int index = 0; index < tanks.length && remaining > 0; index++) {
            int accepted = (int) Math.min(remaining, acceptingAmount(index, requirement, fluid, pressure));
            if (accepted > 0) {
                Fluid expected = index == 0 ? requirement.fuel() : requirement.oxidizer();
                if (tanks[index].isEmpty()) tanks[index].setTankType(expected);
                remaining -= tanks[index].fillNativeMb(expected, pressure, accepted);
            }
        }
        if (remaining < amount) {
            setChanged();
            sendUpdateToClient();
        }
        return remaining;
    }

    protected void subscribeToCornerNetworks(Level level) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        EnergyNetworkManager energyMgr = EnergyNetworkManager.get(serverLevel);

        for (NodeDirPos con : getConPos()) {
            BlockPos pipePos = con.getPos();
            Direction dir = con.getDir();
            if (dir == null || !level.isLoaded(pipePos)) {
                continue;
            }

            BlockEntity pipeBe = level.getBlockEntity(pipePos);
            if (pipeBe == null) {
                continue;
            }

            if (isEnergyBlock(pipeBe) && !energyMgr.hasNode(pipePos)) {
                energyMgr.addNode(pipePos);
            }

            if (pipeBe instanceof IFluidConnectorMK2) {
                Fluid fuelType = tanks[0].getTankType();
                if (isSubscribableFluid(fuelType)) {
                    trySubscribe(fuelType, level, pipePos, dir);
                }
                Fluid oxidizerType = tanks[1].getTankType();
                if (isSubscribableFluid(oxidizerType)) {
                    trySubscribe(oxidizerType, level, pipePos, dir);
                }
            }
        }
    }

    private static boolean isSubscribableFluid(Fluid fluid) {
        return fluid != null && fluid != Fluids.EMPTY && fluid != ModFluids.NONE.getSource();
    }

    private static boolean isEnergyBlock(BlockEntity be) {
        return be instanceof IEnergyConnector
                || be instanceof IEnergyProvider
                || be instanceof IEnergyReceiver;
    }

    // --- IFluidStandardReceiverMK2 ---

    @Override
    public FluidTank[] getReceivingTanks() {
        return tanks;
    }

    @Override
    public FluidTank[] getAllTanks() {
        return tanks;
    }

    @Override
    public boolean isLoaded() {
        return level != null && !isRemoved() && level.isLoaded(worldPosition);
    }

    @Override
    public boolean canConnect(Fluid fluid, Direction fromDir) {
        return fromDir != Direction.UP && fromDir != Direction.DOWN;
    }
}
