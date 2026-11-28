package com.hbm_m.client.loader;
import com.google.gson.JsonObject;
import com.hbm_m.client.model.FireboxBakedModel;
import java.util.HashMap;
import java.util.Set;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.resources.ResourceLocation;
public final class FireboxModelLoader extends AbstractObjPartModelLoader<FireboxBakedModel> {
    @Override protected Set<String> getPartNames(JsonObject json){return Set.of("Main","Door","InnerEmpty","InnerBurning");}
    @Override protected FireboxBakedModel createBakedModel(HashMap<String,BakedModel> parts,ItemTransforms transforms,ResourceLocation location){return new FireboxBakedModel(parts,transforms);}
}
