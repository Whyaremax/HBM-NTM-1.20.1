package com.hbm_m.network.missile;

import com.hbm_m.client.missile.track.MissileTrackClient;
import com.hbm_m.missile.CustomMissileData;
import com.hbm_m.missile.track.MissileTrackPose;
import com.hbm_m.network.ModPacketHandler;
import com.hbm_m.network.S2CPacket;
import dev.architectury.networking.NetworkManager.PacketContext;
import net.minecraft.core.Direction;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

/** Chunk-independent authoritative missile pose, including custom airframe identity. */
public final class S2CMissileTrackPacket implements S2CPacket {
    public final int entityId;
    public final ResourceLocation dimensionId;
    public final double x;
    public final double y;
    public final double z;
    public final double vx;
    public final double vy;
    public final double vz;
    public final float yaw;
    public final float pitch;
    public final Direction launchFacing;
    public final ResourceLocation entityTypeId;
    public final ResourceLocation launchItemId;
    @Nullable public final CustomMissileData customMissile;
    public final float contrailScale;
    public final long worldTick;

    public S2CMissileTrackPacket(int entityId, ResourceLocation dimensionId, MissileTrackPose pose) {
        this(entityId, dimensionId, pose.x(), pose.y(), pose.z(), pose.vx(), pose.vy(), pose.vz(),
                pose.yaw(), pose.pitch(), pose.launchFacing(), pose.entityTypeId(), pose.launchItemId(),
                pose.customMissile(), pose.contrailScale(), pose.worldTick());
    }

    public S2CMissileTrackPacket(int entityId, ResourceLocation dimensionId,
                                 double x, double y, double z,
                                 double vx, double vy, double vz,
                                 float yaw, float pitch, Direction launchFacing,
                                 ResourceLocation entityTypeId, ResourceLocation launchItemId,
                                 @Nullable CustomMissileData customMissile,
                                 float contrailScale, long worldTick) {
        this.entityId = entityId;
        this.dimensionId = dimensionId;
        this.x = x;
        this.y = y;
        this.z = z;
        this.vx = vx;
        this.vy = vy;
        this.vz = vz;
        this.yaw = yaw;
        this.pitch = pitch;
        this.launchFacing = launchFacing;
        this.entityTypeId = entityTypeId;
        this.launchItemId = launchItemId;
        this.customMissile = customMissile;
        this.contrailScale = contrailScale;
        this.worldTick = worldTick;
    }

    public static S2CMissileTrackPacket decode(FriendlyByteBuf buf) {
        int entityId = buf.readVarInt();
        ResourceLocation dimensionId = buf.readResourceLocation();
        double x = buf.readDouble();
        double y = buf.readDouble();
        double z = buf.readDouble();
        double vx = buf.readDouble();
        double vy = buf.readDouble();
        double vz = buf.readDouble();
        float yaw = buf.readFloat();
        float pitch = buf.readFloat();
        Direction launchFacing = buf.readEnum(Direction.class);
        ResourceLocation entityTypeId = buf.readResourceLocation();
        ResourceLocation launchItemId = buf.readResourceLocation();
        CustomMissileData customMissile = readCustomMissile(buf);
        return new S2CMissileTrackPacket(entityId, dimensionId, x, y, z, vx, vy, vz,
                yaw, pitch, launchFacing, entityTypeId, launchItemId, customMissile,
                buf.readFloat(), buf.readLong());
    }

    @Override
    public void write(FriendlyByteBuf buf) {
        buf.writeVarInt(entityId);
        buf.writeResourceLocation(dimensionId);
        buf.writeDouble(x);
        buf.writeDouble(y);
        buf.writeDouble(z);
        buf.writeDouble(vx);
        buf.writeDouble(vy);
        buf.writeDouble(vz);
        buf.writeFloat(yaw);
        buf.writeFloat(pitch);
        buf.writeEnum(launchFacing);
        buf.writeResourceLocation(entityTypeId);
        buf.writeResourceLocation(launchItemId);
        writeCustomMissile(buf, customMissile);
        buf.writeFloat(contrailScale);
        buf.writeLong(worldTick);
    }

    public static void handle(S2CMissileTrackPacket msg, PacketContext context) {
        context.queue(() -> {
            MissileTrackClient.onTrack(msg);
            if (Boolean.getBoolean("hbm_m.missileTrackDebug")) {
                com.mojang.logging.LogUtils.getLogger().info(
                        "[MissileTrack] Client received track for entity {} at {}/{}/{} yaw={} pitch={}",
                        msg.entityId, (int) msg.x, (int) msg.y, (int) msg.z, (int) msg.yaw, (int) msg.pitch);
            }
        });
    }

    public static void sendTo(ServerPlayer player, S2CMissileTrackPacket packet) {
        ModPacketHandler.sendToPlayer(player, ModPacketHandler.MISSILE_TRACK, packet);
    }

    private static void writeCustomMissile(FriendlyByteBuf buf, @Nullable CustomMissileData data) {
        buf.writeBoolean(data != null);
        if (data == null) return;
        buf.writeResourceLocation(data.chip());
        buf.writeResourceLocation(data.warhead());
        buf.writeResourceLocation(data.fuselage());
        buf.writeBoolean(data.fins() != null);
        if (data.fins() != null) buf.writeResourceLocation(data.fins());
        buf.writeResourceLocation(data.thruster());
    }

    @Nullable
    private static CustomMissileData readCustomMissile(FriendlyByteBuf buf) {
        if (!buf.readBoolean()) return null;
        ResourceLocation chip = buf.readResourceLocation();
        ResourceLocation warhead = buf.readResourceLocation();
        ResourceLocation fuselage = buf.readResourceLocation();
        ResourceLocation fins = buf.readBoolean() ? buf.readResourceLocation() : null;
        ResourceLocation thruster = buf.readResourceLocation();
        return new CustomMissileData(chip, warhead, fuselage, fins, thruster);
    }
}
