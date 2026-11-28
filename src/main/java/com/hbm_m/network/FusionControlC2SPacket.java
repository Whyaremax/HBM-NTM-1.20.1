package com.hbm_m.network;
import com.hbm_m.inventory.menu.FusionTorusMenu;
import com.hbm_m.inventory.menu.FusionKlystronMenu;
import dev.architectury.networking.NetworkManager.PacketContext;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;
/** Strictly menu-bound controls: resource-ID selection and bounded heating target, never client-written state. */
public record FusionControlC2SPacket(BlockPos pos,int action,long value,@Nullable ResourceLocation recipe) implements C2SPacket{
    public static final ResourceLocation ID=ResourceLocation.fromNamespaceAndPath("hbm_m","fusion_control");
    public static final int RECIPE=0,TORUS_RECOVERY=1,KLYSTRON_TARGET=2,KLYSTRON_RECOVERY=3;
    public static FusionControlC2SPacket decode(FriendlyByteBuf buffer){return new FusionControlC2SPacket(buffer.readBlockPos(),buffer.readUnsignedByte(),buffer.readLong(),buffer.readBoolean()?buffer.readResourceLocation():null);}
    @Override public void write(FriendlyByteBuf buffer){buffer.writeBlockPos(pos);buffer.writeByte(action);buffer.writeLong(value);buffer.writeBoolean(recipe!=null);if(recipe!=null)buffer.writeResourceLocation(recipe);}
    public static boolean apply(ServerPlayer player,BlockPos pos,int action,long value,@Nullable ResourceLocation recipe){
        if(player.isSpectator())return false;
        if(player.containerMenu instanceof FusionTorusMenu menu&&menu.stillValid(player)&&menu.getBlockEntity().getBlockPos().equals(pos)){
            if(action==RECIPE&&(recipe==null||menu.getBlockEntity().getAvailableRecipes().stream().anyMatch(row->row.id().equals(recipe))))return menu.getBlockEntity().setSelectedRecipeId(recipe);
            if(action==TORUS_RECOVERY&&(value==0||value==1))return menu.getBlockEntity().setRecoveryPaused(value==1);
        }else if(player.containerMenu instanceof FusionKlystronMenu menu&&menu.stillValid(player)&&menu.getBlockEntity().getBlockPos().equals(pos)){
            if(action==KLYSTRON_TARGET&&value>=0&&value<=1_000_000)return menu.getBlockEntity().setOutputTarget(value);
            if(action==KLYSTRON_RECOVERY&&(value==0||value==1))return menu.getBlockEntity().setRecoveryPaused(value==1);
        }return false;
    }
    public static void handle(FusionControlC2SPacket packet,PacketContext context){context.queue(()->{if(context.getPlayer() instanceof ServerPlayer player)apply(player,packet.pos,packet.action,packet.value,packet.recipe);});}
    public static void send(BlockPos pos,int action,long value,@Nullable ResourceLocation recipe){ModPacketHandler.sendToServer(ID,new FusionControlC2SPacket(pos,action,value,recipe));}
}
