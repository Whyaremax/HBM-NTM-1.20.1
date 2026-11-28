package com.hbm_m.entity.missile;

import java.util.List;
import java.util.Comparator;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.Containers;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.SoyuzCapsuleBlockEntity;
import com.hbm_m.blockentity.machines.SoyuzLauncherBlockEntity;
import com.hbm_m.server.soyuz.SoyuzFlightSavedData;

/**
 * Server-authoritative Soyuz cargo return. It keeps its target chunk loaded,
 * persists across restart, and turns into a nineteen-slot capsule inventory on
 * touchdown. A deployment ledger prevents recovered cargo or rockets from being
 * duplicated if an entity is restored more than once.
 */
public class SoyuzCapsuleEntity extends Entity {

    private static final double DESCENT_SPEED = 0.6D;
    private static final int CHUNK_TICKET_RADIUS = 2;
    private static final TicketType<UUID> CHUNK_TICKET = TicketType.create(
            "hbm_m_soyuz_capsule", Comparator.comparing(UUID::toString));

    private final NonNullList<ItemStack> payload = NonNullList.withSize(18, ItemStack.EMPTY);
    private ChunkPos loadedChunk;
    private UUID flightId;

    public SoyuzCapsuleEntity(EntityType<? extends SoyuzCapsuleEntity> type, Level level) {
        super(type, level);
        this.noCulling = true;
    }

    public void setPayload(List<ItemStack> items) {
        for (int i = 0; i < items.size() && i < payload.size(); i++) {
            payload.set(i, items.get(i).copy());
        }
    }

    public void setFlightId(UUID flightId) {
        this.flightId = flightId;
    }

    public UUID getFlightId() {
        return flightId == null ? getUUID() : flightId;
    }

    @Override
    public void tick() {
        super.tick();

        setDeltaMovement(0.0D, -DESCENT_SPEED, 0.0D);
        move(MoverType.SELF, getDeltaMovement());

        if (level().isClientSide) {
            return;
        }

        ServerLevel server = (ServerLevel) level();
        UUID durableFlightId = getFlightId();
        SoyuzFlightSavedData flights = SoyuzFlightSavedData.get(server.getServer());
        flights.ensureCapsule(server, durableFlightId, this);
        if (!flights.permits(durableFlightId, getUUID(), SoyuzFlightSavedData.Phase.CAPSULE_DESCENT)) {
            releaseChunkTicket();
            discard();
            return;
        }
        updateChunkTicket();
        if ((tickCount % 20) == 0) flights.snapshot(server, durableFlightId, this);

        if (this.onGround() || getY() < level().getMinBuildHeight()) {
            if (!flights.claimDeployment(server, durableFlightId, getUUID())) {
                releaseChunkTicket();
                discard();
                return;
            }
            if (!placeLandingCapsule(server)) dropLandingContents();
            flights.complete(server, durableFlightId);
            releaseChunkTicket();
            this.discard();
        }
    }

    private boolean placeLandingCapsule(ServerLevel server) {
        BlockPos landingPos = findLandingPos(server);
        if (landingPos == null || !server.setBlockAndUpdate(
                landingPos, ModBlocks.SOYUZ_CAPSULE.get().defaultBlockState())) {
            return false;
        }
        if (!(server.getBlockEntity(landingPos) instanceof SoyuzCapsuleBlockEntity capsule)) {
            server.destroyBlock(landingPos, false);
            return false;
        }
        capsule.storeLandingCargo(payload);
        return true;
    }

    private BlockPos findLandingPos(ServerLevel server) {
        int y = Math.max(server.getMinBuildHeight(), (int) Math.floor(getY()));
        BlockPos base = BlockPos.containing(getX(), y, getZ());
        for (int offset = 0; offset <= 4; offset++) {
            BlockPos candidate = base.above(offset);
            if (server.isInWorldBounds(candidate)
                    && server.getBlockState(candidate).canBeReplaced()) {
                return candidate;
            }
        }
        return null;
    }

    private void dropLandingContents() {
        for (ItemStack stack : payload) {
            if (!stack.isEmpty()) {
                Containers.dropItemStack(level(), getX(), getY(), getZ(), stack.copy());
            }
        }
        Containers.dropItemStack(level(), getX(), getY(), getZ(),
                new ItemStack(SoyuzLauncherBlockEntity.rocketItem()));
    }

    private void updateChunkTicket() {
        if (!(level() instanceof ServerLevel server)) return;
        ChunkPos current = chunkPosition();
        if (current.equals(loadedChunk)) return;
        if (loadedChunk != null) {
            server.getChunkSource().removeRegionTicket(
                    CHUNK_TICKET, loadedChunk, CHUNK_TICKET_RADIUS, getUUID());
        }
        loadedChunk = current;
        server.getChunkSource().addRegionTicket(
                CHUNK_TICKET, loadedChunk, CHUNK_TICKET_RADIUS, getUUID());
    }

    private void releaseChunkTicket() {
        if (loadedChunk != null && level() instanceof ServerLevel server) {
            server.getChunkSource().removeRegionTicket(
                    CHUNK_TICKET, loadedChunk, CHUNK_TICKET_RADIUS, getUUID());
            loadedChunk = null;
        }
    }

    @Override
    protected void defineSynchedData() {
    }

    @Override
    public void onAddedToWorld() {
        super.onAddedToWorld();
        if (level() instanceof ServerLevel server) {
            UUID durableFlightId = getFlightId();
            SoyuzFlightSavedData flights = SoyuzFlightSavedData.get(server.getServer());
            flights.ensureCapsule(server, durableFlightId, this);
            if (!flights.permits(durableFlightId, getUUID(),
                    SoyuzFlightSavedData.Phase.CAPSULE_DESCENT)) {
                discard();
                return;
            }
            updateChunkTicket();
        }
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.hasUUID("flightId")) flightId = tag.getUUID("flightId");
        ListTag list = tag.getList("payload", 10);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag itemTag = list.getCompound(i);
            int slot = itemTag.getInt("Slot");
            if (slot >= 0 && slot < payload.size()) {
                payload.set(slot, ItemStack.of(itemTag));
            }
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        if (flightId != null) tag.putUUID("flightId", flightId);
        ListTag list = new ListTag();
        for (int i = 0; i < payload.size(); i++) {
            ItemStack stack = payload.get(i);
            if (!stack.isEmpty()) {
                CompoundTag itemTag = new CompoundTag();
                itemTag.putInt("Slot", i);
                stack.save(itemTag);
                list.add(itemTag);
            }
        }
        tag.put("payload", list);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 500_000.0D * 500_000.0D;
    }

    @Override
    public boolean fireImmune() {
        return true;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public void remove(RemovalReason reason) {
        releaseChunkTicket();
        super.remove(reason);
    }
}
