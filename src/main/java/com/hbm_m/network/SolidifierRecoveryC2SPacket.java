package com.hbm_m.network;
import com.hbm_m.inventory.menu.SolidifierMenu;import dev.architectury.networking.NetworkManager.PacketContext;import net.minecraft.core.BlockPos;import net.minecraft.network.FriendlyByteBuf;import net.minecraft.resources.ResourceLocation;import net.minecraft.server.level.ServerPlayer;
/** An open matching source menu, not a remote arbitrary machine mutation. */
public record SolidifierRecoveryC2SPacket(BlockPos pos,boolean paused) implements C2SPacket{
 public static final ResourceLocation ID=ResourceLocation.fromNamespaceAndPath("hbm_m","solidifier_recovery");
 @Override public void write(FriendlyByteBuf b){b.writeBlockPos(pos);b.writeBoolean(paused);}public static SolidifierRecoveryC2SPacket decode(FriendlyByteBuf b){return new SolidifierRecoveryC2SPacket(b.readBlockPos(),b.readBoolean());}
 public static boolean apply(ServerPlayer player,BlockPos pos,boolean paused){return !player.isSpectator()&&player.containerMenu instanceof SolidifierMenu menu&&menu.stillValid(player)&&menu.getBlockEntity().getBlockPos().equals(pos)&&menu.getBlockEntity().setRecoveryPaused(paused);}
 public static void handle(SolidifierRecoveryC2SPacket p,PacketContext context){context.queue(()->{if(context.getPlayer() instanceof ServerPlayer player)apply(player,p.pos,p.paused);});}
 public static void send(BlockPos pos,boolean paused){ModPacketHandler.sendToServer(ID,new SolidifierRecoveryC2SPacket(pos,paused));}
}
