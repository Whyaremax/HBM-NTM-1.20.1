package com.hbm_m.network;

import com.hbm_m.inventory.menu.HeatExMenu;
import dev.architectury.networking.NetworkManager.PacketContext;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

/** Full bounded integer controls; vanilla menu-button packets only carry a signed byte. */
public record HeatExControlPacket(BlockPos pos, int setting, int value) implements C2SPacket {
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath("hbm_m", "heatex_control");
    public static HeatExControlPacket decode(FriendlyByteBuf buffer) { return new HeatExControlPacket(buffer.readBlockPos(), buffer.readVarInt(), buffer.readVarInt()); }
    @Override public void write(FriendlyByteBuf buffer) { buffer.writeBlockPos(pos); buffer.writeVarInt(setting); buffer.writeVarInt(value); }
    public static boolean apply(ServerPlayer player, BlockPos pos, int setting, int value) {
        boolean result=player.containerMenu instanceof HeatExMenu menu && menu.getBlockEntity().getBlockPos().equals(pos)
                && menu.applySetting(player, setting, value);
        if(Boolean.getBoolean("hbm_m.clientSmoke"))com.hbm_m.main.MainRegistry.LOGGER.info("HBM_HEATEX_CONTROL pos={} setting={} value={} accepted={} menu={} playerPos={}",pos,setting,value,result,player.containerMenu.getClass().getSimpleName(),player.position());
        return result;
    }
    public static void handle(HeatExControlPacket packet, PacketContext context) {
        context.queue(() -> { if (context.getPlayer() instanceof ServerPlayer player) apply(player, packet.pos, packet.setting, packet.value); });
    }
}
