package com.hbm_m.client.model;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.*;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.*;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.model.data.ModelData;
import org.jetbrains.annotations.Nullable;

/** Published model shared by the two source heaters; raw pivots and closed Main+Door item view are retained. */
public class HeatingOvenBakedModel extends AbstractMultipartBakedModel implements AbstractMultipartBakedModel.PartNamesProvider {
    public static final String MAIN="Main", DOOR="Door", INNER="Inner", INNER_BURNING="InnerBurning";
    private final Map<String,List<BakedQuad>> geometry=new HashMap<>();
    private List<BakedQuad> item;
    public HeatingOvenBakedModel(Map<String,BakedModel> parts,ItemTransforms transforms){super(parts,transforms);}
    @Override public String[] getPartNames(){return parts.keySet().stream().filter(name->!name.equals("Base")).sorted().toArray(String[]::new);}
    public BakedModel getMainPart(){return getPart(MAIN);}
    public BakedModel getDoorPart(){return getPart(DOOR);}
    public BakedModel getInnerPart(){return getPart(INNER);}
    public BakedModel getInnerBurningPart(){return getPart(INNER_BURNING);}
    public String emptyPartName(){return INNER;}
    public List<BakedQuad> geometry(String name){return geometry.computeIfAbsent(name,key->{var result=new ArrayList<BakedQuad>();var model=getPart(key);if(model!=null)for(int side=-1;side<6;side++)result.addAll(model.getQuads(null,side<0?null:Direction.values()[side],RandomSource.create(42),ModelData.EMPTY,null));return List.copyOf(result);});}
    @Override protected boolean shouldSkipWorldRendering(@Nullable BlockState state){return state!=null;}
    @Override public List<BakedQuad> getQuads(@Nullable BlockState state,@Nullable Direction side,RandomSource random){return getQuads(state,side,random,ModelData.EMPTY,null);}
    @Override public List<BakedQuad> getQuads(@Nullable BlockState state,@Nullable Direction side,RandomSource random,ModelData data,@Nullable RenderType type){
        if(state!=null||side!=null)return List.of();
        if(item==null){var all=new ArrayList<BakedQuad>();all.addAll(geometry(MAIN));all.addAll(geometry(DOOR));item=List.copyOf(all);}return item;
    }
    @Override public BakedModel applyTransform(ItemDisplayContext context,PoseStack pose,boolean left){getTransforms().getTransform(context).apply(left,pose);pose.translate(.5,0,.5);return this;}
    @Override public void clearCaches(){super.clearCaches();geometry.clear();item=null;}
}
