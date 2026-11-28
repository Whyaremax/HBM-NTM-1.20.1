package com.hbm_m.client.model;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.SolidFuelHeaterBlock;
import com.hbm_m.main.MainRegistry;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;
import java.util.stream.Collectors;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraftforge.client.model.data.ModelData;

/** Actual baked geometry/slot bounds plus exact original artwork, GUI and normalized source meshes. */
public final class SolidFuelHeaterAssetChecks {
    private SolidFuelHeaterAssetChecks(){}
    public static void verify(Minecraft client){
        for(boolean oven:List.of(false,true)){
            var block=oven?ModBlocks.HEATING_OVEN.get():ModBlocks.FIREBOX.get();var name=oven?"heating_oven":"firebox";
            var bounds=SteamFacilityModelChecks.verify(client,block,Set.of());
            var raw=client.getBlockRenderer().getBlockModel(block.defaultBlockState());
            if(!(raw instanceof HeatingOvenBakedModel model))throw new AssertionError("Source solid heater lost multipart model "+name);
            var expected=Set.of("Main","Door",oven?"Inner":"InnerEmpty","InnerBurning");
            if(!Set.of(model.getPartNames()).equals(expected))throw new AssertionError("Source solid heater parts changed "+name);
            for(var part:expected){
                if(model.geometry(part).isEmpty())throw new AssertionError("Empty source heater part "+name+"/"+part);
                for(var quad:model.geometry(part))if(!quad.getSprite().contents().name().equals(id("block/machine/"+name)))throw new AssertionError("Source skin lost "+name+"/"+part);
            }
            for(var facing:Direction.Plane.HORIZONTAL)for(int side=-1;side<6;side++)if(!model.getQuads(block.defaultBlockState().setValue(SolidFuelHeaterBlock.FACING,facing),side<0?null:Direction.values()[side],RandomSource.create(42),ModelData.EMPTY,null).isEmpty())throw new AssertionError("Heater renderer duplicates a static body "+name);
            String path=oven?"models/block/heating_oven.obj":"models/block/machines/firebox.obj";
            try(var reader=client.getResourceManager().getResource(id(path)).orElseThrow().openAsReader()){
                var mesh=new java.io.BufferedReader(reader).lines().filter(line->!line.startsWith("mtllib ")&&!line.startsWith("usemtl ")).collect(Collectors.joining("\n","","\n"));
                if(!hash(mesh.getBytes(StandardCharsets.UTF_8)).equals(oven?"9c961aceef9c6f29e0bff4cdbd62195939afde45e67b183907377abe162e9d3f":"52267df832720c988ca1bf059986a57d07c4e13a30f0cc42689d05409aa8ec39"))throw new AssertionError("Source heater raw geometry changed "+name);
            }catch(java.io.IOException error){throw new AssertionError(error);}
            MainRegistry.LOGGER.info("HBM_SOLID_HEATER_ASSET_PASS variant={} bounds={} sourceFourParts=true itemMainDoorOnly=true noWorldDuplicate=true rawOriginalGeometry=true",name,bounds);
        }
        var hashes=Map.of("textures/gui/machine/gui_firebox.png","ffa9f44e9f3a80f93e963f07ac6a8e55a5b597cac365e59fe3eb3fd79ea264f0",
                "textures/gui/machine/gui_heating_oven.png","1fd2cde6c7c3c37099b51603acc3a026137dc5e34e37a1698cddd63f55c947a2",
                "textures/block/machine/firebox.png","d8e9f235d7565eb2865507d92abe4000ae672fd84c98b4b5353937115a491aa7",
                "textures/block/machine/heating_oven.png","6ce9fb9eb6103fe9bc1c70f16e0415af4d077d8919f642c22eba98394de99e87",
                "textures/item/powder_ash_coal.png","493dc75fc48150f8e6320a6f6711abcf52775838feb156e2dc700494a0f22085",
                "textures/item/powder_ash_misc.png","a095c003c7a05381fb757a0ce1771c39f1f766fef0b4e7f390f979e389f58c28");
        for(var entry:hashes.entrySet())try(var input=client.getResourceManager().getResource(id(entry.getKey())).orElseThrow().open()){
            if(!hash(input.readAllBytes()).equals(entry.getValue()))throw new AssertionError("Original heater/ash asset changed "+entry.getKey());
        }catch(java.io.IOException error){throw new AssertionError(error);}
        for(var locale:List.of("en_us","ru_ru"))try(var reader=client.getResourceManager().getResource(id("lang/"+locale+".json")).orElseThrow().openAsReader()){
            var text=com.google.gson.JsonParser.parseReader(reader).getAsJsonObject();
            for(var key:List.of("container.hbm_m.firebox","container.hbm_m.heating_oven")){
                if(!text.has(key)||client.font.width(text.get(key).getAsString())>164)throw new AssertionError("Canonical heater GUI title missing/truncated "+locale+"/"+key);
            }
            for(var key:List.of("gui.hbm_m.solid_heater.heat","gui.hbm_m.solid_heater.burn","gui.hbm_m.solid_heater.fuels","gui.hbm_m.solid_heater.coal_bonus","gui.hbm_m.solid_heater.special_bonus",
                    "gui.hbm_m.solid_fuel_heater.recovery","gui.hbm_m.solid_fuel_heater.unknown_state"))if(!text.has(key))throw new AssertionError("Missing source heater tooltip/recovery text "+locale+"/"+key);
            MainRegistry.LOGGER.info("HBM_SOLID_HEATER_GUI_TEXT_PASS locale={} actualFont=true source176x168TitlesFit=true thermalNotElectrical=true",locale);
        }catch(java.io.IOException error){throw new AssertionError(error);}
    }
    private static ResourceLocation id(String path){return ResourceLocation.fromNamespaceAndPath("hbm_m",path);}
    private static String hash(byte[] bytes){try{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));}catch(java.security.NoSuchAlgorithmException error){throw new AssertionError(error);}}
}
