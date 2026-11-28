package com.hbm_m.network;

import com.hbm_m.lib.RefStrings;
import com.hbm_m.powerarmor.WingFlight;
import dev.architectury.networking.NetworkManager.PacketContext;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

public record WingInputPacket(boolean enabled, boolean thrust, int forward, int strafe) implements C2SPacket {
    public static final ResourceLocation ID = RefStrings.resourceLocation("wing_input");

    @Override public void write(FriendlyByteBuf buffer) {
        buffer.writeBoolean(enabled);
        buffer.writeBoolean(thrust);
        buffer.writeByte(forward);
        buffer.writeByte(strafe);
    }

    public static WingInputPacket decode(FriendlyByteBuf buffer) {
        return new WingInputPacket(buffer.readBoolean(), buffer.readBoolean(), buffer.readByte(), buffer.readByte());
    }

    public static void handle(WingInputPacket packet, PacketContext context) {
        context.queue(() -> {
            if (context.getPlayer() instanceof ServerPlayer player)
                WingFlight.acceptInput(player, packet.enabled, packet.thrust, packet.forward, packet.strafe);
        });
    }

    public void send() { ModPacketHandler.sendToServer(ID, this); }
}
