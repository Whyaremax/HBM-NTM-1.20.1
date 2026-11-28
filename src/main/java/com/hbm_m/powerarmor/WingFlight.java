package com.hbm_m.powerarmor;

import com.hbm_m.armormod.item.WingsItem;
import com.hbm_m.mixin.ServerFlightCounterAccessor;
import java.util.WeakHashMap;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Legacy descent, braking and lift. Equipment, motion and world state are resolved on the server. */
public final class WingFlight {
    private static final int INTENT_TICKS = 12;
    private static final WeakHashMap<ServerPlayer, State> STATES = new WeakHashMap<>();
    private WingFlight() {}

    private static final class State {
        final Level level;
        final ItemStack chest;
        final WingsItem wings;
        Vec3 position;
        long lastTick = Long.MIN_VALUE, lastInput = Long.MIN_VALUE, expires = Long.MIN_VALUE;
        int forward, strafe;
        boolean thrust;
        State(ServerPlayer player, ItemStack chest, WingsItem wings) {
            level = player.level();
            this.chest = chest;
            this.wings = wings;
            position = player.position();
        }
        boolean matches(ServerPlayer player, ItemStack chest, WingsItem wings) {
            return player.level() == level && this.chest == chest && this.wings == wings;
        }
    }

    public static boolean hasWings(Player player) {
        return WingsItem.equipped(player.getItemBySlot(EquipmentSlot.CHEST)) != null;
    }

    public static boolean hasMurkyWings(Player player) {
        var wings = WingsItem.equipped(player.getItemBySlot(EquipmentSlot.CHEST));
        return wings != null && wings.murky;
    }

    private static boolean canFly(Player player) {
        return player.isAlive() && !player.isSpectator() && !player.getAbilities().flying && !player.isFallFlying()
                && !player.isPassenger() && !player.isSleeping() && !player.onClimbable() && !player.isInWaterOrBubble()
                && !player.isInLava();
    }

    private static State state(ServerPlayer player, ItemStack chest, WingsItem wings) {
        var state = STATES.get(player);
        if (state == null || !state.matches(player, chest, wings)) {
            state = new State(player, chest, wings);
            STATES.put(player, state);
        }
        return state;
    }

    /** Only signed input axes are accepted; the server chooses every motion component. */
    public static void acceptInput(ServerPlayer player, boolean enabled, boolean thrust, int forward, int strafe) {
        var chest = player.getItemBySlot(EquipmentSlot.CHEST);
        var wings = WingsItem.equipped(chest);
        if (wings == null || !wings.murky || !canFly(player)) return;
        var state = state(player, chest, wings);
        long now = player.level().getGameTime();
        if (!enabled || forward < -1 || forward > 1 || strafe < -1 || strafe > 1) {
            state.expires = now;
            state.thrust = false;
            return;
        }
        if (state.lastInput == now) {
            if (!thrust) state.thrust = false;
            return;
        }
        state.lastInput = now;
        state.expires = now + INTENT_TICKS;
        state.thrust = thrust;
        state.forward = forward;
        state.strafe = strafe;
    }

    public static void tick(ServerPlayer player) {
        var chest = player.getItemBySlot(EquipmentSlot.CHEST);
        var wings = WingsItem.equipped(chest);
        if (wings == null || !canFly(player)) {
            STATES.remove(player);
            return;
        }
        var state = state(player, chest, wings);
        long now = player.level().getGameTime();
        if (state.lastTick == now) return;
        state.lastTick = now;
        Vec3 displacement = player.position().subtract(state.position);
        state.position = player.position();
        if (displacement.lengthSqr() > 36.0D) {
            state.expires = now;
            return;
        }
        if (player.onGround()) return;
        player.resetFallDistance();
        Vec3 motion = displacement.lengthSqr() > 1.0E-8D ? displacement : player.getDeltaMovement();
        boolean enabled = now < state.expires;
        Vec3 next = wings.murky
                ? murky(motion, player.getLookAngle(), player.isShiftKeyDown(), player.isSprinting(),
                        enabled, state.thrust, state.forward, state.strafe)
                : limp(motion, player.getLookAngle(), player.isShiftKeyDown());
        if (!next.equals(motion)) {
            player.setDeltaMovement(next);
            if (player.connection != null) player.connection.send(new ClientboundSetEntityMotionPacket(player));
        }
        if ((!wings.murky || enabled) && player.connection instanceof ServerFlightCounterAccessor counter) {
            counter.hbm_m$setClientIsFloating(false);
            counter.hbm_m$setAboveGroundTickCount(0);
        }
    }

    static Vec3 limp(Vec3 motion, Vec3 look, boolean sneaking) {
        var next = new Vec3(motion.x, Math.max(-.4D, motion.y), motion.z);
        if (!sneaking || next.y >= -.08D) return next;
        double push = -next.y * .2D;
        return next.add(0, push, 0).add(look.scale(push));
    }

    static Vec3 murky(Vec3 motion, Vec3 look, boolean sneaking, boolean sprinting,
                      boolean enabled, boolean thrust, int forward, int strafe) {
        if (!enabled) return motion;
        double y = motion.y;
        if (!sneaking && thrust) y = y < .6D ? y + .2D : .8D;
        else if (!sneaking || thrust) {
            if (y < -1D) y += .4D;
            else if (y < -.1D) y += .2D;
            else if (y < 0D) y = 0D;
            else if (sneaking) {
                if (y > 1D) y -= .4D;
                else if (y > .1D) y -= .2D;
                else y = 0D;
            }
        }
        var next = new Vec3(motion.x, y, motion.z);
        // No acceleration on top of already very fast motion (including a vehicle dismount or suit dash).
        if (next.horizontalDistanceSqr() >= 9D || (forward == 0 && strafe == 0)) return next;
        var horizontal = new Vec3(look.x, 0, look.z).normalize();
        double speed = sprinting ? 1D : .25D;
        return next.add(horizontal.scale(.35D * forward * speed))
                .add(horizontal.yRot((float) (Math.PI * .5D)).scale(.15D * strafe * speed));
    }
}
