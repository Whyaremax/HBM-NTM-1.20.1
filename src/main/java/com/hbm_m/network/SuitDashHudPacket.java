package com.hbm_m.network;

import com.hbm_m.client.overlay.SuitDashOverlay;
import com.hbm_m.lib.RefStrings;
import dev.architectury.networking.NetworkManager.PacketContext;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

public record SuitDashHudPacket(int charges, int stamina) implements S2CPacket {
    public static final ResourceLocation ID = RefStrings.resourceLocation("suit_dash_hud");

    @Override public void write(FriendlyByteBuf buf) { buf.writeByte(charges); buf.writeByte(stamina); }
    public static SuitDashHudPacket decode(FriendlyByteBuf buf) { return new SuitDashHudPacket(buf.readUnsignedByte(), buf.readUnsignedByte()); }
    public static void handle(SuitDashHudPacket packet, PacketContext ctx) {
        ctx.queue(() -> SuitDashOverlay.sync(packet.charges, packet.stamina));
    }
}
