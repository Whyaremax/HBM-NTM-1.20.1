package com.hbm_m.item.protection;

import com.hbm_m.item.tools_and_armor.ModArmorMaterials;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

public final class DigammaRobesItem extends ArmorItem {
    public DigammaRobesItem(Type type) {
        super(ModArmorMaterials.ROBES, type, new Properties());
    }

    @Override public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.hbm_m.digamma_robes").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.hbm_m.digamma_robes.mods").withStyle(ChatFormatting.GRAY));
    }
}
