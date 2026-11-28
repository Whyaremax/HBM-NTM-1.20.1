package com.hbm_m.powerarmor;

import com.hbm_m.mixin.ServerFlightCounterAccessor;
import com.hbm_m.sound.ModSounds;
import java.util.WeakHashMap;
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

/** Rocket boots use only authenticated control intent; the worn suit's normal tick pays their power draw. */
public final class DntRocketFlight {
    public static final int INTENT_TICKS = 12;
    private static final double MAX_THRUST = .6, MAX_GLIDE_SPEED = 1.35;
    private static final DustParticleOptions EXHAUST = new DustParticleOptions(new Vector3f(.04F, 1F, 1F), .9F);
    private static final WeakHashMap<ServerPlayer, Intent> INTENTS = new WeakHashMap<>();

    private DntRocketFlight() {}

    private static final class Intent {
        final Level level;
        final ItemStack chest;
        Vec3 position;
        long received = Long.MIN_VALUE;
        boolean enabled, boost;
        int drive;
        Intent(ServerPlayer player) {
            level = player.level();
            chest = player.getItemBySlot(EquipmentSlot.CHEST);
            position = player.position();
        }
        boolean matches(ServerPlayer player) {
            return level == player.level() && chest == player.getItemBySlot(EquipmentSlot.CHEST);
        }
    }

    public static boolean eligible(Player player) {
        return DNTArmor.hasPoweredDntSet(player) && !player.getAbilities().flying && !player.isPassenger()
                && !player.isSleeping() && !player.isFallFlying() && !player.onClimbable()
                && !player.isInWaterOrBubble() && !player.isInLava() && !PortableJetpackFlight.hasPack(player)
                && !WingFlight.hasWings(player);
    }

    public static void stop(ServerPlayer player) { INTENTS.remove(player); }

    public static void acceptInput(ServerPlayer player, boolean enabled, boolean boost, int drive) {
        if (!eligible(player) || drive < -1 || drive > 1) {
            stop(player);
            return;
        }
        var existing = INTENTS.get(player);
        if (existing == null || !existing.matches(player)) {
            existing = new Intent(player);
            INTENTS.put(player, existing);
        }
        long now = player.level().getGameTime();
        // Let a stop/release take effect immediately. Duplicate presses cannot purchase extra ticks.
        if (existing.received == now && enabled && boost) return;
        existing.received = now;
        existing.enabled = enabled;
        existing.boost = enabled && boost;
        existing.drive = enabled ? drive : 0;
    }

    public static boolean tick(ServerPlayer player) {
        var input = INTENTS.get(player);
        if (input == null) return false;
        if (!input.matches(player) || !eligible(player) || player.level().getGameTime() - input.received >= INTENT_TICKS) {
            stop(player);
            return false;
        }
        var current = player.position();
        var moved = current.subtract(input.position);
        input.position = current;
        if (moved.lengthSqr() > 9) { stop(player); return false; } // Not a usable movement sample after a teleport.
        var motion = moved.lengthSqr() > 1e-8 ? moved : player.getDeltaMovement();
        boolean airborne = !player.onGround();
        boolean crouch = airborne && player.isShiftKeyDown();
        boolean hover = input.enabled && airborne && !crouch && !input.boost;
        // Near a solid platform, leave the last fraction of a block to
        // vanilla collision. A zero-velocity hover must not pin the ground flag off.
        if (hover && motion.y <= 0 && player.level().getBlockCollisions(player,
                player.getBoundingBox().move(0, -.12, 0)).iterator().hasNext()) hover = false;
        if (!input.boost && !hover && !crouch) return false;

        var next = flightMotion(motion, player.getLookAngle(), input.boost, hover, crouch, input.drive);
        if (input.boost || hover) player.resetFallDistance();
        if (next.distanceToSqr(motion) > 1e-10) {
            player.setDeltaMovement(next);
            if (player.connection != null) player.connection.send(new ClientboundSetEntityMotionPacket(player));
        }
        if ((input.boost || hover) && player.connection instanceof ServerFlightCounterAccessor counter) {
            counter.hbm_m$setClientIsFloating(false);
            counter.hbm_m$setAboveGroundTickCount(0);
        }
        if ((input.boost || hover) && (player.tickCount & 3) == 0) playExhaust(player);
        return true;
    }

    static Vec3 flightMotion(Vec3 motion, Vec3 look, boolean boost, boolean hover, boolean crouch, int drive) {
        Vec3 next = motion;
        if (boost && motion.y < MAX_THRUST) {
            next = new Vec3(motion.x, Math.min(MAX_THRUST, motion.y + .2), motion.z);
        } else if (hover) {
            double y = motion.y < -1 ? motion.y + .4 : motion.y < -.1 ? motion.y + .2 : Math.max(0, motion.y);
            next = new Vec3(motion.x * 1.05 + look.x * .25 * drive, y, motion.z * 1.05 + look.z * .25 * drive);
            double limit = Math.max(MAX_GLIDE_SPEED, motion.horizontalDistance());
            double speed = next.horizontalDistance();
            if (speed > limit) next = new Vec3(next.x * limit / speed, y, next.z * limit / speed);
        }
        if (crouch && next.y > -3.9) next = next.add(0, -.1, 0);
        return next;
    }

    private static void playExhaust(ServerPlayer player) {
        var level = player.serverLevel();
        var sideways = new Vec3(.125, 0, 0).yRot((float) -Math.toRadians(player.yBodyRot));
        Vec3 feet = player.position().add(0, -.18, 0);
        for (int side : new int[] {-1, 1}) {
            Vec3 at = feet.add(sideways.scale(side));
            level.sendParticles(EXHAUST, at.x, at.y, at.z, 3, .045, .16, .045, .01);
        }
        if ((player.tickCount & 7) == 0)
            level.playSound(null, player, ModSounds.DNT_THRUST.get(), SoundSource.PLAYERS, .125F, 1.5F);
    }
}
