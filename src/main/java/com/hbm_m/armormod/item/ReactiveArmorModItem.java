package com.hbm_m.armormod.item;

import com.hbm_m.armormod.util.ArmorModificationHelper;
import com.hbm_m.effect.ModEffects;
import com.hbm_m.extprop.HbmLivingProps;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.tags.DamageTypeTags;

/** Three independent loot-only upgrades that occupy the armor table's Special slot. */
public final class ReactiveArmorModItem extends ItemArmorMod {
    public enum Kind {
        QUARTZ("quartz_plutonium"), GLORY("morning_glory"), MILK("spider_milk");
        private final String id;
        Kind(String id) { this.id = id; }
    }

    private static final EquipmentSlot[] ARMOR = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };
    private final Kind kind;

    public ReactiveArmorModItem(Kind kind) {
        super(new Properties(), ArmorModificationHelper.extra);
        this.kind = kind;
    }

    private static Kind wornIn(LivingEntity wearer, EquipmentSlot slot) {
        var stack = wearer.getItemBySlot(slot);
        if (!(stack.getItem() instanceof ArmorItem armor) || armor.getEquipmentSlot() != slot) return null;
        return ArmorModificationHelper.pryMod(stack, ArmorModificationHelper.extra).getItem()
                instanceof ReactiveArmorModItem part ? part.kind : null;
    }

    /** Run before vanilla and First Aid's potion-based damage reduction. */
    public static void onHit(LivingEntity wearer, DamageSource source) {
        if (wearer.level().isClientSide || !wearer.isAlive()
                || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || source.isCreativePlayer()) return;
        int reduction = 0;
        for (var slot : ARMOR) {
            var part = wornIn(wearer, slot);
            if (part == Kind.QUARTZ) reduction += 10;
            if (part == Kind.GLORY && wearer.getRandom().nextInt(20) == 0) {
                wearer.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 100, 4));
            }
        }
        if (reduction != 0) {
            float dose = HbmLivingProps.getRadiation(wearer);
            if (dose > 0F) HbmLivingProps.setRadiation(wearer, Math.max(0F, dose - reduction));
        }
    }

    public static void tickProtection(LivingEntity wearer) {
        if (wearer.level().isClientSide || !wearer.isAlive() || wearer.isSpectator() || wearer.getActiveEffects().isEmpty()) return;
        boolean wither = wearer.hasEffect(MobEffects.WITHER);
        for (var slot : ARMOR) {
            var part = wornIn(wearer, slot);
            if (part == Kind.GLORY && wither) {
                wearer.removeEffect(MobEffects.WITHER);
                wither = false;
            } else if (part == Kind.MILK) {
                // Effect removal calls hooks, so snapshot candidates before iterating removals.
                var toRemove = new ArrayList<MobEffect>();
                for (var effect : wearer.getActiveEffects()) {
                    if (cleanses(effect.getEffect())) toRemove.add(effect.getEffect());
                }
                toRemove.forEach(wearer::removeEffect);
                return;
            }
        }
    }

    private static boolean cleanses(MobEffect effect) {
        // These modern exposure diseases are not ordinary potion debuffs.
        return effect.getCategory() == MobEffectCategory.HARMFUL
                && effect != ModEffects.ASBESTOS_CANCER.get() && effect != ModEffects.BERYLLIOSIS.get();
    }

    @Override public List<Component> getEffectTooltipLines() {
        return List.of(Component.translatable("tooltip.hbm_m." + kind.id),
                Component.translatable("jei.hbm_m." + kind.id + "_source"));
    }

    @Override public List<Component> getFittedEffectTooltipLines(ItemStack armor) {
        return List.of(Component.translatable("tooltip.hbm_m." + kind.id));
    }
}
