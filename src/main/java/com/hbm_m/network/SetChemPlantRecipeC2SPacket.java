package com.hbm_m.network;

import org.jetbrains.annotations.Nullable;

import com.hbm_m.blockentity.machines.MachineChemicalPlantBlockEntity;
import com.hbm_m.inventory.menu.MachineChemicalPlantMenu;
import com.hbm_m.network.C2SPacket;

import dev.architectury.networking.NetworkManager.PacketContext;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;

public class SetChemPlantRecipeC2SPacket implements C2SPacket {

    private final BlockPos blockPos;
    @Nullable
    private final ResourceLocation recipeId;

    public SetChemPlantRecipeC2SPacket(BlockPos blockPos, @Nullable ResourceLocation recipeId) {
        this.blockPos = blockPos;
        this.recipeId = recipeId;
    }

    // ── Serialization ─────────────────────────────────────────────────────────

    public static SetChemPlantRecipeC2SPacket decode(FriendlyByteBuf buf) {
        BlockPos         blockPos  = buf.readBlockPos();
        boolean          hasRecipe = buf.readBoolean();
        ResourceLocation recipeId  = hasRecipe ? buf.readResourceLocation() : null;
        return new SetChemPlantRecipeC2SPacket(blockPos, recipeId);
    }

    @Override
    public void write(FriendlyByteBuf buf) {
        buf.writeBlockPos(blockPos);
        buf.writeBoolean(recipeId != null);
        if (recipeId != null) buf.writeResourceLocation(recipeId);
    }

    // ── Handler ───────────────────────────────────────────────────────────────

    public static boolean apply(ServerPlayer player, BlockPos pos, @Nullable ResourceLocation recipeId) {
        if (!(player.containerMenu instanceof MachineChemicalPlantMenu menu) || !menu.stillValid(player)
                || !menu.getBlockEntity().getBlockPos().equals(pos)) return false;
        var machine = menu.getBlockEntity();
        if (machine.isRemoved() || machine.getLevel() != player.level() || !player.level().hasChunkAt(pos)
                || player.level().getBlockEntity(pos) != machine) return false;
        boolean accepted = machine.trySetSelectedRecipe(recipeId);
        if (!accepted && player.connection != null) player.displayClientMessage(net.minecraft.network.chat.Component.translatable("gui.hbm_m.chemical_plant.selection_blocked"), true);
        return accepted;
    }

    public static void handle(SetChemPlantRecipeC2SPacket msg, PacketContext context) {
        context.queue(() -> {
            if (!(context.getPlayer() instanceof ServerPlayer player)) return;

            apply(player, msg.blockPos, msg.recipeId);
        });
    }

    // ── Send helper ───────────────────────────────────────────────────────────

    public static void sendToServer(BlockPos blockPos, @Nullable ResourceLocation recipeId) {
        ModPacketHandler.sendToServer(ModPacketHandler.SET_CHEM_RECIPE,
                new SetChemPlantRecipeC2SPacket(blockPos, recipeId));
    }
}
