package com.hbm_m.armormod.item;

import com.hbm_m.armormod.util.ArmorModificationHelper;
import com.hbm_m.item.ISatChip;
import com.hbm_m.satellite.SatelliteManager;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

public final class NeutrinoLensItem extends ItemArmorMod implements ISatChip {
    public NeutrinoLensItem() { super(new Properties(), ArmorModificationHelper.extra); }

    public static int fittedFrequency(Player player) {
        if (player == null || !player.isAlive() || player.isSpectator()) return -1;
        var helmet = player.getItemBySlot(EquipmentSlot.HEAD);
        if (!(helmet.getItem() instanceof ArmorItem armor) || armor.getType() != ArmorItem.Type.HELMET) return -1;
        var fitted = ArmorModificationHelper.pryMod(helmet, ArmorModificationHelper.extra);
        if (fitted.getCount() != 1 || !(fitted.getItem() instanceof NeutrinoLensItem lens)) return -1;
        int freq = lens.getFreq(fitted);
        return freq >= SatelliteManager.MIN_FREQUENCY && freq <= SatelliteManager.MAX_FREQUENCY ? freq : -1;
    }

    @Override public List<Component> getEffectTooltipLines() {
        return List.of(Component.translatable("tooltip.hbm_m.neutrino_lens.link"),
                Component.translatable("tooltip.hbm_m.neutrino_lens.use"));
    }

    @Override public List<Component> getFittedEffectTooltipLines(ItemStack armor) {
        var fitted = ArmorModificationHelper.pryMod(armor, ArmorModificationHelper.extra);
        return List.of(frequency(fitted), Component.translatable("tooltip.hbm_m.neutrino_lens.use"));
    }

    @Override public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(frequency(stack));
        super.appendHoverText(stack, level, lines, flag);
    }

    private Component frequency(ItemStack stack) {
        return Component.translatable("tooltip.hbm_m.satchip.freq", getFreq(stack)).withStyle(ChatFormatting.AQUA);
    }
}
