package com.hbm_m.network;

import com.hbm_m.inventory.menu.MachineChemicalFactoryMenu;
import dev.architectury.networking.NetworkManager.PacketContext;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

/** Lane selection is authoritative only while the matching nearby menu is open. */
public record SetChemicalFactoryRecipeC2SPacket(BlockPos pos, int lane, @Nullable ResourceLocation recipeId) implements C2SPacket {
    public static SetChemicalFactoryRecipeC2SPacket decode(FriendlyByteBuf buf) {
        return new SetChemicalFactoryRecipeC2SPacket(buf.readBlockPos(), buf.readVarInt(),
                buf.readBoolean() ? buf.readResourceLocation() : null);
    }
    @Override public void write(FriendlyByteBuf buf) {
        buf.writeBlockPos(pos); buf.writeVarInt(lane); buf.writeBoolean(recipeId != null);
        if (recipeId != null) buf.writeResourceLocation(recipeId);
    }
    public static boolean apply(ServerPlayer player, BlockPos pos, int lane, @Nullable ResourceLocation recipeId) {
        if (lane < 0 || lane >= 4 || !(player.containerMenu instanceof MachineChemicalFactoryMenu menu)
                || !menu.stillValid(player) || !menu.getBlockEntity().getBlockPos().equals(pos)) return false;
        boolean changed = menu.getBlockEntity().setSelectedRecipe(lane, recipeId);
        if (!changed && player.connection != null) player.displayClientMessage(net.minecraft.network.chat.Component.translatable("gui.hbm_m.factory.selection_blocked"), true);
        return changed;
    }
    public static void handle(SetChemicalFactoryRecipeC2SPacket msg, PacketContext context) {
        context.queue(() -> {
            if (context.getPlayer() instanceof ServerPlayer player) apply(player, msg.pos, msg.lane, msg.recipeId);
        });
    }
}
