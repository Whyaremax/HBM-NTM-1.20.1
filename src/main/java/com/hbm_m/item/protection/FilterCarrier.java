package com.hbm_m.item.protection;

import java.util.List;

import com.hbm_m.armormod.item.RespiratorAttachmentItem;
import com.hbm_m.armormod.util.ArmorModificationHelper;
import com.hbm_m.item.protection.RespiratorFilterItem.Protection;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;

/** Cartridge state is stored on its mask, including when the mask is nested in armor. */
public interface FilterCarrier {
    String FILTER_TAG = "hfrFilter";

    RespiratorItem.Style respiratorStyle();

    static ItemStack getFilter(ItemStack mask) {
        if (!(mask.getItem() instanceof FilterCarrier carrier) || !carrier.respiratorStyle().acceptsFilters()) return ItemStack.EMPTY;
        var tag = mask.getTag();
        if (tag == null || !tag.contains(FILTER_TAG, Tag.TAG_COMPOUND)) return ItemStack.EMPTY;
        ItemStack filter = ItemStack.of(tag.getCompound(FILTER_TAG));
        return filter.getItem() instanceof RespiratorFilterItem && filter.getDamageValue() < filter.getMaxDamage()
                ? filter.copyWithCount(1) : ItemStack.EMPTY;
    }

    static void setFilter(ItemStack mask, ItemStack filter) {
        if (filter.isEmpty()) mask.removeTagKey(FILTER_TAG);
        else mask.getOrCreateTag().put(FILTER_TAG, filter.copyWithCount(1).serializeNBT());
    }

    static ItemStack getMountedMask(ItemStack helmet) {
        if (!(helmet.getItem() instanceof ArmorItem armor) || armor.getEquipmentSlot() != EquipmentSlot.HEAD) return ItemStack.EMPTY;
        ItemStack mount = ArmorModificationHelper.pryMod(helmet, ArmorModificationHelper.helmet_only);
        return mount.getItem() instanceof RespiratorAttachmentItem && ArmorModificationHelper.isApplicable(helmet, mount)
                ? mount : ItemStack.EMPTY;
    }

    /** A built-in filter port takes precedence over a separate mount. */
    static ItemStack getWornMask(ItemStack helmet) {
        if (helmet.getItem() instanceof RespiratorItem mask && mask.acceptsFilters()) return helmet;
        return getMountedMask(helmet);
    }

    static void updateWornFilter(ItemStack helmet, ItemStack mask, ItemStack filter) {
        setFilter(mask, filter);
        if (helmet != mask) ArmorModificationHelper.applyMod(helmet, mask);
    }

    static void returnFilter(Player player, ItemStack filter) {
        if (!filter.isEmpty() && !player.getInventory().add(filter)) player.drop(filter, false);
    }

    static void appendFilterTooltip(ItemStack mask, List<Component> tooltip) {
        ItemStack filter = getFilter(mask);
        if (filter.isEmpty()) {
            tooltip.add(Component.translatable("tooltip.hbm_m.respirator.empty").withStyle(ChatFormatting.GRAY));
        } else if (filter.getItem() instanceof RespiratorFilterItem cartridge && mask.getItem() instanceof FilterCarrier carrier) {
            tooltip.add(Component.translatable("tooltip.hbm_m.respirator.loaded", filter.getHoverName(),
                    filter.getMaxDamage() - filter.getDamageValue(), filter.getMaxDamage()).withStyle(ChatFormatting.GREEN));
            for (Protection hazard : Protection.values()) {
                if (carrier.respiratorStyle().allows(hazard) && cartridge.protects(hazard)) {
                    tooltip.add(Component.translatable(hazard.tooltipKey()).withStyle(ChatFormatting.DARK_AQUA));
                }
            }
        }
    }
}
