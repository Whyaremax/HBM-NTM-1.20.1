package com.hbm_m.blockentity.machines;

import com.hbm_m.api.fluids.IFluidStandardTransceiverMK2;
import com.hbm_m.api.heat.IHeatSource;
import com.hbm_m.block.machines.SolidFuelHeaterBlock;
import com.hbm_m.capability.ModCapabilities;
import com.hbm_m.interfaces.IMultiblockController;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.inventory.fluid.tank.FluidTank;
import com.hbm_m.inventory.menu.HeatingOvenMenu;
import com.hbm_m.multiblock.PartRole;
import com.hbm_m.platform.ModItemStackHandler;
import com.hbm_m.recipe.SolidFuelHeaterFuel;
import com.hbm_m.recipe.SolidFuelHeaterFuel.AshKind;
import com.hbm_m.recipe.SolidFuelHeaterProcess;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.IItemHandler;
import org.jetbrains.annotations.Nullable;

/** Shared finite combustion contract from TileEntityFireboxBase; no FE storage or pollution scanner. */
public abstract class SolidFuelHeaterBlockEntity extends BlockEntity implements MenuProvider, IHeatSource, IFluidStandardTransceiverMK2 {
    public static final int DATA_COUNT = 12;
    public static final String STATE_TAG = "solidFuelHeater";
    private final boolean oven;
    private final String profile;
    private int heat, burnTime, maxBurnTime, burnHeat, generation, packetTicks, clientViewers;
    private boolean on, assembled, recovery, capsLive = true, loading;
    private long lastEpoch = Long.MIN_VALUE;
    private @Nullable Tag quarantine;
    private @Nullable CompoundTag legacySnapshot;
    private long initialHeatTU, initialFuelPotentialTU, admittedPotentialTU, consumedFuelItems;
    private long spentTU, generatedTU, wastedTU, lostTU, exportedTU, pulledTU, pullLossTU, heldEpochs, burnEpochs;
    private long smokeGenerated, smokeExtracted, smokeVented;
    private final long[] ashGenerated = new long[3], ashDelivered = new long[3], ashVented = new long[3];
    private long lastSpentTU, lastGeneratedTU, lastWastedTU, lastLostTU, lastPulledTU;
    private final Set<UUID> viewers = new HashSet<>();
    private float door, previousDoor;
    private final ModItemStackHandler inventory = new ModItemStackHandler(2) {
        @Override protected void onContentsChanged(int slot) { if (!loading) changed(false); }
        @Override public boolean isItemValid(int slot, ItemStack stack) { return slot >= 0 && slot < 2 && isProcessingStateValid() && isFuel(stack); }
    };
    private final FluidTank smoke = new FluidTank(ModFluids.SMOKE.getSource(), SolidFuelHeaterProcess.SMOKE_CAPACITY) {
        @Override public void onContentsChanged() { if (!loading) changed(false); }
    };
    private record Member(BlockPos position) { }
    private record Owned(Member member, UniversalMachinePartBlockEntity part, int generation) { }
    public record Connection(BlockPos position, Direction side) { }
    private List<Member> members = List.of();
    private List<Owned> owned = List.of();
    private List<BlockPos> chunks = List.of();
    private List<Connection> connections = List.of();
    private BlockState checkedState;
    private long checkedAt = Long.MIN_VALUE;
    private boolean formed;
    private Port rootPort;
    private final Map<BlockPos, Port> ports = new HashMap<>();
    private static boolean attemptedEffects;
    private static java.lang.reflect.Method effectsTick, effectsStop;
    private final ContainerData data = new ContainerData() {
        @Override public int getCount() { return DATA_COUNT; }
        @Override public int get(int index) {
            if (index < 0 || index >= DATA_COUNT) return 0;
            if (index == 10) return isOn() ? 1 : 0;
            if (index == 11) return getPlayersUsing();
            int value = switch (index / 2) { case 0 -> heat; case 1 -> getHeatCap(); case 2 -> burnTime; case 3 -> maxBurnTime; default -> burnHeat; };
            return value >>> (16 * (index % 2)) & 65535;
        }
        @Override public void set(int index, int value) { }
    };
    protected SolidFuelHeaterBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, boolean oven) {
        super(type, pos, state); this.oven = oven; profile = oven ? "oven" : "firebox"; rebuildPorts();
    }
    private boolean live() { return capsLive && !isRemoved() && level != null && level.hasChunkAt(worldPosition) && level.getBlockEntity(worldPosition) == this; }
    private boolean server() { return live() && !level.isClientSide; }
    public static void tick(Level level, BlockPos pos, BlockState state, SolidFuelHeaterBlockEntity be) {
        if (!be.live()) return;
        if (level.isClientSide) {
            be.previousDoor = be.door; float speed = be.door / 10F + 3;
            be.door = Math.max(0, Math.min(135, be.door + (be.clientViewers > 0 ? speed : -speed)));
            be.effects(false);
        } else be.serverTick();
    }
    private void serverTick() {
        if (!isProcessingStateValid() || !isFacilityReady()) { if (on) { on = false; changed(true); } return; }
        long now = level.getGameTime(); if (now < 0 || now <= lastEpoch) return;
        lastEpoch = now; boolean previous = on;
        lastSpentTU = lastGeneratedTU = lastWastedTU = lastLostTU = lastPulledTU = 0;
        // Original native exits are the twelve horizontal faces, before this epoch's smoke pulse.
        for (var connection : getConnections()) if (!smoke.isEmpty()) tryProvide(smoke, level, connection.position().relative(connection.side()), connection.side());
        var settings = com.hbm_m.recipe.SolidFuelHeaterProfiles.current(oven);
        if (oven) pullHeat(settings);
        boolean ignition = false;
        if (burnTime == 0 && heat <= settings.heatCap()) ignition = ignite(settings);
        SolidFuelHeaterProcess.Step step;
        if (burnTime > 0 || ignition) step = SolidFuelHeaterProcess.burning(heat, settings.heatCap(), burnTime, burnHeat, ignition);
        else { step = SolidFuelHeaterProcess.idle(heat, settings.heatCap()); burnHeat = 0; }
        heat = step.heat(); burnTime = step.remaining(); on = step.on();
        if (step.spentTU() > 0) burnEpochs = add(burnEpochs, 1);
        spentTU = add(spentTU, step.spentTU()); generatedTU = add(generatedTU, step.generatedTU()); wastedTU = add(wastedTU, step.wastedTU()); lostTU = add(lostTU, step.lostTU());
        lastSpentTU = step.spentTU(); lastGeneratedTU = step.generatedTU(); lastWastedTU = step.wastedTU(); lastLostTU = step.lostTU();
        if (on && !ignition) {
            if (!step.decrement()) heldEpochs = add(heldEpochs, 1);
            if (step.decrement() && now % 20 == 0) emitSmoke();
            if (level.random.nextInt(15) == 0) level.playSound(null, worldPosition, SoundEvents.FIRE_AMBIENT, SoundSource.BLOCKS, 1F, .5F + level.random.nextFloat() * .5F);
        }
        setChanged(); if (++packetTicks >= 5 || previous != on) { packetTicks = 0; sendUpdate(); }
    }
    private static long add(long total, long amount) { return Math.addExact(total, amount); }
    private boolean ignite(com.hbm_m.recipe.SolidFuelHeaterProfiles.Profile settings) {
        for (int slot = 0; slot < 2; slot++) {
            var fuel = SolidFuelHeaterFuel.resolve(inventory.getStackInSlot(slot), settings); if (fuel == null) continue;
            var next = new ItemStack[]{inventory.getStackInSlot(0).copy(), inventory.getStackInSlot(1).copy()};
            next[slot].shrink(1); if (next[slot].isEmpty()) next[slot] = ItemStack.EMPTY;
            if (!placeContainer(next, fuel.container())) continue;
            // All possible balance/recipient failures are checked before either fuel or ash is paid.
            long potential = fuel.potentialTU();
            if (potential > fundingHeadroom() || admittedPotentialTU > Long.MAX_VALUE - potential || consumedFuelItems == Long.MAX_VALUE) continue;
            int kind = fuel.ashKind().ordinal();
            if (ashGenerated[kind] > Long.MAX_VALUE - fuel.baseTime()) continue;
            MachineAshpitBlockEntity pit = null;
            if (level.hasChunkAt(worldPosition.below()) && level.getBlockEntity(worldPosition.below()) instanceof MachineAshpitBlockEntity candidate) {
                if (candidate.acceptFuelAsh(fuel.ashKind(), fuel.baseTime(), true) != fuel.baseTime()) continue;
                pit = candidate;
            }
            admittedPotentialTU += potential; consumedFuelItems++;
            burnTime = maxBurnTime = fuel.burnTicks(); burnHeat = fuel.heatPerTick();
            ashGenerated[kind] += fuel.baseTime();
            if (pit == null) ashVented[kind] = add(ashVented[kind], fuel.baseTime());
            else {
                if (pit.acceptFuelAsh(fuel.ashKind(), fuel.baseTime(), false) != fuel.baseTime()) throw new IllegalStateException("Validated fuel-ash recipient changed during atomic ignition");
                ashDelivered[kind] = add(ashDelivered[kind], fuel.baseTime());
            }
            for (int i = 0; i < 2; i++) inventory.setStackInSlot(i, next[i]);
            return true;
        }
        return false;
    }
    private static boolean placeContainer(ItemStack[] slots, ItemStack container) {
        if (container.isEmpty()) return true;
        int remaining = container.getCount();
        for (int pass = 0; pass < 2; pass++) for (int slot = 0; slot < 2; slot++) {
            var old = slots[slot];
            if (pass == 0 ? old.isEmpty() || !ItemStack.isSameItemSameTags(old, container) : !old.isEmpty()) continue;
            int amount = Math.min(remaining, Math.max(0, Math.min(64, container.getMaxStackSize()) - old.getCount()));
            if (amount > 0) { slots[slot] = container.copyWithCount(old.getCount() + amount); remaining -= amount; }
        }
        return remaining == 0;
    }
    private void pullHeat(com.hbm_m.recipe.SolidFuelHeaterProfiles.Profile settings) {
        int room = settings.heatCap() - heat; if (room <= 0 || !level.hasChunkAt(worldPosition.below())) return;
        BlockEntity source = level.getBlockEntity(worldPosition.below());
        if (source instanceof UniversalMachinePartBlockEntity part) {
            var owner = part.getControllerPos(); if (owner == null || owner.equals(worldPosition) || !level.hasChunkAt(owner)) return;
            source = level.getBlockEntity(owner);
            if (source == null || !(source.getBlockState().getBlock() instanceof IMultiblockController controller) || !source.getBlockState().hasProperty(HorizontalDirectionalBlock.FACING)) return;
            var face = source.getBlockState().getValue(HorizontalDirectionalBlock.FACING);
            if (controller.getStructureHelper().getStructureMap().keySet().stream().noneMatch(local -> controller.getStructureHelper().getRotatedPos(owner, local, face).equals(worldPosition.below()))) return;
        }
        if (source == this || !(source instanceof IHeatSource thermal)) return;
        // Reserve even the remaining paid fuel potential before committing any donor drain.
        long requested = Math.min(fundingHeadroom(), Math.min(room, Math.max(0, thermal.getHeatStored())));
        if (requested <= 0) return;
        int committed = (int) Math.max(0, Math.min(requested, thermal.extractHeat(requested, false)));
        int gained = (int) Math.floor(committed * settings.heatPullEfficiency()); heat += gained;
        pulledTU = add(pulledTU, committed); pullLossTU = add(pullLossTU, committed - gained); lastPulledTU = committed;
    }
    private long fundingHeadroom() {
        try { return Long.MAX_VALUE - add(add(initialHeatTU, pulledTU), add(initialFuelPotentialTU, admittedPotentialTU)); }
        catch (ArithmeticException exhausted) { return 0; }
    }
    private void emitSmoke() {
        int deposited = Math.min(SolidFuelHeaterProcess.SMOKE_PER_PULSE, SolidFuelHeaterProcess.SMOKE_CAPACITY - smoke.getFill());
        smokeGenerated = add(smokeGenerated, SolidFuelHeaterProcess.SMOKE_PER_PULSE);
        smokeVented = add(smokeVented, SolidFuelHeaterProcess.SMOKE_PER_PULSE - deposited);
        smoke.setFluid(ModFluids.SMOKE.getSource(), smoke.getFill() + deposited);
    }
    private int takeSmoke(int requested) {
        int taken = Math.min(Math.max(0, requested), smoke.getFill());
        if (taken > 0) { smokeExtracted = add(smokeExtracted, taken); smoke.drainMb(taken); changed(false); }
        return taken;
    }
    public boolean isHeatingOven() { return oven; }
    public ModItemStackHandler getInventory() { return inventory; }
    public ContainerData getMenuData() { return data; }
    public ContainerData getData() { return data; }
    public int getHeatCap() { return com.hbm_m.recipe.SolidFuelHeaterProfiles.current(oven).heatCap(); }
    public int getMaxHeat() { return getHeatCap(); }
    @Override public long getHeatStored() { return heat; }
    public int getBurnTime() { return burnTime; }
    public int getMaxBurnTime() { return maxBurnTime; }
    public int getBurnHeat() { return burnHeat; }
    public boolean isOn() { return on && isProcessingStateValid() && !isLegacyRecoveryMode(); }
    public boolean wasOn() { return isOn(); }
    public boolean isOvenOn() { return isOn(); }
    public boolean isFuel(ItemStack stack) { return SolidFuelHeaterFuel.resolve(stack, oven) != null; }
    public int getPlayersUsing() { return level != null && level.isClientSide ? clientViewers : viewers.size(); }
    public void startOpen(Player player) { if (server() && !player.isSpectator() && canPlayerAccess(player) && viewers.add(player.getUUID())) changed(true); }
    public void stopOpen(Player player) { if (server() && viewers.remove(player.getUUID())) changed(true); }
    public void openInventory(Player player) { startOpen(player); }
    public void closeInventory(Player player) { stopOpen(player); }
    public float getDoorAngle() { return door; }
    public float getDoorAngle(float partial) { return getInterpolatedDoorAngle(partial); }
    public float getPrevDoorAngle() { return previousDoor; }
    public float getInterpolatedDoorAngle(float partial) { return previousDoor + (door - previousDoor) * partial; }
    public long getLastProcessEpoch() { return lastEpoch; }
    public long getConsumedFuelItems() { return consumedFuelItems; }
    public long getFuelConsumed() { return consumedFuelItems; }
    public long getBurnEpochs() { return burnEpochs; }
    public long getFuelPotentialTU() { return initialFuelPotentialTU + admittedPotentialTU; }
    public long getFuelSpentTU() { return spentTU; }
    public long getSpentTU() { return spentTU; }
    public long getGeneratedTU() { return generatedTU; }
    public long getWastedTU() { return wastedTU; }
    public long getLostTU() { return lostTU; }
    public long getExportedTU() { return exportedTU; }
    public long getPulledTU() { return pulledTU; }
    public long getPullLossTU() { return pullLossTU; }
    public long getInitialHeatTU() { return initialHeatTU; }
    public long getHeldEpochs() { return heldEpochs; }
    public long getLastSpentTU() { return lastSpentTU; }
    public long getLastGeneratedTU() { return lastGeneratedTU; }
    public long getLastWastedTU() { return lastWastedTU; }
    public long getLastLostTU() { return lastLostTU; }
    public long getLastPulledTU() { return lastPulledTU; }
    public long getGeneratedAsh(AshKind kind) { return ashGenerated[kind.ordinal()]; }
    public long getDeliveredAsh(AshKind kind) { return ashDelivered[kind.ordinal()]; }
    public long getVentedAsh(AshKind kind) { return ashVented[kind.ordinal()]; }
    public FluidTank getSmokeTank() { return smoke; }
    public long getGeneratedSmoke() { return smokeGenerated; }
    public long getExtractedSmoke() { return smokeExtracted; }
    public long getVentedSmoke() { return smokeVented; }
    @Override public long extractHeat(long requested, boolean simulate) {
        if (requested <= 0 || !live() || !isProcessingStateValid() || !isFacilityReady() || !simulate && level.isClientSide) return 0;
        int taken = (int) Math.min(requested, heat);
        if (!simulate && taken > 0) { heat -= taken; exportedTU = add(exportedTU, taken); changed(false); }
        return taken;
    }
    private boolean ledgerValid() {
        try {
            if (heat < 0 || heat > com.hbm_m.recipe.SolidFuelHeaterProfiles.MAX_HEAT || burnTime < 0 || maxBurnTime < burnTime
                    || burnHeat < 0 || burnHeat > com.hbm_m.recipe.SolidFuelHeaterProfiles.MAX_HEAT || burnTime > 0 && burnHeat == 0
                    || spentTU != add(generatedTU, wastedTU) || add(initialFuelPotentialTU, admittedPotentialTU) != add(spentTU, (long) burnTime * burnHeat)
                    || add(add(initialHeatTU, generatedTU), pulledTU) != add(add(add(heat, lostTU), exportedTU), pullLossTU)
                    || smokeGenerated != add(add(smokeExtracted, smokeVented), smoke.getFill())) return false;
            for (int i = 0; i < 3; i++) if (ashGenerated[i] != add(ashDelivered[i], ashVented[i])) return false;
            return true;
        } catch (ArithmeticException overflow) { return false; }
    }
    public boolean isProcessingStateValid() { return quarantine == null && ledgerValid(); }
    public boolean isLegacyRecoveryMode() { return !assembled || recovery; }
    private void topology() {
        var state = getBlockState(); if (checkedState == state) return;
        checkedState = state; checkedAt = Long.MIN_VALUE; formed = false; owned = List.of();
        if (!(state.getBlock() instanceof SolidFuelHeaterBlock block)) { members = List.of(); chunks = List.of(); connections = List.of(); return; }
        var facing = state.getValue(SolidFuelHeaterBlock.FACING); var helper = block.getStructureHelper();
        members = helper.getStructureMap().keySet().stream().map(local -> new Member(helper.getRotatedPos(worldPosition, local, facing))).toList();
        chunks = members.stream().map(member -> new ChunkPos(member.position())).distinct().map(chunk -> new BlockPos(chunk.x << 4, worldPosition.getY(), chunk.z << 4)).toList();
        var list = new ArrayList<Connection>();
        for (var side : Direction.Plane.HORIZONTAL) for (int lateral = -1; lateral <= 1; lateral++) list.add(new Connection(worldPosition.relative(side).relative(side.getClockWise(), lateral), side));
        connections = List.copyOf(list);
    }
    public void refreshStructure() { checkedState = null; checkedAt = Long.MIN_VALUE; formed = false; owned = List.of(); }
    public void onStructurePlaced() { if (isProcessingStateValid()) { assembled = true; recovery = false; } refreshStructure(); changed(false); }
    private boolean stillOwned(Owned entry) {
        var part = entry.part(); return !part.isRemoved() && entry.generation() == part.getCapabilityGeneration() && worldPosition.equals(part.getControllerPos()) && part.getPartRole() == PartRole.UNIVERSAL_CONNECTOR;
    }
    public boolean isFacilityReady() {
        if (!live() || isLegacyRecoveryMode() || !isProcessingStateValid()) return false; topology(); if (members.size() != 8) return false;
        for (var at : chunks) if (!level.hasChunkAt(at)) { formed = false; owned = List.of(); checkedAt = Long.MIN_VALUE; return false; }
        long now = level.getGameTime(); boolean intact = formed && owned.size() == 8 && owned.stream().allMatch(this::stillOwned);
        if (!intact || checkedAt == Long.MIN_VALUE || now < checkedAt || now - checkedAt >= 20) {
            if (!formed && checkedAt == now) return false;
            checkedAt = now; formed = true; var found = new ArrayList<Owned>();
            for (var member : members) {
                if (!(level.getBlockEntity(member.position()) instanceof UniversalMachinePartBlockEntity part) || !worldPosition.equals(part.getControllerPos()) || part.getPartRole() != PartRole.UNIVERSAL_CONNECTOR) { formed = false; break; }
                found.add(new Owned(member, part, part.getCapabilityGeneration()));
            }
            owned = formed ? List.copyOf(found) : List.of();
        }
        return formed;
    }
    public List<Connection> getConnections() { topology(); return connections; }
    public List<Connection> getConnectionPositions() { return getConnections(); }
    public boolean isValidFluidPart(UniversalMachinePartBlockEntity part) {
        return isFacilityReady() && !part.isRemoved() && part.getPartRole() == PartRole.UNIVERSAL_CONNECTOR && worldPosition.equals(part.getControllerPos())
                && level.hasChunkAt(part.getBlockPos()) && level.getBlockEntity(part.getBlockPos()) == part && members.stream().anyMatch(member -> member.position().equals(part.getBlockPos()));
    }
    public boolean canPlayerAccess(Player player) {
        if (player == null || player.level() != level || player.isSpectator() || !live() || !level.mayInteract(player, worldPosition)) return false;
        if (player.distanceToSqr(worldPosition.getX() + .5, worldPosition.getY() + .5, worldPosition.getZ() + .5) <= 64) return true; topology();
        return members.stream().anyMatch(member -> player.distanceToSqr(member.position().getX() + .5, member.position().getY() + .5, member.position().getZ() + .5) <= 64 && level.hasChunkAt(member.position())
                && level.getBlockEntity(member.position()) instanceof UniversalMachinePartBlockEntity part && worldPosition.equals(part.getControllerPos()));
    }
    public boolean tryRebuildFacility(Player player) {
        if (!server() || !canPlayerAccess(player) || !player.mayUseItemAt(worldPosition, Direction.UP, player.getMainHandItem()) || !isProcessingStateValid() || !(getBlockState().getBlock() instanceof SolidFuelHeaterBlock block)) return false;
        if (isFacilityReady()) return true;
        var facing = getBlockState().getValue(SolidFuelHeaterBlock.FACING); if (!block.canOccupy(level, worldPosition, facing, true)) return false; topology();
        for (var member : members) if (!level.mayInteract(player, member.position()) || !player.mayUseItemAt(member.position(), Direction.UP, player.getMainHandItem())) return false;
        block.getStructureHelper().placeStructure(level, worldPosition, facing, block);
        if (!isFacilityReady()) { recovery = true; return false; }
        on = false; changed(true); return true;
    }
    @Override public boolean canConnect(Fluid fluid, Direction side) { return live() && isProcessingStateValid() && isFacilityReady() && fluid == ModFluids.SMOKE.getSource() && side != null && side != Direction.DOWN; }
    @Override public boolean isLoaded() { return live(); }
    @Override public FluidTank[] getAllTanks() { return new FluidTank[]{smoke}; }
    @Override public FluidTank[] getSendingTanks() { return isFacilityReady() ? new FluidTank[]{smoke} : FluidTank.EMPTY_ARRAY; }
    @Override public FluidTank[] getReceivingTanks() { return new FluidTank[0]; }
    @Override public long getDemand(Fluid fluid, int pressure) { return 0; }
    @Override public long transferFluid(Fluid fluid, int pressure, long amount) { return amount; }
    @Override public long getFluidAvailable(Fluid fluid, int pressure) { return isFacilityReady() && fluid == ModFluids.SMOKE.getSource() && pressure == 0 ? smoke.getFill() : 0; }
    @Override public void useUpFluid(Fluid fluid, int pressure, long amount) { if (server() && isFacilityReady() && fluid == ModFluids.SMOKE.getSource() && pressure == 0 && amount > 0) takeSmoke((int) Math.min(amount, Integer.MAX_VALUE)); }
    private final class Port implements IItemHandler, IFluidHandler {
        final int born = generation, partGeneration; final @Nullable UniversalMachinePartBlockEntity part;
        final LazyOptional<IItemHandler> items = LazyOptional.of(() -> this); final LazyOptional<IFluidHandler> fluids = LazyOptional.of(() -> this);
        Port(@Nullable UniversalMachinePartBlockEntity part) { this.part = part; partGeneration = part == null ? 0 : part.getCapabilityGeneration(); }
        boolean valid() { return born == generation && live() && isProcessingStateValid() && (part == null || partGeneration == part.getCapabilityGeneration() && isValidFluidPart(part)); }
        void invalidate() { items.invalidate(); fluids.invalidate(); }
        @Override public int getSlots() { return 2; }
        @Override public int getSlotLimit(int slot) { return slot >= 0 && slot < 2 ? 64 : 0; }
        @Override public ItemStack getStackInSlot(int slot) { return valid() && slot >= 0 && slot < 2 ? inventory.getStackInSlot(slot).copy() : ItemStack.EMPTY; }
        @Override public boolean isItemValid(int slot, ItemStack stack) { return valid() && isFacilityReady() && slot >= 0 && slot < 2 && isFuel(stack); }
        @Override public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) { return isItemValid(slot, stack) && (simulate || server()) ? inventory.insertItem(slot, stack, simulate) : stack; }
        @Override public ItemStack extractItem(int slot, int amount, boolean simulate) { return valid() && slot >= 0 && slot < 2 && (simulate || server()) ? inventory.extractItem(slot, amount, simulate) : ItemStack.EMPTY; }
        @Override public int getTanks() { return 1; }
        @Override public int getTankCapacity(int tank) { return tank == 0 ? SolidFuelHeaterProcess.SMOKE_CAPACITY : 0; }
        @Override public FluidStack getFluidInTank(int tank) { return valid() && tank == 0 && !smoke.isEmpty() ? new FluidStack(ModFluids.SMOKE.getSource(), smoke.getFill()) : FluidStack.EMPTY; }
        @Override public boolean isFluidValid(int tank, FluidStack stack) { return false; }
        @Override public int fill(FluidStack stack, FluidAction action) { return 0; }
        @Override public FluidStack drain(FluidStack stack, FluidAction action) { return !stack.isEmpty() && !stack.hasTag() && stack.getFluid() == ModFluids.SMOKE.getSource() ? drain(stack.getAmount(), action) : FluidStack.EMPTY; }
        @Override public FluidStack drain(int amount, FluidAction action) {
            if (!valid() || !isFacilityReady() || amount <= 0 || smoke.isEmpty() || action.execute() && !server()) return FluidStack.EMPTY;
            int n = Math.min(amount, smoke.getFill()); if (action.execute()) takeSmoke(n); return new FluidStack(ModFluids.SMOKE.getSource(), n);
        }
    }
    private void rebuildPorts() { capsLive = true; generation++; rootPort = new Port(null); ports.clear(); }
    private Port port(UniversalMachinePartBlockEntity part) {
        var existing = ports.get(part.getBlockPos());
        if (existing == null || existing.part != part || existing.partGeneration != part.getCapabilityGeneration()) { if (existing != null) existing.invalidate(); existing = new Port(part); ports.put(part.getBlockPos(), existing); }
        return existing;
    }
    private <T> LazyOptional<T> capability(Port port, Capability<T> type, @Nullable Direction side) {
        if (type == ForgeCapabilities.ITEM_HANDLER) return port.items.cast();
        if (type == ForgeCapabilities.FLUID_HANDLER && side != Direction.DOWN) return port.fluids.cast();
        return LazyOptional.empty();
    }
    public <T> LazyOptional<T> getCapabilityForPart(UniversalMachinePartBlockEntity part, Capability<T> type, @Nullable Direction side) { return isValidFluidPart(part) ? capability(port(part), type, side) : LazyOptional.empty(); }
    @Override public <T> LazyOptional<T> getCapability(Capability<T> type, @Nullable Direction side) {
        if (type == ForgeCapabilities.ITEM_HANDLER || type == ForgeCapabilities.FLUID_HANDLER) return capability(rootPort, type, side);
        if (type == ForgeCapabilities.ENERGY || type == ModCapabilities.HBM_ENERGY_CONNECTOR || type == ModCapabilities.HBM_ENERGY_RECEIVER || type == ModCapabilities.HBM_ENERGY_PROVIDER) return LazyOptional.empty();
        return super.getCapability(type, side);
    }
    @Override public void invalidateCaps() { capsLive = false; generation++; if (rootPort != null) rootPort.invalidate(); for (var port : ports.values()) port.invalidate(); ports.clear(); super.invalidateCaps(); }
    @Override public void reviveCaps() { super.reviveCaps(); rebuildPorts(); refreshStructure(); }
    @Override public void onChunkUnloaded() { effects(true); invalidateCaps(); super.onChunkUnloaded(); }
    @Override public void setRemoved() { effects(true); super.setRemoved(); }
    @Override public Component getDisplayName() { return Component.translatable(oven ? "container.hbm_m.heating_oven" : "container.hbm_m.firebox"); }
    @Override public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) { sendUpdate(); return new HeatingOvenMenu(id, inventory, this, data); }
    @Override public AABB getRenderBoundingBox() { return new AABB(worldPosition.offset(-1, 0, -1), worldPosition.offset(2, 1, 2)); }
    private void changed(boolean sync) { setChanged(); if (sync) sendUpdate(); }
    private void sendUpdate() { if (level != null && !level.isClientSide) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS); }
    private void effects(boolean stop) {
        if (level == null || !level.isClientSide) return;
        if (!attemptedEffects) { attemptedEffects = true; try { var type = Class.forName("com.hbm_m.client.effect.SolidFuelHeaterClientEffects"); effectsTick = type.getMethod("tick", BlockPos.class, boolean.class); effectsStop = type.getMethod("stop", BlockPos.class); } catch (ReflectiveOperationException unavailable) { com.hbm_m.main.MainRegistry.LOGGER.warn("Solid heater client effects unavailable", unavailable); } }
        try { if (stop && effectsStop != null) effectsStop.invoke(null, worldPosition); else if (!stop && effectsTick != null) effectsTick.invoke(null, worldPosition, isOn() && isFacilityReady()); } catch (ReflectiveOperationException ignored) { }
    }
    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
    @Override public CompoundTag getUpdateTag() { var tag = saveWithoutMetadata(); tag.putInt("playersUsingDisplay", viewers.size()); return tag; }
    @Override public void handleUpdateTag(CompoundTag tag) { load(tag); clientViewers = Math.max(0, Math.min(128, tag.getInt("playersUsingDisplay"))); }
    @Override public void onDataPacket(net.minecraft.network.Connection connection, ClientboundBlockEntityDataPacket packet) { var tag = com.hbm_m.platform.PlatformHooks.getItemTag(packet); if (tag != null) handleUpdateTag(tag); }
    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (quarantine != null) { tag.put(STATE_TAG, quarantine.copy()); return; }
        var state = new CompoundTag(); state.putInt("version", 2); state.putString("profile", profile); state.put("inventory", inventory.serializeNBT().copy());
        state.putInt("heat", heat); state.putInt("burnTime", burnTime); state.putInt("maxBurnTime", maxBurnTime); state.putInt("burnHeat", burnHeat);
        state.putBoolean("on", on); state.putBoolean("assembled", assembled); state.putBoolean("recovery", recovery); state.putLong("lastEpoch", lastEpoch);
        String[] keys = {"initialHeatTU","initialFuelPotentialTU","admittedPotentialTU","consumedFuelItems","spentTU","generatedTU","wastedTU","lostTU","exportedTU","pulledTU","pullLossTU","heldEpochs","burnEpochs","smokeGenerated","smokeExtracted","smokeVented"};
        long[] values = {initialHeatTU,initialFuelPotentialTU,admittedPotentialTU,consumedFuelItems,spentTU,generatedTU,wastedTU,lostTU,exportedTU,pulledTU,pullLossTU,heldEpochs,burnEpochs,smokeGenerated,smokeExtracted,smokeVented};
        for (int i = 0; i < keys.length; i++) state.putLong(keys[i], values[i]);
        state.putInt("smoke", smoke.getFill()); state.putLongArray("ashGenerated", ashGenerated.clone()); state.putLongArray("ashDelivered", ashDelivered.clone()); state.putLongArray("ashVented", ashVented.clone());
        if (legacySnapshot != null) state.put("legacySnapshot", legacySnapshot.copy()); tag.put(STATE_TAG, state);
    }
    @Override public void load(CompoundTag tag) {
        super.load(tag); loading = true;
        try {
            if (rootPort != null) rootPort.invalidate(); for (var port : ports.values()) port.invalidate(); ports.clear(); generation++; rootPort = new Port(null);
            quarantine = null; legacySnapshot = null; viewers.clear(); resetBalances();
            var raw = tag.get(STATE_TAG);
            if (raw == null) loadLegacy(tag);
            else if (validShape(raw)) {
                var state = (CompoundTag) raw; inventory.deserializeNBT(state.getCompound("inventory").copy());
                heat = state.getInt("heat"); burnTime = state.getInt("burnTime"); maxBurnTime = state.getInt("maxBurnTime"); burnHeat = state.getInt("burnHeat");
                on = state.getBoolean("on"); assembled = state.getBoolean("assembled"); recovery = state.getBoolean("recovery"); lastEpoch = state.getLong("lastEpoch");
                initialHeatTU = state.getLong("initialHeatTU"); initialFuelPotentialTU = state.getLong("initialFuelPotentialTU"); admittedPotentialTU = state.getLong("admittedPotentialTU"); consumedFuelItems = state.getLong("consumedFuelItems");
                spentTU = state.getLong("spentTU"); generatedTU = state.getLong("generatedTU"); wastedTU = state.getLong("wastedTU"); lostTU = state.getLong("lostTU"); exportedTU = state.getLong("exportedTU");
                pulledTU = state.getLong("pulledTU"); pullLossTU = state.getLong("pullLossTU"); heldEpochs = state.getLong("heldEpochs"); burnEpochs = state.getLong("burnEpochs");
                smokeGenerated = state.getLong("smokeGenerated"); smokeExtracted = state.getLong("smokeExtracted"); smokeVented = state.getLong("smokeVented"); smoke.setFluid(ModFluids.SMOKE.getSource(), state.getInt("smoke"));
                System.arraycopy(state.getLongArray("ashGenerated"), 0, ashGenerated, 0, 3); System.arraycopy(state.getLongArray("ashDelivered"), 0, ashDelivered, 0, 3); System.arraycopy(state.getLongArray("ashVented"), 0, ashVented, 0, 3);
                if (state.contains("legacySnapshot", Tag.TAG_COMPOUND)) legacySnapshot = state.getCompound("legacySnapshot").copy();
                if (!ledgerValid()) { quarantine = raw.copy(); resetBalances(); }
                else if (tag.getBoolean("solidHeaterPortable")) { assembled = true; recovery = false; on = false; }
            } else { quarantine = raw.copy(); }
            if (quarantine != null) { assembled = false; recovery = true; on = false; }
            refreshStructure();
        } finally { loading = false; }
    }
    private void resetBalances() {
        heat = burnTime = maxBurnTime = burnHeat = 0; on = assembled = recovery = false; lastEpoch = Long.MIN_VALUE;
        initialHeatTU = initialFuelPotentialTU = admittedPotentialTU = consumedFuelItems = spentTU = generatedTU = wastedTU = lostTU = exportedTU = pulledTU = pullLossTU = heldEpochs = burnEpochs = smokeGenerated = smokeExtracted = smokeVented = 0;
        lastSpentTU = lastGeneratedTU = lastWastedTU = lastLostTU = lastPulledTU = 0;
        java.util.Arrays.fill(ashGenerated, 0); java.util.Arrays.fill(ashDelivered, 0); java.util.Arrays.fill(ashVented, 0);
        smoke.setFluid(ModFluids.SMOKE.getSource(), 0); inventory.setSize(2);
    }
    private boolean validShape(Tag raw) {
        if (!(raw instanceof CompoundTag state) || !state.contains("version", Tag.TAG_INT) || state.getInt("version") != 1 && state.getInt("version") != 2 || !profile.equals(state.getString("profile"))
                || !state.contains("inventory", Tag.TAG_COMPOUND) || state.getCompound("inventory").getInt("Size") != 2 || !state.contains("lastEpoch", Tag.TAG_LONG)
                || state.getLong("lastEpoch") < 0 && state.getLong("lastEpoch") != Long.MIN_VALUE) return false;
        for (var key : List.of("heat","burnTime","maxBurnTime","burnHeat","smoke")) if (!state.contains(key, Tag.TAG_INT) || state.getInt(key) < 0) return false;
        int maxSavedHeat = state.getInt("version") == 1 ? (oven ? 500000 : 100000) : com.hbm_m.recipe.SolidFuelHeaterProfiles.MAX_HEAT;
        int maxSavedRate = state.getInt("version") == 1 ? 7500 : com.hbm_m.recipe.SolidFuelHeaterProfiles.MAX_HEAT;
        if (state.getInt("heat") > maxSavedHeat || state.getInt("smoke") > SolidFuelHeaterProcess.SMOKE_CAPACITY || state.getInt("burnHeat") > maxSavedRate) return false;
        for (var key : List.of("on","assembled","recovery")) if (!state.contains(key, Tag.TAG_BYTE) || state.getByte(key) != 0 && state.getByte(key) != 1) return false;
        for (var key : List.of("initialHeatTU","initialFuelPotentialTU","admittedPotentialTU","consumedFuelItems","spentTU","generatedTU","wastedTU","lostTU","exportedTU","pulledTU","pullLossTU","heldEpochs","burnEpochs","smokeGenerated","smokeExtracted","smokeVented")) if (!state.contains(key, Tag.TAG_LONG) || state.getLong(key) < 0) return false;
        for (var key : List.of("ashGenerated","ashDelivered","ashVented")) { if (!state.contains(key, Tag.TAG_LONG_ARRAY) || state.getLongArray(key).length != 3) return false; for (long value : state.getLongArray(key)) if (value < 0) return false; }
        return true;
    }
    private void loadLegacy(CompoundTag tag) {
        assembled = false; recovery = true; legacySnapshot = tag.copy();
        // The old WIP's electricity field was labelled TU and never represented received FE.
        // Preserve only its bounded actual20k bank, not a configured/forged enlarged capacity.
        if (tag.contains("energy") && (!tag.contains("energy", Tag.TAG_LONG) || tag.getLong("energy") < 0 || tag.getLong("energy") > 20000)
                || tag.contains("burnTime") && (!tag.contains("burnTime", Tag.TAG_INT) || tag.getInt("burnTime") < 0)) { quarantine = tag.copy(); return; }
        if (tag.contains("inventory") && (!tag.contains("inventory", Tag.TAG_COMPOUND) || !validLegacyInventory(tag.getCompound("inventory")))) { quarantine = tag.copy(); return; }
        if (tag.contains("inventory", Tag.TAG_COMPOUND)) {
            var old = tag.getCompound("inventory").copy();
            old.putInt("Size", 2); inventory.deserializeNBT(old);
        }
        heat = (int) tag.getLong("energy"); initialHeatTU = heat;
        burnTime = tag.getInt("burnTime"); maxBurnTime = burnTime; burnHeat = burnTime > 0 ? 500 : 0;
        initialFuelPotentialTU = (long) burnTime * burnHeat;
    }
    private static boolean validLegacyInventory(CompoundTag inventory) {
        if (!inventory.contains("Size", Tag.TAG_INT) || inventory.getInt("Size") < 1 || inventory.getInt("Size") > 2 || !inventory.contains("Items", Tag.TAG_LIST)) return false;
        var raw = (net.minecraft.nbt.ListTag) inventory.get("Items");
        if (!raw.isEmpty() && raw.getElementType() != Tag.TAG_COMPOUND) return false;
        var seen = new HashSet<Integer>();
        for (var element : raw) {
            var entry = (CompoundTag) element;
            int slot = entry.getInt("Slot");
            if (!entry.contains("Slot", Tag.TAG_ANY_NUMERIC) || slot < 0 || slot >= inventory.getInt("Size") || !seen.add(slot)
                    || !entry.contains("id", Tag.TAG_STRING) || !entry.contains("Count", Tag.TAG_ANY_NUMERIC) || entry.getInt("Count") <= 0
                    || entry.contains("tag") && !entry.contains("tag", Tag.TAG_COMPOUND)) return false;
            var id = net.minecraft.resources.ResourceLocation.tryParse(entry.getString("id"));
            if (id == null || !net.minecraft.core.registries.BuiltInRegistries.ITEM.containsKey(id)) return false;
            var stack = ItemStack.of(entry);
            if (stack.isEmpty() || stack.getCount() > Math.min(64, stack.getMaxStackSize())) return false;
        }
        return true;
    }
    public CompoundTag portableState() { var tag = saveWithoutMetadata(); tag.putBoolean("solidHeaterPortable", true); return tag; }
}
