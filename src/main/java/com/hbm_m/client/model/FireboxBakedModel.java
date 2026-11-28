package com.hbm_m.client.model;
import java.util.Map;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.resources.model.BakedModel;
/** Source firebox names its cold interior InnerEmpty rather than Inner. */
public final class FireboxBakedModel extends HeatingOvenBakedModel {
    public FireboxBakedModel(Map<String,BakedModel> parts,ItemTransforms transforms){super(parts,transforms);}
    @Override public String emptyPartName(){return "InnerEmpty";}
    @Override public BakedModel getInnerPart(){return getPart(emptyPartName());}
}
