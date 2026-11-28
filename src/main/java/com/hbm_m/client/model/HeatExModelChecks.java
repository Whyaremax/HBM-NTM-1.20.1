package com.hbm_m.client.model;

import com.hbm_m.block.ModBlocks;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.model.data.ModelData;
import org.joml.Vector4f;

/** Real baked-model assertions for the original heat exchanger body and GUI icon. */
public final class HeatExModelChecks {
    private HeatExModelChecks() {}
    public record Bounds(float minX, float minY, float maxX, float maxY, int vertices) {}

    public static Bounds verify(Minecraft client) {
        var state = ModBlocks.HEATEX.get().defaultBlockState();
        var stack = new ItemStack(ModBlocks.HEATEX.get());
        var raw = client.getItemRenderer().getModel(stack, client.level, client.player, 0);
        var world = client.getBlockRenderer().getBlockModel(state);
        if (!(raw instanceof HeatExBakedModel item) || !(world instanceof HeatExBakedModel body))
            throw new AssertionError("Heat exchanger lost its real multipart block/item model: item=" + raw + ", world=" + world);
        if (item.geometry().isEmpty() || body.geometry().isEmpty()) throw new AssertionError("Heat exchanger original OBJ has no baked geometry");
        var expected = ResourceLocation.fromNamespaceAndPath("hbm_m", "block/machine/heater_heatex");
        for (var model : new HeatExBakedModel[]{item, body}) {
            for (var quad : model.geometry()) {
                var texture = quad.getSprite().contents().name();
                if (texture.equals(MissingTextureAtlasSprite.getLocation()) || !texture.equals(expected))
                    throw new AssertionError("Heat exchanger uses a missing or incorrect legacy texture: " + texture);
            }
        }
        for (int side = -1; side < 6; side++) {
            if (!body.getQuads(state, side < 0 ? null : Direction.values()[side], RandomSource.create(42), ModelData.EMPTY, null).isEmpty())
                throw new AssertionError("Heat exchanger bakes static world geometry in addition to its controller renderer");
        }
        PoseStack pose = new PoseStack(); pose.translate(8, 8, 0); pose.scale(16, -16, 16);
        raw = raw.applyTransform(ItemDisplayContext.GUI, pose, false); pose.translate(-0.5, -0.5, -0.5);
        float minX = Float.POSITIVE_INFINITY, minY = Float.POSITIVE_INFINITY;
        float maxX = Float.NEGATIVE_INFINITY, maxY = Float.NEGATIVE_INFINITY; int vertices = 0;
        for (var quad : raw.getQuads(null, null, RandomSource.create(42), ModelData.EMPTY, null)) {
            int[] packed = quad.getVertices(); int stride = packed.length / 4;
            for (int vertex = 0; vertex < 4; vertex++) {
                int offset = vertex * stride;
                var point = new Vector4f(Float.intBitsToFloat(packed[offset]), Float.intBitsToFloat(packed[offset + 1]),
                        Float.intBitsToFloat(packed[offset + 2]), 1).mul(pose.last().pose());
                if (!Float.isFinite(point.x()) || !Float.isFinite(point.y())) throw new AssertionError("Heat exchanger icon has a nonfinite vertex");
                minX = Math.min(minX, point.x()); minY = Math.min(minY, point.y());
                maxX = Math.max(maxX, point.x()); maxY = Math.max(maxY, point.y()); vertices++;
            }
        }
        Bounds result = new Bounds(minX, minY, maxX, maxY, vertices);
        if (vertices == 0 || minX < 0 || minY < 0 || maxX > 16 || maxY > 16)
            throw new AssertionError("Heat exchanger inventory icon escapes its 16px slot: " + result);
        return result;
    }
}
