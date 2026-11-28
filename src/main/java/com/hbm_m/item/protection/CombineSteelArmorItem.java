package com.hbm_m.item.protection;

import com.hbm_m.item.ModItems;
import com.hbm_m.item.tools_and_armor.ModArmorMaterials;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/** Legacy unpowered CMB Steel armor. Radiation shielding is per piece; buffs need a matching set. */
public final class CombineSteelArmorItem extends ArmorItem {
    public CombineSteelArmorItem(Type type) {
        super(ModArmorMaterials.COMBINE_STEEL, type, new Properties());
    }

    @Override
    public void onArmorTick(ItemStack stack, Level level, Player player) {
        if (level.isClientSide || getType() != Type.CHESTPLATE || !player.isAlive() || player.isSpectator()
                || !player.getItemBySlot(EquipmentSlot.HEAD).is(ModItems.CMB_HELMET.get())
                || !player.getItemBySlot(EquipmentSlot.CHEST).is(ModItems.CMB_PLATE.get())
                || !player.getItemBySlot(EquipmentSlot.LEGS).is(ModItems.CMB_LEGS.get())
                || !player.getItemBySlot(EquipmentSlot.FEET).is(ModItems.CMB_BOOTS.get())) return;
        refresh(player, MobEffects.MOVEMENT_SPEED, 2);
        refresh(player, MobEffects.DIG_SPEED, 2);
        refresh(player, MobEffects.DAMAGE_BOOST, 4);
    }

    private static void refresh(Player player, MobEffect effect, int amplifier) {
        var existing = player.getEffect(effect);
        if (existing == null || existing.getAmplifier() < amplifier
                || existing.getAmplifier() == amplifier && existing.getDuration() <= 5) {
            player.addEffect(new MobEffectInstance(effect, 20, amplifier, true, false, true));
        }
    }

    @Override public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.hbm_m.cmb_set").withStyle(ChatFormatting.AQUA));
    }
}
