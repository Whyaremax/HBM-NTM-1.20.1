package com.hbm_m.client.model;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.client.loader.PlasmaForgeModelLoader;
import com.hbm_m.client.texture.BedrockFragmentSpriteLoader;
import com.hbm_m.client.texture.FusionMaterialSpriteLoader;
import com.hbm_m.item.ModItems;
import com.hbm_m.main.MainRegistry;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemStack;
/** Strict actual mesh bounds, unchanged original GUI, and genuine source material sprites. */
public final class PlasmaForgeAssetChecks{
    private PlasmaForgeAssetChecks(){}
    public static void verify(Minecraft client){
        com.hbm_m.client.render.implementations.FusionPlasmaForgeRenderer.verifyVertexFormats();
        MainRegistry.LOGGER.info("HBM_PLASMA_FORGE_ICON {}",SteamFacilityModelChecks.verify(client,ModBlocks.PLASMA_FORGE.get(),PlasmaForgeModelLoader.PARTS));
        try(var stream=client.getResourceManager().getResource(ResourceLocation.fromNamespaceAndPath("hbm_m","textures/gui/reactors/gui_fusion_plasmaforge.png")).orElseThrow().open()){var hash=java.util.HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256").digest(stream.readAllBytes()));if(!hash.equals("fb119dece401954f8e1d2f9351ee73ba3f1fd14482605c4cf787cde9edbd6197"))throw new AssertionError("Original Plasma Forge GUI was substituted/repainted");}catch(java.io.IOException|java.security.NoSuchAlgorithmException error){throw new AssertionError("Cannot inspect original Plasma Forge GUI",error);}
        for(var item:java.util.List.of(ModItems.CS137_POWDER.get(),ModItems.I131_POWDER.get(),ModItems.XE135_POWDER.get(),ModItems.HEAVY_DUTY_ELEMENT.get(),ModItems.PLATE_CAST_SCHRABIDATE.get(),ModItems.UPGRADE_TEMPLATE.get())){var stack=new ItemStack(item);var model=client.getItemRenderer().getModel(stack,client.level,client.player,0);if(!net.minecraft.client.resources.language.I18n.exists(stack.getDescriptionId())||model==client.getModelManager().getMissingModel()||model.getQuads(null,null,net.minecraft.util.RandomSource.create(42)).isEmpty())throw new AssertionError("Missing functional Plasma Forge material model/name "+stack);}
        try(var stream=client.getResourceManager().getResource(ResourceLocation.fromNamespaceAndPath("hbm_m","textures/item/upgrade_template.png")).orElseThrow().open()){var hash=java.util.HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256").digest(stream.readAllBytes()));if(!hash.equals("c9e38a22e9c19e3286097496adf2a886d0574f3605ceb14926a46993adfb2cd1"))throw new AssertionError("Original functional upgrade-template sprite was substituted");}catch(java.io.IOException|java.security.NoSuchAlgorithmException error){throw new AssertionError("Cannot inspect source upgrade-template sprite",error);}
        var id=ResourceLocation.fromNamespaceAndPath("hbm_m","item/plate_cast_schrabidate");var sprite=client.getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(id);var image=sprite.contents().getOriginalImage();var palette=FusionMaterialSpriteLoader.palette(id.getPath());try(var stream=client.getResourceManager().getResource(ResourceLocation.fromNamespaceAndPath("hbm_m","textures/item/fusion_plate_cast_template.png")).orElseThrow().open();var original=NativeImage.read(stream)){if(palette==null||palette.light()!=0x77c0d7||palette.dark()!=0x39005e||!sprite.contents().name().equals(id)||image.getWidth()!=original.getWidth()||image.getHeight()!=original.getHeight())throw new AssertionError("Cast Schrabidate lost its genuine source palette/atlas alias");for(int y=0;y<image.getHeight();y++)for(int x=0;x<image.getWidth();x++)if(image.getPixelRGBA(x,y)!=BedrockFragmentSpriteLoader.remapAbgr(original.getPixelRGBA(x,y),palette.light(),palette.dark()))throw new AssertionError("Cast Schrabidate sprite/alpha mismatch");}catch(java.io.IOException error){throw new AssertionError("Cannot inspect original cast-plate template",error);}
        MainRegistry.LOGGER.info("HBM_PLASMA_FORGE_ASSET_PASS originalParts14=true strict16px=true originalGuiHash=true genuineIsotopePowders=true genuineHde=true distinctSchrabidatePlatePalette=true actualBaseAndAdditiveBufferFormats=true");
    }
}
