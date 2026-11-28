package com.hbm_m.effect;

import java.util.function.Consumer;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraftforge.client.extensions.common.IClientMobEffectExtensions;

/** A lasting gameplay penalty after exposure, without periodic damage or health mutation. */
public final class AsbestosCancerEffect extends MobEffect {
    public AsbestosCancerEffect() {
        super(MobEffectCategory.HARMFUL, 0xA89B82);
        addAttributeModifier(Attributes.MOVEMENT_SPEED, "35854d87-2de7-4a56-9295-01f69b818a79",
                -0.15, AttributeModifier.Operation.MULTIPLY_TOTAL);
        addAttributeModifier(Attributes.ATTACK_DAMAGE, "7ca591c8-6bb8-4c76-9e8c-06767ef0d711",
                -0.20, AttributeModifier.Operation.MULTIPLY_TOTAL);
    }

    @Override
    public void initializeClient(Consumer<IClientMobEffectExtensions> consumer) {
        consumer.accept(new VanillaEffectIcon(MobEffects.WEAKNESS));
    }
}
