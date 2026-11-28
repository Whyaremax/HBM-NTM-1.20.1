package com.hbm_m.network;

import com.hbm_m.lib.RefStrings;
import com.hbm_m.powerarmor.RemnantMelee;
import dev.architectury.networking.NetworkManager.PacketContext;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

public record RemnantMeleeInputPacket(boolean heavy) implements C2SPacket {
    public static final ResourceLocation ID = RefStrings.resourceLocation("remnant_melee_input");
    @Override public void write(FriendlyByteBuf buf) { buf.writeBoolean(heavy); }
    public static RemnantMeleeInputPacket decode(FriendlyByteBuf buf) { return new RemnantMeleeInputPacket(buf.readBoolean()); }

    public static void handle(RemnantMeleeInputPacket packet, PacketContext context) {
        context.queue(() -> {
            if (context.getPlayer() instanceof ServerPlayer player) RemnantMelee.accept(player, packet.heavy);
        });
    }

    public static void send(boolean heavy) { ModPacketHandler.sendToServer(ID, new RemnantMeleeInputPacket(heavy)); }
}
