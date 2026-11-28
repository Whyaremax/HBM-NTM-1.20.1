package com.hbm_m.network;

import com.hbm_m.lib.RefStrings;
import com.hbm_m.powerarmor.RemnantMelee.Move;
import com.hbm_m.powerarmor.render.RemnantMeleeClient;
import dev.architectury.networking.NetworkManager.PacketContext;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

/** Accepted swing only; the client never predicts a hit or sets its own equipment. */
public record RemnantMeleeMotionPacket(Move move) implements S2CPacket {
    public static final ResourceLocation ID = RefStrings.resourceLocation("remnant_melee_motion");
    @Override public void write(FriendlyByteBuf buf) { buf.writeEnum(move); }
    public static RemnantMeleeMotionPacket decode(FriendlyByteBuf buf) { return new RemnantMeleeMotionPacket(buf.readEnum(Move.class)); }
    public static void handle(RemnantMeleeMotionPacket packet, PacketContext context) {
        context.queue(() -> RemnantMeleeClient.acceptMotion(packet.move));
    }
}
