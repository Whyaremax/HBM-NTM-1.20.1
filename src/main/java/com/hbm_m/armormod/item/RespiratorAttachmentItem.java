package com.hbm_m.armormod.item;

import java.util.List;

import com.hbm_m.armormod.util.ArmorModificationHelper;
import com.hbm_m.item.protection.FilterCarrier;
import com.hbm_m.item.protection.RespiratorItem.Style;

import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** Helmet-slot armor-table upgrade, not standalone armor. */
public final class RespiratorAttachmentItem extends ItemArmorMod implements FilterCarrier {
    private final Style style;

    public RespiratorAttachmentItem(boolean monoxide) {
        super(new Properties(), ArmorModificationHelper.helmet_only);
        this.style = monoxide ? Style.MONO : Style.M65;
    }

    @Override
    public Style respiratorStyle() {
        return style;
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        FilterCarrier.appendFilterTooltip(stack, tooltip);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (!player.isShiftKeyDown()) return InteractionResultHolder.pass(held);
        ItemStack filter = FilterCarrier.getFilter(held);
        if (filter.isEmpty()) return InteractionResultHolder.pass(held);
        if (!level.isClientSide) {
            FilterCarrier.setFilter(held, ItemStack.EMPTY);
            FilterCarrier.returnFilter(player, filter);
        }
        return InteractionResultHolder.sidedSuccess(held, level.isClientSide);
    }
}
