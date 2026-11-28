package com.hbm_m.item.protection;

import java.util.EnumSet;
import java.util.List;

import com.hbm_m.sound.ModSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** Replaceable PPE cartridge. Its damage value is its accumulated in-game wear. */
public final class RespiratorFilterItem extends Item {
    public enum Protection {
        COARSE_DUST, FINE_DUST, LUNG_GAS, BLISTERING_GAS, MONOXIDE, BIOLOGICAL;

        String tooltipKey() {
            return "tooltip.hbm_m.respirator." + name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    private final EnumSet<Protection> protection;

    public RespiratorFilterItem(Protection first, Protection... more) {
        super(new Properties().durability(20_000));
        protection = EnumSet.of(first, more);
    }

    boolean protects(Protection hazard) {
        return protection.contains(hazard);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        ItemStack helmet = player.getItemBySlot(EquipmentSlot.HEAD);
        ItemStack mask = FilterCarrier.getWornMask(helmet);
        if (mask.isEmpty() || held.getDamageValue() >= held.getMaxDamage()) {
            return InteractionResultHolder.pass(held);
        }
        if (!level.isClientSide) {
            ItemStack removed = FilterCarrier.getFilter(mask);
            FilterCarrier.updateWornFilter(helmet, mask, held);
            FilterCarrier.returnFilter(player, removed);
            held.shrink(1);
            player.getInventory().setChanged();
            level.playSound(null, player.blockPosition(), ModSounds.FILTER_SCREW.get(), SoundSource.PLAYERS, 1F, 1F);
        }
        return InteractionResultHolder.sidedSuccess(held, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.hbm_m.respirator.install").withStyle(ChatFormatting.GRAY));
        for (Protection hazard : protection) tooltip.add(Component.translatable(hazard.tooltipKey()).withStyle(ChatFormatting.DARK_AQUA));
    }
}
