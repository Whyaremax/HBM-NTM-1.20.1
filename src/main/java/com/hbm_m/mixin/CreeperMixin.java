package com.hbm_m.mixin;

import com.hbm_m.entity.mob.EntityCreeperGold;
import com.hbm_m.entity.mob.EntityCreeperPhosgene;
import com.hbm_m.entity.mob.EntityCreeperTainted;
import com.hbm_m.entity.mob.EntityCreeperVolatile;
import com.hbm_m.handler.CreeperDisarm;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.SwellGoal;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Перехват ванильного взрыва крипера для HBM-вариантов
 * ({@code explodeCreeper()} private, без cross-module invokespecial).
 */
@Mixin(Creeper.class)
public abstract class CreeperMixin extends Monster implements CreeperDisarm.FuseAccess {
    @Shadow @Final private static EntityDataAccessor<Boolean> DATA_IS_IGNITED;
    @Shadow private int oldSwell;
    @Shadow private int swell;
    @Shadow public abstract void setSwellDir(int dir);

    protected CreeperMixin(EntityType<? extends Monster> type, Level level) { super(type, level); }

    @Override public void hbm_m$resetFuse() {
        this.entityData.set(DATA_IS_IGNITED, false);
        this.setSwellDir(-1);
        this.swell = 0;
        this.oldSwell = 0;
    }

    @Override public void hbm_m$removeSwellGoal() {
        goalSelector.getAvailableGoals().stream().map(wrapped -> wrapped.getGoal())
                .filter(SwellGoal.class::isInstance).toList().forEach(goalSelector::removeGoal);
    }

    @Inject(method = "readAdditionalSaveData", at = @At("RETURN"))
    private void hbm_m$restoreDisarmed(CompoundTag tag, CallbackInfo ci) {
        if (CreeperDisarm.isDefused((Creeper) (Object) this)) {
            hbm_m$removeSwellGoal();
            hbm_m$resetFuse();
        }
    }

    @Inject(method = "ignite", at = @At("HEAD"), cancellable = true)
    private void hbm_m$blockIgnition(CallbackInfo ci) {
        if (CreeperDisarm.isDefused((Creeper) (Object) this)) ci.cancel();
    }

    @Inject(method = "setSwellDir", at = @At("HEAD"), cancellable = true)
    private void hbm_m$blockSwell(int dir, CallbackInfo ci) {
        if (dir > 0 && CreeperDisarm.isDefused((Creeper) (Object) this)) ci.cancel();
    }

    @Inject(method = "mobInteract", at = @At("HEAD"), cancellable = true)
    private void hbm_m$keepIgniter(Player player, InteractionHand hand, CallbackInfoReturnable<InteractionResult> ci) {
        if (!level().isClientSide && player.getItemInHand(hand).is(ItemTags.CREEPER_IGNITERS)
                && CreeperDisarm.isDefused((Creeper) (Object) this)) ci.setReturnValue(InteractionResult.CONSUME);
    }

    @Inject(method = "explodeCreeper", at = @At("HEAD"), cancellable = true)
    private void hbm_m$explodeCreeper(CallbackInfo ci) {
        if (CreeperDisarm.isDefused((Creeper) (Object) this)) {
            hbm_m$resetFuse();
            ci.cancel();
        } else if ((Object) this instanceof EntityCreeperTainted tainted) {
            tainted.taintedExplode();
            ci.cancel();
        } else if ((Object) this instanceof EntityCreeperVolatile volatileCreeper) {
            volatileCreeper.volatileExplode();
            ci.cancel();
        } else if ((Object) this instanceof EntityCreeperPhosgene phosgene) {
            phosgene.phosgeneExplode();
            ci.cancel();
        } else if ((Object) this instanceof EntityCreeperGold goldCreeper) {
            goldCreeper.goldExplode();
            ci.cancel();
        }
    }
}
