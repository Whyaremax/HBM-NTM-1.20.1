package com.hbm_m.radio;

import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Redstone-over-Radio: server-only, dimension-local, one published epoch per game tick. */
@Mod.EventBusSubscriber(modid = "hbm_m")
public final class RadioBus {
    public static final int CHANNEL_LENGTH = 32;
    public static final int SIGNAL_LENGTH = 64;
    private static final int MAX_CHANNELS_PER_TICK = 4096;
    private static final Map<ServerLevel, Epoch> WORLDS = new WeakHashMap<>();
    private RadioBus() {}

    private static final class Epoch {
        private Map<String, String> pending = new HashMap<>();
        private Map<String, String> readable = new HashMap<>();
        private long published = Long.MIN_VALUE;
        private void advance(long tick) {
            Map<String, String> old = readable;
            readable = pending;
            pending = old;
            pending.clear();
            published = tick;
        }
    }

    public static String channel(String text) {
        if (text == null || text.length() > CHANNEL_LENGTH || text.codePoints().anyMatch(Character::isISOControl)) return "";
        return text.strip();
    }

    public static void send(ServerLevel world, String channel, String signal) {
        channel = channel(channel);
        if (channel.isEmpty() || signal == null || signal.length() > SIGNAL_LENGTH) return;
        var epoch = WORLDS.computeIfAbsent(world, key -> new Epoch());
        if (epoch.pending.containsKey(channel) || epoch.pending.size() < MAX_CHANNELS_PER_TICK)
            epoch.pending.merge(channel, signal, RadioBus::merge);
    }

    public static String receive(ServerLevel level, String channel) {
        var epoch = WORLDS.get(level);
        if (epoch == null || level.getGameTime() - epoch.published != 1) return null;
        return epoch.readable.get(channel);
    }

    private static String merge(String previous, String next) {
        try {
            long a = Long.parseLong(previous), b = Long.parseLong(next);
            try { return Long.toString(Math.addExact(a, b)); }
            catch (ArithmeticException overflow) { return Long.toString(a < 0 ? Long.MIN_VALUE : Long.MAX_VALUE); }
        } catch (NumberFormatException mixed) { return next; }
    }

    @SubscribeEvent public static void tick(TickEvent.LevelTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.level instanceof ServerLevel level) {
            var epoch = WORLDS.get(level);
            if (epoch != null) epoch.advance(level.getGameTime());
        }
    }

    @SubscribeEvent public static void unload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel level) WORLDS.remove(level);
    }
}
