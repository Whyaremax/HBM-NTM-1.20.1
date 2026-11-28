package com.hbm_m.network;

import com.hbm_m.client.overlay.LifeExtenderOverlay;
import com.hbm_m.lib.RefStrings;
import dev.architectury.networking.NetworkManager.PacketContext;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

public record LifeExtenderHudPacket(int tenths) implements S2CPacket {
    public static final ResourceLocation ID = RefStrings.resourceLocation("life_extender_hud");

    @Override public void write(FriendlyByteBuf buf) { buf.writeShort(tenths); }
    public static LifeExtenderHudPacket decode(FriendlyByteBuf buf) { return new LifeExtenderHudPacket(buf.readShort()); }
    public static void handle(LifeExtenderHudPacket packet, PacketContext context) {
        context.queue(() -> LifeExtenderOverlay.sync(packet.tenths));
    }
}
