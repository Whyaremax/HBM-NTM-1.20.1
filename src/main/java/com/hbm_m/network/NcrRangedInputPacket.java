package com.hbm_m.network;

import com.hbm_m.lib.RefStrings;
import com.hbm_m.powerarmor.NcrRanged;
import dev.architectury.networking.NetworkManager.PacketContext;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

public record NcrRangedInputPacket(boolean guided) implements C2SPacket {
    public static final ResourceLocation ID = RefStrings.resourceLocation("ncr_ranged_input");

    @Override public void write(FriendlyByteBuf buf) { buf.writeBoolean(guided); }

    public static NcrRangedInputPacket decode(FriendlyByteBuf buf) { return new NcrRangedInputPacket(buf.readBoolean()); }

    public static void handle(NcrRangedInputPacket packet, PacketContext context) {
        context.queue(() -> {
            if (context.getPlayer() instanceof ServerPlayer player) NcrRanged.fire(player, packet.guided);
        });
    }

    public static void send(boolean guided) { ModPacketHandler.sendToServer(ID, new NcrRangedInputPacket(guided)); }
}
