package com.hbm_m.powerarmor;

import java.util.WeakHashMap;

import com.hbm_m.mixin.ServerFlightCounterAccessor;
import com.hbm_m.sound.ModSounds;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** The suit's regular armor tick pays for flight. The fill tanks are construction inputs, not fuel slots. */
public final class LunarJetpackFlight {
    public static final int INTENT_TICKS = 12;
    private static final double THRUST_LIMIT = 0.4D, MAX_ADDED_HORIZONTAL_SPEED = 0.8D;
    private static final DustParticleOptions EXHAUST = new DustParticleOptions(new Vector3f(0.8F, 0.5F, 1.0F), 0.8F);
    // Server thread only. State cannot carry over to a reconnect, respawn or dimension change.
    private static final WeakHashMap<ServerPlayer, State> ACTIVE = new WeakHashMap<>();

    private LunarJetpackFlight() {}

    private static final class State {
        final Level level;
        final ItemStack chest;
        Vec3 position;
        long lastInput = -INTENT_TICKS;
        long expires;

        State(ServerPlayer player) {
            level = player.level();
            chest = player.getItemBySlot(EquipmentSlot.CHEST);
            position = player.position();
        }
    }

    public static boolean eligible(Player player) {
        return player.isAlive() && !player.isSpectator() && !player.getAbilities().flying
                && !player.isPassenger() && !player.isSleeping() && !player.isFallFlying()
                && !player.isInWaterOrBubble() && !player.isInLava() && LunarArmor.hasPoweredWingedSet(player)
                && !PortableJetpackFlight.hasPack(player) && !WingFlight.hasWings(player);
    }

    private static State state(ServerPlayer player) {
        var state = ACTIVE.get(player);
        if (state == null || state.level != player.level() || state.chest != player.getItemBySlot(EquipmentSlot.CHEST)) {
            state = new State(player);
            ACTIVE.put(player, state);
        }
        return state;
    }

    public static void acceptInput(ServerPlayer player, boolean held) {
        if (!eligible(player)) {
            ACTIVE.remove(player);
            return;
        }
        var state = state(player);
        long now = player.level().getGameTime();
        if (!held) {
            state.expires = now;
        } else if (state.lastInput != now) {
            state.lastInput = now;
            state.expires = now + INTENT_TICKS;
        }
    }

    /** Returns whether actual thrust/glide was applied, for server-side verification. */
    public static boolean tick(ServerPlayer player) {
        if (!eligible(player)) {
            ACTIVE.remove(player);
            return false;
        }
        var state = state(player);
        var current = player.position();
        var moved = current.subtract(state.position);
        state.position = current;
        if (moved.lengthSqr() > 4.0D) { // Teleport, not a sample of flight.
            state.expires = 0;
            return false;
        }
        var motion = moved.lengthSqr() > 1.0E-8D ? moved : player.getDeltaMovement();
        boolean thrust = player.level().getGameTime() < state.expires;
        if (!thrust && (player.onGround() || !player.isShiftKeyDown() || motion.y >= -0.08D)) return false;
        var next = thrust ? (motion.y < THRUST_LIMIT ? motion.add(0, 0.1D, 0) : motion)
                : glide(motion, player.getLookAngle());
        if (thrust) player.resetFallDistance();
        if (next != motion) {
            player.setDeltaMovement(next);
            if (player.connection != null) player.connection.send(new ClientboundSetEntityMotionPacket(player));
        }
        if (player.connection != null) {
            var counter = (ServerFlightCounterAccessor) player.connection;
            counter.hbm_m$setClientIsFloating(false);
            counter.hbm_m$setAboveGroundTickCount(0);
        }
        if (thrust && (player.tickCount & 3) == 0) {
            var level = player.serverLevel();
            float yaw = (float) -Math.toRadians(player.getYRot());
            var back = new Vec3(0, 0, -0.3125D).yRot(yaw);
            var sideways = new Vec3(0.125D, 0, 0).yRot(yaw);
            var nozzles = player.position().add(back).add(0, player.getEyeHeight() - 0.9375D, 0);
            for (int side : new int[]{-1, 1}) {
                var nozzle = nozzles.add(sideways.scale(side));
                level.sendParticles(EXHAUST, nozzle.x, nozzle.y, nozzle.z, 2, 0.03D, 0.06D, 0.03D, 0.02D);
            }
            if ((player.tickCount & 7) == 0) {
                level.playSound(null, player, ModSounds.LUNAR_THRUST.get(), SoundSource.PLAYERS, 0.125F, 1.5F);
            }
        }
        return true;
    }

    static Vec3 glide(Vec3 motion, Vec3 look) {
        double redirected = -motion.y * 0.4D;
        var next = motion.add(look.x * redirected, redirected * (1.0D + look.y), look.z * redirected);
        double limit = Math.max(MAX_ADDED_HORIZONTAL_SPEED, motion.horizontalDistance());
        double speed = next.horizontalDistance();
        return speed > limit ? new Vec3(next.x * limit / speed, next.y, next.z * limit / speed) : next;
    }
}
