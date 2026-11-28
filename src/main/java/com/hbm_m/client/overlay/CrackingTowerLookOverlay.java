package com.hbm_m.client.overlay;

import com.hbm_m.blockentity.machines.MachineCrackingTowerBlockEntity;
import com.hbm_m.interfaces.ILookOverlay;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;

/** Source five-tank HUD: two feeds, three simultaneously retained coproducts. */
public final class CrackingTowerLookOverlay {
    private CrackingTowerLookOverlay() {}
    public static boolean smokeRendered;
    public static void render(GuiGraphics graphics, Level level, BlockPos controller) {
        if (!(level.getBlockEntity(controller) instanceof MachineCrackingTowerBlockEntity be)) return;
        var lines = new java.util.ArrayList<Component>();
        var tanks = be.getAllTanks();
        for (int i = 0; i < tanks.length; i++) {
            var tank = tanks[i];
            lines.add(Component.translatable("gui.hbm_m.cracking_tower.tank", i < 2 ? "→" : "←",
                    tank.getTankType().getFluidType().getDescription(), tank.getFill(), tank.getMaxFill()));
        }
        ILookOverlay.printGeneric(graphics, Component.translatable("gui.hbm_m.cracking_tower.short_title"), 0xffff00, 0x404000,
                IcfLookOverlay.bounded(net.minecraft.client.Minecraft.getInstance(), lines));
        if (Boolean.getBoolean("hbm_m.clientSmoke")) smokeRendered = true;
    }
}
