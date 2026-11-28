package com.hbm_m.powerarmor;

import com.hbm_m.item.ModItems;
import com.hbm_m.network.ModPacketHandler;
import com.hbm_m.network.RemnantMeleeMotionPacket;
import com.hbm_m.sound.ModSounds;
import java.util.WeakHashMap;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.AttackEntityEvent;

/** Server-authoritative controller. Requests carry intent only; all hits are resolved at impact time. */
public final class RemnantMelee {
    public enum Move {
        PUNCH(14, 3, 9), BACKHAND(20, 8, -1), BLADES(25, 5, 15), SWEEP(30, 5, -1);

        public final int duration, firstImpact, secondImpact;
        Move(int duration, int firstImpact, int secondImpact) {
            this.duration = duration;
            this.firstImpact = firstImpact;
            this.secondImpact = secondImpact;
        }
        public boolean heavy() { return secondImpact < 0; }
        public boolean ranger() { return this == BLADES || this == SWEEP; }
    }

    private static final EquipmentSlot[] ARMOR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private static final WeakHashMap<ServerPlayer, State> STATES = new WeakHashMap<>();
    private static final double REACH = 3D;
    private static final double AIM_MARGIN = .5D;

    private RemnantMelee() {}

    private static final class State {
        long readyAt;
        long lastImpact = Long.MIN_VALUE;
        Swing active;
    }
    private record Swing(Move move, long start, ServerLevel level, int slot, ItemStack controller, ItemStack[] armor) {
        boolean stillEquipped(ServerPlayer player) {
            if (player.serverLevel() != level || player.getInventory().selected != slot || player.getMainHandItem() != controller
                    || suit(player) == null) return false;
            for (int i = 0; i < ARMOR.length; i++) if (player.getItemBySlot(ARMOR[i]) != armor[i]) return false;
            return true;
        }
    }

    public static RemnantArmor.Suit suit(Player player) {
        if (player == null || !player.isAlive() || player.isSpectator() || !player.getMainHandItem().is(ModItems.GUN_PA_MELEE.get())
                || !(player.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof RemnantArmor chest)
                || !ModArmorFSB.hasFSBArmorIgnoreCharge(player)) return null;
        return chest.suit();
    }

    public static boolean accept(ServerPlayer player, boolean heavy) {
        var suit = suit(player);
        if (suit == null || player.isSleeping() || player.isUsingItem() || player.containerMenu != player.inventoryMenu) return false;
        long time = player.server.getTickCount();
        var state = STATES.computeIfAbsent(player, ignored -> new State());
        if (time < state.readyAt) return false;
        Move move = suit == RemnantArmor.Suit.REMNANTS ? (heavy ? Move.BACKHAND : Move.PUNCH) : (heavy ? Move.SWEEP : Move.BLADES);
        var pieces = new ItemStack[ARMOR.length];
        for (int i = 0; i < ARMOR.length; i++) pieces[i] = player.getItemBySlot(ARMOR[i]);
        state.active = new Swing(move, time, player.serverLevel(), player.getInventory().selected, player.getMainHandItem(), pieces);
        state.readyAt = time + move.duration;
        ModPacketHandler.sendToPlayer(player, RemnantMeleeMotionPacket.ID, new RemnantMeleeMotionPacket(move));
        return true;
    }

    public static void tick(ServerPlayer player) {
        var state = STATES.get(player);
        if (state == null) return;
        long time = player.server.getTickCount();
        var swing = state.active;
        if (swing != null) {
            long age = time - swing.start;
            if (!swing.stillEquipped(player) || player.isSleeping() || player.containerMenu != player.inventoryMenu
                    || age >= swing.move.duration || age < 0) {
                state.active = null;
            } else if (state.lastImpact != time && (age == swing.move.firstImpact || age == swing.move.secondImpact)) {
                state.lastImpact = time;
                impact(player, swing);
            }
        }
        if (state.active == null && time >= state.readyAt) STATES.remove(player);
    }

    public static void reset(ServerPlayer player) { STATES.remove(player); }

    private static void impact(ServerPlayer player, Swing swing) {
        Move move = swing.move;
        ServerLevel level = player.serverLevel();
        Vec3 eye = player.getEyePosition();
        Vec3 reach = eye.add(player.getLookAngle().scale(REACH));
        var block = level.clip(new ClipContext(eye, reach, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        Vec3 end = block.getType() == HitResult.Type.MISS ? reach : block.getLocation();
        Entity hit = null;
        double best = eye.distanceToSqr(end) + 1E-8;
        for (Entity candidate : level.getEntities(player, new AABB(eye, end).inflate(AIM_MARGIN),
                entity -> entity.isPickable() && entity.isAlive() && entity.isAttackable() && !player.isPassengerOfSameVehicle(entity))) {
            var box = candidate.getBoundingBox().inflate(AIM_MARGIN);
            var intercept = box.contains(eye) ? eye : box.clip(eye, end).orElse(null);
            if (intercept == null || (block.getType() != HitResult.Type.MISS && !player.hasLineOfSight(candidate))) continue;
            double distance = eye.distanceToSqr(intercept);
            if (distance < best) { best = distance; hit = candidate; }
        }
        player.swing(InteractionHand.MAIN_HAND, true);
        if (hit == null) {
            if (block.getType() == HitResult.Type.BLOCK) {
                var sound = level.getBlockState(block.getBlockPos()).getSoundType();
                level.playSound(null, block.getBlockPos(), sound.getStepSound(), SoundSource.PLAYERS, 2F, 1F);
            }
            return;
        }
        if (hit instanceof Player other && !player.canHarmPlayer(other)) return;
        if (MinecraftForge.EVENT_BUS.post(new AttackEntityEvent(player, hit)) || !swing.stillEquipped(player)) return;
        var source = new StrikeSource(player, move);
        float damage = move.heavy() ? 35F : 15F;
        if (hit instanceof LivingEntity living && living.getMaxHealth() >= 100) damage *= 2.5F;
        int previousImmunity = hit.invulnerableTime;
        hit.invulnerableTime = 0; // Original timed combo contacts can both land within vanilla's recovery window.
        Vec3 previousMotion = hit.getDeltaMovement();
        if (!hit.hurt(source, damage)) {
            hit.invulnerableTime = Math.max(previousImmunity, hit.invulnerableTime);
            return;
        }
        if (hit instanceof LivingEntity living) {
            living.setDeltaMovement(previousMotion);
            if (move.heavy()) living.knockback(1.5D, player.getX() - living.getX(), player.getZ() - living.getZ());
        }
        level.playSound(null, hit.getX(), hit.getY(), hit.getZ(), move.ranger() ? ModSounds.REMNANT_BLADE.get() : ModSounds.REMNANT_PUNCH.get(),
                SoundSource.PLAYERS, 1F, .9F + player.getRandom().nextFloat() * .2F);
    }

    /** Uses the vanilla player-attack type for PvP, shields, First Aid and death attribution. */
    public static final class StrikeSource extends DamageSource {
        private final boolean heavy;

        private StrikeSource(ServerPlayer player, Move move) {
            super(player.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(DamageTypes.PLAYER_ATTACK), player);
            heavy = move.heavy();
        }

        public float pierceThreshold() { return heavy ? 15F : 5F; }
        public float pierceResistance() { return heavy ? .25F : .10F; }
    }
}
