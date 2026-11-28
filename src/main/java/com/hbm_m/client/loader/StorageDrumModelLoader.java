package com.hbm_m.client.loader;
import com.google.gson.JsonObject;
import com.hbm_m.client.model.StorageDrumBakedModel;
import java.util.HashMap;
import java.util.Set;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.resources.ResourceLocation;
public final class StorageDrumModelLoader extends AbstractObjPartModelLoader<StorageDrumBakedModel> {
    @Override protected Set<String> getPartNames(JsonObject json) { return Set.of(StorageDrumBakedModel.BODY); }
    @Override protected StorageDrumBakedModel createBakedModel(HashMap<String, BakedModel> parts, ItemTransforms transforms, ResourceLocation id) { return new StorageDrumBakedModel(parts, transforms); }
}
