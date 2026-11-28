package com.hbm_m.network;

import com.hbm_m.lib.RefStrings;
import com.hbm_m.powerarmor.SuitDash;
import dev.architectury.networking.NetworkManager.PacketContext;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

public record SuitDashInputPacket(int forward, int strafe) implements C2SPacket {
    public static final ResourceLocation ID = RefStrings.resourceLocation("suit_dash_input");

    @Override public void write(FriendlyByteBuf buf) { buf.writeByte(forward); buf.writeByte(strafe); }
    public static SuitDashInputPacket decode(FriendlyByteBuf buf) { return new SuitDashInputPacket(buf.readByte(), buf.readByte()); }
    public static void handle(SuitDashInputPacket packet, PacketContext ctx) {
        ctx.queue(() -> {
            if (ctx.getPlayer() instanceof ServerPlayer player) SuitDash.tryDash(player, packet.forward, packet.strafe);
        });
    }
    public void send() { ModPacketHandler.sendToServer(ID, this); }
}
