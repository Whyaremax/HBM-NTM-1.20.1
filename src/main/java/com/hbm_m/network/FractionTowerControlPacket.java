package com.hbm_m.network;

import com.hbm_m.inventory.menu.MachineFractionTowerMenu;
import com.hbm_m.recipe.FractionRecipes;
import dev.architectury.networking.NetworkManager.PacketContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

/** Nonnull fluid resource ID selects a feed; null changes only the deliberate recovery state. */
public record FractionTowerControlPacket(BlockPos pos, @Nullable ResourceLocation fluidId, boolean recovery) implements C2SPacket {
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath("hbm_m", "fraction_tower_control");
    public static FractionTowerControlPacket decode(FriendlyByteBuf buffer) {
        var pos = buffer.readBlockPos();
        return buffer.readBoolean() ? new FractionTowerControlPacket(pos, buffer.readResourceLocation(), false)
                : new FractionTowerControlPacket(pos, null, buffer.readBoolean());
    }
    @Override public void write(FriendlyByteBuf buffer) {
        buffer.writeBlockPos(pos); buffer.writeBoolean(fluidId != null);
        if (fluidId != null) buffer.writeResourceLocation(fluidId); else buffer.writeBoolean(recovery);
    }
    public static boolean apply(ServerPlayer player, BlockPos pos, @Nullable ResourceLocation fluidId, boolean recovery) {
        if (!(player.containerMenu instanceof MachineFractionTowerMenu menu) || !menu.stillValid(player)
                || !menu.getBlockEntity().getBlockPos().equals(pos) || !menu.getBlockEntity().isBottomSegment()) return false;
        boolean accepted;
        if (fluidId == null) accepted = menu.getBlockEntity().setRecoveryPaused(recovery);
        else {
            if (!BuiltInRegistries.FLUID.containsKey(fluidId)) return false;
            var fluid = BuiltInRegistries.FLUID.get(fluidId);
            if (FractionRecipes.get(fluid) == null) return false;
            accepted = menu.getBlockEntity().setSelectedFluid(fluid);
        }
        if (!accepted && player.connection != null) player.displayClientMessage(Component.translatable("gui.hbm_m.fraction_tower.selection_blocked"), true);
        return accepted;
    }
    public static void handle(FractionTowerControlPacket message, PacketContext context) {
        context.queue(() -> { if (context.getPlayer() instanceof ServerPlayer player) apply(player, message.pos, message.fluidId, message.recovery); });
    }
    public static void sendFluid(BlockPos pos, ResourceLocation fluid) { ModPacketHandler.sendToServer(ID, new FractionTowerControlPacket(pos, fluid, false)); }
    public static void sendRecovery(BlockPos pos, boolean recovery) { ModPacketHandler.sendToServer(ID, new FractionTowerControlPacket(pos, null, recovery)); }
}
