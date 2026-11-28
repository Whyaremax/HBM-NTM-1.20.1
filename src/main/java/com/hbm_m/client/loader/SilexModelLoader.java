package com.hbm_m.client.loader;
import com.google.gson.JsonObject;
import com.hbm_m.client.model.SilexFelBakedModel;
import java.util.HashMap;
import java.util.Set;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.resources.ResourceLocation;
public final class SilexModelLoader extends AbstractObjPartModelLoader<SilexFelBakedModel> {
    @Override protected Set<String> getPartNames(JsonObject json) { return Set.of(SilexFelBakedModel.BODY); }
    @Override protected SilexFelBakedModel createBakedModel(HashMap<String, BakedModel> parts, ItemTransforms transforms, ResourceLocation id) { return new SilexFelBakedModel(parts, transforms, false); }
}
