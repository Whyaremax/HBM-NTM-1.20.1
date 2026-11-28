package com.hbm_m.satellite;

import com.hbm_m.config.ModClothConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.levelgen.Heightmap;

/** Five-second, small-area orbital laser retained separately from the Death Ray. */
public final class SatellitePrecisionLaser extends Satellite {
    private long readyAt;

    @Override
    public void writeToNBT(CompoundTag nbt) {
        nbt.putLong("readyAt", readyAt);
    }

    @Override
    public void readFromNBT(CompoundTag nbt) {
        readyAt = nbt.getLong("readyAt");
    }

    @Override
    public void onCoordAction(ServerLevel level, Player player, int x, int y, int z) {
        if (!ModClothConfig.get().enableOrbitalWeapons) {
            player.sendSystemMessage(Component.translatable("message.hbm_m.satellite.weapons_disabled")
                    .withStyle(ChatFormatting.RED));
            return;
        }
        long now = level.getServer().overworld().getGameTime();
        if (now < readyAt) {
            player.sendSystemMessage(Component.translatable("message.hbm_m.satellite.cooldown",
                    (readyAt - now + 19L) / 20L).withStyle(ChatFormatting.YELLOW));
            return;
        }
        level.getChunk(x >> 4, z >> 4);
        BlockPos target = new BlockPos(x,
                level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
        if (!level.getWorldBorder().isWithinBounds(target)
                || OrbitalStrikeService.get(level.getServer()).queue(
                        level, OrbitalStrikeService.Kind.PRECISION_LASER, target) == null) {
            player.sendSystemMessage(Component.translatable("message.hbm_m.satellite.strike_rejected")
                    .withStyle(ChatFormatting.RED));
            return;
        }
        readyAt = now + Math.max(1, ModClothConfig.get().orbitalPrecisionLaserCooldownTicks);
        markDirty(level);
        player.sendSystemMessage(Component.translatable("message.hbm_m.satellite.precision_locked",
                target.getX(), target.getY(), target.getZ()).withStyle(ChatFormatting.GOLD));
    }

    @Override
    public Component status(ServerLevel level) {
        long remaining = Math.max(0L, readyAt - level.getServer().overworld().getGameTime());
        return remaining == 0L
                ? Component.translatable("message.hbm_m.satellite.precision_ready")
                : Component.translatable("message.hbm_m.satellite.cooldown", (remaining + 19L) / 20L);
    }
}
