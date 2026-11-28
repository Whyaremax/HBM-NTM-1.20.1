package com.hbm_m.network;
import com.hbm_m.inventory.menu.MachineMixerMenu;
import dev.architectury.networking.NetworkManager.PacketContext;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
public record MachineMixerRecoveryC2SPacket(BlockPos pos,boolean paused) implements C2SPacket{
    public static final ResourceLocation ID=ResourceLocation.fromNamespaceAndPath("hbm_m","mixer_recovery");
    public static MachineMixerRecoveryC2SPacket decode(FriendlyByteBuf buffer){return new MachineMixerRecoveryC2SPacket(buffer.readBlockPos(),buffer.readBoolean());}@Override public void write(FriendlyByteBuf buffer){buffer.writeBlockPos(pos);buffer.writeBoolean(paused);}
    public static boolean apply(ServerPlayer player,BlockPos pos,boolean paused){return !player.isSpectator()&&player.containerMenu instanceof MachineMixerMenu menu&&menu.stillValid(player)&&menu.getBlockEntity().getBlockPos().equals(pos)&&menu.getBlockEntity().setRecoveryPaused(paused);}
    public static void handle(MachineMixerRecoveryC2SPacket packet,PacketContext context){context.queue(()->{if(context.getPlayer() instanceof ServerPlayer player)apply(player,packet.pos,packet.paused);});}public static void send(BlockPos pos,boolean paused){ModPacketHandler.sendToServer(ID,new MachineMixerRecoveryC2SPacket(pos,paused));}
}
