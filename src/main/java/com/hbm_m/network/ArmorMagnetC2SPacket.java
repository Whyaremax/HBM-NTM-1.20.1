package com.hbm_m.network;

import com.hbm_m.armormod.item.ArmorMagnetItem;
import com.hbm_m.lib.RefStrings;
import dev.architectury.networking.NetworkManager.PacketContext;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

public record ArmorMagnetC2SPacket() implements C2SPacket {
    public static final ResourceLocation ID = RefStrings.resourceLocation("armor_magnet_toggle");
    @Override public void write(FriendlyByteBuf buf) {}
    public static ArmorMagnetC2SPacket decode(FriendlyByteBuf buf) { return new ArmorMagnetC2SPacket(); }

    public static void handle(ArmorMagnetC2SPacket input, PacketContext ctx) {
        ctx.queue(() -> {
            if (ctx.getPlayer() instanceof ServerPlayer player) ArmorMagnetItem.toggle(player);
        });
    }

    public void send() { ModPacketHandler.sendToServer(ID, this); }
}
