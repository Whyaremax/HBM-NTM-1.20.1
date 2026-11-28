package com.hbm_m.powerarmor;

import com.hbm_m.item.tools_and_armor.ModArmorMaterials;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/** The legacy Hazardous Environment suit. All four cells power the set bonus and seal. */
public final class HEVArmor extends SealedPowerArmorItem {
    private static final PowerArmorSpecs SPECS = new PowerArmorSpecs(1_000_000, 10_000, 0, 2_500)
            .setFeatures(false, false, false, true, true)
            .addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 20, 1, true, false))
            .addEffect(new MobEffectInstance(MobEffects.JUMP, 20, 0, true, false));

    public HEVArmor(Type type) {
        super(ModArmorMaterials.HEV, type, SPECS);
    }

    public static boolean wearsFullSuit(Player player) {
        return player.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof HEVArmor
                && hasFSBArmorIgnoreCharge(player);
    }

    public static boolean hasPoweredSeal(LivingEntity entity) {
        return entity instanceof Player player
                && player.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof HEVArmor
                && hasFSBArmor(player);
    }
}
