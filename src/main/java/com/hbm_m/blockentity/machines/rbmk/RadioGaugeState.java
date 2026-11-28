package com.hbm_m.blockentity.machines.rbmk;

import com.hbm_m.radio.RadioBus;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;

/** The original four independently configured radio dials. */
public final class RadioGaugeState {
    public static final int COUNT = 4;
    private static final int[] DEFAULT_COLORS = {0x800000, 0x804000, 0x808000, 0x000080};
    public record Dial(String channel, String label, long min, long max, int color, boolean active, boolean polling, long value) {
        Dial withValue(long value) { return new Dial(channel, label, min, max, color, active, polling, value); }
        public double angle(double value) {
            double top = min == max ? (double) min + 1 : max;
            double result = ((value - min) / (top - min)) * 50;
            return Double.isFinite(result) ? Math.min(80, Math.max(0, result)) : 0;
        }
    }

    private final Dial[] dials = new Dial[COUNT];
    public RadioGaugeState() {
        for (int i = 0; i < COUNT; i++) dials[i] = defaultDial(i);
    }
    private static Dial defaultDial(int index) {
        return new Dial("", "Gauge " + (index + 1), 0, 100, DEFAULT_COLORS[index], false, false, 0);
    }
    public Dial get(int i) { return dials[i]; }

    public boolean configure(int index, String channel, String label, String min, String max, String color, int flags) {
        if (index < 0 || index >= COUNT || flags < 0 || flags > 3 || !RadioTorchBlockEntity.validChannel(channel)
                || label.length() > 15 || label.codePoints().anyMatch(Character::isISOControl)
                || !color.matches("[0-9a-fA-F]{6}")) return false;
        try {
            long lower = Long.parseLong(min), upper = Long.parseLong(max);
            if (lower == upper) return false;
            Dial previous = dials[index];
            String newChannel = RadioBus.channel(channel);
            dials[index] = new Dial(newChannel, label, lower, upper, Integer.parseInt(color, 16),
                    (flags & 1) != 0, (flags & 2) != 0, newChannel.equals(previous.channel()) ? previous.value() : 0);
            return true;
        } catch (NumberFormatException invalid) { return false; }
    }

    public boolean read(ServerLevel world) {
        boolean dirty = false;
        for (int i = 0; i < COUNT; i++) {
            Dial dial = dials[i];
            if (!dial.active() || dial.channel().isEmpty()) continue;
            String payload = RadioBus.receive(world, dial.channel());
            if (payload == null && !dial.polling()) continue;
            long value = 0;
            if (payload != null) {
                try { value = Long.parseLong(payload); }
                catch (NumberFormatException ignored) { /* A text signal is represented by zero. */ }
            }
            if (value != dial.value()) {
                dials[i] = dial.withValue(value);
                dirty = true;
            }
        }
        return dirty;
    }

    public CompoundTag save() {
        var result = new CompoundTag();
        for (int i = 0; i < COUNT; i++) {
            var dial = dials[i];
            var tag = new CompoundTag();
            tag.putString("channel", dial.channel());
            tag.putString("label", dial.label());
            tag.putLong("min", dial.min());
            tag.putLong("max", dial.max());
            tag.putInt("color", dial.color());
            tag.putBoolean("active", dial.active());
            tag.putBoolean("polling", dial.polling());
            tag.putLong("value", dial.value());
            result.put("f" + i, tag);
        }
        return result;
    }

    public void load(CompoundTag tag) {
        for (int i = 0; i < COUNT; i++) {
            var in = tag.getCompound("f" + i);
            long min = in.getLong("min"), max = in.getLong("max");
            dials[i] = min == max ? defaultDial(i) : new Dial(RadioBus.channel(in.getString("channel")),
                    RadioTorchBlockEntity.bounded(in.getString("label"), 15), min, max, in.getInt("color") & 0xffffff,
                    in.getBoolean("active"), in.getBoolean("polling"), in.getLong("value"));
        }
    }
}
