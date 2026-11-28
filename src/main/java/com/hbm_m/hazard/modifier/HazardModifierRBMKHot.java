package com.hbm_m.hazard.modifier;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/** RBMK hull heat → hot hazard — logic restored when {@code ItemRBMKRod} is ported. */
public class HazardModifierRBMKHot extends HazardModifier {

    @Override
    public float modify(ItemStack stack, LivingEntity holder, float level) {
        if (!(stack.getItem() instanceof com.hbm_m.item.rbmk.RBMKRodItem)) return 0;
        double heat = com.hbm_m.item.rbmk.RBMKRodItem.getHullHeat(stack);
        return heat <= 200 ? 0 : (float) Math.min(10, (heat - 200) / 100) * level;
    }
}
