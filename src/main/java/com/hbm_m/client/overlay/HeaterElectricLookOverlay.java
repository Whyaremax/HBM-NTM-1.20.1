package com.hbm_m.client.overlay;

import com.hbm_m.blockentity.machines.HeaterElectricBlockEntity;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;

/** Source heat/input/output HUD, with an explicit hint for the original screwdriver setting control. */
public final class HeaterElectricLookOverlay {
    public static BlockPos smokeCore;
    public static int smokeFrames;
    public static List<String> smokeLines = List.of();
    private HeaterElectricLookOverlay() {}
    public static List<Component> lines(HeaterElectricBlockEntity be) {
        var result = new ArrayList<Component>();
        if (be.isLegacyRecoveryMode() || !be.isProcessingStateValid()) result.add(Component.translatable(be.isProcessingStateValid()
                ? "gui.hbm_m.electric_heater.recovery" : "gui.hbm_m.electric_heater.unknown_state").withStyle(ChatFormatting.GOLD));
        result.addAll(List.of(Component.translatable("gui.hbm_m.electric_heater.heat", String.format(Locale.US, "%,d", be.getHeatStored())),
                Component.literal("→ ").withStyle(ChatFormatting.GREEN).append(Component.translatable("gui.hbm_m.electric_heater.consumption", be.getConsumption()).withStyle(ChatFormatting.WHITE)),
                Component.literal("← ").withStyle(ChatFormatting.RED).append(Component.translatable("gui.hbm_m.electric_heater.generation", be.getHeatGen()).withStyle(ChatFormatting.WHITE)),
                Component.translatable("gui.hbm_m.electric_heater.setting", be.getSetting())));
        return List.copyOf(result);
    }
    public static void render(GuiGraphics graphics, Level level, BlockPos core) {
        var client = Minecraft.getInstance();
        if (client.screen != null || client.options.hideGui || !client.options.getCameraType().isFirstPerson()
                || client.gameMode == null || client.gameMode.getPlayerMode() == GameType.SPECTATOR
                || !(level.getBlockEntity(core) instanceof HeaterElectricBlockEntity be)) return;
        int x = client.getWindow().getGuiScaledWidth() / 2 + 8, y = client.getWindow().getGuiScaledHeight() / 2;
        int width = client.getWindow().getGuiScaledWidth() - x - 4;
        var title = be.getBlockState().getBlock().getName();
        graphics.drawString(client.font, title, x + 1, y - 9, 0x404000, false);
        graphics.drawString(client.font, title, x, y - 10, 0xffff00, false);
        var rendered = new ArrayList<String>();
        for (var line : lines(be)) for (var part : client.font.split(line, width)) {
            graphics.drawString(client.font, part, x, y, 0xffffff, true);
            // Text evidence retains all wrapped metrics; styled formatted sequences render directly above.
            y += 10;
        }
        for (var line : lines(be)) rendered.add(line.getString());
        if (Boolean.getBoolean("hbm_m.clientSmoke")) {
            if (client.font.width(title) > width || y - 10 + client.font.lineHeight > client.getWindow().getGuiScaledHeight() - 2)
                throw new AssertionError("Electric heater HUD escaped its canonical viewport");
            smokeCore = core.immutable(); smokeFrames++; smokeLines = List.copyOf(rendered);
        }
    }
}
