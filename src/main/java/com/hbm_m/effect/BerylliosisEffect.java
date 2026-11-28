package com.hbm_m.effect;

import java.util.function.Consumer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraftforge.client.extensions.common.IClientMobEffectExtensions;

/** Temporary breathing impairment; no direct damage or built-in health mutation. */
public final class BerylliosisEffect extends MobEffect {
    public BerylliosisEffect() {
        super(MobEffectCategory.HARMFUL, 0xADC2B5);
        addAttributeModifier(Attributes.MOVEMENT_SPEED, "6eba0aff-6091-4ec4-a51b-2cde543179b0",
                -0.20, AttributeModifier.Operation.MULTIPLY_TOTAL);
    }

    @Override
    public void initializeClient(Consumer<IClientMobEffectExtensions> consumer) {
        consumer.accept(new VanillaEffectIcon(MobEffects.MOVEMENT_SLOWDOWN));
    }
}
