package com.hbm_m.client.loader;
import com.google.gson.JsonObject;
import com.hbm_m.client.model.SteamFacilityBakedModel;
import java.util.HashMap;
import java.util.Set;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.resources.ResourceLocation;
public final class CompressorModelLoader extends AbstractObjPartModelLoader<SteamFacilityBakedModel>{
    public static final Set<String> PARTS=Set.of("Compressor","Pump","Fan");
    @Override protected Set<String> getPartNames(JsonObject json){return PARTS;}
    @Override protected SteamFacilityBakedModel createBakedModel(HashMap<String,BakedModel> parts,ItemTransforms transforms,ResourceLocation id){return new SteamFacilityBakedModel(parts,transforms,PARTS);}
}
