package com.hbm_m.network;

import com.hbm_m.inventory.menu.FusionPlasmaForgeMenu;
import dev.architectury.networking.NetworkManager.PacketContext;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

/** Menu-bound resource IDs only; no client-supplied recipe, booster, heat or paid-work data. */
public record FusionPlasmaForgeControlC2SPacket(BlockPos pos,boolean recovery,@Nullable ResourceLocation recipe,boolean paused) implements C2SPacket {
    public static final ResourceLocation ID=ResourceLocation.fromNamespaceAndPath("hbm_m","fusion_plasma_forge_control");
    public static FusionPlasmaForgeControlC2SPacket decode(FriendlyByteBuf buffer){var pos=buffer.readBlockPos();boolean recovery=buffer.readBoolean();var recipe=buffer.readBoolean()?buffer.readResourceLocation():null;return new FusionPlasmaForgeControlC2SPacket(pos,recovery,recipe,buffer.readBoolean());}
    @Override public void write(FriendlyByteBuf buffer){buffer.writeBlockPos(pos);buffer.writeBoolean(recovery);buffer.writeBoolean(recipe!=null);if(recipe!=null)buffer.writeResourceLocation(recipe);buffer.writeBoolean(paused);}
    public static boolean apply(ServerPlayer player,BlockPos pos,boolean recovery,@Nullable ResourceLocation recipe,boolean paused){
        if(player.isSpectator()||!(player.containerMenu instanceof FusionPlasmaForgeMenu menu)||!menu.stillValid(player)||!menu.getBlockEntity().getBlockPos().equals(pos))return false;
        var be=menu.getBlockEntity();if(recovery)return recipe==null&&be.setRecoveryPaused(paused);
        return (recipe==null||be.getAvailableRecipes().stream().anyMatch(row->row.getId().equals(recipe)))&&be.setSelectedRecipeId(recipe);
    }
    public static void handle(FusionPlasmaForgeControlC2SPacket packet,PacketContext context){context.queue(()->{if(context.getPlayer() instanceof ServerPlayer player)apply(player,packet.pos,packet.recovery,packet.recipe,packet.paused);});}
    public static void select(BlockPos pos,@Nullable ResourceLocation recipe){ModPacketHandler.sendToServer(ID,new FusionPlasmaForgeControlC2SPacket(pos,false,recipe,false));}
    public static void recovery(BlockPos pos,boolean paused){ModPacketHandler.sendToServer(ID,new FusionPlasmaForgeControlC2SPacket(pos,true,null,paused));}
}
