package com.hbm_m.powerarmor;

import com.hbm_m.armormod.item.BottledCloudItem;
import com.hbm_m.network.ModPacketHandler;
import com.hbm_m.network.SuitDashHudPacket;
import com.hbm_m.sound.ModSounds;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Server-owned legacy stamina. Clients may request an input direction, never a velocity or a refill. */
public final class SuitDash {
    public static final int STAMINA_PER_DASH = 30;
    public static final int MAX_CHARGES = 6;
    private static final int RECOVERY = 5;
    private static final Map<ServerPlayer, State> ACTIVE = new WeakHashMap<>();

    private static class State {
        int stamina, cooldown, lastCharges, lastStamina;
    }

    private SuitDash() {}

    public static int charges(Player player) {
        if (player == null || !player.isAlive() || player.isSpectator()) return 0;
        return (BismuthArmor.wearsSet(player) ? 3 : 0) + (BottledCloudItem.isInstalled(player) ? 3 : 0);
    }

    public static int stamina(ServerPlayer player) {
        var state = ACTIVE.get(player);
        return state == null ? 0 : Math.min(state.stamina, charges(player) * STAMINA_PER_DASH);
    }

    public static void tick(ServerPlayer player) {
        int charges = charges(player);
        if (charges == 0) {
            var old = ACTIVE.remove(player);
            if (old != null) sync(player, old, 0, 0);
            return;
        }
        var state = ACTIVE.computeIfAbsent(player, ignored -> new State());
        if (state.cooldown > 0) state.cooldown--;
        int before = state.stamina;
        state.stamina = Math.min(charges * STAMINA_PER_DASH, state.stamina + 1);
        if (state.stamina > before && state.stamina % STAMINA_PER_DASH == 0 && tracked(player))
            player.playNotifySound(ModSounds.TOOL_TECH_BOOP.get(), SoundSource.PLAYERS, .6F,
                    1 + (state.stamina / STAMINA_PER_DASH - 1) / 12F);
        sync(player, state, charges, state.stamina);
    }

    public static boolean tryDash(ServerPlayer player, int forward, int strafe) {
        if (forward < -1 || forward > 1 || strafe < -1 || strafe > 1
                || player.containerMenu != player.inventoryMenu || player.isPassenger() || player.getAbilities().flying) return false;
        int charges = charges(player);
        var state = ACTIVE.get(player);
        if (charges == 0 || state == null || state.cooldown > 0 || state.stamina < STAMINA_PER_DASH) return false;
        if (forward == 0 && strafe == 0) forward = 1;
        var look = player.getLookAngle();
        var side = look.yRot((float) (Math.PI / 2));
        Vec3 impulse = new Vec3(look.x * forward + side.x * strafe, 0, look.z * forward + side.z * strafe);
        if (impulse.lengthSqr() < 1.0E-6) return false;
        var previous = player.getDeltaMovement();
        player.setDeltaMovement(previous.x + impulse.x, 0, previous.z + impulse.z);
        player.fallDistance = 0;
        player.hurtMarked = true; // Vanilla sends the server's resulting motion to the wearer and observers.
        state.stamina = Math.min(charges * STAMINA_PER_DASH, state.stamina) - STAMINA_PER_DASH;
        state.cooldown = RECOVERY;
        player.serverLevel().playSound(null, player, ModSounds.SUIT_DASH.get(), SoundSource.PLAYERS, 1F, 1F);
        sync(player, state, charges, state.stamina);
        return true;
    }

    private static boolean tracked(ServerPlayer player) {
        return player.serverLevel().getServer().getPlayerList().getPlayer(player.getUUID()) == player;
    }

    private static void sync(ServerPlayer player, State state, int charges, int stamina) {
        if (state.lastCharges == charges && state.lastStamina == stamina) return;
        state.lastCharges = charges;
        state.lastStamina = stamina;
        if (tracked(player)) ModPacketHandler.sendToPlayer(player, SuitDashHudPacket.ID, new SuitDashHudPacket(charges, stamina));
    }
}
