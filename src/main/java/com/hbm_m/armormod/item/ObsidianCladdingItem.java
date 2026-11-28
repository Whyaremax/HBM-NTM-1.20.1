package com.hbm_m.armormod.item;

import com.hbm_m.armormod.util.ArmorModificationHelper;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;

public final class ObsidianCladdingItem extends ItemArmorMod {
    public ObsidianCladdingItem() {
        super(new Properties(), ArmorModificationHelper.cladding);
    }

    public static boolean protectsDrop(ItemStack stack) {
        return stack.getItem() instanceof ArmorItem
                && ArmorModificationHelper.pryMod(stack, ArmorModificationHelper.cladding).getItem() instanceof ObsidianCladdingItem;
    }

    @Override
    public List<Component> getEffectTooltipLines() {
        return List.of(Component.translatable("tooltip.hbm_m.obsidian_cladding"));
    }
}
