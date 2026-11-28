package com.hbm_m.network;

import com.hbm_m.item.protection.MiningHelmetItem;
import com.hbm_m.lib.RefStrings;
import dev.architectury.networking.NetworkManager.PacketContext;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

/** Absolute on/off intent; only the sending player's equipped helmet can change. */
public record MiningLampC2SPacket(boolean enabled) implements C2SPacket {
    public static final ResourceLocation ID = RefStrings.resourceLocation("mining_lamp");

    @Override public void write(FriendlyByteBuf buf) { buf.writeBoolean(enabled); }
    public static MiningLampC2SPacket decode(FriendlyByteBuf buf) { return new MiningLampC2SPacket(buf.readBoolean()); }
    public static void handle(MiningLampC2SPacket input, PacketContext ctx) {
        ctx.queue(() -> {
            if (ctx.getPlayer() instanceof ServerPlayer player) MiningHelmetItem.setLamp(player, input.enabled());
        });
    }
    public void send() { ModPacketHandler.sendToServer(ID, this); }
}
