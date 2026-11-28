package com.hbm_m.hazard.modifier;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/** RBMK rod/pellet radiation scaling — logic restored when RBMK fuel items are ported. */
public class HazardModifierRBMKRadiation extends HazardModifier {

    float target;
    boolean linear = false;

    public HazardModifierRBMKRadiation(float target, boolean linear) {
        this.target = target;
        this.linear = linear;
    }

    @Override
    public float modify(ItemStack stack, LivingEntity holder, float level) {
        if (!(stack.getItem() instanceof com.hbm_m.item.rbmk.RBMKRodItem)) return level;
        double spent = net.minecraft.util.Mth.clamp(1 - com.hbm_m.item.rbmk.RBMKRodItem.getEnrichment(stack), 0, 1);
        return (float) (level + (target - level) * (linear ? spent : Math.sqrt(spent)));
    }
}
