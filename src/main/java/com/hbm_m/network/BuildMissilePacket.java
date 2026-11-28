package com.hbm_m.network;

import com.hbm_m.inventory.menu.MissileAssemblyMenu;

import dev.architectury.networking.NetworkManager.PacketContext;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;

public class BuildMissilePacket implements C2SPacket {

    private final BlockPos pos;

    public BuildMissilePacket(BlockPos pos) {
        this.pos = pos;
    }

    public static BuildMissilePacket decode(FriendlyByteBuf buf) {
        return new BuildMissilePacket(buf.readBlockPos());
    }

    @Override
    public void write(FriendlyByteBuf buf) {
        buf.writeBlockPos(pos);
    }

    public static void handle(BuildMissilePacket msg, PacketContext context) {
        context.queue(() -> {
            if (context.getPlayer() instanceof ServerPlayer player && player.isAlive() && !player.isSpectator()
                    && player.containerMenu instanceof MissileAssemblyMenu menu
                    && menu.blockEntity.getBlockPos().equals(msg.pos) && menu.stillValid(player)) {
                menu.blockEntity.startBuild();
            }
        });
    }
}
