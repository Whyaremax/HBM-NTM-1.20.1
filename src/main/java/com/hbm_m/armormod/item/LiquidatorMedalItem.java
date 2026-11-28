package com.hbm_m.armormod.item;

import com.hbm_m.armormod.util.ArmorModificationHelper;
import com.hbm_m.config.ModClothConfig;
import com.hbm_m.extprop.HbmLivingProps;
import com.hbm_m.radiation.PlayerHandler;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;

public final class LiquidatorMedalItem extends ItemArmorMod {
    public LiquidatorMedalItem() {
        super(new Properties(), ArmorModificationHelper.plate_only);
    }

    @Override public List<Component> getEffectTooltipLines() {
        return List.of(Component.translatable("tooltip.hbm_m.liquidator_medal"));
    }

    public static void tickDose(LivingEntity wearer) {
        if (wearer.level().isClientSide() || !wearer.isAlive() || wearer.isSpectator()
                || !ModClothConfig.get().enableRadiation) return;
        var chest = wearer.getItemBySlot(EquipmentSlot.CHEST);
        if (!(chest.getItem() instanceof ArmorItem armor) || armor.getEquipmentSlot() != EquipmentSlot.CHEST
                || !(ArmorModificationHelper.pryMod(chest, ArmorModificationHelper.plate_only).getItem() instanceof LiquidatorMedalItem)) return;
        // 0.5 RAD per tick, exactly the original 10 RAD/s when the chestplate is worn.
        // The player's existing periodic HUD packet handles synchronization.
        if (wearer instanceof Player player) PlayerHandler.decrementPlayerRadsOnTick(player, .5F);
        else if (HbmLivingProps.getRadiation(wearer) > 0) HbmLivingProps.incrementRadiation(wearer, -.5F);
    }
}
