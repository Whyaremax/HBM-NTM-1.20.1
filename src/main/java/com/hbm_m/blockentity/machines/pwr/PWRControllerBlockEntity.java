package com.hbm_m.blockentity.machines.pwr;

import com.hbm_m.blockentity.ExternalMachineBlockEntity;

import com.hbm_m.advancement.ReactorPowerCredit;
import com.hbm_m.advancement.Milestones;
import com.hbm_m.api.fluids.VanillaFluidEquivalence;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.pwr.PWRControllerBlock;
import com.hbm_m.block.machines.pwr.PWRPartBlock;
import com.hbm_m.block.machines.pwr.PWRPartBlock.Kind;
import com.hbm_m.blockentity.ModBlockEntities;
import com.hbm_m.blockentity.machines.rbmk.RBMKInventory;
import com.hbm_m.inventory.fluid.FluidType;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.inventory.fluid.tank.FluidTank;
import com.hbm_m.inventory.fluid.trait.FT_Heatable;
import com.hbm_m.inventory.fluid.trait.FT_PWRModerator;
import com.hbm_m.inventory.menu.PWRMenu;
import com.hbm_m.item.industrial.PWRFuelDefinition;
import com.hbm_m.item.industrial.PWRFuelItem;
import com.hbm_m.item.industrial.PWRFuels;
import com.hbm_m.item.liquids.FluidIdentifierItem;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.wrapper.InvWrapper;
import org.jetbrains.annotations.Nullable;

/** One server simulation for an arbitrary enclosed PWR vessel; parts have no tickers. */
public final class PWRControllerBlockEntity extends ExternalMachineBlockEntity implements MenuProvider {
    public static final int FUEL_IN = 0, HOT_OUT = 1, IDENTIFIER = 2, SIZE = 3, MAX_PARTS = 4096, TANK_CAPACITY = 128_000;
    public static final long CORE_HEAT_CAPACITY_BASE = 10_000_000L, HULL_HEAT_CAPACITY_BASE = 10_000_000L;
    public boolean assembled, scramLatched, melted;
    public long coreHeat, hullHeat, coreHeatCapacity = CORE_HEAT_CAPACITY_BASE;
    public double flux, progress, processTime, rodLevel = 100, rodTarget = 100;
    public int amountLoaded, rodCount, connections, connectionsControlled, heatexCount, channelCount, sourceCount, heatsinkCount;
    private PWRFuelDefinition loadedFuel;
    private UUID meltdownJob;
    private BlockPos meltdownCenter;
    private boolean meltdownFinalized;
    private boolean maintenanceDrain;
    private final Map<PWRFuelDefinition, Integer> pendingHot = new EnumMap<>(PWRFuelDefinition.class);
    private int pendingHotCount;
    private final NonNullList<ItemStack> stacks = NonNullList.withSize(SIZE, ItemStack.EMPTY);
    public final RBMKInventory inventory = new RBMKInventory(SIZE, stacks::get, stacks::set, this::accepts, this::inventoryChanged);
    private final FluidTank[] tanks = {new FluidTank(ModFluids.COOLANT.getSource(), TANK_CAPACITY), new FluidTank(ModFluids.COOLANT_HOT.getSource(), TANK_CAPACITY)};
    private final Map<BlockPos, Block> members = new LinkedHashMap<>();
    private List<BlockPos> validationOrder = List.of(), chunkChecks = List.of(), rods = List.of(), ports = List.of();
    private boolean topologyReady, chunksPresent;
    private int validationCursor, packetTicks;
    private boolean stateDirty;
    private String assemblyError = "Not assembled";
    private boolean capsActive = true;
    private int capabilityGeneration;
    private LazyOptional<IItemHandler> itemCapability = LazyOptional.of(this::newItemHandler);
    private IFluidHandler fluidHandler = new VesselFluids();

    public PWRControllerBlockEntity(BlockPos pos, BlockState state) { super(ModBlockEntities.PWR_CONTROLLER_BE.get(), pos, state); }
    public RBMKInventory getInventory() { return inventory; }
    public IItemHandler getItemHandler() { return itemCapability.orElseThrow(IllegalStateException::new); }
    public IFluidHandler getFluidHandler() { return fluidHandler; }
    public FluidTank[] getTanks() { return tanks; }
    public PWRFuelDefinition getLoadedFuel() { return loadedFuel; }
    public int getPendingHotCount() { return pendingHotCount; }
    public int getPendingHotCount(PWRFuelDefinition definition) { return pendingHot.getOrDefault(definition, 0); }
    public String getAssemblyError() { return assemblyError; }
    public UUID getMeltdownJob() { return meltdownJob; }
    public BlockPos getMeltdownCenter() { return meltdownCenter == null ? worldPosition : meltdownCenter; }
    public int getPartCount() { return members.size(); }
    public boolean isMeltdownPending() { return melted && !meltdownFinalized; }
    public boolean containsPart(BlockPos pos) { return (assembled || isMeltdownPending()) && members.containsKey(pos); }
    public boolean isOperational() { return capsActive && !isRemoved() && assembled && !melted && topologyReady && allChunksPresent(); }
    public boolean canUnloadFuel() { return !melted && rodLevel >= 100 && rodTarget >= 100 && coreHeat < 1000 && hullHeat < 1000; }
    public boolean isMaintenanceDrainEnabled() { return maintenanceDrain; }
    public boolean setMaintenanceDrain(boolean enabled) {
        if (enabled && !canUnloadFuel()) return false;
        if (maintenanceDrain == enabled) return true;
        maintenanceDrain = enabled; inventoryChanged(); sync(); return true;
    }
    public boolean accepts(int slot, ItemStack stack) {
        if (slot == FUEL_IN) return stack.getItem() instanceof PWRFuelItem fuel && fuel.state() == PWRFuelItem.State.FRESH;
        return slot == IDENTIFIER && stack.getItem() instanceof FluidIdentifierItem;
    }
    private IItemHandler newItemHandler() {
        int generation = capabilityGeneration;
        return new InvWrapper(inventory) {
            private boolean live() { return capsActive && generation == capabilityGeneration && !isRemoved() && !melted; }
            @Override public ItemStack getStackInSlot(int slot) { return live() ? super.getStackInSlot(slot) : ItemStack.EMPTY; }
            @Override public boolean isItemValid(int slot, ItemStack stack) { return live() && super.isItemValid(slot, stack); }
            @Override public ItemStack extractItem(int slot, int amount, boolean simulate) {
                if (!live() || slot == FUEL_IN && !canUnloadFuel() || slot == IDENTIFIER && !canUnloadFuel()) return ItemStack.EMPTY;
                return super.extractItem(slot, amount, simulate);
            }
            @Override public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
                if (!live() || slot == IDENTIFIER && !canUnloadFuel()) return stack;
                return super.insertItem(slot, stack, simulate);
            }
            @Override public int getSlotLimit(int slot) { return !live() ? 0 : slot == IDENTIFIER ? 1 : 64; }
        };
    }
    public void inventoryChanged() { stateDirty = true; setChanged(); }
    private void sync() {
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2); stateDirty = false;
        }
    }

    /** User-triggered bounded flood fill. No recursion and no accesses to absent chunks. */
    public boolean assemble() {
        if (level == null || level.isClientSide || melted) return false;
        var pendingMeltdowns = level instanceof ServerLevel server ? PWRMeltdownSavedData.getIfPresent(server) : null;
        if (pendingMeltdowns != null && pendingMeltdowns.hasPendingController(worldPosition))
            return assemblyFailed("An irreversible meltdown still owns this vessel");
        if (assembled) return isOperational();
        var discovered = new LinkedHashMap<BlockPos, Block>();
        var frontier = new ArrayDeque<BlockPos>();
        Set<BlockPos> seen = new HashSet<>();
        discovered.put(worldPosition, getBlockState().getBlock()); seen.add(worldPosition);
        frontier.add(worldPosition.relative(getBlockState().getValue(PWRControllerBlock.FACING).getOpposite()));
        int fuels = 0, sources = 0;
        while (!frontier.isEmpty()) {
            BlockPos pos = frontier.removeFirst();
            if (!seen.add(pos)) continue;
            if (discovered.size() >= MAX_PARTS) return assemblyFailed("Maximum vessel size is " + MAX_PARTS);
            if (level.isOutsideBuildHeight(pos) || !level.hasChunkAt(pos)) return assemblyFailed("Vessel crosses an unloaded chunk or world boundary at " + pos.toShortString());
            Block block = level.getBlockState(pos).getBlock();
            if (!(block instanceof PWRPartBlock part) || part.kind() == Kind.INTERNAL)
                return assemblyFailed("Non-reactor block or open vessel at " + pos.toShortString());
            if (!(level.getBlockEntity(pos) instanceof PWRPartBlockEntity be)) return assemblyFailed("Missing vessel component at " + pos.toShortString());
            BlockPos owner = be.getControllerPos();
            if (owner != null && !owner.equals(worldPosition)) {
                if (pendingMeltdowns != null && pendingMeltdowns.hasPendingController(owner))
                    return assemblyFailed("Vessel component belongs to a pending meltdown at " + pos.toShortString());
                if (!level.hasChunkAt(owner) || level.getBlockEntity(owner) instanceof PWRControllerBlockEntity other && (other.assembled || other.isMeltdownPending()))
                    return assemblyFailed("Vessel component already owned at " + pos.toShortString());
            }
            discovered.put(pos.immutable(), block);
            if (part.kind() == Kind.FUEL) fuels++;
            if (part.kind() == Kind.SOURCE) sources++;
            if (part.kind().interior()) for (Direction direction : Direction.values()) frontier.add(pos.relative(direction));
        }
        if (fuels == 0 || sources == 0) return assemblyFailed("Fuel columns and a neutron source are required");
        if (amountLoaded > fuels) return assemblyFailed("Unload excess fuel before assembling a smaller vessel");
        Set<BlockPos> changedInspectionParts = new HashSet<>(members.keySet());
        changedInspectionParts.addAll(discovered.keySet());
        members.clear(); members.putAll(discovered); rebuildTopology();
        for (var pos : members.keySet()) if (!pos.equals(worldPosition)) ((PWRPartBlockEntity) level.getBlockEntity(pos)).setControllerPos(worldPosition);
        assembled = true; topologyReady = chunksPresent = true; validationCursor = 0; assemblyError = "";
        for (var pos : changedInspectionParts) {
            if (level.hasChunkAt(pos) && level.getBlockEntity(pos) instanceof PWRPartBlockEntity part
                    && worldPosition.equals(part.getControllerPos())) {
                var state = part.getBlockState();
                level.sendBlockUpdated(pos, state, state, Block.UPDATE_CLIENTS);
            }
        }
        notifyPorts(); inventoryChanged(); sync(); return true;
    }
    private boolean assemblyFailed(String error) { assemblyError = error; setChanged(); sync(); return false; }
    public void invalidateStructure(String error) {
        if (!assembled) return;
        assembled = topologyReady = chunksPresent = false; assemblyError = error;
        scramLatched = true; rodLevel = rodTarget = 100; flux = 0;
        maintenanceDrain = false;
        // Retain inventory, loaded fuel, burnup, heat and fluids. A broken casing
        // must not silently delete them or let reassembly reset fuel lifetime.
        notifyPorts(); inventoryChanged(); sync();
    }
    private void rebuildTopology() {
        rodCount = connections = connectionsControlled = heatexCount = channelCount = sourceCount = heatsinkCount = 0;
        var fuelPositions = new ArrayList<BlockPos>(); var portPositions = new ArrayList<BlockPos>();
        Map<Long, BlockPos> chunks = new HashMap<>();
        for (var entry : members.entrySet()) {
            BlockPos pos = entry.getKey();
            long key = net.minecraft.world.level.ChunkPos.asLong(pos.getX() >> 4, pos.getZ() >> 4);
            chunks.putIfAbsent(key, pos);
            if (!(entry.getValue() instanceof PWRPartBlock part)) continue;
            switch (part.kind()) {
                case FUEL -> { rodCount++; fuelPositions.add(pos); }
                case HEATEX -> heatexCount++;
                case CHANNEL -> channelCount++;
                case HEATSINK -> heatsinkCount++;
                case SOURCE -> sourceCount++;
                case PORT -> portPositions.add(pos);
                default -> { }
            }
        }
        int uncontrolled = 0, controlled = 0;
        for (BlockPos fuel : fuelPositions) for (Direction direction : Direction.values()) {
            boolean hasControl = false;
            for (int distance = 1; distance < 16; distance++) {
                Block block = members.get(fuel.relative(direction, distance));
                if (!(block instanceof PWRPartBlock part) || part.kind() == Kind.CASING) break;
                if (part.kind() == Kind.CONTROL) hasControl = true;
                if (part.kind() == Kind.FUEL || part.kind() == Kind.REFLECTOR) {
                    int count = part.kind() == Kind.REFLECTOR ? 2 : 1;
                    if (hasControl) controlled += count; else uncontrolled += count;
                    break;
                }
            }
        }
        connections = uncontrolled / 2; connectionsControlled = controlled / 2;
        heatsinkCount = Math.min(80, heatsinkCount);
        coreHeatCapacity = CORE_HEAT_CAPACITY_BASE + heatsinkCount * (CORE_HEAT_CAPACITY_BASE / 20);
        rods = List.copyOf(fuelPositions); ports = List.copyOf(portPositions);
        validationOrder = List.copyOf(members.keySet()); chunkChecks = List.copyOf(chunks.values());
    }
    private boolean allChunksPresent() {
        if (level == null) return false;
        for (BlockPos check : chunkChecks) if (!level.hasChunkAt(check)) return false;
        return true;
    }
    private void validateTopologySlice() {
        if (!allChunksPresent()) { chunksPresent = false; topologyReady = false; validationCursor = 0; return; }
        chunksPresent = true;
        for (int work = 0; work < 64 && validationCursor < validationOrder.size(); work++, validationCursor++) {
            BlockPos pos = validationOrder.get(validationCursor);
            if (level.getBlockState(pos).getBlock() != members.get(pos)
                    || !pos.equals(worldPosition) && (!(level.getBlockEntity(pos) instanceof PWRPartBlockEntity part)
                    || !worldPosition.equals(part.getControllerPos()))) {
                invalidateStructure("Vessel topology changed at " + pos.toShortString()); return;
            }
        }
        if (validationCursor >= validationOrder.size()) {
            boolean becameReady = !topologyReady; topologyReady = true; validationCursor = 0;
            if (becameReady) notifyPorts();
        }
    }
    private void notifyPorts() {
        if (level == null || level.isClientSide) return;
        for (BlockPos port : ports) if (level.hasChunkAt(port)) {
            Block block = level.getBlockState(port).getBlock();
            for (Direction direction : Direction.values()) {
                BlockPos neighbor = port.relative(direction);
                if (level.hasChunkAt(neighbor)) level.neighborChanged(neighbor, block, port);
            }
        }
    }
    public void setRodTarget(double insertedPercent) {
        if (!Double.isFinite(insertedPercent) || melted) return;
        rodTarget = scramLatched ? 100 : Math.max(0, Math.min(100, insertedPercent));
        if (rodTarget < 100) maintenanceDrain = false;
        inventoryChanged(); sync();
    }
    public void scram() { scramLatched = true; rodLevel = rodTarget = 100; inventoryChanged(); sync(); }
    public void clearScram() {
        if (level != null && !level.isClientSide && !melted && !level.hasNeighborSignal(worldPosition)) {
            scramLatched = false; rodTarget = 100; inventoryChanged(); sync();
        }
    }
    public boolean unloadFuel() {
        if (!canUnloadFuel() || loadedFuel == null || amountLoaded <= 0) return false;
        if (progress > 0) {
            pendingHot.merge(loadedFuel, amountLoaded, Integer::sum);
            pendingHotCount += amountLoaded;
            amountLoaded = 0; loadedFuel = null; progress = processTime = 0; maintenanceDrain = true;
            flushPendingHot(); inventoryChanged(); sync(); return true;
        }
        int slot = FUEL_IN;
        var state = PWRFuelItem.State.FRESH;
        ItemStack result = PWRFuels.stack(loadedFuel, state, 1), existing = stacks.get(slot);
        if (!existing.isEmpty() && !ItemStack.isSameItemSameTags(existing, result)) return false;
        int room = result.getMaxStackSize() - existing.getCount(), moved = Math.min(amountLoaded, room);
        if (moved <= 0) return false;
        if (existing.isEmpty()) stacks.set(slot, result.copyWithCount(moved)); else existing.grow(moved);
        // Otherwise pristine assemblies returned to the input slot would be
        // reloaded before the player can extract them from the next menu tick.
        maintenanceDrain = true;
        amountLoaded -= moved;
        if (amountLoaded == 0) { loadedFuel = null; progress = processTime = 0; }
        inventoryChanged(); sync(); return true;
    }
    public List<ItemStack> takeLoadedFuelForDrop() {
        var drops = new ArrayList<ItemStack>();
        if (!melted && loadedFuel != null) {
            var state = progress > 0 || coreHeat >= 1000 ? PWRFuelItem.State.HOT : PWRFuelItem.State.FRESH;
            while (amountLoaded > 0) { int count = Math.min(64, amountLoaded); drops.add(PWRFuels.stack(loadedFuel, state, count)); amountLoaded -= count; }
        }
        if (!melted) for (var entry : pendingHot.entrySet()) {
            int count = entry.getValue();
            while (count > 0) { int batch = Math.min(64, count); drops.add(PWRFuels.stack(entry.getKey(), PWRFuelItem.State.HOT, batch)); count -= batch; }
        }
        pendingHot.clear(); pendingHotCount = 0;
        amountLoaded = 0; loadedFuel = null; progress = processTime = 0; setChanged(); return drops;
    }
    public boolean setCoolant(Fluid fluid) {
        fluid = VanillaFluidEquivalence.forVanillaContainerFill(fluid);
        if (fluid == null || fluid == Fluids.EMPTY || !canUnloadFuel()) return false;
        var trait = FluidType.forFluid(fluid).getTrait(FT_Heatable.class);
        if (trait == null || trait.getEfficiency(FT_Heatable.HeatingType.PWR) <= 0 || trait.getFirstStep() == null) return false;
        var step = trait.getFirstStep();
        if (step.amountReq <= 0 || step.amountProduced <= 0 || step.heatReq <= 0 || step.typeProduced == Fluids.EMPTY) return false;
        if (!tanks[0].isEmpty() && !VanillaFluidEquivalence.sameSubstance(tanks[0].getStoredFluid(), fluid)
                || !tanks[1].isEmpty() && !VanillaFluidEquivalence.sameSubstance(tanks[1].getStoredFluid(), step.typeProduced)) return false;
        if (VanillaFluidEquivalence.sameSubstance(tanks[0].getTankType(), fluid) && VanillaFluidEquivalence.sameSubstance(tanks[1].getTankType(), step.typeProduced)) return true;
        tanks[0].setTankType(fluid); tanks[1].setTankType(step.typeProduced); inventoryChanged(); sync(); return true;
    }
    public boolean acceptsNetworkFluid(Fluid fluid) {
        return VanillaFluidEquivalence.sameSubstance(fluid, tanks[0].getTankType()) || VanillaFluidEquivalence.sameSubstance(fluid, tanks[1].getTankType());
    }
    public FluidTank[] getDrainableTanks() { return maintenanceDrain && canUnloadFuel() ? new FluidTank[]{tanks[1], tanks[0]} : new FluidTank[]{tanks[1]}; }

    public static void tick(Level level, BlockPos pos, BlockState state, PWRControllerBlockEntity be) {
        if (be.isRemoved()) return;
        if (level.isClientSide) {
            com.hbm_m.sound.ClientSoundBootstrap.updateSound(be, be.assembled && be.amountLoaded > 0 && !be.melted, be::newLoopSound);
            return;
        }
        if (be.melted) { be.finishMeltdown(); return; }
        long previousCore = be.coreHeat, previousHull = be.hullHeat;
        double previousFlux = be.flux, previousProgress = be.progress, previousRod = be.rodLevel;
        boolean previousScram = be.scramLatched;
        boolean previousMaintenance = be.maintenanceDrain;
        be.flushPendingHot();
        if (level.hasNeighborSignal(pos)) be.scramLatched = true;
        if (be.scramLatched) be.rodLevel = be.rodTarget = 100;
        if (be.assembled) be.validateTopologySlice();
        if (be.isOperational()) {
            ItemStack identifier = be.stacks.get(IDENTIFIER);
            if (!identifier.isEmpty() && identifier.getItem() instanceof FluidIdentifierItem)
                be.setCoolant(FluidIdentifierItem.resolvePrimaryForTank(identifier));
            be.loadFuel();
            if (!be.scramLatched) be.rodLevel += Math.max(-1, Math.min(1, be.rodTarget - be.rodLevel));
            be.simulateReaction();
            be.flushPendingHot();
            be.exchangeHeat(); be.updateCoolant();
            be.coreHeat = (long) (be.coreHeat * .999D); be.hullHeat = (long) (be.hullHeat * .999D);
            if (level.getGameTime() % 20 == 0) be.pollPorts();
        }
        // Do not erase stored heat or burnup when a neighboring chunk unloads.
        if (be.coreHeat > be.coreHeatCapacity) { be.startMeltdown(); return; }
        if (!be.canUnloadFuel()) be.maintenanceDrain = false;
        if (previousCore != be.coreHeat || previousHull != be.hullHeat || previousFlux != be.flux
                || previousProgress != be.progress || previousRod != be.rodLevel || previousScram != be.scramLatched
                || previousMaintenance != be.maintenanceDrain) be.inventoryChanged();
        if (++be.packetTicks >= 10) { be.packetTicks = 0; if (be.stateDirty) be.sync(); }
    }
    private void loadFuel() {
        if (maintenanceDrain || getPendingHotCount() > 0) return;
        ItemStack input = stacks.get(FUEL_IN);
        if (amountLoaded >= rodCount || !(input.getItem() instanceof PWRFuelItem item) || item.state() != PWRFuelItem.State.FRESH) return;
        if (amountLoaded > 0 && loadedFuel != item.definition()) return;
        maintenanceDrain = false;
        loadedFuel = item.definition(); amountLoaded++; input.shrink(1); processTime = loadedFuel.yield(); inventoryChanged();
    }

    private Object newLoopSound() {
        try { return Class.forName("com.hbm_m.sound.PWRLoopSoundInstance").getConstructor(BlockPos.class).newInstance(worldPosition); }
        catch (ReflectiveOperationException error) { throw new IllegalStateException(error); }
    }
    @Override public void onChunkUnloaded() {
        com.hbm_m.sound.ClientSoundBootstrap.stopSound(level, worldPosition); super.onChunkUnloaded();
    }
    @Override public void setRemoved() {
        com.hbm_m.sound.ClientSoundBootstrap.stopSound(level, worldPosition); super.setRemoved();
    }
    public double getTotalProcessMultiplier() {
        double count = connections + connectionsControlled * (1 - rodLevel / 100D);
        double approach = 1 - Math.exp(-count / 300D);
        return count / 10D * (1 - approach) + count / 150D * approach;
    }
    private void simulateReaction() {
        double newFlux = sourceCount * 20D;
        if (loadedFuel != null && amountLoaded > 0 && rodCount > 0) {
            double output = loadedFuel.response(Math.min(1_000_000_000D, flux / rodCount)) * amountLoaded * getTotalProcessMultiplier();
            output = Double.isFinite(output) ? Math.max(0, Math.min(1_000_000_000_000D, output)) : 0;
            double yield = loadedFuel.yield();
            // A blocked waste bin cannot control a nuclear reaction. Consume
            // only physically remaining fuel, buffering each spent assembly
            // internally until the output slot has room.
            output = Math.min(output, Math.max(0, yield * amountLoaded - progress));
            double moderation = moderator();
            double added = output * loadedFuel.heatEmission() * moderation;
            if (output > 0) maintenanceDrain = false;
            coreHeat = saturatingAdd(coreHeat, added);
            newFlux += output; progress += output; processTime = yield;
            int depleted = (int) Math.min(amountLoaded, Math.floor(progress / yield));
            if (depleted > 0) {
                pendingHot.merge(loadedFuel, depleted, Integer::sum);
                pendingHotCount += depleted;
                progress -= depleted * yield; amountLoaded -= depleted;
                if (amountLoaded == 0) { loadedFuel = null; progress = processTime = 0; }
                inventoryChanged();
            }
        }
        flux = Math.floor(Math.min(1_000_000_000_000D, newFlux * moderator()));
    }
    private void flushPendingHot() {
        if (pendingHotCount <= 0) return;
        for (var definition : PWRFuelDefinition.values()) {
            int count = pendingHot.getOrDefault(definition, 0);
            if (count <= 0) continue;
            ItemStack hot = PWRFuels.stack(definition, PWRFuelItem.State.HOT, 1), existing = stacks.get(HOT_OUT);
            if (!existing.isEmpty() && !ItemStack.isSameItemSameTags(existing, hot)) continue;
            int room = hot.getMaxStackSize() - existing.getCount(), moved = Math.min(count, room);
            if (moved <= 0) continue;
            if (existing.isEmpty()) stacks.set(HOT_OUT, hot.copyWithCount(moved)); else existing.grow(moved);
            if (moved == count) pendingHot.remove(definition); else pendingHot.put(definition, count - moved);
            pendingHotCount -= moved;
            inventoryChanged();
        }
    }
    private double moderator() {
        if (tanks[0].isEmpty()) return 1;
        var moderator = FluidType.forFluid(tanks[0].getTankType()).getTrait(FT_PWRModerator.class);
        return moderator == null || !Double.isFinite(moderator.getMultiplier()) ? 1 : Math.max(0, Math.min(100, moderator.getMultiplier()));
    }
    private static long saturatingAdd(long current, double addition) {
        if (!(addition > 0)) return current;
        return addition >= Long.MAX_VALUE - current ? Long.MAX_VALUE : current + (long) addition;
    }
    private void exchangeHeat() {
        int effectiveRods = Math.max(1, rodCount + (int) Math.ceil(heatsinkCount / 4D));
        double approach = (1 - Math.exp(-(double) heatexCount * 5 / effectiveRods / 2)) / 2;
        long average = coreHeat / 2 + hullHeat / 2;
        coreHeat -= (long) ((coreHeat - average) * approach);
        hullHeat -= (long) ((hullHeat - average) * approach);
    }
    private void updateCoolant() {
        var trait = FluidType.forFluid(tanks[0].getTankType()).getTrait(FT_Heatable.class);
        if (trait == null || trait.getEfficiency(FT_Heatable.HeatingType.PWR) <= 0) return;
        var step = trait.getFirstStep();
        if (step == null || step.amountReq <= 0 || step.amountProduced <= 0 || step.heatReq <= 0
                || !VanillaFluidEquivalence.sameSubstance(tanks[1].getTankType(), step.typeProduced)
                || !tanks[1].isEmpty() && !VanillaFluidEquivalence.sameSubstance(tanks[1].getStoredFluid(), step.typeProduced)) return;
        double cooling = Math.min(1, (double) channelCount / Math.max(1, rodCount + (int) Math.ceil(heatsinkCount / 4D)) * .1);
        long heatUsable = (long) Math.min(2_000_000_000D, Math.min(hullHeat, hullHeat * cooling * trait.getEfficiency(FT_Heatable.HeatingType.PWR)));
        int cycles = (int) Math.min(heatUsable / step.heatReq, Math.min(tanks[0].getFill() / step.amountReq, (tanks[1].getMaxFill() - tanks[1].getFill()) / step.amountProduced));
        if (cycles <= 0) return;
        hullHeat -= (long) step.heatReq * cycles;
        tanks[0].drainMb(cycles * step.amountReq);
        var credit = ReactorPowerCredit.fromReactor(this, ReactorPowerCredit.Family.PWR);
        ReactorPowerCredit.fill(credit, () -> tanks[1].fillMb(step.typeProduced, cycles * step.amountProduced));
    }
    private void pollPorts() {
        for (BlockPos pos : ports) {
            if (!level.hasChunkAt(pos) || !(level.getBlockEntity(pos) instanceof PWRPartBlockEntity port)) continue;
            for (Direction direction : Direction.values()) {
                BlockPos neighbor = pos.relative(direction);
                if (!level.hasChunkAt(neighbor) || members.containsKey(neighbor)) continue;
                port.trySubscribe(tanks[0].getTankType(), level, neighbor, direction);
                if (!tanks[1].isEmpty()) port.tryProvide(tanks[1], level, neighbor, direction);
            }
        }
    }
    private void startMeltdown() {
        if (melted) return;
        melted = true; assembled = topologyReady = false; scramLatched = true; rodLevel = rodTarget = 100;
        meltdownCenter = meanRodCenter();
        meltdownJob = UUID.randomUUID(); assemblyError = "Core meltdown";
        if (level instanceof ServerLevel server) {
            var queue = PWRMeltdownSavedData.get(server);
            queue.register(pendingMeltdown());
            queue.tryFinishNow(server, meltdownJob);
        }
        inventoryChanged(); if (!isRemoved()) sync(); finishMeltdown();
    }
    private BlockPos meanRodCenter() {
        if (rods.isEmpty()) return worldPosition;
        long x = 0, y = 0, z = 0;
        for (BlockPos rod : rods) { x += rod.getX(); y += rod.getY(); z += rod.getZ(); }
        return new BlockPos((int) Math.floor((double) x / rods.size() + .5),
                (int) Math.floor((double) y / rods.size() + .5),
                (int) Math.floor((double) z / rods.size() + .5));
    }
    private PWRMeltdownSavedData.Pending pendingMeltdown() {
        UUID operator = BoundingBox.encapsulatingPositions(members.keySet())
                .filter(bounds -> bounds.getXSpan() >= 3 && bounds.getYSpan() >= 3 && bounds.getZSpan() >= 3)
                .map(bounds -> Milestones.operator(this))
                .orElse(null);
        return new PWRMeltdownSavedData.Pending(meltdownJob, getMeltdownCenter(), worldPosition, rods, chunkChecks, operator);
    }

    private void finishMeltdown() {
        if (!(level instanceof ServerLevel server) || meltdownJob == null) return;
        var queue = PWRMeltdownSavedData.get(server);
        if (meltdownFinalized || queue.isFinished(meltdownJob)) {
            completeMeltdownFromQueue(meltdownJob);
            // A replayed terminal controller must not recreate a completed job
            // or repeatedly apply the immediate contamination dose.
            if (level.getBlockEntity(worldPosition) == this)
                level.setBlock(worldPosition, ModBlocks.CORIUM_BLOCK.get().defaultBlockState(), 3);
            return;
        }
        // Recovery of a BE-only older snapshot registers once. Existing jobs
        // are owned by the global round-robin scheduler, not retried by every
        // loaded controller each tick (which would starve panel-less jobs).
        if (!queue.isPending(meltdownJob)) {
            queue.register(pendingMeltdown());
            queue.tryFinishNow(server, meltdownJob);
        }
        if (!queue.isFinished(meltdownJob)) {
            String waiting = "Meltdown pending: waiting for vessel chunks or commit budget";
            if (!waiting.equals(assemblyError)) { assemblyError = waiting; inventoryChanged(); sync(); }
        }
    }
    /** Called only by the authoritative persistent commit/tombstone path. */
    public void completeMeltdownFromQueue(UUID id) {
        if (meltdownJob == null || !meltdownJob.equals(id)) return;
        meltdownFinalized = melted = true; assembled = topologyReady = false;
        scramLatched = true; rodLevel = rodTarget = 100; maintenanceDrain = false;
        stacks.clear(); amountLoaded = 0; loadedFuel = null; progress = processTime = flux = 0;
        pendingHot.clear(); pendingHotCount = 0;
        inventoryChanged(); sync();
    }

    @Override public Component getDisplayName() { return Component.translatable("container.hbm_m.pwr"); }
    @Override public AbstractContainerMenu createMenu(int id, Inventory playerInventory, Player player) {
        Milestones.rememberOperatorIfAbsent(this, player);
        return new PWRMenu(id, playerInventory, this);
    }
    @Override public <T> LazyOptional<T> getMachineCapability(Capability<T> capability, Direction side) {
        if (!isRemoved() && !melted && capability == ForgeCapabilities.ITEM_HANDLER) return itemCapability.cast();
        return super.getMachineCapability(capability, side);
    }
    @Override public void invalidateCaps() { capsActive = false; capabilityGeneration++; super.invalidateCaps(); itemCapability.invalidate(); }
    @Override public void reviveCaps() { super.reviveCaps(); capsActive = true; capabilityGeneration++; itemCapability = LazyOptional.of(this::newItemHandler); fluidHandler = new VesselFluids(); }
    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag); writeState(tag);
        ListTag parts = new ListTag();
        for (var entry : members.entrySet()) {
            CompoundTag part = new CompoundTag(); part.putLong("pos", entry.getKey().asLong());
            part.putString("block", BuiltInRegistries.BLOCK.getKey(entry.getValue()).toString()); parts.add(part);
        }
        tag.put("pwr_parts", parts);
    }
    private void writeState(CompoundTag tag) {
        tag.putInt("pwr_version", 1); ContainerHelper.saveAllItems(tag, stacks);
        tag.putBoolean("assembled", assembled); tag.putBoolean("scram", scramLatched); tag.putBoolean("melted", melted);
        tag.putBoolean("meltdown_finalized", meltdownFinalized);
        tag.putBoolean("maintenance_drain", maintenanceDrain);
        ListTag pending = new ListTag();
        for (var entry : pendingHot.entrySet()) {
            CompoundTag fuel = new CompoundTag(); fuel.putString("fuel", entry.getKey().id()); fuel.putInt("count", entry.getValue()); pending.add(fuel);
        }
        tag.put("pending_hot", pending);
        tag.putLong("core_heat", coreHeat); tag.putLong("hull_heat", hullHeat); tag.putLong("heat_capacity", coreHeatCapacity);
        tag.putDouble("flux", flux); tag.putDouble("rod_level", rodLevel); tag.putDouble("rod_target", rodTarget);
        tag.putDouble("progress", progress); tag.putDouble("process_time", processTime); tag.putInt("amount_loaded", amountLoaded);
        if (loadedFuel != null) tag.putString("loaded_fuel", loadedFuel.id());
        if (meltdownJob != null) tag.putUUID("meltdown_job", meltdownJob);
        if (meltdownCenter != null) tag.putLong("meltdown_center", meltdownCenter.asLong());
        tag.putInt("rod_count", rodCount); tag.putInt("connections", connections); tag.putInt("controlled", connectionsControlled);
        tag.putInt("heatex_count", heatexCount); tag.putInt("channel_count", channelCount); tag.putInt("source_count", sourceCount); tag.putInt("heatsink_count", heatsinkCount);
        tag.putString("assembly_error", assemblyError); tanks[0].writeToNBT(tag, "cold"); tanks[1].writeToNBT(tag, "hot");
    }
    @Override public void load(CompoundTag tag) {
        super.load(tag); stacks.clear(); ContainerHelper.loadAllItems(tag, stacks);
        assembled = tag.getBoolean("assembled"); scramLatched = tag.getBoolean("scram"); melted = tag.getBoolean("melted");
        meltdownFinalized = tag.getBoolean("meltdown_finalized");
        maintenanceDrain = tag.getBoolean("maintenance_drain");
        pendingHot.clear(); var pending = tag.getList("pending_hot", CompoundTag.TAG_COMPOUND);
        if (pending.size() > PWRFuelDefinition.values().length) throw new IllegalArgumentException("Oversized PWR spent-fuel type buffer");
        int retainedSpent = 0;
        for (int i = 0; i < pending.size(); i++) {
            var fuel = pending.getCompound(i); var definition = PWRFuelDefinition.byId(fuel.getString("fuel")); int count = fuel.getInt("count");
            if (definition == null || count <= 0 || count > MAX_PARTS || pendingHot.put(definition, count) != null)
                throw new IllegalArgumentException("Invalid PWR spent-fuel buffer entry");
            retainedSpent += count;
        }
        if (retainedSpent > MAX_PARTS) throw new IllegalArgumentException("Oversized PWR spent-fuel buffer");
        pendingHotCount = retainedSpent;
        coreHeat = Math.max(0, tag.getLong("core_heat")); hullHeat = Math.max(0, tag.getLong("hull_heat"));
        coreHeatCapacity = Math.max(CORE_HEAT_CAPACITY_BASE, tag.getLong("heat_capacity"));
        flux = finite(tag.getDouble("flux"), 0, 1_000_000_000_000D); rodLevel = finite(tag.getDouble("rod_level"), 0, 100); rodTarget = finite(tag.getDouble("rod_target"), 0, 100);
        progress = finite(tag.getDouble("progress"), 0, 1_000_000_000D); processTime = finite(tag.getDouble("process_time"), 0, 1_000_000_000D);
        amountLoaded = Math.max(0, Math.min(MAX_PARTS, tag.getInt("amount_loaded"))); loadedFuel = null;
        for (var definition : PWRFuelDefinition.values()) if (definition.id().equals(tag.getString("loaded_fuel"))) loadedFuel = definition;
        if (loadedFuel == null) amountLoaded = 0;
        if (pendingHotCount + amountLoaded > MAX_PARTS) throw new IllegalArgumentException("PWR retained fuel exceeds vessel capacity limit");
        meltdownJob = tag.hasUUID("meltdown_job") ? tag.getUUID("meltdown_job") : null;
        meltdownCenter = tag.contains("meltdown_center") ? BlockPos.of(tag.getLong("meltdown_center")) : null;
        assemblyError = tag.getString("assembly_error"); tanks[0].readFromNBT(tag, "cold"); tanks[1].readFromNBT(tag, "hot");
        rodCount = Math.max(0, tag.getInt("rod_count")); connections = Math.max(0, tag.getInt("connections")); connectionsControlled = Math.max(0, tag.getInt("controlled"));
        heatexCount = Math.max(0, tag.getInt("heatex_count")); channelCount = Math.max(0, tag.getInt("channel_count")); sourceCount = Math.max(0, tag.getInt("source_count")); heatsinkCount = Math.max(0, Math.min(80, tag.getInt("heatsink_count")));
        if (tag.contains("pwr_parts")) {
            members.clear(); var parts = tag.getList("pwr_parts", CompoundTag.TAG_COMPOUND);
            for (int i = 0; i < Math.min(MAX_PARTS, parts.size()); i++) {
                var part = parts.getCompound(i); var id = ResourceLocation.tryParse(part.getString("block"));
                if (id != null && BuiltInRegistries.BLOCK.containsKey(id)) members.put(BlockPos.of(part.getLong("pos")), BuiltInRegistries.BLOCK.get(id));
            }
            if (members.isEmpty()) assembled = false; else rebuildTopology();
        }
        if (melted && meltdownCenter == null) meltdownCenter = meanRodCenter();
        topologyReady = chunksPresent = false; validationCursor = packetTicks = 0;
    }
    private static double finite(double value, double min, double max) { return Double.isFinite(value) ? Math.max(min, Math.min(max, value)) : min; }
    @Override public CompoundTag getUpdateTag() { CompoundTag tag = new CompoundTag(); writeState(tag); return tag; }
    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }

    private final class VesselFluids implements IFluidHandler {
        private final int generation = capabilityGeneration;
        private boolean live() { return generation == capabilityGeneration && isOperational(); }
        @Override public int getTanks() { return 2; }
        @Override public int getTankCapacity(int tank) { return live() && tank >= 0 && tank < 2 ? TANK_CAPACITY : 0; }
        @Override public FluidStack getFluidInTank(int tank) {
            return !live() || tank < 0 || tank >= 2 || tanks[tank].isEmpty() ? FluidStack.EMPTY : new FluidStack(tanks[tank].getStoredFluid(), tanks[tank].getFill());
        }
        @Override public boolean isFluidValid(int tank, FluidStack stack) {
            return live() && tank == 0 && !stack.isEmpty() && VanillaFluidEquivalence.sameSubstance(stack.getFluid(), tanks[0].getTankType());
        }
        @Override public int fill(FluidStack stack, FluidAction action) {
            if (!isFluidValid(0, stack)) return 0;
            int accepted = Math.min(stack.getAmount(), tanks[0].getMaxFill() - tanks[0].getFill());
            if (accepted > 0 && action.execute()) { tanks[0].fillMb(tanks[0].getTankType(), accepted); inventoryChanged(); }
            return accepted;
        }
        @Override public FluidStack drain(FluidStack stack, FluidAction action) {
            if (!live() || stack.isEmpty()) return FluidStack.EMPTY;
            for (var tank : getDrainableTanks()) if (VanillaFluidEquivalence.sameSubstance(stack.getFluid(), tank.getTankType())) return drainTank(tank, stack.getAmount(), action);
            return FluidStack.EMPTY;
        }
        @Override public FluidStack drain(int amount, FluidAction action) {
            if (!live()) return FluidStack.EMPTY;
            for (var tank : getDrainableTanks()) if (!tank.isEmpty()) return drainTank(tank, amount, action);
            return FluidStack.EMPTY;
        }
        private FluidStack drainTank(FluidTank tank, int amount, FluidAction action) {
            int taken = Math.min(Math.max(0, amount), tank.getFill());
            if (taken == 0) return FluidStack.EMPTY;
            var result = new FluidStack(tank.getStoredFluid(), taken);
            if (action.execute()) { tank.drainMb(taken); inventoryChanged(); }
            return result;
        }
    }
}
