package com.hbm_m.network;
import com.hbm_m.inventory.menu.MachineOreSlopperMenu;
import dev.architectury.networking.NetworkManager.PacketContext;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
/** Recovery affects only the matching nearby open machine; never arbitrary remote fluid access. */
public record SlopperRecoveryC2SPacket(BlockPos pos,boolean paused) implements C2SPacket{
    public static final ResourceLocation ID=ResourceLocation.fromNamespaceAndPath("hbm_m","slopper_recovery");
    public static SlopperRecoveryC2SPacket decode(FriendlyByteBuf buffer){return new SlopperRecoveryC2SPacket(buffer.readBlockPos(),buffer.readBoolean());}
    @Override public void write(FriendlyByteBuf buffer){buffer.writeBlockPos(pos);buffer.writeBoolean(paused);}
    public static boolean apply(ServerPlayer player,BlockPos pos,boolean paused){if(!(player.containerMenu instanceof MachineOreSlopperMenu menu)||!menu.stillValid(player)||!menu.getBlockEntity().getBlockPos().equals(pos))return false;menu.getBlockEntity().setRecoveryPaused(paused);return menu.getBlockEntity().isRecoveryPaused()==paused;}
    public static void handle(SlopperRecoveryC2SPacket packet,PacketContext context){context.queue(()->{if(context.getPlayer() instanceof ServerPlayer player)apply(player,packet.pos,packet.paused);});}
    public static void send(BlockPos pos,boolean paused){ModPacketHandler.sendToServer(ID,new SlopperRecoveryC2SPacket(pos,paused));}
}
