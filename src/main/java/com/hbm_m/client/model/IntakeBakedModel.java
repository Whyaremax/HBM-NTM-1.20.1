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
/** Original intake base/fan with its raw center pivot, rendered once by the controller. */
public final class IntakeBakedModel extends AbstractMultipartBakedModel {
    public static final List<String> PARTS = List.of("Base", "Fan");
    private final Map<String, List<BakedQuad>> geometry = new HashMap<>();
    private List<BakedQuad> combined;
    public IntakeBakedModel(Map<String, BakedModel> parts, ItemTransforms transforms) { super(parts, transforms); }
    @Override protected boolean shouldSkipWorldRendering(@Nullable BlockState state) { return state != null; }
    public List<BakedQuad> getPartQuads(String name) {
        return geometry.computeIfAbsent(name, key -> {
            var result = new ArrayList<BakedQuad>(); var part = getPart(key);
            if (part != null) for (int side = -1; side < 6; side++) result.addAll(part.getQuads(null,
                    side < 0 ? null : Direction.values()[side], RandomSource.create(42), ModelData.EMPTY, null));
            return List.copyOf(result);
        });
    }
    @Override public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource random, ModelData data, @Nullable RenderType type) {
        if (state != null || side != null) return List.of();
        if (combined == null) { var result = new ArrayList<BakedQuad>(); for (var part : PARTS) result.addAll(getPartQuads(part)); combined = List.copyOf(result); }
        return combined;
    }
    @Override public BakedModel applyTransform(ItemDisplayContext context, PoseStack pose, boolean left) { getTransforms().getTransform(context).apply(left, pose); pose.translate(.5, 0, .5); return this; }
    @Override public void clearCaches() { super.clearCaches(); combined = null; geometry.clear(); }
}
