package com.hbm_m.item.food;

import com.hbm_m.extprop.HbmLivingProps;
import com.hbm_m.sound.ModSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

/** Legacy smoking animation and radiation, without the retired lung-disease counters. */
public final class CigaretteItem extends Item {
    public CigaretteItem(Properties properties) {
        super(properties);
    }

    @Override public int getUseDuration(ItemStack stack) { return 30; }
    @Override public UseAnim getUseAnimation(ItemStack stack) { return UseAnim.BOW; }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        return ItemUtils.startUsingInstantly(level, player, hand);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (level instanceof ServerLevel server) {
            server.playSound(null, entity.blockPosition(), ModSounds.PLAYER_COUGH.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
            var smoke = entity.getEyePosition().add(entity.getLookAngle().scale(0.35)).add(0, -0.18, 0);
            server.sendParticles(ParticleTypes.SMOKE, smoke.x, smoke.y, smoke.z, 24, 0.12, 0.10, 0.12, 0.025);
            if (!(entity instanceof Player player && player.getAbilities().instabuild)) {
                stack.shrink(1);
                HbmLivingProps.incrementRadiation(entity, 100F);
            }
        }
        return stack;
    }
}
