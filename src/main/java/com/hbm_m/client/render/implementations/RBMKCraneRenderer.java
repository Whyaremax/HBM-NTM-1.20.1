package com.hbm_m.client.render.implementations;

import com.hbm_m.block.machines.rbmk.RBMKCraneConsoleBlock;
import com.hbm_m.blockentity.machines.rbmk.IRBMKLoadable;
import com.hbm_m.blockentity.machines.rbmk.RBMKCraneConsoleBlockEntity;
import com.hbm_m.blockentity.machines.rbmk.RBMKCraneConsoleBlockEntity.Stage;
import com.hbm_m.client.model.SteamFacilityBakedModel;
import com.hbm_m.client.render.culling.OcclusionCullingHelper;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Original cab/gantry OBJ groups. A single controller draws and animates the entire installation. */
public final class RBMKCraneRenderer implements BlockEntityRenderer<RBMKCraneConsoleBlockEntity> {
    public static final ResourceLocation GANTRY = ResourceLocation.fromNamespaceAndPath("hbm_m", "block/rbmk/rbmk_crane_gantry");
    private static final List<String> CAB = List.of("Console_Coonsole", "Shotgun", "Shotgun1", "MiniNuke");
    private static final boolean SMOKE = Boolean.getBoolean("hbm_m.clientSmoke");
    public static final Set<String> smokeParts = new HashSet<>();
    public static float smokeX, smokeZ, smokeHoist;
    public RBMKCraneRenderer(BlockEntityRendererProvider.Context ignored) {}

    @Override public void render(RBMKCraneConsoleBlockEntity crane, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        var level = crane.getLevel();
        if (level == null || !OcclusionCullingHelper.isWithinCameraFrustum(crane.getRenderBoundingBox())) return;
        var client = Minecraft.getInstance();
        var pos = crane.getBlockPos();
        float yaw = 180 - crane.getBlockState().getValue(RBMKCraneConsoleBlock.FACING).toYRot();
        if (client.getBlockRenderer().getBlockModel(crane.getBlockState()) instanceof SteamFacilityBakedModel cab) {
            int cabLight = LevelRenderer.getLightColor(level, pos.above(2));
            pose.pushPose();
            try {
                pose.translate(.5, 0, .5);
                pose.mulPose(Axis.YP.rotationDegrees(yaw));
                pose.translate(.5, 0, 0);
                for (var part : CAB) draw(cab, part, pose, buffers, cabLight, overlay);
                pose.pushPose();
                pose.translate(.75, 1, 0);
                if (crane.stage() == Stage.TRAVEL) {
                    pose.mulPose(Axis.ZP.rotationDegrees(30 * Integer.signum(RBMKCraneConsoleBlockEntity.x(crane.destination()) - RBMKCraneConsoleBlockEntity.x(crane.cell()))));
                    pose.mulPose(Axis.XP.rotationDegrees(30 * Integer.signum(RBMKCraneConsoleBlockEntity.z(crane.destination()) - RBMKCraneConsoleBlockEntity.z(crane.cell()))));
                }
                pose.translate(-.75, -1.015, 0);
                draw(cab, "Joystick", pose, buffers, cabLight, overlay);
                pose.popPose();
                gauge(cab, "Meter1", .75, crane.displayHeat() / RBMKCraneConsoleBlockEntity.HANDLING_LIMIT, pose, buffers, cabLight, overlay);
                gauge(cab, "Meter2", .25, crane.displayEnrichment(), pose, buffers, cabLight, overlay);
                boolean busy = crane.stage() == Stage.LOWER || crane.stage() == Stage.RAISE;
                var target = crane.position(crane.cell());
                boolean aboveColumn = crane.center() != null && level.hasChunkAt(target) && level.getBlockEntity(target) instanceof IRBMKLoadable;
                draw(cab, "Lamp1", pose, buffers, cabLight, overlay, busy ? .8f : 0, busy ? .8f : crane.hasCargo() ? 1 : .15f, 0);
                draw(cab, "Lamp2", pose, buffers, cabLight, overlay, aboveColumn ? 0 : 1, aboveColumn ? 1 : 0, 0);
            } finally { pose.popPose(); }
        }
        var center = crane.center();
        if (center == null || !(client.getModelManager().getModel(GANTRY) instanceof SteamFacilityBakedModel gantry)) return;
        float x = crane.visualX(partial), z = crane.visualZ(partial), hoist = crane.hoist(partial);
        var sample = crane.position(crane.cell()).above(8);
        int craneLight = level.hasChunkAt(sample) ? LevelRenderer.getLightColor(level, sample) : light;
        pose.pushPose();
        try {
            pose.translate(center.getX() - pos.getX() + .5, center.getY() - pos.getY() + 3, center.getZ() - pos.getZ() + .5);
            pose.mulPose(Axis.YP.rotationDegrees(yaw));
            pose.translate(0, 0, z);
            pose.pushPose();
            pose.translate(-RBMKCraneConsoleBlockEntity.RADIUS, 0, 0);
            for (int i = 0; i < RBMKCraneConsoleBlockEntity.SIZE; i++) {
                draw(gantry, "Girder", pose, buffers, craneLight, overlay);
                pose.translate(1, 0, 0);
            }
            pose.popPose();
            pose.translate(x, 0, 0);
            for (var part : List.of("Main", "Tube", "Carriage")) draw(gantry, part, pose, buffers, craneLight, overlay);
            pose.translate(0, -3.25 * hoist, 0);
            draw(gantry, "Lift", pose, buffers, craneLight, overlay);
            if (SMOKE) { smokeX = x; smokeZ = z; smokeHoist = hoist; }
        } finally { pose.popPose(); }
    }

    private static void gauge(SteamFacilityBakedModel model, String name, double pivot, double fraction,
                              PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        pose.pushPose();
        pose.translate(0, 1.25, pivot);
        pose.mulPose(Axis.XP.rotationDegrees((float)(135 - 270 * Mth.clamp(fraction, 0, 1))));
        pose.translate(0, -1.25, -pivot);
        draw(model, name, pose, buffers, light, overlay);
        pose.popPose();
    }
    private static void draw(SteamFacilityBakedModel model, String name, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        draw(model, name, pose, buffers, light, overlay, 1, 1, 1);
    }
    private static void draw(SteamFacilityBakedModel model, String name, PoseStack pose, MultiBufferSource buffers,
                             int light, int overlay, float r, float g, float b) {
        var quads = model.part(name);
        if (quads.isEmpty()) return;
        var buffer = buffers.getBuffer(RenderType.cutout());
        for (var quad : quads) buffer.putBulkData(pose.last(), quad, r, g, b, 1, light, overlay, true);
        if (SMOKE) smokeParts.add(name);
    }

    @Override public boolean shouldRenderOffScreen(RBMKCraneConsoleBlockEntity crane) { return true; }
    @Override public int getViewDistance() { return 96; }
}
