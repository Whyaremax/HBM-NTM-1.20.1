package com.hbm_m.client.model;

import com.hbm_m.block.ModBlocks;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.model.data.ModelData;
import org.joml.Vector4f;

/** Checks the actual four original textured parts and their transformed 16px GUI bounds. */
public final class MachinePurexModelChecks {
    private MachinePurexModelChecks() {}
    public record Bounds(float minX, float minY, float maxX, float maxY, int vertices) {}
    public static Bounds verify(Minecraft client) {
        var state = ModBlocks.MACHINE_PUREX.get().defaultBlockState();
        var raw = client.getItemRenderer().getModel(new ItemStack(ModBlocks.MACHINE_PUREX.get()), client.level, client.player, 0);
        var world = client.getBlockRenderer().getBlockModel(state);
        if (!(raw instanceof MachinePurexBakedModel item) || !(world instanceof MachinePurexBakedModel body))
            throw new AssertionError("PUREX lost its original multipart item/block model");
        var texture = ResourceLocation.fromNamespaceAndPath("hbm_m", "block/machine/purex");
        for (var model : new MachinePurexBakedModel[]{item, body}) for (var part : MachinePurexBakedModel.PARTS) {
            var quads = model.getPartQuads(part);
            if (quads.isEmpty() || quads.stream().anyMatch(q -> !q.getSprite().contents().name().equals(texture)))
                throw new AssertionError("PUREX original part missing or incorrectly textured: " + part);
        }
        for (int side = -1; side < 6; side++) if (!body.getQuads(state, side < 0 ? null : Direction.values()[side],
                RandomSource.create(42), ModelData.EMPTY, null).isEmpty()) throw new AssertionError("PUREX is rendered twice by chunk and controller");
        PoseStack pose = new PoseStack(); pose.translate(8, 8, 0); pose.scale(16, -16, 16);
        raw = raw.applyTransform(ItemDisplayContext.GUI, pose, false); pose.translate(-.5, -.5, -.5);
        float minX = Float.POSITIVE_INFINITY, minY = Float.POSITIVE_INFINITY, maxX = Float.NEGATIVE_INFINITY, maxY = Float.NEGATIVE_INFINITY;
        int vertices = 0;
        for (var quad : raw.getQuads(null, null, RandomSource.create(42), ModelData.EMPTY, null)) {
            int[] data = quad.getVertices(); int stride = data.length / 4;
            for (int vertex = 0; vertex < 4; vertex++) {
                int offset = vertex * stride;
                var point = new Vector4f(Float.intBitsToFloat(data[offset]), Float.intBitsToFloat(data[offset + 1]), Float.intBitsToFloat(data[offset + 2]), 1).mul(pose.last().pose());
                if (!Float.isFinite(point.x()) || !Float.isFinite(point.y())) throw new AssertionError("PUREX icon has nonfinite geometry");
                minX = Math.min(minX, point.x()); minY = Math.min(minY, point.y()); maxX = Math.max(maxX, point.x()); maxY = Math.max(maxY, point.y()); vertices++;
            }
        }
        var bounds = new Bounds(minX, minY, maxX, maxY, vertices);
        if (vertices == 0 || minX < 0 || minY < 0 || maxX > 16 || maxY > 16) throw new AssertionError("PUREX icon escapes its16px slot: " + bounds);
        return bounds;
    }
}
