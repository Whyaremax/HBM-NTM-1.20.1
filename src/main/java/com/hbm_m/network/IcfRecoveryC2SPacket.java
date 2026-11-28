package com.hbm_m.network;
import com.hbm_m.inventory.menu.IcfMenu;
import com.hbm_m.inventory.menu.IcfPressMenu;
import dev.architectury.networking.NetworkManager.PacketContext;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
/** Source-state recovery only, authenticated against the exact currently open controller menu. */
public record IcfRecoveryC2SPacket(BlockPos pos,boolean paused) implements C2SPacket{
    public static final ResourceLocation ID=ResourceLocation.fromNamespaceAndPath("hbm_m","icf_recovery");
    public static IcfRecoveryC2SPacket decode(FriendlyByteBuf buffer){return new IcfRecoveryC2SPacket(buffer.readBlockPos(),buffer.readBoolean());}@Override public void write(FriendlyByteBuf buffer){buffer.writeBlockPos(pos);buffer.writeBoolean(paused);}
    public static boolean apply(ServerPlayer player,BlockPos pos,boolean paused){if(player.isSpectator())return false;if(player.containerMenu instanceof IcfMenu menu&&menu.stillValid(player)&&menu.getBlockEntity().getBlockPos().equals(pos))return menu.getBlockEntity().setRecoveryPaused(paused);if(player.containerMenu instanceof IcfPressMenu menu&&menu.stillValid(player)&&menu.getBlockEntity().getBlockPos().equals(pos))return menu.getBlockEntity().setRecoveryPaused(paused);return false;}
    public static void handle(IcfRecoveryC2SPacket packet,PacketContext context){context.queue(()->{if(context.getPlayer() instanceof ServerPlayer player)apply(player,packet.pos,packet.paused);});}public static void send(BlockPos pos,boolean paused){ModPacketHandler.sendToServer(ID,new IcfRecoveryC2SPacket(pos,paused));}
}
