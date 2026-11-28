package com.hbm_m.network;

import com.hbm_m.inventory.menu.MachinePurexMenu;
import dev.architectury.networking.NetworkManager.PacketContext;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

/** Resource-ID selection only through the matching live, nearby PUREX menu. */
public record SetPurexRecipeC2SPacket(BlockPos pos, @Nullable ResourceLocation recipeId) implements C2SPacket {
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath("hbm_m", "set_purex_recipe");
    public static SetPurexRecipeC2SPacket decode(FriendlyByteBuf buffer) {
        return new SetPurexRecipeC2SPacket(buffer.readBlockPos(), buffer.readBoolean() ? buffer.readResourceLocation() : null);
    }
    @Override public void write(FriendlyByteBuf buffer) {
        buffer.writeBlockPos(pos); buffer.writeBoolean(recipeId != null);
        if (recipeId != null) buffer.writeResourceLocation(recipeId);
    }
    public static boolean apply(ServerPlayer player, BlockPos pos, @Nullable ResourceLocation recipeId) {
        if (!(player.containerMenu instanceof MachinePurexMenu menu) || !menu.stillValid(player)
                || !menu.getBlockEntity().getBlockPos().equals(pos)) return false;
        var be = menu.getBlockEntity();
        if (recipeId != null && be.getAvailableRecipes().stream().noneMatch(recipe -> recipe.getId().equals(recipeId))) return false;
        boolean accepted = be.setSelectedRecipeId(recipeId);
        if (!accepted && player.connection != null) player.displayClientMessage(Component.translatable("gui.hbm_m.purex.selection_blocked"), true);
        return accepted;
    }
    public static void handle(SetPurexRecipeC2SPacket message, PacketContext context) {
        context.queue(() -> { if (context.getPlayer() instanceof ServerPlayer player) apply(player, message.pos, message.recipeId); });
    }
    public static void send(BlockPos pos, @Nullable ResourceLocation recipeId) {
        ModPacketHandler.sendToServer(ID, new SetPurexRecipeC2SPacket(pos, recipeId));
    }
}
