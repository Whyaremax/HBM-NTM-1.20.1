package com.hbm_m.powerarmor;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** The legacy Bismuth set is mechanical armour, not a Forge Energy consumer. */
public final class BismuthArmor extends ModArmorFSB {
    public BismuthArmor(ArmorMaterial material, Type type, Properties properties) {
        super(material, type, properties, "hbm_m:textures/block/armor/bismuth.png");
        setDashCount(3);
        addEffect(new MobEffectInstance(MobEffects.JUMP, 20, 6, true, false));
        addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 20, 6, true, false));
        addEffect(new MobEffectInstance(MobEffects.REGENERATION, 30, 1, true, false));
        addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 300, 0, true, false));
    }

    public static boolean wearsSet(Player player) {
        return player.isAlive() && !player.isSpectator()
                && player.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof BismuthArmor
                && ModArmorFSB.hasFSBArmor(player);
    }

    @Override
    @SuppressWarnings("removal")
    public void onArmorTick(ItemStack stack, Level level, Player player) {
        if (level.isClientSide || player.getItemBySlot(EquipmentSlot.CHEST) != stack || !wearsSet(player)) return;
        for (var granted : effects) {
            var current = player.getEffect(granted.getEffect());
            int refreshAt = granted.getEffect() == MobEffects.NIGHT_VISION ? 205 : 5;
            // Let Regeneration cross 25 ticks once per cycle instead of resetting its clock every tick.
            // Never shorten a longer potion or replace a stronger amplifier.
            if (current == null || current.getAmplifier() < granted.getAmplifier()
                    || current.getAmplifier() == granted.getAmplifier() && current.getDuration() >= 0
                    && current.getDuration() <= refreshAt) {
                player.addEffect(new MobEffectInstance(granted));
            }
        }
    }

    @Override public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.hbm_m.bismuth.unpowered",
                Component.keybind("key.hbm_m.power_armor_dash")).withStyle(ChatFormatting.GRAY));
    }
}
