package com.hbm_m.blockentity.machines.rbmk;

import com.hbm_m.radio.RadioBus;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Arrays;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;

/** Bounded per-panel state. Radio is sampled on the server; clients only render synchronized state. */
public final class RadioReadoutState {
    public static final int ACTIVE = 1, POLL = 2, SHORTEN = 4, PAD = 8;
    public static final int DIGITS = 7, SAMPLES = 30;
    private static final String[] SUFFIX = {"", "k", "M", "G", "T", "P", "E"};
    public enum Kind { INDICATOR, NUMITRON, GRAPH }

    private final Kind kind;
    private final Unit[] units;

    public RadioReadoutState(Kind kind) {
        this.kind = kind;
        this.units = new Unit[kind == Kind.INDICATOR ? 6 : 2];
        for (int i = 0; i < units.length; i++) units[i] = blank(i);
    }

    public Kind kind() { return kind; }
    public int size() { return units.length; }
    public Unit get(int i) { return units[i]; }

    public static final class Unit {
        private String channel = "", label;
        private Long min, max;
        private int color, mask = 127, flags;
        private long value;
        private boolean received, pending;
        private String formatted;
        private final long[] history;

        private Unit(Kind kind, int index) {
            label = (kind == Kind.INDICATOR ? "Indicator " : kind == Kind.GRAPH ? "Graph " : "Display ") + (index + 1);
            color = index % 2 == 0 ? 0xff0000 : 0xffff00;
            if (kind == Kind.INDICATOR) { min = 0L; max = 100L; }
            if (kind == Kind.NUMITRON) flags = SHORTEN | PAD;
            history = kind == Kind.GRAPH ? new long[SAMPLES] : null;
        }

        public String channel() { return channel; }
        public String label() { return label; }
        public String minText() { return min == null ? "" : min.toString(); }
        public String maxText() { return max == null ? "" : max.toString(); }
        public int color() { return color; }
        public int mask() { return mask; }
        public int flags() { return flags; }
        public boolean active() { return (flags & ACTIVE) != 0; }
        public long value() { return value; }
        public long sample(int i) { return history[i]; }
        public boolean lit() {
            if (!active() || channel.isEmpty() || !received) return false;
            long lo = min == null ? Long.MIN_VALUE : min;
            long hi = max == null ? Long.MAX_VALUE : max;
            return lo <= hi ? value >= lo && value <= hi : value < hi || value > lo;
        }
        public long plotMin() {
            long lo = min != null ? min : Arrays.stream(history).min().orElse(0);
            return max == null ? lo : Math.min(lo, max);
        }
        public long plotMax() {
            long hi = max != null ? max : Arrays.stream(history).max().orElse(0);
            return min == null ? hi : Math.max(hi, min);
        }
        public String digits() {
            if (formatted == null) formatted = formatDigits(value, (flags & SHORTEN) != 0, (flags & PAD) != 0);
            return formatted;
        }
    }

    private Unit blank(int index) { return new Unit(kind, index); }

    public static Long parseBound(String text) { return text.isEmpty() ? null : Long.valueOf(text); }

    public boolean configure(int row, String channel, String label, String a, String b, String color, int flags) {
        if (row < 0 || row >= size() || flags < 0 || flags > (kind == Kind.NUMITRON ? 15 : 3)
                || !RadioTorchBlockEntity.validChannel(channel) || label.length() > 15
                || label.codePoints().anyMatch(Character::isISOControl)) return false;
        try {
            var unit = blank(row);
            unit.channel = RadioBus.channel(channel);
            unit.label = label;
            unit.flags = flags;
            if (kind == Kind.NUMITRON) {
                unit.mask = Integer.parseInt(a);
                if (unit.mask < 0 || unit.mask > 127) return false;
            } else {
                unit.min = parseBound(a);
                unit.max = parseBound(b);
                if (kind == Kind.GRAPH && unit.min != null && unit.max != null && unit.min > unit.max) return false;
                if (kind == Kind.INDICATOR) {
                    if (!color.matches("[0-9a-fA-F]{6}")) return false;
                    unit.color = Integer.parseInt(color, 16);
                }
            }
            var previous = units[row];
            if (unit.channel.equals(previous.channel)) {
                unit.value = previous.value;
                unit.received = previous.received;
                unit.pending = previous.pending;
                if (unit.history != null) System.arraycopy(previous.history, 0, unit.history, 0, SAMPLES);
            }
            units[row] = unit;
            return true;
        } catch (NumberFormatException invalid) { return false; }
    }

    public boolean read(ServerLevel level) {
        boolean visibleChange = false;
        long tick = level.getGameTime();
        for (Unit unit : units) {
            if (!unit.active() || unit.channel.isEmpty()) continue;
            String payload = RadioBus.receive(level, unit.channel);
            boolean polling = (unit.flags & POLL) != 0;
            if (kind == Kind.GRAPH) {
                // Remember a short transmission even if it arrives between the half-second plot samples.
                if (payload != null) {
                    unit.value = parseSignal(payload);
                    unit.pending = true;
                }
                if (tick % 10 == 0 && (unit.pending || polling)) {
                    long value = unit.pending ? unit.value : 0;
                    unit.pending = false;
                    var history = unit.history;
                    boolean shift = history[SAMPLES - 1] != value;
                    for (int i = 0; i < SAMPLES - 1; i++) {
                        shift |= history[i] != history[i + 1];
                        history[i] = history[i + 1];
                    }
                    history[SAMPLES - 1] = value;
                    visibleChange |= shift;
                }
            } else if (payload != null || polling) {
                long value = parseSignal(payload);
                visibleChange |= !unit.received || unit.value != value;
                if (unit.value != value) unit.formatted = null;
                unit.received = true;
                unit.value = value;
            }
        }
        return visibleChange;
    }

    private static long parseSignal(String payload) {
        if (payload == null) return 0;
        try { return Long.parseLong(payload); }
        catch (NumberFormatException ignored) {
            try {
                double value = Double.parseDouble(payload);
                return Double.isFinite(value) ? Math.round(value) : 0;
            } catch (NumberFormatException nonNumeric) {
                return 0;
            }
        }
    }

    public static String formatDigits(long value, boolean shorten, boolean pad) {
        String text = Long.toString(value);
        if (shorten && (value >= 1000 || value <= -1000)) {
            var decimal = BigDecimal.valueOf(value);
            int unit = 0;
            while (unit < SUFFIX.length - 1 && decimal.abs().compareTo(BigDecimal.valueOf(1000)) >= 0) {
                decimal = decimal.movePointLeft(3);
                unit++;
            }
            for (int fraction = 2; fraction >= 0; fraction--) {
                text = decimal.setScale(fraction, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString() + SUFFIX[unit];
                if (text.length() <= DIGITS) break;
            }
        } else if (!shorten) {
            text = Long.toString(Math.max(-999999, Math.min(9999999, value)));
        }
        int width = DIGITS - text.length();
        if (pad && text.startsWith("-")) return "-" + "0".repeat(width) + text.substring(1);
        return (pad ? "0" : " ").repeat(width) + text;
    }

    public CompoundTag save() {
        var out = new CompoundTag();
        for (int i = 0; i < size(); i++) {
            Unit unit = get(i);
            var tag = new CompoundTag();
            tag.putString("channel", unit.channel);
            tag.putString("label", unit.label);
            if (unit.min != null) tag.putLong("min", unit.min);
            if (unit.max != null) tag.putLong("max", unit.max);
            tag.putInt("color", unit.color);
            tag.putByte("flags", (byte) unit.flags);
            tag.putByte("mask", (byte) unit.mask);
            tag.putLong("value", unit.value);
            tag.putBoolean("received", unit.received);
            if (unit.history != null) tag.putLongArray("samples", unit.history);
            out.put("row" + i, tag);
        }
        return out;
    }

    public void load(CompoundTag in) {
        for (int i = 0; i < size(); i++) {
            var unit = blank(i);
            units[i] = unit;
            if (!in.contains("row" + i, Tag.TAG_COMPOUND)) continue;
            var tag = in.getCompound("row" + i);
            unit.channel = RadioBus.channel(tag.getString("channel"));
            unit.label = RadioTorchBlockEntity.bounded(tag.getString("label"), 15);
            unit.min = tag.contains("min", Tag.TAG_LONG) ? tag.getLong("min") : null;
            unit.max = tag.contains("max", Tag.TAG_LONG) ? tag.getLong("max") : null;
            if (kind == Kind.GRAPH && unit.min != null && unit.max != null && unit.min > unit.max) {
                unit.min = null;
                unit.max = null;
            }
            unit.color = tag.getInt("color") & 0xffffff;
            unit.flags = tag.getByte("flags") & (kind == Kind.NUMITRON ? 15 : 3);
            unit.mask = tag.getByte("mask") & 127;
            unit.value = tag.getLong("value");
            unit.received = tag.getBoolean("received");
            long[] history = tag.getLongArray("samples");
            if (unit.history != null && history.length == SAMPLES) System.arraycopy(history, 0, unit.history, 0, SAMPLES);
        }
    }
}
