package com.hbm_m.item.protection;

import com.hbm_m.config.ModClothConfig;
import com.hbm_m.effect.ModEffects;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

/** Consumables protect against future HBM radiation without clearing dose or symptoms. */
public final class RadiationPreventionItem extends Item {
    public enum Profile {
        IODINE(90, .1F),
        RADX(180, .2F);

        private final int durationSeconds;
        private final float resistance;

        Profile(int durationSeconds, float resistance) {
            this.durationSeconds = durationSeconds;
            this.resistance = resistance;
        }

        public float resistance() { return resistance; }
        public int durationTicks() { return durationSeconds * 20; }
        public MobEffect effect() { return this == IODINE ? ModEffects.IODINE.get() : ModEffects.RADX.get(); }
    }

    private final Profile profile;

    public RadiationPreventionItem(Profile profile) {
        super(new Properties());
        this.profile = profile;
    }

    @Override public UseAnim getUseAnimation(ItemStack stack) { return UseAnim.EAT; }
    @Override public int getUseDuration(ItemStack stack) { return 32; }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        var held = player.getItemInHand(hand);
        if (!level.isClientSide && !ModClothConfig.get().enableRadiation)
            return InteractionResultHolder.fail(held);
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(held);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity user) {
        if (!level.isClientSide && ModClothConfig.get().enableRadiation && user instanceof Player player && player.isAlive()) {
            player.addEffect(new MobEffectInstance(profile.effect(), profile.durationTicks(), 0, false, false, true));
            if (!player.getAbilities().instabuild) stack.shrink(1);
        }
        return stack;
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        int percent = (int) Math.round(100 * (1 - Math.pow(10, -profile.resistance())));
        tooltip.add(Component.translatable("tooltip.hbm_m.radiation_prevention.reduction",
                percent, profile.durationSeconds).withStyle(ChatFormatting.YELLOW));
        tooltip.add(Component.translatable("tooltip.hbm_m.radiation_prevention.future_only").withStyle(ChatFormatting.GRAY));
    }
}
