package com.hbm_m.item.industrial;

import com.hbm_m.recipe.SilexWavelength;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/** Original owned crystal identity and operating information; existing stack sizes are preserved. */
public final class FELCrystalItem extends Item {
    private final SilexWavelength wavelength;
    public FELCrystalItem(Properties properties, SilexWavelength wavelength) {
        super(properties);
        if (wavelength == null || wavelength == SilexWavelength.NULL) throw new IllegalArgumentException("A laser crystal needs a real wavelength");
        this.wavelength = wavelength;
    }
    @Override public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flags) {
        lines.add(Component.translatable("tooltip.hbm_m.laser_crystal.wavelength",
                Component.translatable("wavelengths.name." + wavelength.id()), wavelength.energyPerTick()).withStyle(ChatFormatting.AQUA));
        lines.add(Component.translatable("tooltip.hbm_m.laser_crystal.use").withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("tooltip.hbm_m.laser_crystal.speed").withStyle(ChatFormatting.GRAY));
    }
}
