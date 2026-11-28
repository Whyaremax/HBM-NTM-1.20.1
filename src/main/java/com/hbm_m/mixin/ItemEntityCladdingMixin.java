package com.hbm_m.mixin;

import com.hbm_m.armormod.item.ObsidianCladdingItem;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ItemEntity.class)
public abstract class ItemEntityCladdingMixin {
    // Consult the current stack instead of permanently setting an entity invulnerable on toss.
    @Inject(method = "hurt", at = @At("HEAD"), cancellable = true)
    private void hbm_m$protectCladArmor(DamageSource source, float amount, CallbackInfoReturnable<Boolean> result) {
        ItemEntity item = (ItemEntity) (Object) this;
        if (!source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) && !source.isCreativePlayer()
                && ObsidianCladdingItem.protectsDrop(item.getItem())) result.setReturnValue(false);
    }
}
