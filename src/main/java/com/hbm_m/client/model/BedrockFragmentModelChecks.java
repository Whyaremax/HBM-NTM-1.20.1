package com.hbm_m.client.model;

import com.hbm_m.client.texture.BedrockFragmentSpriteLoader;
import com.hbm_m.item.industrial.BedrockOreFragments;
import com.hbm_m.main.MainRegistry;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraftforge.client.model.data.ModelData;
import org.joml.Vector4f;

/** Source image pixels, authored Bismuth exception and genuine baked16px icons for every functional material. */
public final class BedrockFragmentModelChecks {
    private BedrockFragmentModelChecks(){}
    public static void verify(Minecraft client){
        int count=0;float minimum=16,maximum=0;
        try{
            for(var kind:BedrockOreFragments.Kind.values()){
                var spriteId=BedrockFragmentSpriteLoader.sprite(kind);var sprite=client.getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(spriteId);var actual=sprite.contents().getOriginalImage();
                var sourceId=ResourceLocation.fromNamespaceAndPath("hbm_m","textures/item/"+kind.originalTexture()+".png");
                try(var stream=client.getResourceManager().getResource(sourceId).orElseThrow(()->new AssertionError("Missing original fragment image "+sourceId)).open();var original=NativeImage.read(stream)){
                    if(!sprite.contents().name().equals(spriteId)||actual.getWidth()!=original.getWidth()||actual.getHeight()!=original.getHeight())throw new AssertionError("Missing runtime fragment sprite "+kind);
                    for(int y=0;y<original.getHeight();y++)for(int x=0;x<original.getWidth();x++){
                        int expected=kind==BedrockOreFragments.Kind.BISMUTH?original.getPixelRGBA(x,y):BedrockFragmentSpriteLoader.remapAbgr(original.getPixelRGBA(x,y),kind.colorLight(),kind.colorDark());
                        if(actual.getPixelRGBA(x,y)!=expected)throw new AssertionError("Original fragment palette/alpha/override changed "+kind+" pixel="+x+","+y);
                    }
                }
                var stack=BedrockOreFragments.stack(kind,1);var model=client.getItemRenderer().getModel(stack,client.level,client.player,0);
                PoseStack pose=new PoseStack();pose.translate(8,8,0);pose.scale(16,-16,16);model=model.applyTransform(ItemDisplayContext.GUI,pose,false);pose.translate(-.5,-.5,-.5);int vertices=0;
                for(int side=-1;side<6;side++)for(var quad:model.getQuads(null,side<0?null:Direction.values()[side],RandomSource.create(42),ModelData.EMPTY,null)){
                    if(!quad.getSprite().contents().name().equals(spriteId))throw new AssertionError("Fragment model uses a missing/incorrect source sprite "+kind);
                    var data=quad.getVertices();int stride=data.length/4;for(int i=0;i<4;i++){int offset=i*stride;var point=new Vector4f(Float.intBitsToFloat(data[offset]),Float.intBitsToFloat(data[offset+1]),Float.intBitsToFloat(data[offset+2]),1).mul(pose.last().pose());
                        if(!Float.isFinite(point.x())||!Float.isFinite(point.y())||point.x()<0||point.y()<0||point.x()>16||point.y()>16)throw new AssertionError("Fragment icon escapes16px slot "+kind+" "+point);minimum=Math.min(minimum,Math.min(point.x(),point.y()));maximum=Math.max(maximum,Math.max(point.x(),point.y()));vertices++;
                    }
                }
                if(vertices==0||!net.minecraft.client.resources.language.I18n.exists(stack.getDescriptionId()))throw new AssertionError("Untextured/untranslated functional fragment "+kind);count++;
            }
        }catch(java.io.IOException error){throw new AssertionError("Cannot inspect exact original fragment source sprites",error);}
        if(count!=43)throw new AssertionError("Functional fragment palette lost an original identity");
        MainRegistry.LOGGER.info("HBM_BEDROCK_FRAGMENT_PALETTE_SMOKE_PASS sprites={} originalPixels=true alpha=true authoredBismuth=true strict16px=true min={} max={} translated=true",count,minimum,maximum);
    }
}
