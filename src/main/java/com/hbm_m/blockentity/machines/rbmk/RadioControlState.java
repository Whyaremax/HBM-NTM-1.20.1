package com.hbm_m.blockentity.machines.rbmk;

import com.hbm_m.radio.RadioBus;
import com.hbm_m.sound.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;

/** Server state for the two-throw lever panel and the four-button keypad. */
public final class RadioControlState {
    public static final int LEVER_TICKS = 10, BUTTON_TICKS = 7;
    private static final int[] KEY_COLORS = {0xff0000, 0xffff00, 0x0080ff, 0x00ff00};
    private final boolean lever;
    private final Unit[] units;

    public record Unit(String channel, String label, String on, String off, int color, boolean active,
                       boolean polling, boolean engaged, int progress) {
        private Unit motion(boolean target, int step) {
            return new Unit(channel, label, on, off, color, active, polling, target, step);
        }
        public boolean pressed() { return polling ? engaged : progress > 0; }
    }

    public RadioControlState(boolean lever) {
        this.lever = lever;
        units = new Unit[lever ? 2 : 4];
        for (int i = 0; i < units.length; i++) units[i] = defaults(i);
    }
    private Unit defaults(int i) {
        return new Unit("", (lever ? "Lever " : "Button ") + (i + 1), "", "", KEY_COLORS[i], false, false, false, 0);
    }
    public boolean isLever() { return lever; }
    public int size() { return units.length; }
    public Unit get(int i) { return units[i]; }

    public boolean configure(int i, String channel, String label, String on, String off, String color, int flags) {
        if (i < 0 || i >= units.length || flags < 0 || flags > 3 || !RadioTorchBlockEntity.validChannel(channel)
                || !valid(label, 15) || !valid(on, RadioBus.SIGNAL_LENGTH) || !valid(off, RadioBus.SIGNAL_LENGTH)
                || (!lever && !color.matches("[0-9a-fA-F]{6}"))) return false;
        var previous = units[i];
        boolean active = (flags & 1) != 0, polling = (flags & 2) != 0;
        boolean keep = active && previous.active() && (lever || polling == previous.polling());
        units[i] = new Unit(RadioBus.channel(channel), label, on, lever ? off : "",
                lever ? previous.color() : Integer.parseInt(color, 16), active, polling,
                keep && previous.engaged(), keep ? previous.progress() : 0);
        return true;
    }

    private static boolean valid(String text, int limit) {
        return text.length() <= limit && text.codePoints().noneMatch(Character::isISOControl);
    }

    public boolean press(ServerLevel world, BlockPos pos, int i) {
        if (i < 0 || i >= units.length || !units[i].active()) return false;
        Unit unit = units[i];
        if (lever) {
            if (unit.progress() == 0 || unit.progress() == LEVER_TICKS)
                world.playSound(null, pos, ModSounds.RBMK_LEVER_START.get(), SoundSource.BLOCKS, 1, 1);
            units[i] = unit.motion(!unit.engaged(), unit.progress());
        } else {
            if (!unit.polling()) send(world, unit, unit.on());
            units[i] = unit.polling() ? unit.motion(!unit.engaged(), 0) : unit.motion(false, BUTTON_TICKS);
            world.playSound(null, pos, SoundEvents.STONE_BUTTON_CLICK_ON, SoundSource.BLOCKS, 1,
                    units[i].pressed() ? 1 : .75f);
        }
        return true;
    }

    public boolean tick(ServerLevel world, BlockPos pos) {
        boolean changed = false;
        for (int i = 0; i < units.length; i++) {
            var unit = units[i];
            if (!unit.active()) continue;
            if (lever) {
                int end = unit.engaged() ? LEVER_TICKS : 0;
                int previous = unit.progress();
                String message = unit.engaged() ? unit.on() : unit.off();
                if (previous == end) {
                    if (unit.polling()) send(world, unit, message);
                    continue;
                }
                int next = previous + Integer.signum(end - previous);
                units[i] = unit.motion(unit.engaged(), next);
                changed = true;
                if (next == end) {
                    send(world, unit, message);
                    world.playSound(null, pos, ModSounds.RBMK_LEVER_STOP.get(), SoundSource.BLOCKS, .5f, 1);
                }
                if (next == LEVER_TICKS || previous == LEVER_TICKS) {
                    world.playSound(null, pos, ModSounds.RBMK_LEVER_SPARK.get(), SoundSource.BLOCKS, .7f, 1);
                    world.sendParticles(ParticleTypes.ELECTRIC_SPARK, pos.getX() + .5, pos.getY() + .4375,
                            pos.getZ() + .5, 6, .24, .06, .24, .06);
                }
            } else if (unit.polling()) {
                if (unit.engaged()) send(world, unit, unit.on());
            } else if (unit.progress() > 0) {
                units[i] = unit.motion(false, unit.progress() - 1);
                changed = true;
            }
        }
        return changed;
    }

    private static void send(ServerLevel world, Unit unit, String payload) {
        if (!unit.channel().isEmpty() && !payload.isEmpty()) RadioBus.send(world, unit.channel(), payload);
    }

    public CompoundTag save(boolean client) {
        var out = new CompoundTag();
        for (int i = 0; i < units.length; i++) {
            var unit = units[i];
            var tag = new CompoundTag();
            tag.putString("channel", unit.channel()); tag.putString("label", unit.label());
            tag.putString("on", unit.on()); tag.putString("off", unit.off()); tag.putInt("color", unit.color());
            tag.putBoolean("active", unit.active()); tag.putBoolean("polling", unit.polling());
            tag.putBoolean("engaged", unit.engaged());
            // A momentary button is not replayed or held if the server restarts mid pulse.
            if (lever || client) tag.putInt("progress", unit.progress());
            out.put("unit" + i, tag);
        }
        return out;
    }

    public void load(CompoundTag settings) {
        for (int i = 0; i < units.length; i++) {
            var tag = settings.getCompound("unit" + i);
            if (tag.isEmpty()) { units[i] = defaults(i); continue; }
            boolean active = tag.getBoolean("active"), polling = tag.getBoolean("polling");
            units[i] = new Unit(RadioBus.channel(tag.getString("channel")), RadioTorchBlockEntity.bounded(tag.getString("label"), 15),
                    RadioTorchBlockEntity.bounded(tag.getString("on"), RadioBus.SIGNAL_LENGTH),
                    lever ? RadioTorchBlockEntity.bounded(tag.getString("off"), RadioBus.SIGNAL_LENGTH) : "",
                    tag.getInt("color") & 0xffffff, active, polling, active && (lever || polling) && tag.getBoolean("engaged"),
                    active ? Mth.clamp(tag.getInt("progress"), 0, lever ? LEVER_TICKS : BUTTON_TICKS) : 0);
        }
    }
}
