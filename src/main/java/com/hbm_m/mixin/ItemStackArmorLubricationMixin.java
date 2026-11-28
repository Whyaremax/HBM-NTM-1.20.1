package com.hbm_m.mixin;

import com.hbm_m.armormod.item.ArmorLubricantItem;
import java.util.function.Consumer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(ItemStack.class)
public abstract class ItemStackArmorLubricationMixin {
    // Vanilla and First Aid both call this method for actual durability wear.
    // Do not repair old damage in LivingHurtEvent, where the hit may be canceled.
    @ModifyVariable(method = "hurtAndBreak", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private int hbm_m$saveWornArmorDurability(int wear, int original, LivingEntity wearer, Consumer<?> onBreak) {
        return ArmorLubricantItem.reduceWornDamage((ItemStack) (Object) this, wearer, wear);
    }
}
