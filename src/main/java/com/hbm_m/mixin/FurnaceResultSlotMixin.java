package com.hbm_m.mixin;

import com.hbm_m.handler.MedicalArmorLoot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.FurnaceResultSlot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FurnaceResultSlot.class)
public abstract class FurnaceResultSlotMixin {
    @Shadow @Final private Player player;
    @Shadow private int removeCount;

    @Inject(method = "checkTakeAchievements", at = @At("HEAD"))
    private void hbm$awardArmorBonusOnce(ItemStack output, CallbackInfo ci) {
        // Forge also emits ItemSmeltedEvent from onTake after shift-click's
        // onQuickCraft has reset the removed count. Only a paid extraction rolls.
        if (removeCount > 0) MedicalArmorLoot.awardFurnaceFind(player, output);
    }
}
