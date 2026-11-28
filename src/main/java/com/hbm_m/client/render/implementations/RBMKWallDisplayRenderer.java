package com.hbm_m.client.render.implementations;

import com.hbm_m.block.machines.rbmk.RBMKPanelBlock;
import com.hbm_m.blockentity.machines.rbmk.RBMKPanelBlockEntity;
import com.hbm_m.lib.RefStrings;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.core.BlockPos;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

/** Light-up 7×7 map, inset over the original narrow panel casing. */
public final class RBMKWallDisplayRenderer implements BlockEntityRenderer<RBMKPanelBlockEntity> {
    private static final RenderType PIXELS = RenderType.entityCutoutNoCull(
            ResourceLocation.fromNamespaceAndPath(RefStrings.MODID, "textures/misc/white.png"));
    private static final int[] GROUPS = {0xbe302d, 0xe7cd2d, 0x228b44, 0x3977e2, 0x883db6};
    public static boolean smokeRendered;
    private final RBMKGaugeRenderer gauge = new RBMKGaugeRenderer();
    private final RBMKRadioControlRenderer controls = new RBMKRadioControlRenderer();
    private final RBMKRadioReadoutRenderer readouts = new RBMKRadioReadoutRenderer();

    public RBMKWallDisplayRenderer(BlockEntityRendererProvider.Context ctx) {}

    @Override public void render(RBMKPanelBlockEntity panel, float partial, PoseStack pose, MultiBufferSource buffers,
            int light, int overlay) {
        if (panel.controls() != null) {
            controls.render(panel, partial, pose, buffers, light, overlay);
            return;
        }
        if (panel.gauges() != null) {
            gauge.render(panel, partial, pose, buffers, light, overlay);
            return;
        }
        if (panel.readouts() != null) {
            readouts.render(panel, pose, buffers, light, overlay);
            return;
        }
        if (!panel.isDisplay() || panel.origin() == null) return;
        pose.pushPose();
        pose.translate(.5, 0, .5);
        pose.mulPose(Axis.YP.rotationDegrees(180 - panel.getBlockState().getValue(RBMKPanelBlock.FACING).toYRot()));
        pose.translate(-.5, 0, -.5);
        var matrix = pose.last();
        var out = buffers.getBuffer(PIXELS);
        quad(out, matrix, .035f, .035f, .965f, .965f, .248f, 0x17211b, light, overlay);
        boolean present = false;
        for (int i = 0; i < RBMKPanelBlockEntity.CELLS; i++) {
            int color, sample = panel.cell(i);
            int type = RBMKPanelBlockEntity.type(sample);
            int group = RBMKPanelBlockEntity.group(sample);
            int hot = RBMKPanelBlockEntity.heat(sample);
            if (type == 0) color = 0x27362d;
            else if (RBMKPanelBlockEntity.marked(sample)) color = 0xffec23;
            else if (group >= 0 && group < GROUPS.length) color = GROUPS[group];
            else {
                int grey = (i & 1) == 0 ? 156 : 170;
                color = (grey + (255 - grey) * hot / 255) << 16 | grey << 8 | grey;
            }
            float x = (i % 7 + .5f) * .126f + .059f;
            float y = .941f - (i / 7 + .5f) * .126f;
            quad(out, matrix, x - .049f, y - .049f, x + .049f, y + .049f, .246f, color,
                    type == 0 ? light : LightTexture.FULL_BRIGHT, overlay);
            int value = RBMKPanelBlockEntity.meter(sample);
            int dot = switch (type) {
                case RBMKPanelBlockEntity.FUEL -> (63 + 192 * value / 255) << 8;
                case RBMKPanelBlockEntity.MANUAL -> (value << 16) | (value << 8);
                case RBMKPanelBlockEntity.AUTOMATIC -> (value << 16) | value;
                default -> -1;
            };
            if (dot != -1) {
                vertex(out, matrix, x, y + .033f, .244f, dot, LightTexture.FULL_BRIGHT, overlay);
                vertex(out, matrix, x + .033f, y, .244f, dot, LightTexture.FULL_BRIGHT, overlay);
                vertex(out, matrix, x, y - .033f, .244f, dot, LightTexture.FULL_BRIGHT, overlay);
                vertex(out, matrix, x - .033f, y, .244f, dot, LightTexture.FULL_BRIGHT, overlay);
            }
            present |= type != 0;
        }
        pose.popPose();
        if (present && Boolean.getBoolean("hbm_m.clientSmoke")) smokeRendered = true;
    }

    public static double smokeLeverAt(BlockPos pos) { return RBMKRadioControlRenderer.firstLeverAt(pos); }
    public static boolean smokeKeyLitAt(BlockPos pos, int index) { return RBMKRadioControlRenderer.keyLitAt(pos, index); }
    public static int smokeReadoutAt(BlockPos pos, int kind) {
        var draw = RBMKRadioReadoutRenderer.SMOKE_DRAWS.get(pos);
        return draw == null ? 0 : kind == 0 ? draw.lit() : kind == 1 ? draw.digits() : draw.traces();
    }

    private static void quad(VertexConsumer out, PoseStack.Pose pose, float l, float b, float r, float t, float z,
            int color, int light, int overlay) {
        vertex(out, pose, l, b, z, color, light, overlay);
        vertex(out, pose, l, t, z, color, light, overlay);
        vertex(out, pose, r, t, z, color, light, overlay);
        vertex(out, pose, r, b, z, color, light, overlay);
    }

    private static void vertex(VertexConsumer out, PoseStack.Pose pose, float x, float y, float z, int rgb,
            int light, int overlay) {
        out.vertex(pose.pose(), x, y, z).color((rgb >>> 16) & 255, (rgb >>> 8) & 255, rgb & 255, 255)
                .uv(.5f, .5f).overlayCoords(overlay).uv2(light).normal(pose.normal(), 0, 0, -1).endVertex();
    }
}
