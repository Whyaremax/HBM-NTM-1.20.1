package com.hbm_m.network;

import com.hbm_m.lib.RefStrings;
import com.hbm_m.powerarmor.DntRocketFlight;
import dev.architectury.networking.NetworkManager.PacketContext;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

/** Only directional intent, not velocity, equipment, power or a target player ID. */
public record DntRocketInputPacket(boolean active, boolean enabled, boolean boost, int drive) implements C2SPacket {
    public static final ResourceLocation ID = RefStrings.resourceLocation("dnt_rocket_input");

    @Override public void write(FriendlyByteBuf buf) {
        int flags = (active ? 1 : 0) | (enabled ? 2 : 0) | (boost ? 4 : 0);
        buf.writeByte(flags);
        buf.writeByte(drive);
    }

    public static DntRocketInputPacket decode(FriendlyByteBuf buf) {
        int flags = buf.readUnsignedByte();
        int drive = buf.readByte();
        return new DntRocketInputPacket((flags & 1) != 0, (flags & 2) != 0, (flags & 4) != 0, drive);
    }

    public static void handle(DntRocketInputPacket packet, PacketContext context) {
        context.queue(() -> {
            if (context.getPlayer() instanceof ServerPlayer player) {
                if (packet.active) DntRocketFlight.acceptInput(player, packet.enabled, packet.boost, packet.drive);
                else DntRocketFlight.stop(player);
            }
        });
    }

    public void send() { ModPacketHandler.sendToServer(ID, this); }
}
