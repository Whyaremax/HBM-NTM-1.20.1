package com.hbm_m.satellite;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;

/** Persistent timer state shared by asteroid and lunar mining payloads. */
public final class SatelliteMiner extends Satellite {
    public static final long DELIVERY_INTERVAL_TICKS = 10L * 60L * 20L;

    private final boolean lunar;
    private long nextDeliveryAt;

    public SatelliteMiner(boolean lunar) {
        this.lunar = lunar;
    }

    @Override
    public void writeToNBT(CompoundTag nbt) {
        nbt.putBoolean("lunar", lunar);
        nbt.putLong("nextDeliveryAt", nextDeliveryAt);
    }

    @Override
    public void readFromNBT(CompoundTag nbt) {
        nextDeliveryAt = nbt.getLong("nextDeliveryAt");
    }

    public boolean isLunar() {
        return lunar;
    }

    public boolean canDeliver(ServerLevel level) {
        return level.getServer().overworld().getGameTime() >= nextDeliveryAt;
    }

    public boolean claimDelivery(ServerLevel level) {
        if (!canDeliver(level)) return false;
        nextDeliveryAt = level.getServer().overworld().getGameTime() + DELIVERY_INTERVAL_TICKS;
        markDirty(level);
        return true;
    }

    @Override
    public Component status(ServerLevel level) {
        long remaining = Math.max(0L,
                nextDeliveryAt - level.getServer().overworld().getGameTime());
        return remaining == 0L
                ? Component.translatable("message.hbm_m.satellite.miner_ready",
                        lunar ? "lunar" : "asteroid")
                : Component.translatable("message.hbm_m.satellite.miner_cooldown",
                        lunar ? "lunar" : "asteroid", (remaining + 19L) / 20L);
    }
}
