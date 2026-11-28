package com.hbm_m.satellite;

import com.hbm_m.config.ModClothConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.levelgen.Heightmap;

/** Legacy five-minute orbital Death Ray ({@code sat_laser}). */
public final class SatelliteDeathRay extends Satellite {
    private long readyAt;

    @Override
    public void writeToNBT(CompoundTag nbt) {
        nbt.putLong("readyAt", readyAt);
    }

    @Override
    public void readFromNBT(CompoundTag nbt) {
        // Old modern saves never contained this type. Accept lastShot as a
        // compatibility courtesy for manually converted legacy records.
        readyAt = nbt.contains("readyAt")
                ? nbt.getLong("readyAt")
                : nbt.getLong("lastShot") + Math.max(1, ModClothConfig.get().orbitalDeathRayCooldownTicks);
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
                    ticksToSeconds(readyAt - now)).withStyle(ChatFormatting.YELLOW));
            return;
        }

        BlockPos target = surface(level, x, z);
        if (!level.getWorldBorder().isWithinBounds(target)) {
            player.sendSystemMessage(Component.translatable("message.hbm_m.satellite.outside_world_border")
                    .withStyle(ChatFormatting.RED));
            return;
        }
        if (OrbitalStrikeService.get(level.getServer()).queue(
                level, OrbitalStrikeService.Kind.DEATH_RAY, target) == null) {
            player.sendSystemMessage(Component.translatable("message.hbm_m.satellite.strike_queue_full")
                    .withStyle(ChatFormatting.RED));
            return;
        }

        readyAt = now + Math.max(1, ModClothConfig.get().orbitalDeathRayCooldownTicks);
        markDirty(level);
        player.sendSystemMessage(Component.translatable("message.hbm_m.satellite.death_ray_locked",
                target.getX(), target.getY(), target.getZ(),
                (ModClothConfig.get().orbitalStrikeChargeTicks + 19) / 20).withStyle(ChatFormatting.RED));
    }

    @Override
    public Component status(ServerLevel level) {
        long remaining = Math.max(0L, readyAt - level.getServer().overworld().getGameTime());
        return remaining == 0L
                ? Component.translatable("message.hbm_m.satellite.death_ray_ready")
                : Component.translatable("message.hbm_m.satellite.cooldown", ticksToSeconds(remaining));
    }

    private static BlockPos surface(ServerLevel level, int x, int z) {
        level.getChunk(x >> 4, z >> 4);
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        return new BlockPos(x, Math.max(level.getMinBuildHeight(), y), z);
    }

    private static long ticksToSeconds(long ticks) {
        return (ticks + 19L) / 20L;
    }
}
