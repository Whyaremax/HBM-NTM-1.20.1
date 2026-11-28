package com.hbm_m.mixin;

import com.hbm_m.handler.NuclearWinterSunlight;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Alters only vanilla's sunlight decision; real fire, lava and weapons remain hot. */
@Mixin(Mob.class)
public abstract class MobSunBurnMixin {
    @Inject(method = "isSunBurnTick", at = @At("RETURN"), cancellable = true)
    private void hbm_m$suppressNuclearWinterSunburn(CallbackInfoReturnable<Boolean> result) {
        if (result.getReturnValueZ()
                && NuclearWinterSunlight.suppressesSunBurn((Mob) (Object) this)) {
            result.setReturnValue(false);
        }
    }
}
