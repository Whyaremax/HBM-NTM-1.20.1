package com.hbm_m.client.texture;
import com.hbm_m.item.industrial.WatzFuelDefinition;
import com.hbm_m.item.industrial.WatzPelletItem;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.metadata.animation.AnimationMetadataSection;
import net.minecraft.client.resources.metadata.animation.FrameSize;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraftforge.client.textures.ForgeTextureMetadata;
import net.minecraftforge.client.textures.ITextureAtlasSpriteLoader;
/** Exact legacy two-endpoint component remap, applied to one untouched greyscale source per atlas reload. */
public final class WatzPelletSpriteLoader implements ITextureAtlasSpriteLoader {
    public static int remapAbgr(int pixel,int light,int dark){
        return remap(pixel,light,dark,210,51);
    }
    private static int remap(int pixel,int light,int dark,int sourceLight,int sourceDark){
        int r=component(pixel&255,(light>>>16)&255,(dark>>>16)&255,sourceLight,sourceDark);
        int g=component((pixel>>>8)&255,(light>>>8)&255,(dark>>>8)&255,sourceLight,sourceDark);
        int b=component((pixel>>>16)&255,light&255,dark&255,sourceLight,sourceDark);
        return (pixel&0xff000000)|(b<<16)|(g<<8)|r;
    }
    private static int component(int value,int light,int dark,int sourceLight,int sourceDark){double position=(value-(double)sourceLight)/(sourceDark-(double)sourceLight);return ((int)(light+position*(dark-light)))&255;}
    public static ResourceLocation sprite(WatzFuelDefinition kind,boolean spent){return ResourceLocation.fromNamespaceAndPath("hbm_m","item/watz_pellet_"+(spent?"depleted_":"")+kind.id());}
    @Override public SpriteContents loadContents(ResourceLocation name,Resource resource,FrameSize size,NativeImage image,AnimationMetadataSection animation,ForgeTextureMetadata metadata){
        // Original ItemAutogen/Mats.MAT_DURA bolt palette uses different greyscale endpoints.
        if(name.equals(ResourceLocation.fromNamespaceAndPath("hbm_m","item/bolt_dura"))){
            for(int y=0;y<image.getHeight();y++)for(int x=0;x<image.getWidth();x++)image.setPixelRGBA(x,y,remap(image.getPixelRGBA(x,y),0x82A59C,0x06281E,255,80));
            return new SpriteContents(name,size,image,animation,metadata);
        }
        boolean spent=name.getPath().startsWith("item/watz_pellet_depleted_");
        for(var kind:WatzFuelDefinition.values())if(name.equals(sprite(kind,spent))){
            int light=spent?WatzPelletItem.desaturate(kind.colorLight()):kind.colorLight();int dark=spent?WatzPelletItem.desaturate(kind.colorDark()):kind.colorDark();
            for(int y=0;y<image.getHeight();y++)for(int x=0;x<image.getWidth();x++)image.setPixelRGBA(x,y,remapAbgr(image.getPixelRGBA(x,y),light,dark));
            break;
        }
        // NativeImage ownership transfers to SpriteContents and is closed by the normal atlas lifecycle.
        return new SpriteContents(name,size,image,animation,metadata);
    }
    @Override public TextureAtlasSprite makeSprite(ResourceLocation atlas,SpriteContents contents,int width,int height,int x,int y,int mipmap){return new PaletteSprite(atlas,contents,width,height,x,y);}
    private static final class PaletteSprite extends TextureAtlasSprite {
        PaletteSprite(ResourceLocation atlas,SpriteContents contents,int width,int height,int x,int y){super(atlas,contents,width,height,x,y);}
    }
}
