package com.hbm_m.armormod.item;

import com.hbm_m.armormod.util.ArmorModificationHelper;
import com.hbm_m.damagesource.ModDamageTypes;
import com.hbm_m.extprop.HbmLivingProps;
import com.hbm_m.util.ContaminationUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** A paid, individually wearing lining in the chest's armor-table insert slot. */
public final class ArmorInsertItem extends ItemArmorMod {
    private static final UUID SPEED_ID = UUID.fromString("bfe68fde-3068-4a99-a2f6-40b48b64794a");
    private static final float POLONIUM_DOSE_PER_SECOND = 100F;

    public enum Profile {
        KEVLAR(1500, 1F, .90F, 1F, 1F), SAPI(1750, 1F, .85F, 1F, 1F),
        ESAPI(2000, .95F, .80F, 1F, 1F), XSAPI(2500, .90F, .75F, 1F, 1F),
        STEEL(1000, 1F, .95F, .75F, .95F), DU(1500, .90F, .85F, .50F, .90F),
        POLONIUM(500, .90F, 1F, .95F, .90F), GHIORSIUM(2000, .80F, .75F, .35F, .90F),
        ERA(25, .50F, 1F, .25F, 1F), YHARONITE(9999, .01F, 1F, 1F, 1F), DOXIUM(9999, 5F, 1F, 1F, 1F);

        private final int lifetime;
        private final float general, projectile, explosion, speed;

        Profile(int lifetime, float general, float projectile, float explosion, float speed) {
            this.lifetime = lifetime;
            this.general = general;
            this.projectile = projectile;
            this.explosion = explosion;
            this.speed = speed;
        }
    }

    private final Profile profile;

    public ArmorInsertItem(Profile profile) {
        super(new Properties(), ArmorModificationHelper.kevlar, profile.lifetime);
        this.profile = profile;
    }

    /** Derived from the current insert, never written into the chestplate's saved attributes. */
    public AttributeModifier speedModifier() {
        return profile.speed == 1F ? null : new AttributeModifier(SPEED_ID, "HBM armor insert speed",
                profile.speed - 1D, AttributeModifier.Operation.MULTIPLY_TOTAL);
    }

    @Override
    public List<Component> getEffectTooltipLines() {
        var lines = new ArrayList<Component>();
        describe(lines, "damage", profile.general);
        describe(lines, "projectile", profile.projectile);
        describe(lines, "explosion", profile.explosion);
        describe(lines, "speed", profile.speed);
        if (profile == Profile.POLONIUM) lines.add(Component.translatable("tooltip.hbm_m.insert.polonium", (int) POLONIUM_DOSE_PER_SECOND));
        return lines;
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, level, lines, flag);
        lines.add(wearTooltip(stack));
    }

    public Component wearTooltip(ItemStack stack) {
        return Component.translatable("tooltip.hbm_m.insert.wear", Math.max(0, profile.lifetime - stack.getDamageValue()), profile.lifetime);
    }

    private static void describe(List<Component> lines, String name, float multiplier) {
        if (multiplier != 1F) {
            int percent = Math.round(100F * (multiplier - 1F));
            lines.add(Component.translatable("tooltip.hbm_m.insert." + name, (percent > 0 ? "+" : "") + percent));
        }
    }

    public static boolean isUsable(ItemStack stack) {
        return stack.getItem() instanceof ArmorInsertItem && stack.getCount() == 1 && stack.getDamageValue() < stack.getMaxDamage();
    }

    public static float applyImpact(LivingEntity entity, DamageSource source, float amount) {
        if (!(entity.level() instanceof ServerLevel level) || source.is(DamageTypeTags.BYPASSES_ARMOR)
                || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || source.is(ModDamageTypes.RADIATION)
                || source.is(ModDamageTypes.DIGAMMA) || source.is(ModDamageTypes.ASBESTOS)) return amount;
        var chest = entity.getItemBySlot(EquipmentSlot.CHEST);
        var stack = installed(chest);
        if (!isUsable(stack) || !(stack.getItem() instanceof ArmorInsertItem insert)) return amount;
        var profile = insert.profile;
        double adjusted = (double) amount * profile.general;
        if (source.is(DamageTypeTags.IS_PROJECTILE)) adjusted *= profile.projectile;
        if (source.is(DamageTypeTags.IS_EXPLOSION)) adjusted *= profile.explosion;

        stack.setDamageValue(stack.getDamageValue() + 1);
        if (stack.getDamageValue() >= stack.getMaxDamage()) {
            ArmorModificationHelper.removeMod(chest, ArmorModificationHelper.kevlar);
            entity.broadcastBreakEvent(EquipmentSlot.CHEST);
        } else {
            ArmorModificationHelper.applyMod(chest, stack);
        }
        if (profile == Profile.ERA) {
            // The legacy tiny puff does not need a real damage/terrain explosion.
            level.sendParticles(ParticleTypes.POOF, entity.getX(), entity.getY(.65), entity.getZ(), 4, .18, .18, .18, .02);
            entity.playSound(SoundEvents.GENERIC_EXPLODE, .22F, 1.8F);
        }
        return (float) Math.min(adjusted, Float.MAX_VALUE);
    }

    public static void tickExposure(LivingEntity entity) {
        if (!(entity.level() instanceof ServerLevel) || entity.tickCount % 20 != 0 || !entity.isAlive()
                || entity instanceof Player player && (player.isCreative() || player.isSpectator())) return;
        var installed = installed(entity.getItemBySlot(EquipmentSlot.CHEST));
        if (isUsable(installed) && installed.getItem() instanceof ArmorInsertItem insert && insert.profile == Profile.POLONIUM
                && !ContaminationUtil.isRadImmune(entity)) {
            // This is an emitting device inside the armor; its own shielding does not protect the wearer.
            HbmLivingProps.incrementRadiation(entity, POLONIUM_DOSE_PER_SECOND);
        }
    }

    private static ItemStack installed(ItemStack chest) {
        return chest.getItem() instanceof ArmorItem armor && armor.getEquipmentSlot() == EquipmentSlot.CHEST
                ? ArmorModificationHelper.pryMod(chest, ArmorModificationHelper.kevlar) : ItemStack.EMPTY;
    }
}
