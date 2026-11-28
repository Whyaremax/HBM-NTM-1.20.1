package com.hbm_m.client.model;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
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

/** Raw original chambers/pivots for world rendering, separately centered inventory geometry. */
public final class SilexFelBakedModel extends AbstractMultipartBakedModel {
    public static final String BODY = "Cube_Cube.001";
    private final boolean fel;
    private List<BakedQuad> geometry;
    public SilexFelBakedModel(Map<String, BakedModel> parts, ItemTransforms transforms, boolean fel) { super(parts, transforms); this.fel = fel; }
    public boolean isFel() { return fel; }
    @Override protected boolean shouldSkipWorldRendering(@Nullable BlockState state) { return state != null; }
    public List<BakedQuad> geometry() {
        if (geometry == null) {
            var result = new ArrayList<BakedQuad>(); var body = getPart(BODY);
            if (body != null) for (int side = -1; side < 6; side++) result.addAll(body.getQuads(null,
                    side < 0 ? null : Direction.values()[side], RandomSource.create(42), ModelData.EMPTY, null));
            geometry = List.copyOf(result);
        }
        return geometry;
    }
    @Override public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource random,
            ModelData data, @Nullable RenderType type) { return state == null && side == null ? geometry() : List.of(); }
    @Override public BakedModel applyTransform(ItemDisplayContext context, PoseStack pose, boolean left) {
        getTransforms().getTransform(context).apply(left, pose);
        // FEL has its real 7-block barrel behind the beam port, not centered about z=0.
        pose.translate(.5, 0, .5 - (fel ? 1.03125 : 0)); return this;
    }
    @Override public void clearCaches() { super.clearCaches(); geometry = null; }
}
