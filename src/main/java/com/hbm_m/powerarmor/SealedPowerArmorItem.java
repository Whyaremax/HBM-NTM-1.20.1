package com.hbm_m.powerarmor;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorMaterial;

/** Marks the explicitly assigned HBM electric suits that close an airborne-hazard seal. */
public abstract class SealedPowerArmorItem extends ModPowerArmorItem {
    protected SealedPowerArmorItem(ArmorMaterial material, Type type, PowerArmorSpecs specs) {
        super(material, type, new Properties(), specs);
    }

    public static boolean isSealed(LivingEntity wearer) {
        if (ExpeditionArmor.wearsFullSet(wearer)) return true;
        if (!(wearer instanceof Player player)) return false;
        var chest = player.getItemBySlot(EquipmentSlot.CHEST).getItem();
        return (chest instanceof SealedPowerArmorItem || chest instanceof SteamSuitArmor) && hasFSBArmor(player);
    }
}
