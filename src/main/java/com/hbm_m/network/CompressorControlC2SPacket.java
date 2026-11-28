package com.hbm_m.network;

import com.hbm_m.inventory.menu.MachineCompressorMenu;
import dev.architectury.networking.NetworkManager.PacketContext;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

/** Explicit pressure/recovery commands; matching open menu, identity and distance are mandatory. */
public record CompressorControlC2SPacket(BlockPos pos,int action,int value) implements C2SPacket {
    public static final ResourceLocation ID=ResourceLocation.fromNamespaceAndPath("hbm_m","compressor_control");
    public static final int PRESSURE=0,RECOVERY=1;
    public static CompressorControlC2SPacket decode(FriendlyByteBuf buffer){return new CompressorControlC2SPacket(buffer.readBlockPos(),buffer.readUnsignedByte(),buffer.readUnsignedByte());}
    @Override public void write(FriendlyByteBuf buffer){buffer.writeBlockPos(pos);buffer.writeByte(action);buffer.writeByte(value);}
    public static boolean apply(ServerPlayer player,BlockPos pos,int action,int value){
        if(!(player.containerMenu instanceof MachineCompressorMenu menu)||!menu.stillValid(player)||!menu.getBlockEntity().getBlockPos().equals(pos))return false;
        if(action==PRESSURE&&value>=0&&value<=4)return menu.getBlockEntity().setInputPressure(value);
        if(action==RECOVERY&&(value==0||value==1))return menu.getBlockEntity().setRecoveryPaused(value==1);
        return false;
    }
    public static void handle(CompressorControlC2SPacket packet,PacketContext context){context.queue(()->{if(context.getPlayer() instanceof ServerPlayer player)apply(player,packet.pos,packet.action,packet.value);});}
    public static void send(BlockPos pos,int action,int value){ModPacketHandler.sendToServer(ID,new CompressorControlC2SPacket(pos,action,value));}
}
