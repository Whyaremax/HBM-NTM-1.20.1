package com.hbm_m.client.model;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.client.loader.FusionMachineModelLoader;
import com.hbm_m.client.texture.BedrockFragmentSpriteLoader;
import com.hbm_m.client.texture.FusionMaterialSpriteLoader;
import com.hbm_m.item.ModItems;
import com.hbm_m.main.MainRegistry;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.model.data.ModelData;
import org.joml.Vector4f;
/** Actual original mesh groups, item vertices, source GUI bytes and runtime material-palette pixels. */
public final class FusionAssetChecks {
    private FusionAssetChecks(){}
    public static void verify(Minecraft client){
        MainRegistry.LOGGER.info("HBM_FUSION_TORUS_ICON {}",SteamFacilityModelChecks.verify(client,ModBlocks.TORUS.get(),FusionMachineModelLoader.TORUS_PARTS));
        MainRegistry.LOGGER.info("HBM_FUSION_KLYSTRON_ICON {}",SteamFacilityModelChecks.verify(client,ModBlocks.KLYSTRON.get(),Set.of("Klystron","Rotor")));
        SteamFacilityModelChecks.verify(client,ModBlocks.COLLECTOR.get(),Set.of("Collector"));SteamFacilityModelChecks.verify(client,ModBlocks.BOILER_FUSION.get(),Set.of("Boiler"));SteamFacilityModelChecks.verify(client,ModBlocks.COUPLER.get(),Set.of("Coupler"));
        var torus=(SteamFacilityBakedModel)client.getItemRenderer().getModel(new ItemStack(ModBlocks.TORUS.get()),client.level,client.player,0);int expected=torus.part("Torus").size()+torus.part("Magnet").size(),actual=torus.getQuads(null,null,RandomSource.create(42),ModelData.EMPTY,null).size();if(expected!=actual)throw new AssertionError("Torus inventory contains live plasma/disconnected flanges");
        verifyGui(client,"gui_fusion_torus.png","3c27af1c8a1cb0dd5b3586f72ec6babee5eafd435b5ff98d1ffc48900f698fe2");verifyGui(client,"gui_fusion_klystron.png","8c5ed559fec8fbbd1dc2aa7f5a0b782ce332c46dc9807af6f22e32265c695a5e");
        try{for(var path:List.of("wire_dense_bscco","nugget_copper","nugget_calcium","nugget_strontium")){var id=ResourceLocation.fromNamespaceAndPath("hbm_m","item/"+path);var sprite=client.getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(id);var image=sprite.contents().getOriginalImage();var resource=ResourceLocation.fromNamespaceAndPath("hbm_m","textures/item/"+(path.equals("wire_dense_bscco")?"fusion_wire_dense_template":"fusion_nugget_template")+".png");var palette=FusionMaterialSpriteLoader.palette(id.getPath());try(var stream=client.getResourceManager().getResource(resource).orElseThrow().open();var original=NativeImage.read(stream)){if(!sprite.contents().name().equals(id)||image.getWidth()!=original.getWidth()||image.getHeight()!=original.getHeight())throw new AssertionError("Missing real fusion material atlas alias "+path);for(int y=0;y<image.getHeight();y++)for(int x=0;x<image.getWidth();x++)if(image.getPixelRGBA(x,y)!=BedrockFragmentSpriteLoader.remapAbgr(original.getPixelRGBA(x,y),palette.light(),palette.dark()))throw new AssertionError("Fusion material palette/alpha changed "+path);}}}catch(java.io.IOException error){throw new AssertionError("Cannot inspect original fusion material sprites",error);}
        for(var item:List.of(ModItems.WIRE_DENSE_BSCCO.get(),ModItems.PELLET_CHARGED.get(),ModItems.POWDER_CHLOROPHYTE.get(),ModItems.NUGGET_COPPER.get(),ModItems.NUGGET_CALCIUM.get(),ModItems.NUGGET_STRONTIUM.get()))checkItem(client,new ItemStack(item));
        MainRegistry.LOGGER.info("HBM_FUSION_ASSET_SMOKE_PASS originalModels5=true actualStrict16px=true livePartsExcludedFromItem=true originalGuiHashes=true materialPalettes4=true functionalItems6=true");
    }
    private static void verifyGui(Minecraft client,String file,String hash){try(var stream=client.getResourceManager().getResource(ResourceLocation.fromNamespaceAndPath("hbm_m","textures/gui/reactors/"+file)).orElseThrow().open()){String actual=java.util.HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256").digest(stream.readAllBytes()));if(!hash.equals(actual))throw new AssertionError("Original fusion GUI was repainted or substituted: "+file);}catch(java.io.IOException|java.security.NoSuchAlgorithmException error){throw new AssertionError("Cannot verify original fusion GUI",error);}}
    private static void checkItem(Minecraft client,ItemStack stack){if(!net.minecraft.client.resources.language.I18n.exists(stack.getDescriptionId()))throw new AssertionError("Untranslated functional fusion material "+stack);var model=client.getItemRenderer().getModel(stack,client.level,client.player,0);var pose=new PoseStack();pose.translate(8,8,0);pose.scale(16,-16,16);model=model.applyTransform(ItemDisplayContext.GUI,pose,false);pose.translate(-.5,-.5,-.5);int vertices=0;for(int side=-1;side<6;side++)for(var quad:model.getQuads(null,side<0?null:Direction.values()[side],RandomSource.create(42),ModelData.EMPTY,null)){if(quad.getSprite().contents().name().getPath().equals("missingno"))throw new AssertionError("Missing fusion item texture "+stack);var data=quad.getVertices();int stride=data.length/4;for(int i=0;i<4;i++){int off=i*stride;var point=new Vector4f(Float.intBitsToFloat(data[off]),Float.intBitsToFloat(data[off+1]),Float.intBitsToFloat(data[off+2]),1).mul(pose.last().pose());if(!Float.isFinite(point.x)||!Float.isFinite(point.y)||point.x<0||point.y<0||point.x>16||point.y>16)throw new AssertionError("Functional fusion material escapes item slot "+stack);vertices++;}}if(vertices==0)throw new AssertionError("Empty functional fusion item model");}
}
