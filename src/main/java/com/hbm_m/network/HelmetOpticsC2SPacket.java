package com.hbm_m.network;

import com.hbm_m.armormod.item.NightVisionModItem;
import com.hbm_m.lib.RefStrings;
import dev.architectury.networking.NetworkManager.PacketContext;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

public record HelmetOpticsC2SPacket(boolean enabled) implements C2SPacket {
    public static final ResourceLocation ID = RefStrings.resourceLocation("helmet_optics");

    @Override public void write(FriendlyByteBuf buf) { buf.writeBoolean(enabled); }
    public static HelmetOpticsC2SPacket decode(FriendlyByteBuf buf) { return new HelmetOpticsC2SPacket(buf.readBoolean()); }
    public static void handle(HelmetOpticsC2SPacket input, PacketContext ctx) {
        ctx.queue(() -> {
            if (ctx.getPlayer() instanceof ServerPlayer player) NightVisionModItem.setEnabled(player, input.enabled());
        });
    }
    public void send() { ModPacketHandler.sendToServer(ID, this); }
}
