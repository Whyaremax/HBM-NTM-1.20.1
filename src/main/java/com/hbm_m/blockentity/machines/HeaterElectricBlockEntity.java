package com.hbm_m.blockentity.machines;

import com.hbm_m.api.energy.LongEnergyWrapper;
import com.hbm_m.api.heat.IHeatSource;
import com.hbm_m.block.machines.HeaterElectricBlock;
import com.hbm_m.blockentity.ModBlockEntities;
import com.hbm_m.capability.ModCapabilities;
import com.hbm_m.interfaces.IEnergyReceiver;
import com.hbm_m.multiblock.PartRole;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.IEnergyStorage;
import org.jetbrains.annotations.Nullable;

/** Finite electrical heat conversion, using the original heater's actual physical power proxy. */
public final class HeaterElectricBlockEntity extends BlockEntity implements IHeatSource {
    public static final String STATE_TAG = "electricHeaterState";
    public static final int STATE_VERSION = 1;
    public static final long MAX_POWER = consumptionFor(10) * 20;
    private long power, heat, lastEpoch = Long.MIN_VALUE;
    private int setting, packetTicks, generation;
    private boolean active, capsLive = true, assemblyInitialized, legacyRecovery;
    private @Nullable Tag quarantinedState;
    // Diagnostics are cumulative, saturating counters, never authority for creating resources.
    private long receivedHE, consumedHE, generatedTU, pulledTU, pullLossTU, lostTU, exportedTU;
    private long lastConsumedHE, lastGeneratedTU, lastPulledTU, lastLostTU;
    private BlockState checkedState;
    private long checkedAt = Long.MIN_VALUE;
    private boolean formed;
    private List<Member> members = List.of();
    private List<Owned> owned = List.of();
    private List<BlockPos> chunks = List.of();
    private @Nullable Port port;
    private record Member(BlockPos position, PartRole role) { }
    private record Owned(Member member, UniversalMachinePartBlockEntity part, int generation) { }
    public record Connection(BlockPos position, Direction side) { }
    private static boolean attemptedEffects;
    private static java.lang.reflect.Method effectsTick, effectsStop;

    public HeaterElectricBlockEntity(BlockPos pos, BlockState state) { super(ModBlockEntities.ELECTRIC_HEATER_BE.get(), pos, state); }
    public static long consumptionFor(int setting) { return (long) (Math.pow(Math.max(0, Math.min(10, setting)), 1.4D) * 200D); }
    private static long total(long previous, long amount) { return amount > Long.MAX_VALUE - previous ? Long.MAX_VALUE : previous + amount; }
    private boolean live() { return capsLive && !isRemoved() && level != null && level.hasChunkAt(worldPosition) && level.getBlockEntity(worldPosition) == this; }
    private boolean server() { return live() && !level.isClientSide; }
    public boolean isProcessingStateValid() { return quarantinedState == null; }

    public static void tick(Level level, BlockPos pos, BlockState state, HeaterElectricBlockEntity be) {
        if (!be.live()) return;
        if (level.isClientSide) be.clientEffects(false); else be.serverTick();
    }
    private void serverTick() {
        long epoch = level.getGameTime();
        if (!isProcessingStateValid() || epoch < 0 || !isFacilityReady()) {
            if (active) { active = false; changed(true); }
            return;
        }
        if (epoch <= lastEpoch) return;
        // Every paid conversion, loss and donor extraction belongs to this one world epoch.
        lastEpoch = epoch;
        boolean wasActive = active;
        active = false;
        lastConsumedHE = lastGeneratedTU = lastPulledTU = lastLostTU = 0;
        // Integer decomposition preserves floor(.999 * heat), without long multiplication overflow.
        long retained = (heat / 1000) * 999 + ((heat % 1000) * 999) / 1000;
        lastLostTU = heat - retained;
        heat = retained;
        lostTU = total(lostTU, lastLostTU);
        pullHeat();
        long consumption = getConsumption(), generation = getHeatGen();
        // Never pay HE for heat which cannot fit. Off/lower settings retain already-paid electrical storage.
        if (setting > 0 && power >= consumption && generation <= Long.MAX_VALUE - heat) {
            power -= consumption;
            heat += generation;
            consumedHE = total(consumedHE, consumption);
            generatedTU = total(generatedTU, generation);
            lastConsumedHE = consumption;
            lastGeneratedTU = generation;
            active = true;
        }
        setChanged();
        if (++packetTicks >= 5 || wasActive != active) { packetTicks = 0; sendUpdate(); }
    }
    private void pullHeat() {
        if (heat == Long.MAX_VALUE) return;
        var below = worldPosition.below();
        if (!level.hasChunkAt(below)) return;
        BlockEntity source = level.getBlockEntity(below);
        if (source instanceof UniversalMachinePartBlockEntity part) {
            var owner = part.getControllerPos();
            if (owner == null || owner.equals(worldPosition) || !level.hasChunkAt(owner)) return;
            source = level.getBlockEntity(owner);
            // A forged owner link must not redirect heat through an unrelated cell.
            if (!(source != null && source.getBlockState().getBlock() instanceof com.hbm_m.interfaces.IMultiblockController controller)) return;
            var face = source.getBlockState().getValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING);
            boolean ownedCell = controller.getStructureHelper().getStructureMap().keySet().stream()
                    .anyMatch(local -> controller.getStructureHelper().getRotatedPos(owner, local, face).equals(below));
            if (!ownedCell) return;
        }
        if (source == this || !(source instanceof IHeatSource thermal)) return;
        // Conservative bounded request guarantees room even if a long-backed external donor is enormous.
        long request = Math.min(Math.max(0, thermal.getHeatStored()), Long.MAX_VALUE - heat);
        if (request <= 0) return;
        long committed = Math.max(0, Math.min(request, thermal.extractHeat(request, false)));
        long gained = (committed / 100) * 85 + ((committed % 100) * 85) / 100;
        heat += gained;
        lastPulledTU = committed;
        pulledTU = total(pulledTU, committed);
        pullLossTU = total(pullLossTU, committed - gained);
    }

    public int getSetting() { return setting; }
    public long getPower() { return power; }
    public long getEnergyStored() { return power; }
    /** Nominal source capacity, independent of retained energy after the setting is lowered. */
    public long getMaxPower() { return getConsumption() * 20; }
    /** The observable FE view never reports stored energy above its capacity. */
    public long getMaxEnergyStored() { return Math.max(power, getMaxPower()); }
    public long getConsumption() { return consumptionFor(setting); }
    public int getHeatGen() { return setting * 100; }
    @Override public long getHeatStored() { return heat; }
    public boolean isActive() { return active && isProcessingStateValid() && !isLegacyRecoveryMode(); }
    public boolean isOn() { return isActive(); }
    public long getLastProcessEpoch() { return lastEpoch; }
    public long getReceivedHE() { return receivedHE; }
    public long getConsumedHE() { return consumedHE; }
    public long getGeneratedTU() { return generatedTU; }
    public long getPulledTU() { return pulledTU; }
    public long getPullLossTU() { return pullLossTU; }
    public long getLostTU() { return lostTU; }
    public long getExportedTU() { return exportedTU; }
    public long getLastConsumedHE() { return lastConsumedHE; }
    public long getLastGeneratedTU() { return lastGeneratedTU; }
    public long getLastPulledTU() { return lastPulledTU; }
    public long getLastLostTU() { return lastLostTU; }
    public boolean toggleSetting() { return setSetting((setting + 1) % 11); }
    public boolean setSetting(int value) {
        if (!server() || !isProcessingStateValid() || !isFacilityReady() || value < 0 || value > 10) return false;
        if (setting != value) { setting = value; active = false; changed(true); }
        return true;
    }
    public long receiveEnergy(long amount, boolean simulate) {
        if (!server() || !isProcessingStateValid() || !isFacilityReady() || setting == 0 || amount <= 0) return 0;
        long accepted = Math.min(amount, Math.max(0, getMaxPower() - power));
        if (accepted > 0 && !simulate) { power += accepted; receivedHE = total(receivedHE, accepted); changed(false); }
        return accepted;
    }
    @Override public long extractHeat(long requested, boolean simulate) {
        if (requested <= 0 || !live() || !isProcessingStateValid() || !isFacilityReady() || !simulate && level.isClientSide) return 0;
        long taken = Math.min(requested, heat);
        if (taken > 0 && !simulate) { heat -= taken; exportedTU = total(exportedTU, taken); changed(false); }
        return taken;
    }

    private void topology() {
        var state = getBlockState();
        if (checkedState == state) return;
        checkedState = state; checkedAt = Long.MIN_VALUE; formed = false; owned = List.of();
        if (!(state.getBlock() instanceof HeaterElectricBlock block)) { members = List.of(); chunks = List.of(); return; }
        var face = state.getValue(HeaterElectricBlock.FACING);
        var helper = block.getStructureHelper();
        members = helper.getStructureMap().keySet().stream().map(local -> new Member(helper.getRotatedPos(worldPosition, local, face), helper.resolvePartRole(local, block))).toList();
        chunks = members.stream().map(member -> new ChunkPos(member.position())).distinct()
                .map(chunk -> new BlockPos(chunk.x << 4, worldPosition.getY(), chunk.z << 4)).toList();
    }
    public void refreshStructure() { checkedState = null; checkedAt = Long.MIN_VALUE; formed = false; owned = List.of(); }
    /** Called only by successful explicit placement/rebuild, never by a loading/repair callback. */
    public void onStructurePlaced() { if (isProcessingStateValid()) { assemblyInitialized = true; legacyRecovery = false; } refreshStructure(); setChanged(); }
    public boolean isLegacyRecoveryMode() { return !assemblyInitialized || legacyRecovery; }
    private boolean stillOwned(Owned entry) {
        var part = entry.part();
        return !part.isRemoved() && entry.generation() == part.getCapabilityGeneration()
                && worldPosition.equals(part.getControllerPos()) && part.getPartRole() == entry.member().role();
    }
    public boolean isFacilityReady() {
        if (!live() || isLegacyRecoveryMode() || !isProcessingStateValid()) return false;
        topology();
        if (members.size() != 11) return false;
        for (var at : chunks) if (!level.hasChunkAt(at)) { formed = false; owned = List.of(); checkedAt = Long.MIN_VALUE; return false; }
        long now = level.getGameTime();
        boolean intact = formed && owned.size() == 11 && owned.stream().allMatch(this::stillOwned);
        if (!intact || checkedAt == Long.MIN_VALUE || now < checkedAt || now - checkedAt >= 20) {
            if (!formed && checkedAt == now) return false;
            checkedAt = now; formed = true;
            var found = new ArrayList<Owned>();
            for (var member : members) {
                if (!(level.getBlockEntity(member.position()) instanceof UniversalMachinePartBlockEntity part)
                        || !worldPosition.equals(part.getControllerPos()) || part.getPartRole() != member.role()) { formed = false; break; }
                found.add(new Owned(member, part, part.getCapabilityGeneration()));
            }
            owned = formed ? List.copyOf(found) : List.of();
        }
        return formed;
    }
    public Connection getPowerConnection() {
        var face = getBlockState().getValue(HeaterElectricBlock.FACING);
        return new Connection(worldPosition.relative(face, 2), face);
    }
    public List<Connection> getConnectionPositions() { return List.of(getPowerConnection()); }
    public boolean isValidEnergyPart(UniversalMachinePartBlockEntity part) {
        return isFacilityReady() && !part.isRemoved() && part.getPartRole() == PartRole.ENERGY_CONNECTOR
                && worldPosition.equals(part.getControllerPos()) && getPowerConnection().position().equals(part.getBlockPos())
                && level.hasChunkAt(part.getBlockPos()) && level.getBlockEntity(part.getBlockPos()) == part;
    }
    public boolean canPlayerAccess(Player player) {
        if (player == null || player.level() != level || player.isSpectator() || !live() || !level.mayInteract(player, worldPosition)) return false;
        if (player.distanceToSqr(worldPosition.getX() + .5, worldPosition.getY() + .5, worldPosition.getZ() + .5) <= 64) return true;
        topology();
        return members.stream().anyMatch(member -> player.distanceToSqr(member.position().getX() + .5, member.position().getY() + .5, member.position().getZ() + .5) <= 64
                && level.hasChunkAt(member.position()) && level.getBlockEntity(member.position()) instanceof UniversalMachinePartBlockEntity part && worldPosition.equals(part.getControllerPos()));
    }
    public boolean tryRebuildFacility(Player player) {
        if (!server() || !canPlayerAccess(player) || !player.mayUseItemAt(worldPosition, Direction.UP, player.getMainHandItem())
                || !isProcessingStateValid() || !(getBlockState().getBlock() instanceof HeaterElectricBlock block)) return false;
        if (isFacilityReady()) return true;
        var face = getBlockState().getValue(HeaterElectricBlock.FACING);
        if (!block.canOccupy(level, worldPosition, face, true)) return false;
        topology();
        for (var member : members) if (!level.mayInteract(player, member.position()) || !player.mayUseItemAt(member.position(), Direction.UP, player.getMainHandItem())) return false;
        block.getStructureHelper().placeStructure(level, worldPosition, face, block);
        if (!isFacilityReady()) { legacyRecovery = true; return false; }
        active = false; changed(true); return true;
    }

    private final class Port implements IEnergyReceiver {
        final int born = generation, partGeneration;
        final UniversalMachinePartBlockEntity part;
        final LazyOptional<IEnergyReceiver> nativePower = LazyOptional.of(() -> this);
        final LazyOptional<IEnergyStorage> forgePower = LazyOptional.of(() -> new LongEnergyWrapper(this, null));
        Port(UniversalMachinePartBlockEntity part) { this.part = part; partGeneration = part.getCapabilityGeneration(); }
        boolean valid() { return born == generation && capsLive && partGeneration == part.getCapabilityGeneration() && isValidEnergyPart(part); }
        void invalidate() { nativePower.invalidate(); forgePower.invalidate(); }
        @Override public Object energyStorageIdentity() { return HeaterElectricBlockEntity.this; }
        @Override public boolean canConnectEnergy(@Nullable Direction side) { return valid() && (side == null || side == getPowerConnection().side()); }
        @Override public long getEnergyStored() { return valid() ? power : 0; }
        @Override public long getMaxEnergyStored() { return valid() ? HeaterElectricBlockEntity.this.getMaxEnergyStored() : 0; }
        @Override public void setEnergyStored(long value) {
            // Receiver-only networks never call this to refund a source. Do not let the setter bypass intake limits.
            if (!valid() || !server() || value < 0) return;
            if (value > power) HeaterElectricBlockEntity.this.receiveEnergy(value - power, false);
            else if (value < power) { consumedHE = total(consumedHE, power - value); power = value; changed(false); }
        }
        @Override public long getReceiveSpeed() { return valid() ? getMaxPower() : 0; }
        @Override public Priority getPriority() { return Priority.NORMAL; }
        @Override public long receiveEnergy(long amount, boolean simulate) { return valid() ? HeaterElectricBlockEntity.this.receiveEnergy(amount, simulate) : 0; }
        @Override public boolean canReceive() { return valid() && setting > 0 && power < getMaxPower(); }
    }
    private Port endpoint(UniversalMachinePartBlockEntity part) {
        if (port == null || port.part != part || port.partGeneration != part.getCapabilityGeneration()) {
            if (port != null) port.invalidate(); port = new Port(part);
        }
        return port;
    }
    public @Nullable IEnergyReceiver getEnergyEndpointForPart(UniversalMachinePartBlockEntity part) { return isValidEnergyPart(part) ? endpoint(part) : null; }
    public <T> LazyOptional<T> getCapabilityForPart(UniversalMachinePartBlockEntity part, Capability<T> cap, @Nullable Direction side) {
        if (!isValidEnergyPart(part) || side != null && side != getPowerConnection().side()) return LazyOptional.empty();
        if (cap == ForgeCapabilities.ENERGY) return endpoint(part).forgePower.cast();
        if (cap == ModCapabilities.HBM_ENERGY_CONNECTOR || cap == ModCapabilities.HBM_ENERGY_RECEIVER) return endpoint(part).nativePower.cast();
        return LazyOptional.empty();
    }
    // The source core is not an electrical connection. Only the owned facade proxy exposes power.
    @Override public <T> LazyOptional<T> getCapability(Capability<T> cap, @Nullable Direction side) {
        if (cap == ForgeCapabilities.ENERGY || cap == ForgeCapabilities.FLUID_HANDLER || cap == ForgeCapabilities.ITEM_HANDLER
                || cap == ModCapabilities.HBM_ENERGY_CONNECTOR || cap == ModCapabilities.HBM_ENERGY_RECEIVER || cap == ModCapabilities.HBM_ENERGY_PROVIDER) return LazyOptional.empty();
        return super.getCapability(cap, side);
    }
    @Override public void invalidateCaps() { capsLive = false; generation++; if (port != null) port.invalidate(); port = null; super.invalidateCaps(); }
    @Override public void reviveCaps() { super.reviveCaps(); capsLive = true; generation++; port = null; refreshStructure(); }
    @Override public void onChunkUnloaded() { clientEffects(true); invalidateCaps(); super.onChunkUnloaded(); }
    @Override public void setRemoved() { clientEffects(true); super.setRemoved(); }

    private void changed(boolean sync) { setChanged(); if (sync) sendUpdate(); }
    private void sendUpdate() { if (level != null && !level.isClientSide) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS); }
    private void clientEffects(boolean stop) {
        if (level == null || !level.isClientSide) return;
        if (!attemptedEffects) {
            attemptedEffects = true;
            try {
                var helper = Class.forName("com.hbm_m.client.effect.HeaterElectricClientEffects");
                effectsTick = helper.getMethod("tick", BlockPos.class, boolean.class);
                effectsStop = helper.getMethod("stop", BlockPos.class);
            } catch (ReflectiveOperationException unavailable) { com.hbm_m.main.MainRegistry.LOGGER.warn("Electric heater client effects unavailable", unavailable); }
        }
        try { if (stop && effectsStop != null) effectsStop.invoke(null, worldPosition); else if (!stop && effectsTick != null) effectsTick.invoke(null, worldPosition, isActive() && isFacilityReady()); }
        catch (ReflectiveOperationException ignored) { }
    }
    @Override public AABB getRenderBoundingBox() { return new AABB(worldPosition.offset(-2, 0, -2), worldPosition.offset(3, 1, 3)); }
    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
    @Override public CompoundTag getUpdateTag() { return saveWithoutMetadata(); }
    @Override public void handleUpdateTag(CompoundTag tag) { load(tag); }
    @Override public void onDataPacket(net.minecraft.network.Connection connection, ClientboundBlockEntityDataPacket packet) {
        var tag = com.hbm_m.platform.PlatformHooks.getItemTag(packet);
        if (tag != null) load(tag);
    }
    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (quarantinedState != null) { tag.put(STATE_TAG, quarantinedState.copy()); return; }
        var state = new CompoundTag();
        state.putInt("version", STATE_VERSION); state.putInt("setting", setting);
        state.putLong("power", power); state.putLong("heat", heat); state.putLong("lastEpoch", lastEpoch);
        state.putBoolean("active", active); state.putBoolean("assembled", assemblyInitialized); state.putBoolean("recovery", legacyRecovery);
        state.putLong("receivedHE", receivedHE); state.putLong("consumedHE", consumedHE); state.putLong("generatedTU", generatedTU);
        state.putLong("pulledTU", pulledTU); state.putLong("pullLossTU", pullLossTU); state.putLong("lostTU", lostTU); state.putLong("exportedTU", exportedTU);
        tag.put(STATE_TAG, state);
    }
    @Override public void load(CompoundTag tag) {
        super.load(tag);
        // Captured raw capability views must not survive an in-place load/recovery.
        if (port != null) port.invalidate(); port = null; generation++;
        quarantinedState = null; active = false;
        if (!tag.contains(STATE_TAG)) {
            // Old modern saves had only a plain block. Optional imported source balances are recoverable, not a formation instruction.
            setting = Math.max(0, Math.min(10, tag.getInt("setting")));
            power = Math.max(0, Math.min(MAX_POWER, tag.contains("power") ? tag.getLong("power") : tag.getLong("energy")));
            heat = Math.max(0, tag.getLong("heatEnergy")); lastEpoch = Long.MIN_VALUE;
            receivedHE = power; consumedHE = generatedTU = pulledTU = pullLossTU = lostTU = exportedTU = 0;
            assemblyInitialized = false; legacyRecovery = true;
        } else if (validState(tag.get(STATE_TAG))) {
            var state = tag.getCompound(STATE_TAG);
            setting = state.getInt("setting"); power = state.getLong("power"); heat = state.getLong("heat"); lastEpoch = state.getLong("lastEpoch");
            assemblyInitialized = state.getBoolean("assembled"); legacyRecovery = state.getBoolean("recovery");
            active = state.getBoolean("active"); receivedHE = state.getLong("receivedHE"); consumedHE = state.getLong("consumedHE");
            generatedTU = state.getLong("generatedTU"); pulledTU = state.getLong("pulledTU"); pullLossTU = state.getLong("pullLossTU");
            lostTU = state.getLong("lostTU"); exportedTU = state.getLong("exportedTU");
            if (tag.getBoolean("heaterPortable")) { assemblyInitialized = true; legacyRecovery = false; active = false; }
        } else {
            quarantinedState = tag.get(STATE_TAG).copy();
            setting = 0; power = heat = receivedHE = consumedHE = generatedTU = pulledTU = pullLossTU = lostTU = exportedTU = 0;
            assemblyInitialized = false; legacyRecovery = true; lastEpoch = Long.MIN_VALUE;
        }
        lastConsumedHE = lastGeneratedTU = lastPulledTU = lastLostTU = 0;
        refreshStructure();
    }
    private static boolean validState(@Nullable Tag raw) {
        if (!(raw instanceof CompoundTag state) || !state.contains("version", Tag.TAG_INT) || state.getInt("version") != STATE_VERSION
                || !state.contains("setting", Tag.TAG_INT) || state.getInt("setting") < 0 || state.getInt("setting") > 10
                || !state.contains("lastEpoch", Tag.TAG_LONG) || state.getLong("lastEpoch") < 0 && state.getLong("lastEpoch") != Long.MIN_VALUE
                || !state.contains("active", Tag.TAG_BYTE) || !state.contains("assembled", Tag.TAG_BYTE) || !state.contains("recovery", Tag.TAG_BYTE)) return false;
        for (var field : List.of("power", "heat", "receivedHE", "consumedHE", "generatedTU", "pulledTU", "pullLossTU", "lostTU", "exportedTU"))
            if (!state.contains(field, Tag.TAG_LONG) || state.getLong(field) < 0) return false;
        for (var field : List.of("active", "assembled", "recovery"))
            if (state.getByte(field) != 0 && state.getByte(field) != 1) return false;
        return state.getLong("power") <= MAX_POWER;
    }
    public CompoundTag portableState() { var tag = saveWithoutMetadata(); tag.putBoolean("heaterPortable", true); return tag; }
}
