package com.hbm_m.client.render.implementations;

import com.hbm_m.block.machines.rbmk.RBMKPanelBlock;
import com.hbm_m.blockentity.machines.rbmk.RBMKPanelBlockEntity;
import com.hbm_m.blockentity.machines.rbmk.RadioGaugeState;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.Arrays;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;

/** Uses the original 1.7.10 face and pivoted needle meshes for each active radio dial. */
public final class RBMKGaugeRenderer {
    private static final RenderType NEEDLE = RenderType.entityCutoutNoCull(
            ResourceLocation.fromNamespaceAndPath("hbm_m", "textures/misc/white.png"));
    private final Map<RBMKPanelBlockEntity, Motion> angles = new WeakHashMap<>();
    public static BlockPos smokeDrawn;
    public static double smokeFirstAngle;

    private static final class Motion {
        private final double[] angle = new double[RadioGaugeState.COUNT];
        private double time = Double.NaN;
        private Motion() { Arrays.fill(angle, Double.NaN); }
    }

    void render(RBMKPanelBlockEntity panel, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        var dials = panel.gauges();
        var world = panel.getLevel();
        if (dials == null || world == null) return;
        var motion = angles.computeIfAbsent(panel, ignored -> new Motion());
        double now = world.getGameTime() + (double) partial;
        double delta = now - motion.time;
        motion.time = now;
        pose.pushPose();
        pose.translate(.5, 0, .5);
        pose.mulPose(Axis.YP.rotationDegrees(-90 - panel.getBlockState().getValue(RBMKPanelBlock.FACING).toYRot()));
        var model = RBMKColumnRenderer.getObj("models/rbmk/models/gauge.obj");
        var skin = RBMKColumnRenderer.sprite("hbm_m", "block/rbmk/rtty_gauge");
        var body = model.get("Gauge");
        var needle = model.get("Needle");
        for (int i = 0; i < RadioGaugeState.COUNT; i++) {
            var dial = dials.get(i);
            if (!dial.active()) { motion.angle[i] = Double.NaN; continue; }
            double next = dial.angle(dial.value());
            double prior = motion.angle[i];
            double angle = Double.isFinite(prior) && delta >= 0 ? next + (prior - next) * Math.pow(.8, delta) : next;
            motion.angle[i] = angle;
            pose.pushPose();
            pose.translate(.251, .25 - .5 * (i / 2), .25 - .5 * (i % 2));
            RBMKColumnRenderer.renderPanelGroup(buffers.getBuffer(RenderType.solid()), pose.last(), body, skin,
                    1, 1, 1, light, overlay);
            pose.pushPose();
            pose.translate(0, .4375, -.125);
            pose.mulPose(Axis.XN.rotationDegrees((float) (angle - 85)));
            pose.translate(0, -.4375, .125);
            int color = dial.color();
            RBMKColumnRenderer.renderPanelGroup(buffers.getBuffer(NEEDLE), pose.last(), needle, null,
                    (color >>> 16) / 255f, ((color >>> 8) & 255) / 255f, (color & 255) / 255f, LightTexture.FULL_BRIGHT, overlay);
            pose.popPose();
            drawScaleBound(dial.min(), 10, pose, buffers, light);
            drawScaleBound(dial.max(), 60, pose, buffers, light);
            drawLabel(dial.label(), pose, buffers);
            if (i == 0 && body != null && needle != null && skin.contents().name().getPath().equals("block/rbmk/rtty_gauge")
                    && Boolean.getBoolean("hbm_m.clientSmoke")) {
                smokeDrawn = panel.getBlockPos();
                smokeFirstAngle = angle;
            }
            pose.popPose();
        }
        pose.popPose();
    }

    private static void drawScaleBound(long value, int degrees, PoseStack pose, MultiBufferSource buffers, int light) {
        String text = Long.toString(value);
        if (value > 10_000 || value < -10_000) text = Long.toString(value / 1000) + "k";
        Font font = Minecraft.getInstance().font;
        pose.pushPose();
        pose.translate(0, .4375, -.125);
        pose.mulPose(Axis.XN.rotationDegrees(degrees));
        pose.translate(.033, 0, .25);
        pose.mulPose(Axis.YP.rotationDegrees(90));
        pose.scale(.0025f, -.0025f, .0025f);
        font.drawInBatch(text, 0, -font.lineHeight / 2f, 0xff202020, false, pose.last().pose(),
                buffers, Font.DisplayMode.NORMAL, 0, light);
        pose.popPose();
    }

    private static void drawLabel(String label, PoseStack pose, MultiBufferSource buffers) {
        if (label.isEmpty()) return;
        Font font = Minecraft.getInstance().font;
        int width = font.width(label);
        float scale = Math.min(.0125f, .40f / Math.max(width, 1));
        pose.pushPose();
        pose.translate(.010, .3125, 0);
        pose.mulPose(Axis.YP.rotationDegrees(90));
        pose.scale(scale, -scale, scale);
        font.drawInBatch(label, -width / 2f, -font.lineHeight / 2f, 0xff70ff70, false, pose.last().pose(),
                buffers, Font.DisplayMode.NORMAL, 0, LightTexture.FULL_BRIGHT);
        pose.popPose();
    }
}
