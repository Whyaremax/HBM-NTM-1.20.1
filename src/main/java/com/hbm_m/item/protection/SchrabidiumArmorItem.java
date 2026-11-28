package com.hbm_m.item.protection;

import com.hbm_m.item.ModItems;
import com.hbm_m.item.tools_and_armor.ModArmorMaterials;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** Unpowered heavy PPE. The helmet remains sealed without the matching body pieces. */
public final class SchrabidiumArmorItem extends ArmorItem {
    public SchrabidiumArmorItem(Type type) {
        super(ModArmorMaterials.SCHRABIDIUM, type, new Properties());
    }

    public static boolean wearsHelmet(LivingEntity entity) {
        return entity.getItemBySlot(EquipmentSlot.HEAD).is(ModItems.SCHRABIDIUM_HELMET.get());
    }

    public static boolean wearsSet(LivingEntity entity) {
        return wearsHelmet(entity)
                && entity.getItemBySlot(EquipmentSlot.CHEST).is(ModItems.SCHRABIDIUM_PLATE.get())
                && entity.getItemBySlot(EquipmentSlot.LEGS).is(ModItems.SCHRABIDIUM_LEGS.get())
                && entity.getItemBySlot(EquipmentSlot.FEET).is(ModItems.SCHRABIDIUM_BOOTS.get());
    }

    @Override public void onArmorTick(ItemStack stack, Level level, Player player) {
        if (level.isClientSide || getEquipmentSlot() != EquipmentSlot.CHEST || !player.isAlive()
                || player.isSpectator() || !wearsSet(player)) return;
        refresh(player, MobEffects.DIG_SPEED, 2);
        refresh(player, MobEffects.DAMAGE_BOOST, 2);
        refresh(player, MobEffects.JUMP, 1);
        refresh(player, MobEffects.MOVEMENT_SPEED, 2);
    }

    private static void refresh(Player player, MobEffect effect, int amplifier) {
        var existing = player.getEffect(effect);
        // Do not overwrite a potion or cause an effect packet every worn tick.
        if (existing == null || existing.getAmplifier() < amplifier
                || existing.getAmplifier() == amplifier && existing.getDuration() <= 5)
            player.addEffect(new MobEffectInstance(effect, 20, amplifier, true, false, true));
    }

    @Override public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.hbm_m.schrabidium_armor.set").withStyle(ChatFormatting.AQUA));
        if (getEquipmentSlot() == EquipmentSlot.HEAD)
            tooltip.add(Component.translatable("tooltip.hbm_m.euphemium.seal").withStyle(ChatFormatting.GRAY));
    }
}
