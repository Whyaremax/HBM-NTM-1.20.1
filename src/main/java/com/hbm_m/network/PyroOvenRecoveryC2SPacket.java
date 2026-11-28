package com.hbm_m.network;
import com.hbm_m.inventory.menu.MachinePyroOvenMenu;
import dev.architectury.networking.NetworkManager.PacketContext;
import net.minecraft.core.BlockPos;import net.minecraft.network.FriendlyByteBuf;import net.minecraft.resources.ResourceLocation;import net.minecraft.server.level.ServerPlayer;
/** Recovery never changes fluid identity or bypasses the current physical menu. */
public record PyroOvenRecoveryC2SPacket(BlockPos pos,boolean paused) implements C2SPacket{
 public static final ResourceLocation ID=ResourceLocation.fromNamespaceAndPath("hbm_m","pyrooven_recovery");
 public static PyroOvenRecoveryC2SPacket decode(FriendlyByteBuf b){return new PyroOvenRecoveryC2SPacket(b.readBlockPos(),b.readBoolean());}
 @Override public void write(FriendlyByteBuf b){b.writeBlockPos(pos);b.writeBoolean(paused);}
 public static boolean apply(ServerPlayer player,BlockPos pos,boolean paused){return !player.isSpectator()&&player.containerMenu instanceof MachinePyroOvenMenu menu&&menu.stillValid(player)&&menu.getBlockEntity().getBlockPos().equals(pos)&&menu.getBlockEntity().setRecoveryPaused(paused);}
 public static void handle(PyroOvenRecoveryC2SPacket p,PacketContext c){c.queue(()->{if(c.getPlayer() instanceof ServerPlayer player)apply(player,p.pos,p.paused);});}
 public static void send(BlockPos pos,boolean paused){ModPacketHandler.sendToServer(ID,new PyroOvenRecoveryC2SPacket(pos,paused));}
}
