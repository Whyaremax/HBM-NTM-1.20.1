package com.hbm_m.item.protection;

import com.hbm_m.item.tools_and_armor.ModArmorMaterials;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

public final class FireProximityArmorItem extends ArmorItem {
    public static final int FIRE_THRESHOLD = 10;
    public static final float FIRE_RESISTANCE = .9F;

    public FireProximityArmorItem(Type type) {
        super(ModArmorMaterials.ASBESTOS, type, new Properties());
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        tooltip.add(Component.translatable("tooltip.hbm_m.fire_proximity_set", FIRE_THRESHOLD,
                Math.round(FIRE_RESISTANCE * 100)).withStyle(ChatFormatting.GRAY));
        if (getType() == Type.CHESTPLATE)
            tooltip.add(Component.translatable("tooltip.hbm_m.asbestos_protection").withStyle(ChatFormatting.GRAY));
    }
}
