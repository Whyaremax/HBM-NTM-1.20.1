package com.hbm_m.powerarmor;

import com.hbm_m.item.tools_and_armor.ModArmorMaterials;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;

/** The legacy FAU: passive material shielding plus powered movement, thermal optics and an air seal. */
public final class FauArmor extends SealedPowerArmorItem {
    private static final PowerArmorSpecs SPECS = new PowerArmorSpecs(10_000_000, 10_000, 0, 2_500)
            .setFeatures(false, true, true, true)
            .setDR(1, 0, 0, 0, 0, 0, 0, 0)
            .setSounds("hbm_m:step.metal", "hbm_m:step.iron_jump", "hbm_m:step.iron_land")
            .addEffect(new MobEffectInstance(MobEffects.JUMP, 20, 1, true, false));

    public FauArmor(Type type) {
        super(ModArmorMaterials.FAU, type, SPECS);
    }

    public static boolean wearsFullSuit(Player player) {
        return player.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof FauArmor
                && hasFSBArmorIgnoreCharge(player);
    }
}
