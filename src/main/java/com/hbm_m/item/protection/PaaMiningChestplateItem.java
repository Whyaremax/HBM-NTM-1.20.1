package com.hbm_m.item.protection;

import com.hbm_m.item.ModItems;
import com.hbm_m.item.tools_and_armor.ModArmorMaterials;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Legacy three-piece PaA armor: leaves the head slot free and grants Haste I. */
public final class PaaMiningChestplateItem extends ArmorItem {
    public PaaMiningChestplateItem() {
        super(ModArmorMaterials.PAA_MINING, Type.CHESTPLATE, new Properties());
    }

    @Override
    public void onArmorTick(ItemStack stack, Level level, Player player) {
        if (!level.isClientSide && player.tickCount % 10 == 0
                && player.getItemBySlot(EquipmentSlot.LEGS).is(ModItems.PAA_MINING_LEGGINGS.get())
                && player.getItemBySlot(EquipmentSlot.FEET).is(ModItems.PAA_MINING_BOOTS.get())) {
            player.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, 20, 0, true, false, true));
        }
    }
}
