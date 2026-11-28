package com.hbm_m.blockentity.machines;

import com.hbm_m.api.energy.ItemEnergyAccess;
import com.hbm_m.api.fluids.IFluidStandardTransceiverMK2;
import com.hbm_m.api.fluids.IFluidStandardReceiverMK2;
import com.hbm_m.api.fluids.VanillaFluidEquivalence;
import com.hbm_m.block.machines.MachineChemicalFactoryBlock;
import com.hbm_m.blockentity.BaseMachineBlockEntity;
import com.hbm_m.blockentity.ModBlockEntities;
import com.hbm_m.capability.ModCapabilities;
import com.hbm_m.interfaces.IEnergyConnector;
import com.hbm_m.interfaces.IEnergyProvider;
import com.hbm_m.interfaces.IEnergyReceiver;
import com.hbm_m.inventory.UpgradeManager;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.inventory.fluid.tank.FluidTank;
import com.hbm_m.inventory.menu.MachineChemicalFactoryMenu;
import com.hbm_m.item.fekal_electric.ItemCreativeBattery;
import com.hbm_m.item.industrial.ItemBlueprintFolder;
import com.hbm_m.item.industrial.ItemMachineUpgrade;
import com.hbm_m.item.industrial.ItemMachineUpgrade.UpgradeType;
import com.hbm_m.module.machine.MachineModuleChemplant;
import com.hbm_m.recipe.ChemicalPlantRecipe;
import com.hbm_m.recipe.index.ModRecipeIndex;
import com.hbm_m.sound.ClientSoundBootstrap;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.IdentityHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.IItemHandler;
import org.jetbrains.annotations.Nullable;

/** Four independent legacy chemical lanes sharing power, upgrades and a cooling loop. */
public class MachineChemicalFactoryBlockEntity extends BaseMachineBlockEntity implements com.hbm_m.interfaces.IUpgradeInfoProvider {
    public static final int CHANNELS = 4, SLOT_COUNT = 32, DATA_COUNT = 28;
    public static final int PROCESS_TANK_CAPACITY = 24_000, COOLING_CAPACITY = 4_000, COOLANT_PER_ACTIVE_TICK = 100;
    private static final int SHARED = -1, COOLANT = -2;
    private static final long BASE_CAPACITY = 1_000_000;
    private static final Map<UpgradeType, Integer> UPGRADES = Map.of(UpgradeType.SPEED, 3, UpgradeType.POWER, 3, UpgradeType.OVERDRIVE, 3);
    private final FluidTank[] inputTanks = new FluidTank[12], outputTanks = new FluidTank[12];
    private final Map<FluidTank, Integer> inputIndices = new IdentityHashMap<>();
    private final FluidTank coolingWater, spentSteam;
    private final MachineModuleChemplant[] modules = new MachineModuleChemplant[CHANNELS];
    private final UpgradeManager upgrades = new UpgradeManager();
    private final FluidEndpoint[] endpoints = new FluidEndpoint[6];
    private final LazyOptional<IFluidHandler>[] fluidCaps = new LazyOptional[6];
    private final LazyOptional<IItemHandler>[] itemCaps = new LazyOptional[5];
    private LazyOptional<IEnergyProvider> nativeProvider = LazyOptional.of(() -> this);
    private LazyOptional<IEnergyReceiver> nativeReceiver = LazyOptional.of(() -> this);
    private LazyOptional<IEnergyConnector> nativeConnector = LazyOptional.of(() -> this);
    private boolean dirtyState, loading, capabilitiesLive = true, frame;
    private int packetTicks;
    private float anim, prevAnim;

    public static int blueprintSlot(int lane) { return 4 + lane * 7; }
    public static int inputStart(int lane) { return 5 + lane * 7; }
    public static int outputStart(int lane) { return 8 + lane * 7; }
    private static boolean laneValid(int lane) { return lane >= 0 && lane < CHANNELS; }
    private final ContainerData menuData = new ContainerData() {
        @Override public int get(int index) {
            if (index < 0 || index >= DATA_COUNT) return 0;
            if (index < 8) return (getModule(index / 2).getProgressInt() >>> (16 * (index % 2))) & 0xFFFF;
            if (index < 16) return (getModule((index - 8) / 2).getMaxProgress() >>> (16 * (index % 2))) & 0xFFFF;
            if (index < 20) return getModule(index - 16).getDidProcess() ? 1 : 0;
            long value = index < 24 ? getEnergyStored() : getMaxEnergyStored();
            return (int) (value >>> ((index % 4) * 16)) & 0xFFFF;
        }
        @Override public void set(int index, int value) {}
        @Override public int getCount() { return DATA_COUNT; }
    };

    public MachineChemicalFactoryBlockEntity(BlockPos pos, BlockState state) {
        // Long internal buffer, ordinary int-bounded FE transactions on every side.
        super(ModBlockEntities.CHEMICAL_FACTORY_BE.get(), pos, state, SLOT_COUNT, BASE_CAPACITY, Integer.MAX_VALUE);
        for (int i = 0; i < 12; i++) {
            inputTanks[i] = tank(PROCESS_TANK_CAPACITY); outputTanks[i] = tank(PROCESS_TANK_CAPACITY);
            inputIndices.put(inputTanks[i], i);
        }
        coolingWater = tank(COOLING_CAPACITY); coolingWater.conform(Fluids.WATER);
        spentSteam = tank(COOLING_CAPACITY); spentSteam.conform(ModFluids.SPENTSTEAM.getSource());
        for (int lane = 0; lane < CHANNELS; lane++) modules[lane] = new FactoryLane(lane);
        for (int i = 0; i < endpoints.length; i++) endpoints[i] = new FluidEndpoint(i - 2);
        rebuildPortCapabilities();
    }
    private FluidTank tank(int size) {
        return new FluidTank(size) {
            @Override public void onContentsChanged() { if (!loading) { dirtyState = true; setChanged(); } }
        };
    }
    private final class FactoryLane extends MachineModuleChemplant {
        private final int lane;
        FactoryLane(int lane) {
            super(MachineChemicalFactoryBlockEntity.this, MachineChemicalFactoryBlockEntity.this.inventory,
                    new int[]{inputStart(lane), inputStart(lane) + 1, inputStart(lane) + 2},
                    new int[]{outputStart(lane), outputStart(lane) + 1, outputStart(lane) + 2},
                    Arrays.copyOfRange(MachineChemicalFactoryBlockEntity.this.inputTanks, lane * 3, lane * 3 + 3),
                    Arrays.copyOfRange(MachineChemicalFactoryBlockEntity.this.outputTanks, lane * 3, lane * 3 + 3), null);
            this.lane = lane;
        }
        @Override protected @Nullable ChemicalPlantRecipe findRecipeForInputs() { return getSelectedRecipeId() == null ? null : super.findRecipeForInputs(); }
        @Override protected @Nullable ChemicalPlantRecipe pickRecipeForTick() { return selectedRecipe(lane); }
        @Override public void setupTanks(@Nullable ChemicalPlantRecipe recipe) {
            // Reject destructive retyping after a datapack replacement as well as GUI changes.
            if (recipe != null && canRetypeLane(lane, recipe)) super.setupTanks(recipe);
        }
        @Override protected boolean canProcess(@Nullable ChemicalPlantRecipe recipe) { return recipe != null && canRetypeLane(lane, recipe) && super.canProcess(recipe); }
        @Override protected boolean keepProgressWhenBlocked(@Nullable ChemicalPlantRecipe recipe) {
            // Cooling/output congestion pauses already-paid work without NBT or
            // fingerprint allocation every tick. The base still validates reloads.
            return recipe != null && matchesCurrentRecipe(recipe);
        }
    }

    public static void tick(Level world, BlockPos pos, BlockState state, MachineChemicalFactoryBlockEntity be) {
        be.prevAnim = be.anim;
        for (var module : be.modules) module.setLevel(world);
        if (world.isClientSide) {
            if (be.isActive()) be.anim++;
            if (++be.packetTicks % 20 == 0 && world.hasChunkAt(pos.above(3))) be.frame = !world.getBlockState(pos.above(3)).isAir();
            ClientSoundBootstrap.updateSound(be, be.isActive(), () -> be.newLoopSound());
            return;
        }
        be.ensureNetworkInitialized();
        be.upgrades.checkSlots(be.inventory, 1, 3, UPGRADES);
        int speed = be.upgrades.getLevel(UpgradeType.SPEED), power = be.upgrades.getLevel(UpgradeType.POWER), overdrive = be.upgrades.getLevel(UpgradeType.OVERDRIVE);
        double speedMultiplier = 2 * (1 + speed / 3.0 + overdrive);
        double powerMultiplier = 2 * (1 - 0.25 * power + speed + (10.0 / 3.0) * overdrive);
        long desired = 0;
        for (int lane = 0; lane < CHANNELS; lane++) { var recipe = be.selectedRecipe(lane); if (recipe != null) desired += recipe.getPowerConsumption() * 100L; }
        desired = Math.max(BASE_CAPACITY, Math.max(desired, be.getEnergyStored()));
        if (be.getMaxEnergyStored() != desired) be.setEnergyCapacity(desired);
        ItemStack battery = be.inventory.getStackInSlot(0);
        if (!battery.isEmpty() && battery.getItem() instanceof ItemCreativeBattery) { if (be.energy != be.capacity) be.setEnergyStored(be.capacity); }
        else be.chargeFromBatterySlot(0);

        boolean changed = be.dirtyState;
        for (int lane = 0; lane < CHANNELS; lane++) {
            var module = be.modules[lane]; var recipe = be.selectedRecipe(lane);
            if (recipe != null && be.canRetypeLane(lane, recipe)) module.setupTanks(recipe);
            boolean wasActive = module.getDidProcess(); int previousProgress = module.getProgressInt();
            changed |= module.updateAndGetDirty(speedMultiplier, powerMultiplier, be.canCool(), be.getBlueprintFolder(lane));
            if (module.getDidProcess()) { be.coolingWater.drainMb(COOLANT_PER_ACTIVE_TICK); be.spentSteam.fillMb(ModFluids.SPENTSTEAM.getSource(), COOLANT_PER_ACTIVE_TICK); }
            changed |= wasActive != module.getDidProcess() || previousProgress != module.getProgressInt();
        }
        changed |= be.shareFluids(); changed |= be.dirtyState;
        if (changed) be.setChanged();
        // At most two processing/tank state packets/sec, plus explicit control/menu changes.
        if (++be.packetTicks >= 10) { be.packetTicks = 0; if (changed || be.dirtyState) be.sendUpdateToClient(); be.dirtyState = false; }
        else be.dirtyState |= changed;
    }
    private boolean shareFluids() {
        boolean moved = false;
        for (int index = 0; index < inputTanks.length; index++) {
            if (!acceptingInputIndex(index)) continue;
            FluidTank in = inputTanks[index];
            for (FluidTank out : outputTanks) {
                if (out.isEmpty() || in.getPressure() != out.getPressure() || !VanillaFluidEquivalence.sameSubstance(in.getTankType(), out.getTankType())) continue;
                int amount = Math.min(50, Math.min(in.getCapacityMb() - in.getFluidAmountMb(), out.getFluidAmountMb()));
                if (amount > 0) { int accepted = in.fillMb(out.getStoredFluid(), amount); out.drainMb(accepted); moved |= accepted > 0; }
            }
        }
        return moved;
    }
    public boolean canCool() {
        return coolingWater.getFluidAmountMb() >= COOLANT_PER_ACTIVE_TICK && VanillaFluidEquivalence.sameSubstance(coolingWater.getStoredFluid(), Fluids.WATER)
                && spentSteam.getFluidAmountMb() <= COOLING_CAPACITY - COOLANT_PER_ACTIVE_TICK
                && (spentSteam.isEmpty() || VanillaFluidEquivalence.sameSubstance(spentSteam.getStoredFluid(), ModFluids.SPENTSTEAM.getSource()));
    }
    private @Nullable ChemicalPlantRecipe selectedRecipe(int lane) {
        if (level == null || !laneValid(lane) || getSelectedRecipeId(lane) == null) return null;
        // Direct keyed lookup is both constant-time and authoritative even if a
        // third-party recipe replacement omitted the ordinary index invalidation.
        var recipe = level.getRecipeManager().byKey(getSelectedRecipeId(lane)).orElse(null);
        return recipe instanceof ChemicalPlantRecipe chemical ? chemical : null;
    }
    public MachineModuleChemplant getModule(int lane) { if (!laneValid(lane)) throw new IllegalArgumentException("Invalid chemical factory lane: " + lane); return modules[lane]; }
    public @Nullable ResourceLocation getSelectedRecipeId(int lane) { return laneValid(lane) ? modules[lane].getSelectedRecipeId() : null; }
    public ItemStack getBlueprintFolder(int lane) { return laneValid(lane) ? inventory.getStackInSlot(blueprintSlot(lane)) : ItemStack.EMPTY; }
    public List<ChemicalPlantRecipe> getAvailableRecipes(int lane) {
        if (level == null || !laneValid(lane)) return List.of();
        String pool = ItemBlueprintFolder.getBlueprintPool(getBlueprintFolder(lane));
        return ModRecipeIndex.of(level.getRecipeManager()).getAll(ChemicalPlantRecipe.Type.INSTANCE).stream().filter(recipe -> !recipe.requiresBlueprint() || recipe.getBlueprintPool().equals(pool)).toList();
    }
    public boolean setSelectedRecipe(int lane, @Nullable ResourceLocation id) {
        if (!laneValid(lane) || level == null || level.isClientSide) return false;
        ChemicalPlantRecipe recipe = id == null ? null : getAvailableRecipes(lane).stream().filter(candidate -> candidate.getId().equals(id)).findFirst().orElse(null);
        if (id != null && (recipe == null || !canRetypeLane(lane, recipe))) return false;
        if (java.util.Objects.equals(id, getSelectedRecipeId(lane))) return true;
        modules[lane].setLevel(level); modules[lane].setSelectedRecipe(id);
        if (recipe != null) modules[lane].setupTanks(recipe);
        dirtyState = true; setChanged(); sendUpdateToClient(); return true;
    }
    private boolean canRetypeLane(int lane, ChemicalPlantRecipe recipe) {
        return modules[lane].canSetupTanks(recipe);
    }
    private boolean acceptingInputIndex(int index) { var recipe = selectedRecipe(index / 3); return recipe != null && index % 3 < recipe.getFluidInputs().size(); }
    public FluidTank[] getInputTanks() { return inputTanks; }
    public FluidTank[] getOutputTanks() { return outputTanks; }
    public FluidTank getCoolingWater() { return coolingWater; }
    public FluidTank getSpentSteam() { return spentSteam; }
    public ContainerData getMenuData() { return menuData; }
    @Override public java.util.Map<UpgradeType, Integer> getValidUpgrades() { return UPGRADES; }
    public float getAnim(float partial) { return prevAnim + (anim - prevAnim) * partial; }
    public boolean isActive() { return Arrays.stream(modules).anyMatch(MachineModuleChemplant::getDidProcess); }
    public boolean isFrameVisible() { return frame; }
    private Object newLoopSound() {
        try { return Class.forName("com.hbm_m.sound.ChemicalPlantSoundInstance").getConstructor(BlockPos.class).newInstance(worldPosition); }
        catch (ReflectiveOperationException error) { throw new IllegalStateException(error); }
    }
    @Override protected Component getDefaultName() { return Component.translatable("container.hbm_m.chemical_factory"); }
    @Override public Component getDisplayName() { return getDefaultName(); }
    @Override public AbstractContainerMenu createMenu(int id, Inventory inv, Player player) { sendUpdateToClient(); return new MachineChemicalFactoryMenu(id, inv, this, menuData); }
    @Override protected boolean isItemValidForSlot(int slot, ItemStack stack) {
        if (slot == 0) return stack.getItem() instanceof ItemCreativeBattery || ItemEnergyAccess.getHbmProvider(stack).isPresent() || stack.getCapability(ForgeCapabilities.ENERGY).map(storage -> storage.canExtract()).orElse(false);
        if (slot >= 1 && slot <= 3) return stack.getItem() instanceof ItemMachineUpgrade upgrade && UPGRADES.containsKey(upgrade.getUpgradeType());
        for (int lane = 0; lane < CHANNELS; lane++) {
            if (slot == blueprintSlot(lane)) return stack.getItem() instanceof ItemBlueprintFolder;
            if (slot >= inputStart(lane) && slot < inputStart(lane) + 3) {
                ChemicalPlantRecipe recipe = selectedRecipe(lane);
                int index = slot - inputStart(lane);
                return recipe != null && index < recipe.getItemInputs().size() && recipe.getItemInputs().get(index).ingredient().test(stack);
            }
        }
        return false;
    }

    /** Original lane/coolant routing, expressed relative to NORTH then rotated with the controller. */
    public int portKind(BlockPos part) {
        Direction facing = getBlockState().getValue(MachineChemicalFactoryBlock.FACING), right = facing.getClockWise();
        BlockPos delta = part.subtract(worldPosition);
        int x = delta.getX() * right.getStepX() + delta.getZ() * right.getStepZ();
        int z = -delta.getX() * facing.getStepX() - delta.getZ() * facing.getStepZ();
        if (delta.getY() == 0 && Math.abs(x) == 1 && Math.abs(z) == 2) return COOLANT;
        if (delta.getY() == 0 && Math.abs(x) == 2 && Math.abs(z) == 1) return (x > 0 ? 0 : 2) + (z > 0 ? 1 : 0);
        return SHARED;
    }
    public IFluidStandardTransceiverMK2 getFluidEndpointForPart(BlockPos part) { return endpoints[portKind(part) + 2]; }
    public LazyOptional<IFluidHandler> getFluidCapabilityForPart(BlockPos part) { return fluidCaps[portKind(part) + 2]; }
    public LazyOptional<IItemHandler> getItemCapabilityForPart(BlockPos part) { return itemCaps[Math.max(-1, portKind(part)) + 1]; }
    private final class FluidEndpoint implements IFluidStandardTransceiverMK2 {
        @Override public Object fluidStorageIdentity() { return MachineChemicalFactoryBlockEntity.this; }
        private final int kind;
        private final FluidTank[] all;
        private FluidTank[] receiving = new FluidTank[0];
        private FluidTank[] sending = new FluidTank[0];
        private long generation = Long.MIN_VALUE;
        private final ResourceLocation[] selected = new ResourceLocation[CHANNELS];
        private final ChemicalPlantRecipe[] definitions = new ChemicalPlantRecipe[CHANNELS];
        FluidEndpoint(int kind) {
            this.kind = kind;
            if (kind == COOLANT) {
                all = new FluidTank[]{coolingWater, spentSteam};
                receiving = new FluidTank[]{coolingWater}; sending = new FluidTank[]{spentSteam};
            }
            else { var tanks = new ArrayList<FluidTank>(); for (int i = 0; i < 12; i++) if (kind == SHARED || i / 3 == kind) tanks.add(inputTanks[i]); tanks.addAll(Arrays.asList(outputTanks)); all = tanks.toArray(FluidTank[]::new); }
        }
        private void refreshRouting() {
            if (kind == COOLANT) return;
            boolean refresh = generation != ModRecipeIndex.generation();
            for (int lane = 0; lane < CHANNELS; lane++) refresh |= !java.util.Objects.equals(selected[lane], getSelectedRecipeId(lane))
                    || definitions[lane] != selectedRecipe(lane);
            if (refresh) {
                var tanks = new ArrayList<FluidTank>(); var recoverable = new ArrayList<>(Arrays.asList(outputTanks));
                for (int i = 0; i < 12; i++) if (kind == SHARED || i / 3 == kind) {
                    if (acceptingInputIndex(i)) tanks.add(inputTanks[i]);
                    // Intentional cancellation/recovery, not extraction from another active lane.
                    if (getSelectedRecipeId(i / 3) == null) recoverable.add(inputTanks[i]);
                }
                receiving = tanks.toArray(FluidTank[]::new); sending = recoverable.toArray(FluidTank[]::new);
                generation = ModRecipeIndex.generation();
                for (int lane = 0; lane < CHANNELS; lane++) { selected[lane] = getSelectedRecipeId(lane); definitions[lane] = selectedRecipe(lane); }
            }
        }
        @Override public FluidTank[] getReceivingTanks() { refreshRouting(); return receiving; }
        @Override public FluidTank[] getSendingTanks() { refreshRouting(); return sending; }
        @Override public FluidTank[] getAllTanks() { return all; }
        @Override public boolean isLoaded() { return capabilitiesLive && level != null && !isRemoved() && level.hasChunkAt(worldPosition); }
        private boolean accepts(FluidTank tank, Fluid fluid, int pressure) {
            if (fluid == null || fluid == Fluids.EMPTY || fluid == ModFluids.NONE.getSource()) return false;
            if (kind == COOLANT) return tank == coolingWater && VanillaFluidEquivalence.sameSubstance(fluid, Fluids.WATER)
                    && IFluidStandardReceiverMK2.receiverTankMatches(tank, fluid, pressure);
            Integer index = inputIndices.get(tank);
            if (index == null || kind != SHARED && kind != index / 3) return false;
            ChemicalPlantRecipe recipe = selectedRecipe(index / 3);
            if (recipe == null || index % 3 >= recipe.getFluidInputs().size()) return false;
            var required = recipe.getFluidInputs().get(index % 3);
            Fluid expected = BuiltInRegistries.FLUID.get(required.fluidId());
            // Retained A must neither be voided nor refilled after a reload asks
            // for B. Once A is recovered and the same tank is conformed to B,
            // this live predicate accepts B without another selection/cache change.
            return required.acceptsPressure(pressure) && VanillaFluidEquivalence.sameSubstance(expected, fluid)
                    && IFluidStandardReceiverMK2.receiverTankMatches(tank, fluid, pressure);
        }
        @Override public long getDemand(Fluid fluid, int pressure) {
            if (!isLoaded()) return 0;
            long space = 0;
            for (FluidTank tank : getReceivingTanks()) if (accepts(tank, fluid, pressure))
                space += Math.max(0, tank.getCapacityMb() - tank.getFluidAmountMb());
            return space;
        }
        @Override public long transferFluid(Fluid fluid, int pressure, long amount) {
            if (!isLoaded() || amount <= 0) return amount;
            FluidTank[] tanks = getReceivingTanks();
            int matching = 0;
            for (FluidTank tank : tanks) if (accepts(tank, fluid, pressure)) matching++;
            if (matching == 0) return amount;
            long remaining = amount;
            if (matching > 1) {
                long share = amount / matching;
                for (FluidTank tank : tanks) if (accepts(tank, fluid, pressure))
                    remaining -= IFluidStandardReceiverMK2.receiverFillReceivingTankMb(tank, fluid, Math.min(share, remaining));
            }
            for (FluidTank tank : tanks) {
                if (remaining <= 0) break;
                if (accepts(tank, fluid, pressure)) remaining -= IFluidStandardReceiverMK2.receiverFillReceivingTankMb(tank, fluid, remaining);
            }
            return remaining;
        }
        @Override public long getFluidAvailable(Fluid fluid, int pressure) { return isLoaded() ? IFluidStandardTransceiverMK2.super.getFluidAvailable(fluid, pressure) : 0; }
        @Override public void useUpFluid(Fluid fluid, int pressure, long amount) { if (isLoaded()) IFluidStandardTransceiverMK2.super.useUpFluid(fluid, pressure, amount); }
    }
    private final class PortFluidHandler implements IFluidHandler {
        private final FluidEndpoint endpoint;
        PortFluidHandler(FluidEndpoint endpoint) { this.endpoint = endpoint; }
        @Override public int getTanks() { return endpoint.getAllTanks().length; }
        @Override public FluidStack getFluidInTank(int index) { var tank = endpoint.getAllTanks()[index]; return tank.isEmpty() ? FluidStack.EMPTY : new FluidStack(tank.getStoredFluid(), tank.getFluidAmountMb()); }
        @Override public int getTankCapacity(int index) { return endpoint.getAllTanks()[index].getCapacityMb(); }
        @Override public boolean isFluidValid(int index, FluidStack stack) { return !stack.isEmpty() && endpoint.accepts(endpoint.getAllTanks()[index], stack.getFluid(), 0); }
        @Override public int fill(FluidStack resource, FluidAction action) {
            if (!endpoint.isLoaded() || resource.isEmpty()) return 0;
            int remaining = resource.getAmount();
            for (FluidTank tank : endpoint.getReceivingTanks()) {
                if (!endpoint.accepts(tank, resource.getFluid(), 0)) continue;
                int accepted = Math.min(remaining, Math.max(0, tank.getCapacityMb() - tank.getFluidAmountMb()));
                if (accepted > 0 && action.execute()) accepted = tank.fillMb(resource.getFluid(), accepted);
                remaining -= accepted; if (remaining == 0) break;
            }
            return resource.getAmount() - remaining;
        }
        private List<FluidTank> drainable() {
            return Arrays.asList(endpoint.getSendingTanks());
        }
        @Override public FluidStack drain(FluidStack resource, FluidAction action) { return resource.isEmpty() ? FluidStack.EMPTY : drainMatching(resource.getFluid(), resource.getAmount(), action); }
        @Override public FluidStack drain(int amount, FluidAction action) { return drainMatching(null, amount, action); }
        private FluidStack drainMatching(@Nullable Fluid fluid, int amount, FluidAction action) {
            if (!endpoint.isLoaded() || amount <= 0) return FluidStack.EMPTY;
            Fluid chosen = fluid; int drained = 0;
            for (FluidTank tank : drainable()) {
                if (tank.isEmpty() || chosen != null && !VanillaFluidEquivalence.sameSubstance(tank.getStoredFluid(), chosen)) continue;
                if (chosen == null) chosen = tank.getStoredFluid();
                int part = Math.min(amount - drained, tank.getFluidAmountMb()); drained += action.execute() ? tank.drainMb(part) : part;
                if (drained >= amount) break;
            }
            return chosen == null || drained <= 0 ? FluidStack.EMPTY : new FluidStack(VanillaFluidEquivalence.forVanillaContainerFill(chosen), drained);
        }
    }
    private final class PortItemHandler implements IItemHandler {
        private final int[] slots;
        PortItemHandler(int lane) {
            var indices = new ArrayList<Integer>();
            for (int row = 0; row < CHANNELS; row++) if (lane == SHARED || lane == row) for (int i = 0; i < 3; i++) indices.add(inputStart(row) + i);
            for (int row = 0; row < CHANNELS; row++) for (int i = 0; i < 3; i++) indices.add(outputStart(row) + i);
            slots = indices.stream().mapToInt(Integer::intValue).toArray();
        }
        @Override public int getSlots() { return slots.length; }
        @Override public ItemStack getStackInSlot(int index) { return inventory.getStackInSlot(slots[index]); }
        @Override public ItemStack insertItem(int index, ItemStack stack, boolean simulate) { return capabilitiesLive && !isRemoved() ? inventory.insertItem(slots[index], stack, simulate) : stack; }
        @Override public ItemStack extractItem(int index, int amount, boolean simulate) {
            if (!capabilitiesLive || isRemoved()) return ItemStack.EMPTY;
            int slot = slots[index], lane = (slot - 4) / 7;
            boolean output = slot >= outputStart(lane) && slot < outputStart(lane) + 3;
            return output || !isItemValidForSlot(slot, inventory.getStackInSlot(slot)) ? inventory.extractItem(slot, amount, simulate) : ItemStack.EMPTY;
        }
        @Override public int getSlotLimit(int index) { return inventory.getSlotLimit(slots[index]); }
        @Override public boolean isItemValid(int index, ItemStack stack) { return inventory.isItemValid(slots[index], stack); }
    }
    private void rebuildPortCapabilities() {
        capabilitiesLive = true;
        for (int i = 0; i < endpoints.length; i++) { final int selected = i; fluidCaps[i] = LazyOptional.of(() -> new PortFluidHandler(endpoints[selected])); }
        for (int i = 0; i < itemCaps.length; i++) { final int lane = i - 1; itemCaps[i] = LazyOptional.of(() -> new PortItemHandler(lane)); }
    }
    @Override public <T> LazyOptional<T> getMachineCapability(Capability<T> cap, @Nullable Direction side) {
        if (cap == ForgeCapabilities.FLUID_HANDLER) return fluidCaps[SHARED + 2].cast();
        if (cap == ForgeCapabilities.ITEM_HANDLER) return itemCaps[SHARED + 1].cast();
        if (cap == ModCapabilities.HBM_ENERGY_PROVIDER) return nativeProvider.cast();
        if (cap == ModCapabilities.HBM_ENERGY_RECEIVER) return nativeReceiver.cast();
        if (cap == ModCapabilities.HBM_ENERGY_CONNECTOR) return nativeConnector.cast();
        return super.getMachineCapability(cap, side);
    }
    @Override public void invalidateCaps() {
        capabilitiesLive = false; super.invalidateCaps();
        for (var cap : fluidCaps) if (cap != null) cap.invalidate();
        for (var cap : itemCaps) if (cap != null) cap.invalidate();
        nativeProvider.invalidate(); nativeReceiver.invalidate(); nativeConnector.invalidate();
    }
    @Override public void reviveCaps() {
        super.reviveCaps(); super.onLoad(); rebuildPortCapabilities();
        nativeProvider = LazyOptional.of(() -> this); nativeReceiver = LazyOptional.of(() -> this); nativeConnector = LazyOptional.of(() -> this);
    }
    @Override public void setRemoved() { if (level != null && level.isClientSide) ClientSoundBootstrap.updateSound(this, false, null); super.setRemoved(); }
    @Override public AABB getRenderBoundingBox() { return new AABB(worldPosition.offset(-2, 0, -2), worldPosition.offset(3, 4, 3)); }
    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag); tag.putInt("chemical_factory_version", 1);
        for (int i = 0; i < 12; i++) { tag.put("inputTank" + i, inputTanks[i].writeNBT(new CompoundTag())); tag.put("outputTank" + i, outputTanks[i].writeNBT(new CompoundTag())); }
        tag.put("coolingWater", coolingWater.writeNBT(new CompoundTag())); tag.put("spentSteam", spentSteam.writeNBT(new CompoundTag()));
        for (int lane = 0; lane < CHANNELS; lane++) { var state = new CompoundTag(); modules[lane].writeNBT(state); state.putBoolean("didProcess", modules[lane].didProcess); tag.put("lane" + lane, state); }
    }
    @Override public void load(CompoundTag tag) {
        loading = true;
        try {
            // Base expands the placeholder's 10-slot saved inventory without deleting old entries.
            super.load(tag); capacity = Math.max(BASE_CAPACITY, capacity); energy = Math.max(0, Math.min(energy, capacity));
            for (int i = 0; i < 12; i++) { if (tag.contains("inputTank" + i)) inputTanks[i].readNBT(tag.getCompound("inputTank" + i)); if (tag.contains("outputTank" + i)) outputTanks[i].readNBT(tag.getCompound("outputTank" + i)); }
            if (tag.contains("coolingWater")) coolingWater.readNBT(tag.getCompound("coolingWater"));
            if (tag.contains("spentSteam")) spentSteam.readNBT(tag.getCompound("spentSteam"));
            for (int lane = 0; lane < CHANNELS; lane++) {
                var state = tag.getCompound("lane" + lane).copy();
                double savedProgress = state.getDouble("Progress_0");
                if (!Double.isFinite(savedProgress) || savedProgress < 0) {
                    state.putDouble("Progress_0", 0);
                    state.remove("ActiveRecipe_0"); state.remove("ActiveRecipeFingerprint_0");
                }
                if (state.getInt("MaxProgress_0") <= 0) state.putInt("MaxProgress_0", 100);
                modules[lane].readNBT(state); modules[lane].didProcess = state.getBoolean("didProcess");
            }
        } finally { loading = false; dirtyState = false; }
    }
}
