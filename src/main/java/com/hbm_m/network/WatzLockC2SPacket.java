package com.hbm_m.network;
import com.hbm_m.inventory.menu.WatzMenu;
import dev.architectury.networking.NetworkManager.PacketContext;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
/** The original pellet-kind IO lock, not a remote reactor/pump power switch. */
public record WatzLockC2SPacket(BlockPos pos,boolean locked) implements C2SPacket {
    public static final ResourceLocation ID=ResourceLocation.fromNamespaceAndPath("hbm_m","watz_lock");
    public static WatzLockC2SPacket decode(FriendlyByteBuf buffer){return new WatzLockC2SPacket(buffer.readBlockPos(),buffer.readBoolean());}
    @Override public void write(FriendlyByteBuf buffer){buffer.writeBlockPos(pos);buffer.writeBoolean(locked);}
    public static boolean apply(ServerPlayer player,BlockPos pos,boolean locked){if(!(player.containerMenu instanceof WatzMenu menu)||!menu.stillValid(player)||!menu.getBlockEntity().getBlockPos().equals(pos))return false;menu.getBlockEntity().setLocked(locked);return menu.getBlockEntity().isLocked()==locked;}
    public static void handle(WatzLockC2SPacket packet,PacketContext context){context.queue(()->{if(context.getPlayer() instanceof ServerPlayer player)apply(player,packet.pos,packet.locked);});}
    public static void send(BlockPos pos,boolean locked){ModPacketHandler.sendToServer(ID,new WatzLockC2SPacket(pos,locked));}
}
