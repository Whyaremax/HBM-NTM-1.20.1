package com.hbm_m.item.protection;

import com.hbm_m.effect.ModEffects;
import com.hbm_m.item.ModItems;
import com.hbm_m.sound.ModSounds;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** All grades use one timed recovery effect and cannot stack separate recovery ticks. */
public final class RadawayTreatmentItem extends Item {
    public enum Grade {
        STANDARD(120), STRONG(350), FLUSH(500);

        private final int durationTicks;
        Grade(int durationTicks) { this.durationTicks = durationTicks; }
    }

    private final Grade grade;

    public RadawayTreatmentItem(Grade grade) {
        super(new Properties());
        this.grade = grade;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        var held = player.getItemInHand(hand);
        if (level.isClientSide) return InteractionResultHolder.success(held);
        if (!player.isAlive()) return InteractionResultHolder.fail(held);

        player.addEffect(new MobEffectInstance(ModEffects.RADAWAY.get(), grade.durationTicks, 0));
        level.playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.RADAWAY_USE.get(),
                player.getSoundSource(), 1F, 1F);
        if (!player.getAbilities().instabuild) {
            var bag = new ItemStack(ModItems.IV_EMPTY.get());
            held.shrink(1);
            if (held.isEmpty()) return InteractionResultHolder.consume(bag);
            if (!player.getInventory().add(bag)) player.drop(bag, false);
        }
        return InteractionResultHolder.consume(held);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        var seconds = grade.durationTicks % 20 == 0
                ? Integer.toString(grade.durationTicks / 20) : (grade.durationTicks / 20) + ".5";
        tooltip.add(Component.translatable("tooltip.hbm_m.radaway.duration", seconds).withStyle(ChatFormatting.YELLOW));
        tooltip.add(Component.translatable("tooltip.hbm_m.radaway.reusable_bag").withStyle(ChatFormatting.GRAY));
    }
}
