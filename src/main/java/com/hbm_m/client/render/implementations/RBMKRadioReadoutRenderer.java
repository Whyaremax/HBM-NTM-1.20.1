package com.hbm_m.client.render.implementations;

import com.hbm_m.block.machines.rbmk.RBMKPanelBlock;
import com.hbm_m.blockentity.machines.rbmk.RBMKPanelBlockEntity;
import com.hbm_m.blockentity.machines.rbmk.RadioReadoutState;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;

/** Original lamp and tube meshes, with in-world light, glyphs and the rolling CRT trace. */
final class RBMKRadioReadoutRenderer {
    // Standalone textures preserve the original non-power-of-two artwork without lowering block-atlas mip levels.
    private static final ResourceLocation INDICATOR_ART = asset("indicator");
    private static final ResourceLocation NUMITRON_ART = asset("numitron");
    private static final ResourceLocation TUBE_ART = asset("numitron_lights");
    private static final RenderType INDICATOR = RenderType.entityCutoutNoCull(INDICATOR_ART);
    private static final RenderType NUMITRON = RenderType.entityCutoutNoCull(NUMITRON_ART);
    private static final RenderType TUBES = RenderType.entityCutoutNoCull(TUBE_ART);
    private static final RenderType TRACE = RenderType.entityCutoutNoCull(
            ResourceLocation.fromNamespaceAndPath("hbm_m", "textures/misc/white.png"));
    record Draw(int lit, int digits, int traces) {}
    static final Map<BlockPos, Draw> SMOKE_DRAWS = new HashMap<>();

    private static ResourceLocation asset(String name) {
        return ResourceLocation.fromNamespaceAndPath("hbm_m", "textures/models/rbmk/" + name + ".png");
    }

    void render(RBMKPanelBlockEntity panel, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        var readouts = panel.readouts();
        if (readouts == null) return;
        boolean indicator = readouts.kind() == RadioReadoutState.Kind.INDICATOR;
        String asset = indicator ? "indicator" : "numitron";
        var mesh = RBMKColumnRenderer.getObj("models/rbmk/models/" + asset + ".obj");
        var base = mesh.get(indicator ? "Base" : "Plane");
        var lamp = mesh.get("Light");
        if (base == null || (indicator && lamp == null)) return;
        int lit = 0, digits = 0, traces = 0;
        pose.pushPose();
        pose.translate(.5, 0, .5);
        pose.mulPose(Axis.YP.rotationDegrees(-90 - panel.getBlockState().getValue(RBMKPanelBlock.FACING).toYRot()));
        for (int i = 0; i < readouts.size(); i++) {
            var unit = readouts.get(i);
            if (!unit.active()) continue;
            pose.pushPose();
            pose.translate(.251, indicator ? .3125 - .3125 * (i / 2) : .25 - .5 * i,
                    indicator ? .25 - .5 * (i % 2) : 0);
            var solid = buffers.getBuffer(indicator ? INDICATOR : NUMITRON);
            RBMKColumnRenderer.renderPanelTexture(solid, pose.last(), base, 1, 1, 1, light, overlay);
            switch (readouts.kind()) {
                case INDICATOR -> {
                    boolean on = unit.lit();
                    if (on) lit |= 1 << i;
                    int rgb = unit.color();
                    float shade = on ? 1 : .35f;
                    RBMKColumnRenderer.renderPanelTexture(solid, pose.last(), lamp,
                            (rgb >>> 16) / 255f * shade, ((rgb >>> 8) & 255) / 255f * shade, (rgb & 255) / 255f * shade,
                            on ? LightTexture.FULL_BRIGHT : light, overlay);
                    label(unit.label(), .0725, .5, 0, .31f, .0125f, 0xff101010, light, false, pose, buffers);
                }
                case NUMITRON -> {
                    digits += tubes(unit, pose.last(), buffers.getBuffer(TUBES), overlay);
                    label(unit.label(), .01, .3125, 0, .75f, .0125f, 0xff00ff00, LightTexture.FULL_BRIGHT, false, pose, buffers);
                }
                case GRAPH -> {
                    plot(unit, pose, buffers, overlay);
                    traces++;
                    label(unit.label(), .01, .3125, 0, .75f, .0125f, 0xff00ff00, LightTexture.FULL_BRIGHT, false, pose, buffers);
                }
            }
            pose.popPose();
        }
        pose.popPose();
        if (Boolean.getBoolean("hbm_m.clientSmoke") && Minecraft.getInstance().getResourceManager()
                .getResource(indicator ? INDICATOR_ART : NUMITRON_ART).isPresent()
                && Minecraft.getInstance().getResourceManager().getResource(TUBE_ART).isPresent())
            SMOKE_DRAWS.put(panel.getBlockPos(), new Draw(lit, digits, traces));
    }

    private static int tubes(RadioReadoutState.Unit unit, PoseStack.Pose pose, VertexConsumer out, int overlay) {
        String text = unit.digits();
        int count = 0;
        for (int i = 0; i < RadioReadoutState.DIGITS; i++) {
            if ((unit.mask() & (64 >> i)) == 0) continue;
            char glyph = text.charAt(i);
            if (glyph == ' ') continue;
            int column = glyph >= '0' && glyph <= '9' ? glyph - '0' : "kMGTPE  -.".indexOf(glyph);
            if (column < 0) continue;
            float u = column * .1f, v = Character.isDigit(glyph) ? 0 : .5f;
            float z = (3 - i) * .1f;
            vertex(out, pose, .03145f, .4975f, z + .04f, u, v + .5f, 0xffffff, overlay);
            vertex(out, pose, .03145f, .6275f, z + .04f, u, v, 0xffffff, overlay);
            vertex(out, pose, .03145f, .6275f, z - .04f, u + .1f, v, 0xffffff, overlay);
            vertex(out, pose, .03145f, .4975f, z - .04f, u + .1f, v + .5f, 0xffffff, overlay);
            count++;
        }
        return count;
    }

    private static void plot(RadioReadoutState.Unit unit, PoseStack pose, MultiBufferSource buffers, int overlay) {
        long low = unit.plotMin(), high = unit.plotMax();
        var out = buffers.getBuffer(TRACE);
        float y = plotY(unit.sample(0), low, high), z = .375f;
        for (int i = 1; i < RadioReadoutState.SAMPLES; i++) {
            float nextY = plotY(unit.sample(i), low, high), nextZ = .375f - i * .75f / (RadioReadoutState.SAMPLES - 1);
            float width = .0027f / (float) Math.hypot(nextY - y, nextZ - z);
            float dy = (z - nextZ) * width, dz = (nextY - y) * width;
            vertex(out, pose.last(), .03225f, y - dy, z - dz, .5f, .5f, 0x00ff00, overlay);
            vertex(out, pose.last(), .03225f, y + dy, z + dz, .5f, .5f, 0x00ff00, overlay);
            vertex(out, pose.last(), .03225f, nextY + dy, nextZ + dz, .5f, .5f, 0x00ff00, overlay);
            vertex(out, pose.last(), .03225f, nextY - dy, nextZ - dz, .5f, .5f, 0x00ff00, overlay);
            y = nextY;
            z = nextZ;
        }
        label(Long.toString(low), .0325, .453, -.34375, .18f, .0025f, 0xff00ff00, LightTexture.FULL_BRIGHT, true, pose, buffers);
        label(Long.toString(high), .0325, .672, -.34375, .18f, .0025f, 0xff00ff00, LightTexture.FULL_BRIGHT, true, pose, buffers);
    }

    private static float plotY(long value, long min, long max) {
        if (value <= min || min == max) return .46875f;
        if (value >= max) return .65625f;
        long range = max - min;
        double ratio = range > 0 ? (value - min) / (double) range : (value - (double) min) / (max - (double) min);
        return .46875f + .1875f * (float) ratio;
    }

    private static void label(String text, double x, double y, double z, float maxWidth, float preferredScale, int color,
            int light, boolean alignRight, PoseStack pose, MultiBufferSource buffers) {
        if (text.isEmpty()) return;
        Font font = Minecraft.getInstance().font;
        int width = font.width(text);
        float scale = Math.min(preferredScale, maxWidth / Math.max(width, 1));
        pose.pushPose();
        pose.translate(x, y, z);
        pose.mulPose(Axis.YP.rotationDegrees(90));
        pose.scale(scale, -scale, scale);
        font.drawInBatch(text, alignRight ? -width : -width / 2f, -font.lineHeight / 2f, color, false, pose.last().pose(), buffers,
                Font.DisplayMode.NORMAL, 0, light);
        pose.popPose();
    }
    private static void vertex(VertexConsumer out, PoseStack.Pose pose, float x, float y, float z, float u, float v,
            int rgb, int overlay) {
        out.vertex(pose.pose(), x, y, z).color((rgb >>> 16) & 255, (rgb >>> 8) & 255, rgb & 255, 255)
                .uv(u, v).overlayCoords(overlay).uv2(LightTexture.FULL_BRIGHT).normal(pose.normal(), 1, 0, 0).endVertex();
    }
}
