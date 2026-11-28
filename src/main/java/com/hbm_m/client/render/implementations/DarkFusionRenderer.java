package com.hbm_m.client.render.implementations;

import com.hbm_m.block.machines.dfc.DarkFusionBlock.Role;
import com.hbm_m.blockentity.machines.dfc.DarkFusionBlockEntity;
import com.hbm_m.blockentity.machines.dfc.DarkFusionBlockEntity.Status;
import com.hbm_m.client.ClientRenderHandler.CustomRenderTypes;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.Set;
import java.util.List;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/** Full-bright catalyst orb, emitter beam, injector streams, and containment field. */
public final class DarkFusionRenderer implements BlockEntityRenderer<DarkFusionBlockEntity> {
    private static final List<Vec3> SPHERE = sphereVertices();
    private static final Set<Role> SMOKE_ACTIVE = EnumSet.noneOf(Role.class);

    public DarkFusionRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public void render(DarkFusionBlockEntity machine, float partial, PoseStack pose,
                       MultiBufferSource buffers, int light, int overlay) {
        if (machine.getLevel() == null) return;
        int length = Mth.clamp(machine.beamLength(), 0, 50);
        double time = machine.getLevel().getGameTime() % 24_000 + partial;

        pose.pushPose();
        pose.translate(.5, .5, .5);
        Matrix4f matrix = pose.last().pose();
        switch (machine.role()) {
            case CORE -> renderCore(machine, time, matrix, buffers);
            case EMITTER -> {
                if (length > 0) {
                    var beam = new Beam(machine.facing(), matrix, buffers.getBuffer(CustomRenderTypes.BHOLE_JETS));
                    beam.draw(length, .035, 0, 0, 1, 0xFFCF42, .80F, false);
                    beam.draw(length, .026, .14, time * .21, 2, 0xFF7426, .62F, true);
                    beam.draw(length, .026, .14, time * -.15 + 1.6, 2, 0xDB4712, .62F, true);
                }
            }
            case INJECTOR -> {
                if (length > 0) {
                    var beam = new Beam(machine.facing(), matrix, buffers.getBuffer(CustomRenderTypes.BHOLE_JETS));
                    for (int tank = 0; tank < 2; tank++) {
                        int color = machine.beamColor(tank);
                        if (color != 0) beam.draw(length, .017, .08, time * .24 + tank * 2, 2, color, .80F, true);
                    }
                }
            }
            case STABILIZER -> {
                if (length > 0) {
                    var beam = new Beam(machine.facing(), matrix, buffers.getBuffer(CustomRenderTypes.BHOLE_JETS));
                    for (int layer = 0; layer < 3; layer++) {
                        beam.draw(length, .019, .125, -time * (.10 + layer * .13) + layer * 2,
                                3, layer == 1 ? 0xFFD000 : 0xFFA200, .85F, false);
                    }
                }
            }
            case RECEIVER -> {
                // The emitter draws through the core to this receiver's aperture.
            }
        }
        pose.popPose();
        if (Boolean.getBoolean("hbm_m.clientSmoke") && (length > 0 || machine.lastGenerated() > 0)) {
            SMOKE_ACTIVE.add(machine.role());
        }
    }

    public static void resetSmoke() {
        SMOKE_ACTIVE.clear();
    }

    public static boolean observedActive(Role role) {
        return SMOKE_ACTIVE.contains(role);
    }

    private static void renderCore(DarkFusionBlockEntity machine, double time, Matrix4f matrix,
                                   MultiBufferSource buffers) {
        boolean active = machine.heat() > 0 || machine.lastGenerated() > 0;
        if (!active) {
            sphere(buffers.getBuffer(CustomRenderTypes.BHOLE_SPHERE), matrix, .25F, 0x7F7F7F, 1F, 1F);
            sphere(buffers.getBuffer(CustomRenderTypes.FLEIJA_SPHERE_ADDITIVE), matrix, .31F, 0x252525, .65F, .32F);
            if (time % 20 < 2) {
                flare(buffers.getBuffer(CustomRenderTypes.BHOLE_JETS), matrix, .75, time, 0xFFE05E, 6);
            }
            return;
        }

        int color = machine.catalystColor() == 0 ? 0xFFE070 : machine.catalystColor();
        int totalCapacity = machine.tankCapacity(0) + machine.tankCapacity(1);
        float fuel = totalCapacity <= 0 ? 0 : Mth.clamp((machine.tankFill(0) + machine.tankFill(1)) / (float) totalCapacity, 0, 1);
        float size = .063F + .562F * fuel;
        sphere(buffers.getBuffer(CustomRenderTypes.BHOLE_SPHERE), matrix, size, color, .42F, 1F);
        var glow = buffers.getBuffer(CustomRenderTypes.FLEIJA_SPHERE_ADDITIVE);
        float pulse = 1F + .13F * Mth.sin((float) time * .22F);
        for (int shell = 1; shell <= 8; shell++) {
            sphere(glow, matrix, size * (1F + shell * .5F) * pulse, color, .35F, .27F / shell);
        }
        if (machine.status() == Status.UNSTABLE) {
            flare(buffers.getBuffer(CustomRenderTypes.BHOLE_JETS), matrix, 5.5, time, color, 32);
        }
    }

    private static void sphere(VertexConsumer out, Matrix4f matrix, float radius, int color, float shade, float alpha) {
        for (Vec3 point : SPHERE) {
            vertex(out, matrix, (float) point.x * radius, (float) point.y * radius, (float) point.z * radius, color, shade, alpha);
        }
    }

    private static List<Vec3> sphereVertices() {
        int stacks = 8;
        int slices = 10;
        List<Vec3> vertices = new ArrayList<>(6 * stacks * slices);
        for (int row = 0; row < stacks; row++) {
            double top = Math.PI * row / stacks;
            double bottom = Math.PI * (row + 1) / stacks;
            for (int slice = 0; slice < slices; slice++) {
                double left = (2 * Math.PI) * slice / slices;
                double right = (2 * Math.PI) * (slice + 1) / slices;
                Vec3 a = onSphere(top, left);
                Vec3 b = onSphere(bottom, left);
                Vec3 c = onSphere(bottom, right);
                Vec3 d = onSphere(top, right);
                vertices.addAll(List.of(a, b, c, a, c, d));
            }
        }
        return List.copyOf(vertices);
    }

    private static Vec3 onSphere(double latitude, double longitude) {
        return new Vec3(Math.sin(latitude) * Math.cos(longitude), Math.cos(latitude),
                Math.sin(latitude) * Math.sin(longitude));
    }

    private static void flare(VertexConsumer out, Matrix4f matrix, double size, double time, int color, int rays) {
        for (int ray = 0; ray < rays; ray++) {
            double y = 1 - 2 * (ray + .5) / rays;
            double phi = time * .045 + ray * 2.399963;
            double radius = Math.sqrt(1 - y * y);
            Vec3 tip = new Vec3(radius * Math.cos(phi), y, radius * Math.sin(phi))
                    .scale(size * (.70 + .25 * Math.sin(ray * 13.8 + time * .18)));
            Vec3 spread = tip.cross(new Vec3(0, 1, 0)).scale(.095);
            vertex(out, matrix, Vec3.ZERO, color, 1, .70F);
            vertex(out, matrix, tip.subtract(spread), color, 1, 0);
            vertex(out, matrix, tip.add(spread), color, 1, 0);
        }
    }

    private static void vertex(VertexConsumer out, Matrix4f matrix, Vec3 point, int color, float shade, float alpha) {
        vertex(out, matrix, (float) point.x, (float) point.y, (float) point.z, color, shade, alpha);
    }

    private static void vertex(VertexConsumer out, Matrix4f matrix, float x, float y, float z,
                               int color, float shade, float alpha) {
        out.vertex(matrix, x, y, z)
                .color(((color >> 16) & 255) / 255F * shade, ((color >> 8) & 255) / 255F * shade,
                        (color & 255) / 255F * shade, alpha).endVertex();
    }

    private record Beam(Vec3 forward, Vec3 horizontal, Vec3 vertical, Matrix4f matrix, VertexConsumer out) {
        private Beam(Direction facing, Matrix4f matrix, VertexConsumer out) {
            this(Vec3.atLowerCornerOf(facing.getNormal()), side(facing), Vec3.atLowerCornerOf(facing.getNormal()).cross(side(facing)), matrix, out);
        }

        private static Vec3 side(Direction facing) {
            Vec3 forward = Vec3.atLowerCornerOf(facing.getNormal());
            return forward.cross(facing.getAxis().isVertical() ? new Vec3(0, 0, 1) : new Vec3(0, 1, 0));
        }

        private void draw(int length, double width, double spread, double phase,
                          int resolution, int color, float alpha, boolean noisy) {
            int segments = length * resolution;
            Vec3 previous = forward.scale(.48);
            for (int step = 1; step <= segments; step++) {
                double progress = (double) step / segments;
                double angle = phase + step * (noisy ? 2.43 + .42 * Math.sin(step * 6.7) : 1.25);
                double envelope = spread * Math.min(1, Math.min(step, segments - step) * .65);
                double distance = .48 + (length - .48) * progress;
                Vec3 current = forward.scale(distance)
                        .add(horizontal.scale(Math.cos(angle) * envelope))
                        .add(vertical.scale(Math.sin(angle) * envelope));
                ribbon(previous, current, horizontal.scale(width), color, alpha);
                ribbon(previous, current, vertical.scale(width), color, alpha);
                previous = current;
            }
        }

        private void ribbon(Vec3 from, Vec3 to, Vec3 width, int color, float alpha) {
            Vec3 a = from.subtract(width), b = from.add(width);
            Vec3 c = to.add(width), d = to.subtract(width);
            vertex(out, matrix, a, color, 1, alpha);
            vertex(out, matrix, b, color, 1, alpha);
            vertex(out, matrix, c, color, 1, alpha);
            vertex(out, matrix, a, color, 1, alpha);
            vertex(out, matrix, c, color, 1, alpha);
            vertex(out, matrix, d, color, 1, alpha);
        }
    }

    @Override
    public boolean shouldRenderOffScreen(DarkFusionBlockEntity machine) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 96;
    }
}
