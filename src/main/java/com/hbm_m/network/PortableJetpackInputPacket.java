package com.hbm_m.network;

import com.hbm_m.lib.RefStrings;
import com.hbm_m.powerarmor.PortableJetpackFlight;
import dev.architectury.networking.NetworkManager.PacketContext;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

public record PortableJetpackInputPacket(boolean enabled, boolean held) implements C2SPacket {
    public static final ResourceLocation ID = RefStrings.resourceLocation("portable_jetpack_input");
    @Override public void write(FriendlyByteBuf buf) { buf.writeBoolean(enabled); buf.writeBoolean(held); }
    public static PortableJetpackInputPacket decode(FriendlyByteBuf buf) { return new PortableJetpackInputPacket(buf.readBoolean(), buf.readBoolean()); }
    public static void handle(PortableJetpackInputPacket packet, PacketContext context) {
        context.queue(() -> {
            if (context.getPlayer() instanceof ServerPlayer player) PortableJetpackFlight.acceptInput(player, packet.enabled, packet.held);
        });
    }
    public void send() { ModPacketHandler.sendToServer(ID, this); }
}
