package com.hbm_m.client.loader;
import com.google.gson.JsonObject;
import com.hbm_m.client.model.IntakeBakedModel;
import java.util.HashMap;
import java.util.Set;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.resources.ResourceLocation;
public final class IntakeModelLoader extends AbstractObjPartModelLoader<IntakeBakedModel> {
    @Override protected Set<String> getPartNames(JsonObject json) { return Set.copyOf(IntakeBakedModel.PARTS); }
    @Override protected IntakeBakedModel createBakedModel(HashMap<String, BakedModel> parts, ItemTransforms transforms, ResourceLocation id) { return new IntakeBakedModel(parts, transforms); }
}
