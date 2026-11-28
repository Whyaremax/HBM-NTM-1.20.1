package com.hbm_m.item.industrial;

import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** Solid assembly before the original four-bucket lubricant bill is paid. */
public final class UnlubricatedCondenserItem extends Item {
    public UnlubricatedCondenserItem(Properties properties) { super(properties); }
    @Override public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.hbm_m.condenser_unlubricated"));
    }
}
