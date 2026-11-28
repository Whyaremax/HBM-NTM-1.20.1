package com.hbm_m.armormod.item;

import com.hbm_m.armormod.util.ArmorModificationHelper;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;

public final class ArmorPolishItem extends ItemArmorMod {
    private static final EquipmentSlot[] ARMOR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    public ArmorPolishItem() {
        super(new Properties(), ArmorModificationHelper.extra);
    }

    public static boolean negatesHit(LivingEntity wearer, DamageSource source) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || source.isCreativePlayer()) return false;
        for (EquipmentSlot slot : ARMOR) {
            var stack = wearer.getItemBySlot(slot);
            if (stack.getItem() instanceof ArmorItem armor && armor.getEquipmentSlot() == slot
                    && ArmorModificationHelper.pryMod(stack, ArmorModificationHelper.extra).getItem() instanceof ArmorPolishItem
                    && wearer.getRandom().nextInt(20) == 0) return true;
        }
        return false;
    }

    @Override
    public List<Component> getEffectTooltipLines() {
        return List.of(Component.translatable("tooltip.hbm_m.armor_polish"));
    }
}
