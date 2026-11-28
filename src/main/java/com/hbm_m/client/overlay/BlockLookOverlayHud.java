package com.hbm_m.client.overlay;

import com.hbm_m.interfaces.ILookOverlay;
import com.hbm_m.multiblock.MachineInspection;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * Loader-agnostic crosshair HUD hook for blocks implementing {@link ILookOverlay}.
 *
 * Forge: typically called from RenderGuiEvent.
 * Fabric: called from HudRenderCallback.
 */
public final class BlockLookOverlayHud {
    private static final boolean INSPECTION_SMOKE = Boolean.getBoolean("hbm_m.multiblockInspectionSmoke");
    private BlockLookOverlayHud() {}

    public static void render(GuiGraphics guiGraphics) {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.player == null) return;

        HitResult hr = mc.hitResult;
        Level level = mc.level;
        if (hr == null || level == null) return;

        if (hr.getType() != HitResult.Type.BLOCK) return;
        BlockHitResult bhr = (BlockHitResult) hr;

        var pos = bhr.getBlockPos();
        if (level.getBlockState(pos).getBlock() instanceof ILookOverlay overlay) {
            overlay.printHook(guiGraphics, level, pos);
            return;
        }
        var machine = MachineInspection.target(level, pos);
        if (machine == null) return;
        var block = machine.getBlockState().getBlock();
        if (block instanceof ILookOverlay overlay) {
            overlay.printHook(guiGraphics, level, machine.getBlockPos());
            return;
        }

        var lines = MachineInspection.telemetry(machine);
        var energy = MachineInspection.energy(machine);
        if (energy != null) lines.add(energy);
        lines.addAll(MachineInspection.fluids(machine));
        if (mc.player.isShiftKeyDown()) lines.addAll(MachineInspection.items(machine));
        if (!lines.isEmpty()) {
            ILookOverlay.printGeneric(guiGraphics, block.getName(), 0xffff00, 0x404000, lines);
            if (INSPECTION_SMOKE) {
                com.hbm_m.gametest.MultiblockInspectionClientSmoke.nativeReadout(pos, machine.getBlockPos(), lines);
            }
        }
    }
}

