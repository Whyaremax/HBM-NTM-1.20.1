package com.hbm_m.client.loader;
import com.google.gson.JsonObject;
import com.hbm_m.client.model.SteamFacilityBakedModel;
import java.util.HashMap;
import java.util.List;
import java.util.Set;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.model.BakedModelWrapper;
import net.minecraftforge.client.model.data.ModelData;
/** Every authored forge group; inactive plasma is black in world and inventory as in source. */
public final class PlasmaForgeModelLoader extends AbstractObjPartModelLoader<SteamFacilityBakedModel>{
    public static final Set<String> PARTS=Set.of("Plasma","SliderStriker","ArmLowerStriker","ArmUpperStriker","StrikerMount","StrikerLeft","StrikerRight","PistonLeft","PistonRight","SliderJet","ArmLowerJet","ArmUpperJet","Jet","Body");
    @Override protected Set<String> getPartNames(JsonObject json){return PARTS;}
    @Override protected SteamFacilityBakedModel createBakedModel(HashMap<String,BakedModel> parts,ItemTransforms transforms,ResourceLocation id){var plasma=parts.get("Plasma");parts.put("Plasma",new BakedModelWrapper<BakedModel>(plasma){
        @Override public List<BakedQuad> getQuads(BlockState state,Direction side,RandomSource random,ModelData data,RenderType type){return black(originalModel.getQuads(state,side,random,data,type));}
        @Override public List<BakedQuad> getQuads(BlockState state,Direction side,RandomSource random){return black(originalModel.getQuads(state,side,random));}
        private List<BakedQuad> black(List<BakedQuad> source){return source.stream().map(quad->{var vertices=quad.getVertices().clone();int stride=vertices.length/4;for(int vertex=0;vertex<4;vertex++)vertices[vertex*stride+3]=0xff000000;return new BakedQuad(vertices,quad.getTintIndex(),quad.getDirection(),quad.getSprite(),quad.isShade());}).toList();}
    });return new SteamFacilityBakedModel(parts,transforms,PARTS,PARTS);}
}
