package com.hbm_m.satellite;

import com.hbm_m.entity.ModEntities;
import com.hbm_m.entity.projectile.TomEntity;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;

/**
 * "Gerald the Construction Android" ({@code sat_gerald}). Despite the name, the legacy
 * behavior (class {@code SatelliteHorizons}) has nothing to do with construction: it's a
 * one-time orbital strike - the matching-frequency designator drops a meteor from Y=600 that
 * detonates into a 600-block-radius explosion. Port of legacy
 * {@code com.hbm.saveddata.satellites.SatelliteHorizons}.
 */
public class SatelliteHorizons extends Satellite {

    private boolean used = false;

    public SatelliteHorizons() {
    }

    @Override
    public void writeToNBT(CompoundTag nbt) {
        nbt.putBoolean("used", used);
    }

    @Override
    public void readFromNBT(CompoundTag nbt) {
        used = nbt.getBoolean("used");
    }

    @Override
    public void onCoordAction(ServerLevel level, Player player, int x, int y, int z) {
        if (used) {
            player.sendSystemMessage(Component.translatable("message.hbm_m.satellite.horizons_used")
                    .withStyle(ChatFormatting.RED));
            return;
        }

        TomEntity tom = ModEntities.TOM_METEOR.get().create(level);
        if (tom == null) {
            return;
        }
        tom.setPos(x + 0.5, 600, z + 0.5);
        // TomEntity owns a UUID-scoped moving ticket and releases it on every
        // removal path. The old permanent FORCED ticket leaked the target chunk.
        level.getChunk(x >> 4, z >> 4);
        if (!level.addFreshEntity(tom)) return;

        used = true;
        markDirty(level);

        level.getServer().getPlayerList().broadcastSystemMessage(
                Component.literal("Horizons has been activated.").withStyle(ChatFormatting.RED), false);
    }

    @Override
    public Component status(ServerLevel level) {
        return Component.translatable(used
                ? "message.hbm_m.satellite.horizons_used"
                : "message.hbm_m.satellite.horizons_ready");
    }
}
