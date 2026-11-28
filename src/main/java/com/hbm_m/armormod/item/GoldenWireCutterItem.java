package com.hbm_m.armormod.item;

import com.hbm_m.armormod.util.ArmorModificationHelper;
import com.hbm_m.handler.CreeperDisarm;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

public final class GoldenWireCutterItem extends ItemArmorMod {
    public static final int WORN_RANGE = 5;
    public static final int PEDESTAL_RANGE = 25;
    public static final int PEDESTAL_INTERVAL = 60;

    public GoldenWireCutterItem() { super(new Properties(), ArmorModificationHelper.extra); }

    public static void tickWorn(LivingEntity wearer) {
        if (!(wearer.level() instanceof ServerLevel level) || !wearer.isAlive() || wearer.isSpectator()
                || level.getGameTime() % 20 != 0) return;
        for (var armor : wearer.getArmorSlots()) {
            var installed = ArmorModificationHelper.pryMod(armor, ArmorModificationHelper.extra);
            if (installed.getItem() instanceof GoldenWireCutterItem
                    && installed.getCount() == 1 && ArmorModificationHelper.isApplicable(armor, installed)) {
                CreeperDisarm.pulse(level, wearer.getBoundingBox().inflate(WORN_RANGE), wearer);
                return;
            }
        }
    }

    @Override public List<Component> getEffectTooltipLines() {
        return List.of(Component.translatable("tooltip.hbm_m.gold_cutter.worn", WORN_RANGE));
    }

    @Override public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, level, lines, flag);
        lines.add(Component.translatable("tooltip.hbm_m.gold_cutter.pedestal", PEDESTAL_RANGE));
    }
}
