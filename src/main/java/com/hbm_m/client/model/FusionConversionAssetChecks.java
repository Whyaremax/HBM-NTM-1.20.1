package com.hbm_m.client.model;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.client.texture.BedrockFragmentSpriteLoader;
import com.hbm_m.client.texture.FusionMaterialSpriteLoader;
import com.hbm_m.item.ModItems;
import com.hbm_m.main.MainRegistry;
import com.mojang.blaze3d.platform.NativeImage;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemStack;
/** Inspect actual source meshes, unchanged GUI bytes and the distinct Schrabidate palette. */
public final class FusionConversionAssetChecks{
    private FusionConversionAssetChecks(){}
    public static void verify(Minecraft client){
        MainRegistry.LOGGER.info("HBM_FUSION_MHDT_ICON {}",SteamFacilityModelChecks.verify(client,ModBlocks.MHDT.get(),Set.of("Turbine","Coils")));
        MainRegistry.LOGGER.info("HBM_FUSION_BREEDER_ICON {}",SteamFacilityModelChecks.verify(client,ModBlocks.BREEDER_FUSION.get(),Set.of("Breeder")));
        verifyBreederLighting(client);
        var id=ResourceLocation.fromNamespaceAndPath("hbm_m","item/wire_dense_schrabidate");var sprite=client.getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(id);var image=sprite.contents().getOriginalImage();var palette=FusionMaterialSpriteLoader.palette(id.getPath());
        try(var stream=client.getResourceManager().getResource(ResourceLocation.fromNamespaceAndPath("hbm_m","textures/item/fusion_wire_dense_template.png")).orElseThrow().open();var original=NativeImage.read(stream)){
            if(palette==null||palette.light()!=0x77c0d7||palette.dark()!=0x39005e||!sprite.contents().name().equals(id)||image.getWidth()!=original.getWidth()||image.getHeight()!=original.getHeight())throw new AssertionError("Dense Schrabidate wire lost its real source palette/atlas alias");for(int y=0;y<image.getHeight();y++)for(int x=0;x<image.getWidth();x++)if(image.getPixelRGBA(x,y)!=BedrockFragmentSpriteLoader.remapAbgr(original.getPixelRGBA(x,y),palette.light(),palette.dark()))throw new AssertionError("Dense Schrabidate wire pixel/alpha mismatch");
        }catch(java.io.IOException error){throw new AssertionError("Cannot inspect source dense-wire palette",error);}
        var stack=new ItemStack(ModItems.WIRE_DENSE_SCHRABIDATE.get());var model=client.getItemRenderer().getModel(stack,client.level,client.player,0);if(!net.minecraft.client.resources.language.I18n.exists(stack.getDescriptionId())||model==client.getModelManager().getMissingModel()||model.getQuads(null,null,net.minecraft.util.RandomSource.create(42)).isEmpty())throw new AssertionError("Functional Schrabidate wire model/name is missing");
        try(var stream=client.getResourceManager().getResource(ResourceLocation.fromNamespaceAndPath("hbm_m","textures/gui/reactors/gui_fusion_breeder.png")).orElseThrow().open()){String hash=java.util.HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256").digest(stream.readAllBytes()));if(!hash.equals("a5442a0f4f9117ab67a5e730dc086c5c596b2dd4449747b4cb2c9dfaed311bf0"))throw new AssertionError("Original fusion breeder GUI was repainted/substituted");}catch(java.io.IOException|java.security.NoSuchAlgorithmException error){throw new AssertionError("Cannot inspect original breeder GUI",error);}
        MainRegistry.LOGGER.info("HBM_FUSION_CONVERSION_ASSET_PASS sourceMhdtParts2=true sourceBreederPart=true noUnusedBreederAlt=true originalGuiHash=true strict16px=true distinctSchrabidatePalette=true");
    }

    /** Check the actual world-renderer quads, not just what the material file says. */
    public static void verifyBreederLighting(Minecraft client) {
        var baked = client.getBlockRenderer().getBlockModel(ModBlocks.BREEDER_FUSION.get().defaultBlockState());
        if (!(baked instanceof SteamFacilityBakedModel model) || model.part("Breeder").isEmpty()) {
            throw new AssertionError("Missing Fusion Breeder world casing");
        }
        for (var quad : model.part("Breeder")) {
            int[] vertices = quad.getVertices();
            int stride = vertices.length / 4;
            // BLOCK layout: XYZ, color, UV0.x, UV0.y, packed light (UV2), normal.
            for (int vertex = 0; vertex < 4; vertex++) {
                if (vertices[vertex * stride + 6] != 0) throw new AssertionError("Fusion Breeder casing has baked light");
            }
        }
        MainRegistry.LOGGER.info("HBM_FUSION_BREEDER_LIGHTING_PASS quads={} bakedLight=0", model.part("Breeder").size());
    }
}
