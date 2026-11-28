package com.hbm_m.network;

import com.hbm_m.lib.RefStrings;
import com.hbm_m.powerarmor.LunarJetpackFlight;
import dev.architectury.networking.NetworkManager.PacketContext;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

/** Held intent only; the authenticated sender never supplies velocity, position, or charge. */
public record LunarJetpackInputPacket(boolean held) implements C2SPacket {
    public static final ResourceLocation ID = RefStrings.resourceLocation("lunar_jetpack_input");

    @Override public void write(FriendlyByteBuf buf) { buf.writeBoolean(held); }
    public static LunarJetpackInputPacket decode(FriendlyByteBuf buf) { return new LunarJetpackInputPacket(buf.readBoolean()); }

    public static void handle(LunarJetpackInputPacket packet, PacketContext context) {
        context.queue(() -> {
            if (context.getPlayer() instanceof ServerPlayer player) LunarJetpackFlight.acceptInput(player, packet.held());
        });
    }

    public static void send(boolean held) {
        ModPacketHandler.sendToServer(ID, new LunarJetpackInputPacket(held));
    }
}
