package com.hbm_m.item.protection;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterials;
import net.minecraft.world.item.ItemStack;

/** Legacy iron faceplate, deliberately not a respirator. */
public final class MaskOfInfamyItem extends ArmorItem {
    public MaskOfInfamyItem() {
        super(ArmorMaterials.IRON, Type.HELMET, new Properties());
    }

    @Override public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
        return "hbm_m:textures/models/armor/mask_of_infamy.png";
    }
}
