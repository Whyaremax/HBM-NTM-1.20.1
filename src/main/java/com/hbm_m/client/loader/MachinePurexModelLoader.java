package com.hbm_m.client.loader;

import com.google.gson.JsonObject;
import com.hbm_m.client.model.MachinePurexBakedModel;
import java.util.HashMap;
import java.util.Set;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.resources.ResourceLocation;

public final class MachinePurexModelLoader extends AbstractObjPartModelLoader<MachinePurexBakedModel> {
    @Override protected Set<String> getPartNames(JsonObject json) { return Set.copyOf(MachinePurexBakedModel.PARTS); }
    @Override protected MachinePurexBakedModel createBakedModel(HashMap<String, BakedModel> parts,
            ItemTransforms transforms, ResourceLocation location) { return new MachinePurexBakedModel(parts, transforms); }
}
