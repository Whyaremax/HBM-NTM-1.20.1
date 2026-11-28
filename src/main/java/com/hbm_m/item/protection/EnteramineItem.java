package com.hbm_m.item.protection;

import com.hbm_m.effect.ModEffects;
import com.hbm_m.extprop.HbmLivingProps;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

import java.util.List;

/** An in-game consumable; prevents ordinary HBM Digamma exposure for ten minutes. */
public final class EnteramineItem extends Item {
    public static final int DURATION = 10 * 60 * 20;

    public EnteramineItem() { super(new Properties()); }

    @Override public UseAnim getUseAnimation(ItemStack stack) { return UseAnim.EAT; }
    @Override public int getUseDuration(ItemStack stack) { return 32; }
    @Override public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(player.getItemInHand(hand));
    }
    @Override public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity user) {
        if (!level.isClientSide && user instanceof Player player && player.isAlive()) {
            HbmLivingProps.setDigamma(player, 0);
            player.addEffect(new MobEffectInstance(ModEffects.STABILITY.get(), DURATION));
            if (!player.getAbilities().instabuild) stack.shrink(1);
        }
        return stack;
    }
    @Override public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.hbm_m.enteramine").withStyle(ChatFormatting.GRAY));
    }
}
