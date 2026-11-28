package com.hbm_m.network;

import com.hbm_m.inventory.menu.RBMKControlMenu;
import com.hbm_m.lib.RefStrings;
import dev.architectury.networking.NetworkManager.PacketContext;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

/** Applies one complete temperature curve to the rod in the player's open menu. */
public record RBMKControlCurvePacket(int menuId, int curve, int coldRod, int hotRod, int coldHeat, int hotHeat) implements C2SPacket {
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(RefStrings.MODID, "rbmk_control_curve");

    public static RBMKControlCurvePacket decode(FriendlyByteBuf buf) {
        return new RBMKControlCurvePacket(buf.readVarInt(), buf.readVarInt(), buf.readVarInt(),
                buf.readVarInt(), buf.readVarInt(), buf.readVarInt());
    }

    @Override public void write(FriendlyByteBuf buf) {
        buf.writeVarInt(menuId);
        buf.writeVarInt(curve);
        buf.writeVarInt(coldRod);
        buf.writeVarInt(hotRod);
        buf.writeVarInt(coldHeat);
        buf.writeVarInt(hotHeat);
    }

    public static void handle(RBMKControlCurvePacket packet, PacketContext ctx) {
        ctx.queue(() -> {
            if (ctx.getPlayer() instanceof ServerPlayer player && player.containerMenu instanceof RBMKControlMenu menu
                    && menu.containerId == packet.menuId)
                menu.applyCurve(player, packet.curve, packet.coldRod, packet.hotRod, packet.coldHeat, packet.hotHeat);
        });
    }
}
