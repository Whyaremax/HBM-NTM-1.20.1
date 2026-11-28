package com.hbm_m.client.model;

import com.hbm_m.block.ModBlocks;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.model.data.ModelData;
import org.joml.Vector4f;

/** Actual original tower and spacer texture/geometry checks, including transformed inventory bounds. */
public final class FractionTowerModelChecks {
    private FractionTowerModelChecks() {}
    public record Bounds(float minX, float minY, float maxX, float maxY, int vertices) {}
    public static Bounds verify(Minecraft client) {
        var state = ModBlocks.FRACTION_TOWER.get().defaultBlockState();
        var raw = client.getItemRenderer().getModel(new ItemStack(ModBlocks.FRACTION_TOWER.get()), client.level, client.player, 0);
        var world = client.getBlockRenderer().getBlockModel(state);
        if (!(raw instanceof FractionTowerBakedModel item) || !(world instanceof FractionTowerBakedModel body)
                || item.geometry().isEmpty() || body.geometry().isEmpty()) throw new AssertionError("Fraction tower lost its original Plane geometry");
        var texture = ResourceLocation.fromNamespaceAndPath("hbm_m", "block/machine/fraction_tower");
        for (var quad : body.geometry()) if (!quad.getSprite().contents().name().equals(texture)) throw new AssertionError("Fraction tower original texture is missing");
        for (int side = -1; side < 6; side++) if (!body.getQuads(state, side < 0 ? null : Direction.values()[side],
                RandomSource.create(42), ModelData.EMPTY, null).isEmpty()) throw new AssertionError("Tower is duplicated in static chunk geometry");
        return bounds(raw, texture);
    }
    public static Bounds verifySpacer(Minecraft client) {
        var stack = new ItemStack(ModBlocks.FRACTION_SPACER.get());
        var item = client.getItemRenderer().getModel(stack, client.level, client.player, 0);
        var world = client.getBlockRenderer().getBlockModel(ModBlocks.FRACTION_SPACER.get().defaultBlockState());
        if (item == client.getModelManager().getMissingModel() || world == client.getModelManager().getMissingModel()
                || quads(world).isEmpty()) throw new AssertionError("Original fraction spacer block/item geometry is missing");
        return bounds(item, ResourceLocation.fromNamespaceAndPath("hbm_m", "block/machine/fraction_spacer"));
    }
    private static java.util.List<BakedQuad> quads(BakedModel model) {
        var result = new ArrayList<BakedQuad>();
        for (int side = -1; side < 6; side++) result.addAll(model.getQuads(null, side < 0 ? null : Direction.values()[side], RandomSource.create(42), ModelData.EMPTY, null));
        return result;
    }
    private static Bounds bounds(BakedModel raw, ResourceLocation texture) {
        PoseStack pose = new PoseStack(); pose.translate(8, 8, 0); pose.scale(16, -16, 16);
        raw = raw.applyTransform(ItemDisplayContext.GUI, pose, false); pose.translate(-.5, -.5, -.5);
        float minX = Float.POSITIVE_INFINITY, minY = Float.POSITIVE_INFINITY, maxX = Float.NEGATIVE_INFINITY, maxY = Float.NEGATIVE_INFINITY; int count = 0;
        for (var quad : quads(raw)) {
            if (!quad.getSprite().contents().name().equals(texture)) throw new AssertionError("Incorrect fractionation icon texture: " + quad.getSprite().contents().name());
            int[] vertices = quad.getVertices(); int stride = vertices.length / 4;
            for (int i = 0; i < 4; i++) {
                int offset = i * stride;
                var point = new Vector4f(Float.intBitsToFloat(vertices[offset]), Float.intBitsToFloat(vertices[offset + 1]), Float.intBitsToFloat(vertices[offset + 2]), 1).mul(pose.last().pose());
                if (!Float.isFinite(point.x()) || !Float.isFinite(point.y())) throw new AssertionError("Nonfinite fractionation icon vertex");
                minX = Math.min(minX, point.x()); minY = Math.min(minY, point.y()); maxX = Math.max(maxX, point.x()); maxY = Math.max(maxY, point.y()); count++;
            }
        }
        var result = new Bounds(minX, minY, maxX, maxY, count);
        if (count == 0 || minX < 0 || minY < 0 || maxX > 16 || maxY > 16) throw new AssertionError("Fractionation icon escapes its16px slot: " + result);
        return result;
    }
}
