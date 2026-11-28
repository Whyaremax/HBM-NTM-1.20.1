package com.hbm_m.client.texture;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.metadata.animation.AnimationMetadataSection;
import net.minecraft.client.resources.metadata.animation.FrameSize;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraftforge.client.textures.ForgeTextureMetadata;
import net.minecraftforge.client.textures.ITextureAtlasSpriteLoader;
/** Unmodified source dense-wire/nugget templates, exact Mats endpoint palettes; no repainted PNGs. */
public final class FusionMaterialSpriteLoader implements ITextureAtlasSpriteLoader{
    public record Palette(int light,int dark){}
    public static Palette palette(String path){return switch(path){case "item/wire_dense_neodymium"->new Palette(0xe6e6b6,0x1c1c00);case "item/wire_dense_mingrade"->new Palette(0xffba7d,0xaf1700);case "item/wire_dense_dineutronium"->new Palette(0x7582b9,0x16000e);case "item/wire_dense_star_metal"->new Palette(0xccccea,0x11111a);case "item/wire_dense_magnetized_tungsten"->new Palette(0x22a2a2,0x0f0f0f);case "item/wire_dense_bscco"->new Palette(0x767bf1,0x000000);case "item/wire_dense_schrabidate","item/plate_cast_schrabidate"->new Palette(0x77c0d7,0x39005e);case "item/wire_lead"->new Palette(0xa6a6b2,0x03030f);case "item/wire_zirconium"->new Palette(0xe3dcbe,0x3e3719);case "item/nugget_copper"->new Palette(0xfdca88,0x601e0d);case "item/nugget_calcium"->new Palette(0xcfcfa6,0x747f6e);case "item/nugget_strontium"->new Palette(0xf1e8ba,0x271e00);default->null;};}
    @Override public SpriteContents loadContents(ResourceLocation name,Resource resource,FrameSize size,NativeImage image,AnimationMetadataSection animation,ForgeTextureMetadata metadata){var palette=palette(name.getPath());if(palette!=null)for(int y=0;y<image.getHeight();y++)for(int x=0;x<image.getWidth();x++)image.setPixelRGBA(x,y,BedrockFragmentSpriteLoader.remapAbgr(image.getPixelRGBA(x,y),palette.light,palette.dark));return new SpriteContents(name,size,image,animation,metadata);}
    @Override public TextureAtlasSprite makeSprite(ResourceLocation atlas,SpriteContents contents,int width,int height,int x,int y,int mipmap){return new Sprite(atlas,contents,width,height,x,y);}
    private static final class Sprite extends TextureAtlasSprite{Sprite(ResourceLocation atlas,SpriteContents contents,int width,int height,int x,int y){super(atlas,contents,width,height,x,y);}}
}
