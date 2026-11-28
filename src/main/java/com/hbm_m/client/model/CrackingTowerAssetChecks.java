package com.hbm_m.client.model;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.main.MainRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;

/** Tests the actual modern item transform, original catalytic mesh and correct source skin. */
public final class CrackingTowerAssetChecks {
    private CrackingTowerAssetChecks(){}
    public static void verify(Minecraft c){
        var bounds=SteamFacilityModelChecks.verify(c,ModBlocks.CRACKING_TOWER.get(),java.util.Set.of("Cube"));
        var model=(SteamFacilityBakedModel)c.getBlockRenderer().getBlockModel(ModBlocks.CRACKING_TOWER.get().defaultBlockState());
        for(var q:model.part("Cube"))if(!q.getSprite().contents().name().equals(ResourceLocation.fromNamespaceAndPath("hbm_m","block/machine/catalytic_cracker")))throw new AssertionError("Catalytic cracker uses the unrelated old tower skin: "+q.getSprite().contents().name());
        try(var stream=c.getResourceManager().getResource(ResourceLocation.fromNamespaceAndPath("hbm_m","textures/block/machine/catalytic_cracker.png")).orElseThrow().open()){
            var hash=java.util.HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256").digest(stream.readAllBytes()));if(!hash.equals("d5d2db4ce940a364d7cc621c365ca3493bb4410a83191b78a3ab3b27105b2dfe"))throw new AssertionError("Original catalytic cracker skin changed");
        }catch(java.io.IOException|java.security.NoSuchAlgorithmException error){throw new AssertionError(error);}
        try(var reader=c.getResourceManager().getResource(ResourceLocation.fromNamespaceAndPath("hbm_m","models/block/machines/catalytic_cracker.obj")).orElseThrow().openAsReader()){
            String mesh=new java.io.BufferedReader(reader).lines().filter(line->!line.startsWith("mtllib ")).collect(java.util.stream.Collectors.joining("\n","","\n"));
            var hash=java.util.HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256").digest(mesh.getBytes(java.nio.charset.StandardCharsets.UTF_8)));
            if(!hash.equals("7fac5e65d2e4808f8d0ff8fac6a7b21762923ea9ff7b0613106efdabc2923b58"))throw new AssertionError("Original catalytic cracker vertices/UVs changed");
        }catch(java.io.IOException|java.security.NoSuchAlgorithmException error){throw new AssertionError(error);}
        MainRegistry.LOGGER.info("HBM_CRACKER_ASSET_PASS bounds={} originalCatalyticCracker=true sourceSkinHash=true staticNoInventedAudio=true",bounds);
    }
}
