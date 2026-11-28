package com.hbm_m.network;

import com.hbm_m.inventory.menu.RadioInstrumentMenu;
import com.hbm_m.lib.RefStrings;
import dev.architectury.networking.NetworkManager.PacketContext;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

public record RadioInstrumentPacket(int menu, int row, String a, String b, String c, String d, String e, int flags) implements C2SPacket {
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(RefStrings.MODID, "radio_instrument");
    public static RadioInstrumentPacket decode(FriendlyByteBuf buf) {
        return new RadioInstrumentPacket(buf.readVarInt(), buf.readUnsignedByte(), buf.readUtf(32), buf.readUtf(32),
                buf.readUtf(64), buf.readUtf(64), buf.readUtf(6), buf.readUnsignedByte());
    }
    @Override public void write(FriendlyByteBuf buf) {
        buf.writeVarInt(menu);
        buf.writeByte(row);
        buf.writeUtf(a, 32); buf.writeUtf(b, 32);
        buf.writeUtf(c, 64); buf.writeUtf(d, 64); buf.writeUtf(e, 6);
        buf.writeByte(flags);
    }
    public static void handle(RadioInstrumentPacket packet, PacketContext ctx) {
        ctx.queue(() -> {
            if (ctx.getPlayer() instanceof ServerPlayer player && player.containerMenu instanceof RadioInstrumentMenu menu
                    && menu.containerId == packet.menu)
                menu.apply(player, packet.row, packet.a, packet.b, packet.c, packet.d, packet.e, packet.flags);
        });
    }
}
