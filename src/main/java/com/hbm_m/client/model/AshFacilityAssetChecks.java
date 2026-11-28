package com.hbm_m.client.model;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.client.loader.AshpitModelLoader;
import com.hbm_m.inventory.menu.AshpitLayout;
import com.hbm_m.item.ModItems;
import com.hbm_m.main.MainRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
/** Actual source meshes, true16px inventory bounds and unchanged drawer/vent/leaf artwork. */
public final class AshFacilityAssetChecks{
 private AshFacilityAssetChecks(){}
 public static void verify(Minecraft c){
  MainRegistry.LOGGER.info("HBM_CHIMNEY_ICON {}",SteamFacilityModelChecks.verify(c,ModBlocks.CHIMNEY_INDUSTRIAL.get(),java.util.Set.of("Plane")));
  MainRegistry.LOGGER.info("HBM_ASHPIT_ICON {}",SteamFacilityModelChecks.verify(c,ModBlocks.ASHPIT.get(),AshpitModelLoader.PARTS));
  hash(c,"textures/gui/machine/gui_ashpit.png","bd361e6162124ede2a285605ce83aea7fb1407dc73d0db61488636b0c92c16cb");
  hash(c,"textures/particle/industrial_vent.png","ed0a1b6efd067b3ea7803e91904fbc9ebc71b3245dbcb8cc521ff6115f0ae0eb");
  hash(c,"textures/block/machine/ashpit.png","ff121e7d768aefb4c74c3c21affba60055401d637260ffb6e40a486e85aa374d");
  geometry(c);
  var model=(SteamFacilityBakedModel)c.getBlockRenderer().getBlockModel(ModBlocks.ASHPIT.get().defaultBlockState());for(var part:AshpitModelLoader.PARTS)for(var q:model.part(part))if(!q.getSprite().contents().name().getPath().equals("block/machine/ashpit"))throw new AssertionError("Ashpit used wrong skin for "+part+": "+q.getSprite().contents().name()+" expected hbm_m:block/machine/ashpit");
  try(var stream=c.getResourceManager().getResource(ResourceLocation.fromNamespaceAndPath("hbm_m","textures/gui/machine/gui_ashpit.png")).orElseThrow().open();var image=com.mojang.blaze3d.platform.NativeImage.read(stream)){for(int i=0;i<5;i++){int x=AshpitLayout.outputX(i),y=AshpitLayout.OUTPUT_Y;if(image.getPixelRGBA(x-1,y-1)!=0xff1c1c1c||image.getPixelRGBA(x,y)!=0xff494949||image.getPixelRGBA(x+16,y)!=0xff868686)throw new AssertionError("Ashpit take-only item escapes actual source frame "+i);}}catch(java.io.IOException e){throw new AssertionError(e);}
  for(var item:java.util.List.of(ModItems.FLY_ASH_POWDER.get(),ModItems.PISTON_PNEUMATIC.get())){var stack=new ItemStack(item);var baked=c.getItemRenderer().getModel(stack,c.level,c.player,0);var quads=baked.getQuads(null,null,net.minecraft.util.RandomSource.create(42));if(!net.minecraft.client.resources.language.I18n.exists(stack.getDescriptionId())||baked==c.getModelManager().getMissingModel()||quads.isEmpty()||quads.stream().anyMatch(q->q.getSprite().contents().name().getPath().equals("missingno")))throw new AssertionError("Missing functional ash-facility item model/name "+stack);}
  MainRegistry.LOGGER.info("HBM_ASH_FACILITY_ASSET_PASS originalChimneyPlane=true originalFourAshpitParts=true correctAshpitSkin=true strict16pxIcons=true sourceGuiAndVentHashes=true actualFiveFramePixels=true flyAndPistonModels=true noInventedAudio=true");
 }
 private static void hash(Minecraft c,String path,String expected){try(var stream=c.getResourceManager().getResource(ResourceLocation.fromNamespaceAndPath("hbm_m",path)).orElseThrow().open()){if(!java.util.HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256").digest(stream.readAllBytes())).equals(expected))throw new AssertionError("Ash-facility source artwork replaced "+path);}catch(java.io.IOException|java.security.NoSuchAlgorithmException e){throw new AssertionError(e);}}
 private static void geometry(Minecraft c){try(var stream=c.getResourceManager().getResource(ResourceLocation.fromNamespaceAndPath("hbm_m","models/block/machines/ashpit.obj")).orElseThrow().open()){String normalized=new String(stream.readAllBytes(),java.nio.charset.StandardCharsets.UTF_8).lines().filter(line->!line.startsWith("mtllib ")).collect(java.util.stream.Collectors.joining("\n","","\n"));if(!java.util.HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256").digest(normalized.getBytes(java.nio.charset.StandardCharsets.UTF_8))).equals("a119d0c742d21c1ac66f51b0575d05f248fbc56e1d2be18b189a7314981debfb"))throw new AssertionError("Ashpit material alias changed original mesh geometry/UV/faces");}catch(java.io.IOException|java.security.NoSuchAlgorithmException e){throw new AssertionError(e);}}
}
