package com.hbm_m.network;

import com.hbm_m.inventory.menu.MachineCatalyticReformerMenu;
import com.hbm_m.recipe.ReformingRecipes;
import dev.architectury.networking.NetworkManager.PacketContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

/** Nonnull fluid resource ID selects a feed; null changes only the deliberate recovery state. */
public record CatalyticReformerControlC2SPacket(BlockPos pos, @Nullable ResourceLocation fluidId, boolean recovery) implements C2SPacket {
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath("hbm_m", "catalytic_reformer_control");
    public static CatalyticReformerControlC2SPacket decode(FriendlyByteBuf buffer) {
        var pos = buffer.readBlockPos();
        return buffer.readBoolean() ? new CatalyticReformerControlC2SPacket(pos, buffer.readResourceLocation(), false)
                : new CatalyticReformerControlC2SPacket(pos, null, buffer.readBoolean());
    }
    @Override public void write(FriendlyByteBuf buffer) {
        buffer.writeBlockPos(pos); buffer.writeBoolean(fluidId != null);
        if (fluidId != null) buffer.writeResourceLocation(fluidId); else buffer.writeBoolean(recovery);
    }
    public static boolean apply(ServerPlayer player, BlockPos pos, @Nullable ResourceLocation fluidId, boolean recovery) {
        if (player.isSpectator() || !(player.containerMenu instanceof MachineCatalyticReformerMenu menu) || !menu.stillValid(player)
                || !menu.getBlockEntity().getBlockPos().equals(pos)) return false;
        boolean accepted;
        if (fluidId == null) accepted = menu.getBlockEntity().setRecoveryPaused(recovery);
        else {
            if (!BuiltInRegistries.FLUID.containsKey(fluidId)) return false;
            var fluid = BuiltInRegistries.FLUID.get(fluidId);
            if (ReformingRecipes.get(fluid) == null) return false;
            accepted = menu.getBlockEntity().setSelectedFluid(fluid);
        }
        if (!accepted && player.connection != null) player.displayClientMessage(Component.translatable("gui.hbm_m.catalytic_reformer.selection_blocked"), true);
        return accepted;
    }
    public static void handle(CatalyticReformerControlC2SPacket message, PacketContext context) {
        context.queue(() -> { if (context.getPlayer() instanceof ServerPlayer player) apply(player, message.pos, message.fluidId, message.recovery); });
    }
    public static void sendFluid(BlockPos pos, ResourceLocation fluid) { ModPacketHandler.sendToServer(ID, new CatalyticReformerControlC2SPacket(pos, fluid, false)); }
    public static void sendRecovery(BlockPos pos, boolean recovery) { ModPacketHandler.sendToServer(ID, new CatalyticReformerControlC2SPacket(pos, null, recovery)); }
}
