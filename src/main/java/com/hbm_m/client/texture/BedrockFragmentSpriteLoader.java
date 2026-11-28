package com.hbm_m.client.texture;

import com.hbm_m.item.industrial.BedrockOreFragments;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.metadata.animation.AnimationMetadataSection;
import net.minecraft.client.resources.metadata.animation.FrameSize;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraftforge.client.textures.ForgeTextureMetadata;
import net.minecraftforge.client.textures.ITextureAtlasSpriteLoader;

/** Source ItemAutogen white/grey80 remap; authored Bismuth uses its unchanged override PNG. */
public final class BedrockFragmentSpriteLoader implements ITextureAtlasSpriteLoader {
    public static ResourceLocation sprite(BedrockOreFragments.Kind kind){return ResourceLocation.fromNamespaceAndPath("hbm_m","item/bedrock_ore_fragment_"+kind.id());}
    public static int remapAbgr(int pixel,int light,int dark){int r=component(pixel&255,(light>>>16)&255,(dark>>>16)&255),g=component((pixel>>>8)&255,(light>>>8)&255,(dark>>>8)&255),b=component((pixel>>>16)&255,light&255,dark&255);return(pixel&0xff000000)|(b<<16)|(g<<8)|r;}
    private static int component(int value,int light,int dark){return((int)(light+(value-255D)/(80D-255D)*(dark-light)))&255;}
    @Override public SpriteContents loadContents(ResourceLocation name,Resource resource,FrameSize size,NativeImage image,AnimationMetadataSection animation,ForgeTextureMetadata metadata){
        BedrockOreFragments.Kind palette=switch(name.getPath()){case "item/ingot_borax"->BedrockOreFragments.Kind.BORAX;case "item/ingot_redstone"->BedrockOreFragments.Kind.REDSTONE;case "item/powder_bauxite"->BedrockOreFragments.Kind.BAUXITE;default->null;};
        if(palette==null)for(var kind:BedrockOreFragments.Kind.values())if(sprite(kind).equals(name)){palette=kind;break;}
        if(palette!=null)for(int y=0;y<image.getHeight();y++)for(int x=0;x<image.getWidth();x++)image.setPixelRGBA(x,y,remapAbgr(image.getPixelRGBA(x,y),palette.colorLight(),palette.colorDark()));
        return new SpriteContents(name,size,image,animation,metadata);
    }
    @Override public TextureAtlasSprite makeSprite(ResourceLocation atlas,SpriteContents contents,int width,int height,int x,int y,int mipmap){return new PaletteSprite(atlas,contents,width,height,x,y);}
    private static final class PaletteSprite extends TextureAtlasSprite{PaletteSprite(ResourceLocation atlas,SpriteContents contents,int width,int height,int x,int y){super(atlas,contents,width,height,x,y);}}
}
