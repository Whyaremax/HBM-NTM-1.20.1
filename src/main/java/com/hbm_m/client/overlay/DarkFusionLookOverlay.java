package com.hbm_m.client.overlay;

import com.hbm_m.block.machines.dfc.DarkFusionBlock.Role;
import com.hbm_m.blockentity.machines.dfc.DarkFusionBlockEntity;
import com.hbm_m.interfaces.ILookOverlay;
import com.hbm_m.util.EnergyFormatter;
import java.util.ArrayList;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import net.minecraftforge.fluids.FluidStack;

public final class DarkFusionLookOverlay {
    private DarkFusionLookOverlay() {}

    public static void render(GuiGraphics graphics, Level level, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof DarkFusionBlockEntity part)) return;
        var lines = new ArrayList<Component>();
        if (part.role() == Role.CORE) {
            lines.add(Component.translatable(key("status." + part.status().name().toLowerCase(Locale.ROOT))));
            lines.add(Component.translatable(key("heat"), part.heat()));
            lines.add(Component.translatable(key("field"), part.field()));
        } else if (part.beamLength() > 0) {
            lines.add(Component.translatable(key("beam"), part.beamLength()));
        }
        if (part.role() == Role.CORE || part.role() == Role.RECEIVER) {
            lines.add(Component.translatable(key("gross"), EnergyFormatter.formatWithUnit(part.lastGenerated(), "FE/t"))
                    .withStyle(ChatFormatting.AQUA));
        }
        if (part.getMaxEnergyStored() > 0) {
            lines.add(Component.translatable(key("charge"), EnergyFormatter.format(part.getEnergyStored()),
                    EnergyFormatter.formatWithUnit(part.getMaxEnergyStored(), "FE")));
        }
        for (int i = 0; i < part.tankCount(); i++) {
            int amount = part.tankFill(i);
            var fluid = BuiltInRegistries.FLUID.get(part.tankFluidId(i));
            var label = new FluidStack(fluid, Math.max(1, amount));
            if (!label.isEmpty()) {
                lines.add(Component.translatable("gui.hbm_m.fusion.fluid", label.getDisplayName(), amount, part.tankCapacity(i)));
            }
        }
        ILookOverlay.printGeneric(graphics, part.getDisplayName(), 0xFFCF42, 0x60501A, lines);
    }

    private static String key(String path) { return "gui.hbm_m.dfc." + path; }
}
