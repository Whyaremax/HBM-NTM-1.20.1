package com.hbm_m.powerarmor;

import com.hbm_m.armormod.item.ModularJetpackItem;
import com.hbm_m.armormod.item.ModularJetpackItem.Part;
import com.hbm_m.armormod.item.PortableJetpackItem;
import com.hbm_m.armormod.item.PortableJetpackItem.Profile;
import com.hbm_m.mixin.ServerFlightCounterAccessor;
import com.hbm_m.sound.ModSounds;
import java.util.WeakHashMap;
import java.util.Objects;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

/** Server-authoritative portable flight; packets contain intent, never fuel, motion, or coordinates. */
public final class PortableJetpackFlight {
    public static final int INTENT_TICKS = 12;
    private static final WeakHashMap<ServerPlayer, State> ACTIVE = new WeakHashMap<>();

    private PortableJetpackFlight() {}

    private static final class State {
        final Level level;
        final ItemStack chest;
        final Profile profile;
        final @Nullable ModularJetpackItem.Loadout modular;
        Vec3 position;
        long lastInput = Long.MIN_VALUE, lastActed = Long.MIN_VALUE, expires;
        int prepaid;
        boolean thrust;
        State(ServerPlayer player, PortableJetpackItem.Mounted equipped) {
            level = player.level(); chest = equipped.chest(); profile = equipped.item().profile;
            modular = equipmentLoadout(equipped); position = player.position();
        }
        boolean matches(ServerPlayer player, PortableJetpackItem.Mounted equipped) {
            return level == player.level() && chest == equipped.chest() && profile == equipped.item().profile
                    && Objects.equals(modular, equipmentLoadout(equipped));
        }
    }

    private static @Nullable ModularJetpackItem.Loadout equipmentLoadout(PortableJetpackItem.Mounted equipped) {
        return equipped.item().profile == Profile.MODULAR ? ModularJetpackItem.loadout(equipped.pack()) : null;
    }

    public static boolean hasPack(Player player) { return PortableJetpackItem.equipped(player.getItemBySlot(EquipmentSlot.CHEST)) != null; }

    private static boolean canFly(Player player) {
        return player.isAlive() && !player.isSpectator() && !player.getAbilities().flying && !player.isFallFlying()
                && !player.isPassenger() && !player.isSleeping() && !player.onClimbable() && !player.isInWaterOrBubble() && !player.isInLava();
    }

    public static void acceptInput(ServerPlayer player, boolean enabled, boolean held) {
        var equipped = PortableJetpackItem.equipped(player.getItemBySlot(EquipmentSlot.CHEST));
        if (equipped == null || !canFly(player)) { ACTIVE.remove(player); return; }
        var state = ACTIVE.get(player);
        if (state == null || !state.matches(player, equipped)) {
            if (!enabled) return;
            state = new State(player, equipped);
            ACTIVE.put(player, state);
        }
        long now = player.level().getGameTime();
        if (!enabled) { state.expires = now; state.thrust = false; return; }
        if (state.lastInput != now) {
            state.lastInput = now;
            state.expires = now + INTENT_TICKS;
            state.thrust = held;
        } else if (!held) state.thrust = false;
    }

    /** One call per server tick, from the same post-tick path as integral suit flight. */
    public static boolean tick(ServerPlayer player) {
        var state = ACTIVE.get(player);
        if (state == null) return false;
        var equipped = PortableJetpackItem.equipped(player.getItemBySlot(EquipmentSlot.CHEST));
        if (equipped == null || !state.matches(player, equipped) || !canFly(player)) { ACTIVE.remove(player); return false; }
        Vec3 current = player.position();
        Vec3 moved = current.subtract(state.position);
        state.position = current;
        long now = player.level().getGameTime();
        if (moved.lengthSqr() > 36.0D) { state.expires = now; return false; }
        if (now >= state.expires || now == state.lastActed) return false;

        Vec3 motion = moved.lengthSqr() > 1.0E-8D ? moved : player.getDeltaMovement();
        Vec3 look = player.getLookAngle();
        if (state.modular != null) {
            boolean powered = state.thrust && state.modular.canThrust() && pay(state, equipped, state.modular.burnUnits());
            boolean gliding = state.modular.control() == Part.WINGS && !player.onGround();
            if (!powered && !gliding) return false;
            Vec3 next = powered ? thrustModular(state.modular, motion, look, player.getYRot()) : motion;
            if (gliding) next = glideModular(next, look);
            if (!powered && next.equals(motion)) return false;
            state.lastActed = now;
            if (powered && next.y > 0) player.resetFallDistance();
            applyMotion(player, motion, next);
            if (powered && (player.tickCount & 3) == 0) exhaust(player, state.profile, false);
            return true;
        }

        boolean sneaking = player.isShiftKeyDown();
        boolean hover = state.profile == Profile.BUILDER && !player.onGround() && (sneaking == state.thrust);
        // When Jump is released, non-sneaking Builder flight hovers automatically; Sneak falls normally.
        boolean thrust = state.thrust && !(state.profile == Profile.BUILDER && sneaking);
        if (!thrust && !hover) return false;
        int units = hover ? 3 : state.profile.burnUnits;
        if (!pay(state, equipped, units)) return false;
        state.lastActed = now;

        Vec3 next = hover ? brake(motion) : lift(state.profile, motion, look);
        if (hover || state.profile == Profile.BUILDER || state.profile == Profile.LIFT || look.y > 0) player.resetFallDistance();
        applyMotion(player, motion, next);
        if ((player.tickCount & 3) == 0) exhaust(player, state.profile, hover);
        return true;
    }

    private static boolean pay(State state, PortableJetpackItem.Mounted equipped, int units) {
        if (state.prepaid < units) {
            if (!equipped.item().debitMillibucket(equipped.pack())) return false;
            equipped.commit();
            state.prepaid += PortableJetpackItem.UNITS_PER_MB;
        }
        state.prepaid -= units;
        return true;
    }

    private static void applyMotion(ServerPlayer player, Vec3 motion, Vec3 next) {
        if (!next.equals(motion)) {
            player.setDeltaMovement(next);
            if (player.connection != null) player.connection.send(new ClientboundSetEntityMotionPacket(player));
        }
        if (player.connection instanceof ServerFlightCounterAccessor counter) {
            counter.hbm_m$setClientIsFloating(false);
            counter.hbm_m$setAboveGroundTickCount(0);
        }
    }

    private static Vec3 thrustModular(ModularJetpackItem.Loadout loadout, Vec3 motion, Vec3 look, float yaw) {
        Vec3 heading;
        if (loadout.control() == Part.WINGS) heading = look;
        else if (loadout.control() == Part.STABILIZER) heading = new Vec3(0, 1, 0);
        else {
            double azimuth = Math.toRadians(yaw);
            double horizontal = look.horizontalDistance();
            heading = new Vec3(Math.sin(azimuth) * look.y, horizontal, -Math.cos(azimuth) * look.y);
        }
        return capModular(motion.add(heading.scale(loadout.thrust())));
    }

    private static Vec3 glideModular(Vec3 motion, Vec3 look) {
        double speed = motion.length();
        double turn = Mth.clamp((speed - .2D) / 2D, 0D, 1D);
        if (turn == 0) return motion;
        Vec3 next = motion.lerp(look.scale(speed), turn);
        return capModular(new Vec3(next.x / .95D, next.y / (.95D + Math.max(0D, look.y) * .15D), next.z / .95D));
    }

    private static Vec3 capModular(Vec3 motion) {
        double length = motion.length();
        return length > 2.5D ? motion.scale(2.5D / length) : motion;
    }

    static Vec3 lift(Profile profile, Vec3 motion, Vec3 look) {
        double liftLimit = profile == Profile.BOOST ? .6D : .4D;
        Vec3 next = motion.y < liftLimit ? motion.add(0, .1D, 0) : motion;
        if (profile == Profile.BOOST && next.lengthSqr() < 25) return next.add(look.scale(.25D));
        if (profile == Profile.VECTORED && next.lengthSqr() < 4) return next.add(look.scale(.1D));
        return next;
    }

    static Vec3 brake(Vec3 motion) {
        double y = motion.y;
        if (y < -1) y += .2;
        else if (y < -.1) y += .1;
        else if (y < 0) y = 0;
        double boost = motion.horizontalDistanceSqr() < 4 ? 1.025 : 1;
        return new Vec3(motion.x * boost, y, motion.z * boost);
    }

    private static void exhaust(ServerPlayer player, Profile profile, boolean hover) {
        var level = player.serverLevel();
        float yaw = (float) -Math.toRadians(player.getYRot());
        var back = new Vec3(0, 0, -.29).yRot(yaw);
        var sideways = new Vec3(.135, 0, 0).yRot(yaw);
        var base = player.position().add(back).add(0, player.getEyeHeight() - .82, 0);
        ParticleOptions particle = hover ? ParticleTypes.SMOKE : profile == Profile.BOOST ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.FLAME;
        for (int i = -1; i <= 1; i += 2) {
            var nozzle = base.add(sideways.scale(i));
            level.sendParticles(particle, nozzle.x, nozzle.y, nozzle.z, 2, .035, .055, .035, .015);
        }
        if ((player.tickCount & 7) == 0)
            level.playSound(null, player, ModSounds.JETPACK_THRUST.get(), SoundSource.PLAYERS, hover ? .075F : .18F, profile == Profile.BOOST ? 1F : 1.5F);
    }
}
