package com.hbm_m.mixin;

import com.hbm_m.armormod.item.ArmorRevivalItem;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class ArmorRevivalMixin {
    // Vanilla and First Aid both take this route before finalizing a death.
    // Let held totems and other successful native protection resolve first.
    @Inject(method = "checkTotemDeathProtection", at = @At("RETURN"), cancellable = true)
    private void hbm_m$tryFittedRevival(DamageSource source, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ() && ArmorRevivalItem.tryRevive((LivingEntity) (Object) this, source)) cir.setReturnValue(true);
    }
}
