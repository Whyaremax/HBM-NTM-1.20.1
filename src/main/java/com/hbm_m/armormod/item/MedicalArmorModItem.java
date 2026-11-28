package com.hbm_m.armormod.item;

import com.hbm_m.armormod.util.ArmorModificationHelper;
import com.hbm_m.compat.FirstAidHealing;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;

public final class MedicalArmorModItem extends ItemArmorMod {
    private static final EquipmentSlot[] SLOTS = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };

    public enum Kind { BANDAID, SERUM }

    private final Kind kind;

    public MedicalArmorModItem(Kind kind) {
        super(new Properties(), ArmorModificationHelper.extra);
        this.kind = kind;
    }

    private static boolean wears(LivingEntity wearer, EquipmentSlot slot, Kind expected) {
        var stack = wearer.getItemBySlot(slot);
        return stack.getItem() instanceof ArmorItem armor && armor.getEquipmentSlot() == slot
                && ArmorModificationHelper.pryMod(stack, ArmorModificationHelper.extra).getItem()
                instanceof MedicalArmorModItem upgrade && upgrade.kind == expected;
    }

    /** The original 3% roll is independent for each fitted, worn piece. */
    public static boolean preventsHitAndHeals(LivingEntity wearer, DamageSource source) {
        if (wearer.level().isClientSide || !wearer.isAlive()
                || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || source.isCreativePlayer()) return false;
        for (var slot : SLOTS) {
            if (!wears(wearer, slot, Kind.BANDAID) || wearer.getRandom().nextInt(100) >= 3) continue;
            if (!(wearer instanceof Player player) || !FirstAidHealing.restoreLimbs(player)) {
                wearer.heal(wearer.getMaxHealth());
            }
            return true;
        }
        return false;
    }

    public static void tickSerum(LivingEntity wearer) {
        if (wearer.level().isClientSide || !wearer.isAlive() || wearer.isSpectator()
                || !wearer.hasEffect(MobEffects.POISON)) return;
        for (var slot : SLOTS) {
            if (wears(wearer, slot, Kind.SERUM) && wearer.removeEffect(MobEffects.POISON)) {
                wearer.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 100, 4));
                return;
            }
        }
    }

    @Override
    public List<Component> getEffectTooltipLines() {
        return switch (kind) {
            case BANDAID -> List.of(Component.translatable("tooltip.hbm_m.bandaid"),
                    Component.translatable("jei.hbm_m.bandaid_source"));
            case SERUM -> List.of(Component.translatable("tooltip.hbm_m.serum"),
                    Component.translatable("jei.hbm_m.serum_source"));
        };
    }

    @Override
    public List<Component> getFittedEffectTooltipLines(net.minecraft.world.item.ItemStack armor) {
        return List.of(Component.translatable(kind == Kind.BANDAID ? "tooltip.hbm_m.bandaid" : "tooltip.hbm_m.serum"));
    }
}
