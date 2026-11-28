package com.hbm_m.client.model;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.model.data.ModelData;
import org.jetbrains.annotations.Nullable;

/** Raw legacy parts for the BER, with a separately centered inventory representation. */
public final class MachineChemicalFactoryBakedModel extends AbstractMultipartBakedModel {
    public static final List<String> PARTS = List.of("Base", "Frame", "Fan1", "Fan2");
    private List<BakedQuad> itemQuads;
    private final Map<String, List<BakedQuad>> geometry = new HashMap<>();

    public MachineChemicalFactoryBakedModel(Map<String, BakedModel> parts, ItemTransforms transforms) {
        super(parts, transforms);
    }

    @Override protected boolean shouldSkipWorldRendering(@Nullable BlockState state) { return state != null; }

    @Override public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side,
            RandomSource random, ModelData data, @Nullable RenderType renderType) {
        if (state != null || side != null) return List.of();
        if (itemQuads == null) {
            List<BakedQuad> merged = new ArrayList<>();
            for (String name : PARTS) merged.addAll(getPartQuads(name));
            itemQuads = List.copyOf(merged);
        }
        return itemQuads;
    }

    /** Immutable geometry is cached per baked model and naturally replaced on resource reload. */
    public List<BakedQuad> getPartQuads(String name) {
        return geometry.computeIfAbsent(name, partName -> {
            BakedModel part = getPart(partName);
            if (part == null) return List.of();
            RandomSource random = RandomSource.create(42);
            List<BakedQuad> quads = new ArrayList<>();
            for (int side = -1; side < 6; side++) {
                random.setSeed(42);
                quads.addAll(part.getQuads(null, side < 0 ? null : Direction.values()[side], random, ModelData.EMPTY, null));
            }
            return List.copyOf(quads);
        });
    }

    @Override public BakedModel applyTransform(ItemDisplayContext display, PoseStack pose, boolean leftHand) {
        getTransforms().getTransform(display).apply(leftHand, pose);
        // OBJ parts are centered at x=z=0 for their fan pivots. ItemRenderer
        // subsequently subtracts half a block, so center inventory geometry
        // here without baking that offset into the animated world parts.
        pose.translate(0.5, 0, 0.5);
        return this;
    }

    @Override public void clearCaches() { super.clearCaches(); itemQuads = null; geometry.clear(); }
}
