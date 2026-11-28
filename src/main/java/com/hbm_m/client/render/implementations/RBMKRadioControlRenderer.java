package com.hbm_m.client.render.implementations;

import com.hbm_m.block.machines.rbmk.RBMKPanelBlock;
import com.hbm_m.blockentity.machines.rbmk.RBMKPanelBlockEntity;
import com.hbm_m.blockentity.machines.rbmk.RadioControlState;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;

/** Original moving lever/socket and backlit key models on the shared RBMK wall casing. */
final class RBMKRadioControlRenderer {
    record Draw(double firstLever, int activeKeys, int litKeys) {}
    private final Map<RBMKPanelBlockEntity, RBMKControlCapMotion[]> motion = new WeakHashMap<>();
    static final Map<BlockPos, Draw> SMOKE_DRAWS = new HashMap<>();

    static double firstLeverAt(BlockPos pos) {
        var draw = SMOKE_DRAWS.get(pos);
        return draw == null ? Double.NaN : draw.firstLever();
    }

    static boolean keyLitAt(BlockPos pos, int index) {
        var draw = SMOKE_DRAWS.get(pos);
        return draw != null && (draw.litKeys() & (1 << index)) != 0;
    }

    void render(RBMKPanelBlockEntity panel, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        var controls = panel.controls();
        var world = panel.getLevel();
        if (controls == null || world == null) return;
        boolean lever = controls.isLever();
        var mesh = RBMKColumnRenderer.getObj("models/rbmk/models/" + (lever ? "lever" : "button") + ".obj");
        var housing = mesh.get(lever ? "Base" : "Socket");
        var moving = mesh.get(lever ? "Lever" : "Button");
        if (housing == null || moving == null) return;
        var texture = RBMKColumnRenderer.sprite("hbm_m", "block/rbmk/" + (lever ? "lever" : "keypad"));
        var out = buffers.getBuffer(RenderType.solid());
        var animations = lever ? motion.computeIfAbsent(panel, ignored ->
                new RBMKControlCapMotion[]{new RBMKControlCapMotion(1), new RBMKControlCapMotion(1)}) : null;
        double firstLever = Double.NaN;
        int activeKeys = 0, litKeys = 0;
        pose.pushPose();
        pose.translate(.5, 0, .5);
        pose.mulPose(Axis.YP.rotationDegrees(-90 - panel.getBlockState().getValue(RBMKPanelBlock.FACING).toYRot()));
        for (int i = 0; i < controls.size(); i++) {
            var unit = controls.get(i);
            if (!unit.active()) continue;
            pose.pushPose();
            pose.translate(.251, lever ? 0 : .25 - .5 * (i / 2), .25 - .5 * (i % 2));
            RBMKColumnRenderer.renderPanelGroup(out, pose.last(), housing, texture, 1, 1, 1, light, overlay);
            pose.pushPose();
            if (lever) {
                double progress = animations[i].sample(unit.progress() / (double) RadioControlState.LEVER_TICKS,
                        world.getGameTime() + (double) partial);
                if (i == 0) firstLever = progress;
                pose.translate(.125, .5625, 0);
                pose.mulPose(Axis.ZN.rotationDegrees((float) (180 * progress)));
                pose.translate(-.125, -.5625, 0);
                RBMKColumnRenderer.renderPanelGroup(out, pose.last(), moving, texture, 1, 1, 1, light, overlay);
            } else {
                activeKeys |= 1 << i;
                boolean pressed = unit.pressed();
                if (pressed) {
                    pose.translate(-.03125, 0, 0);
                    litKeys |= 1 << i;
                }
                int color = unit.color();
                float shade = pressed ? 1 : .65f;
                RBMKColumnRenderer.renderPanelGroup(out, pose.last(), moving, texture,
                        (color >>> 16) / 255f * shade, ((color >>> 8) & 255) / 255f * shade, (color & 255) / 255f * shade,
                        pressed ? LightTexture.FULL_BRIGHT : light, overlay);
            }
            pose.popPose();
            label(unit.label(), lever ? .0625 : .3125, pose, buffers);
            pose.popPose();
        }
        pose.popPose();
        if (Boolean.getBoolean("hbm_m.clientSmoke") && texture.contents().name().getPath().equals("block/rbmk/" + (lever ? "lever" : "keypad")))
            SMOKE_DRAWS.put(panel.getBlockPos(), new Draw(firstLever, activeKeys, litKeys));
    }

    private static void label(String text, double height, PoseStack pose, MultiBufferSource buffers) {
        if (text.isEmpty()) return;
        Font font = Minecraft.getInstance().font;
        int width = font.width(text);
        float scale = Math.min(.0125f, .40f / Math.max(width, 1));
        pose.pushPose();
        pose.translate(.01, height, 0);
        pose.mulPose(Axis.YP.rotationDegrees(90));
        pose.scale(scale, -scale, scale);
        font.drawInBatch(text, -width / 2f, -font.lineHeight / 2f, 0xff70ff70, false, pose.last().pose(), buffers,
                Font.DisplayMode.NORMAL, 0, LightTexture.FULL_BRIGHT);
        pose.popPose();
    }
}
