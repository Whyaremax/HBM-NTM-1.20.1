package com.hbm_m.item.protection;

import com.hbm_m.item.tools_and_armor.ModArmorMaterials;
import com.hbm_m.powerarmor.render.MiningHelmetModels;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

public final class FabulousHatItem extends ArmorItem {
    public static final float THRESHOLD = 2F;

    public FabulousHatItem() {
        super(ModArmorMaterials.ALLOY, Type.HELMET, new Properties());
    }

    public static boolean reduces(LivingEntity wearer, DamageSource source) {
        return wearer.getItemBySlot(EquipmentSlot.HEAD).getItem() instanceof FabulousHatItem
                && !source.is(DamageTypeTags.BYPASSES_ARMOR) && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
    }

    @Override public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        MiningHelmetModels.hideVanilla(consumer);
    }

    @Override public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.hbm_m.no9.threshold", THRESHOLD).withStyle(ChatFormatting.BLUE));
        tooltip.add(Component.translatable("tooltip.hbm_m.nossy_hat.source").withStyle(ChatFormatting.GRAY));
    }
}
