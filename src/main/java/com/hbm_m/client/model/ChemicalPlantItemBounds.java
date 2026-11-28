package com.hbm_m.client.model;

import com.hbm_m.block.ModBlocks;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Vector4f;

/** Opt-in client regression check using the same model/GUI transform as ItemRenderer, not OBJ estimates. */
public final class ChemicalPlantItemBounds {
    private ChemicalPlantItemBounds() {}

    public record Bounds(float minX, float minY, float maxX, float maxY, int vertices) {
        public boolean fitsSlot() {
            return vertices > 0 && minX >= 0 && minY >= 0 && maxX <= 16 && maxY <= 16;
        }
    }

    public static Bounds projectedBounds(Minecraft client) {
        var model = client.getItemRenderer().getModel(new ItemStack(ModBlocks.CHEMICAL_PLANT.get()),
                client.level, client.player, 0);
        if (model == client.getModelManager().getMissingModel())
            throw new AssertionError("Chemical plant item uses the missing model");
        PoseStack pose = new PoseStack();
        pose.translate(8, 8, 0);
        pose.scale(16, -16, 16);
        model = model.applyTransform(ItemDisplayContext.GUI, pose, false);
        pose.translate(-0.5, -0.5, -0.5);
        float minX = Float.POSITIVE_INFINITY, minY = Float.POSITIVE_INFINITY;
        float maxX = Float.NEGATIVE_INFINITY, maxY = Float.NEGATIVE_INFINITY;
        int count = 0;
        for (int face = -1; face < Direction.values().length; face++) {
            Direction side = face < 0 ? null : Direction.values()[face];
            for (BakedQuad quad : model.getQuads(null, side, RandomSource.create(42))) {
                int[] data = quad.getVertices();
                int stride = data.length / 4;
                for (int vertex = 0; vertex < 4; vertex++) {
                    int offset = vertex * stride;
                    Vector4f point = new Vector4f(Float.intBitsToFloat(data[offset]),
                            Float.intBitsToFloat(data[offset + 1]), Float.intBitsToFloat(data[offset + 2]), 1);
                    point.mul(pose.last().pose());
                    minX = Math.min(minX, point.x()); minY = Math.min(minY, point.y());
                    maxX = Math.max(maxX, point.x()); maxY = Math.max(maxY, point.y()); count++;
                }
            }
        }
        return new Bounds(minX, minY, maxX, maxY, count);
    }

    public static Bounds verify(Minecraft client) {
        Bounds bounds = projectedBounds(client);
        if (!bounds.fitsSlot()) throw new AssertionError("Chemical plant item escapes its 16px slot: " + bounds);
        return bounds;
    }
}
