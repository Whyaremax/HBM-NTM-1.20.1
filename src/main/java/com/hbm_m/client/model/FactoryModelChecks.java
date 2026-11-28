package com.hbm_m.client.model;

import com.hbm_m.block.ModBlocks;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.model.data.ModelData;
import org.joml.Vector4f;

/** Opt-in actual-baked-model assertions for the factory and repaired legacy assets. */
public final class FactoryModelChecks {
    private FactoryModelChecks() {}

    public record Bounds(float minX, float minY, float maxX, float maxY, int vertices) {}

    public static Bounds verifyFactory(Minecraft client) {
        var stack = new ItemStack(ModBlocks.CHEMICAL_FACTORY.get());
        var raw = client.getItemRenderer().getModel(stack, client.level, client.player, 0);
        if (!(raw instanceof MachineChemicalFactoryBakedModel factory))
            throw new AssertionError("Chemical factory item has no animated multipart model: " + raw);
        for (String part : MachineChemicalFactoryBakedModel.PARTS) {
            if (factory.getPartQuads(part).isEmpty()) throw new AssertionError("Missing chemical factory part: " + part);
            for (var quad : factory.getPartQuads(part)) checkTexture(quad);
        }
        if (count(raw, ModBlocks.CHEMICAL_FACTORY.get().defaultBlockState()) != 0)
            throw new AssertionError("Chemical factory also bakes static world quads alongside its BER");
        PoseStack pose = new PoseStack(); pose.translate(8, 8, 0); pose.scale(16, -16, 16);
        raw = raw.applyTransform(ItemDisplayContext.GUI, pose, false); pose.translate(-0.5, -0.5, -0.5);
        float minX = Float.POSITIVE_INFINITY, minY = Float.POSITIVE_INFINITY;
        float maxX = Float.NEGATIVE_INFINITY, maxY = Float.NEGATIVE_INFINITY; int vertices = 0;
        for (var quad : raw.getQuads(null, null, RandomSource.create(42))) {
            int[] packed = quad.getVertices(); int stride = packed.length / 4;
            for (int index = 0; index < 4; index++) {
                int offset = index * stride;
                var point = new Vector4f(Float.intBitsToFloat(packed[offset]), Float.intBitsToFloat(packed[offset + 1]),
                        Float.intBitsToFloat(packed[offset + 2]), 1).mul(pose.last().pose());
                minX = Math.min(minX, point.x()); minY = Math.min(minY, point.y());
                maxX = Math.max(maxX, point.x()); maxY = Math.max(maxY, point.y()); vertices++;
            }
        }
        Bounds bounds = new Bounds(minX, minY, maxX, maxY, vertices);
        if (vertices == 0 || minX < 0 || minY < 0 || maxX > 16 || maxY > 16)
            throw new AssertionError("Chemical factory item escapes its 16px slot: " + bounds);
        return bounds;
    }

    public static Map<String, Integer> verifyRepairedModels(Minecraft client) {
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (Block block : java.util.List.of(ModBlocks.LIQUEFACTOR.get(), ModBlocks.SOLIDIFIER.get(), ModBlocks.RADGEN.get())) {
            String name = BuiltInRegistries.BLOCK.getKey(block).toString();
            var item = new ItemStack(block);
            if (item.isEmpty()) throw new AssertionError("Repaired model has no inventory representation: " + name);
            var itemModel = client.getItemRenderer().getModel(item, client.level, client.player, 0);
            if (itemModel == client.getModelManager().getMissingModel()) throw new AssertionError("Missing repaired item model: " + name);
            var worldModel = client.getBlockRenderer().getBlockModel(block.defaultBlockState());
            if (worldModel == client.getModelManager().getMissingModel()) throw new AssertionError("Missing repaired block model: " + name);
            int itemCount = count(itemModel, null), worldCount = count(worldModel, block.defaultBlockState());
            if(block==ModBlocks.SOLIDIFIER.get()) {
                // A restored BER must own its full source geometry without a
                // duplicate static world mesh. Its empty item shows Main only.
                SteamFacilityModelChecks.verify(client,block,com.hbm_m.client.loader.SolidifierModelLoader.PARTS);
                if(!(itemModel instanceof SteamFacilityBakedModel itemParts)||!(worldModel instanceof SteamFacilityBakedModel worldParts))
                    throw new AssertionError("Solidifier lost its real source multipart models");
                if(worldCount!=0)throw new AssertionError("Solidifier renders duplicate static geometry alongside its BER");
                if(!itemModel.getQuads(null,null,RandomSource.create(42),ModelData.EMPTY,null).equals(itemParts.part("Main"))
                        ||itemCount!=itemParts.part("Main").size())
                    throw new AssertionError("Solidifier empty item is not the exact original Main composite");
                for(String part:com.hbm_m.client.loader.SolidifierModelLoader.PARTS) {
                    for(var model:java.util.List.of(itemParts,worldParts)) {
                        if(model.part(part).isEmpty())throw new AssertionError("Solidifier source part has no real baked quads: "+part);
                        for(var quad:model.part(part)) {
                            checkTexture(quad);
                            if(!quad.getSprite().contents().name().equals(ResourceLocation.fromNamespaceAndPath("hbm_m","block/machine/solidifier")))
                                throw new AssertionError("Solidifier source part has wrong sprite: "+part+"/"+quad.getSprite().contents().name());
                        }
                    }
                    int quads=worldParts.part(part).size();worldCount+=quads;
                    counts.put(name+"/"+part,quads);
                }
            }
            if (itemCount == 0 || worldCount == 0) throw new AssertionError("Repaired model has no real baked quads: " + name);
            counts.put(name + "/item", itemCount); counts.put(name + "/block", worldCount);
        }
        return Map.copyOf(counts);
    }

    private static int count(BakedModel model, BlockState state) {
        int result = 0;
        for (int side = -1; side < 6; side++) {
            for (var quad : model.getQuads(state, side < 0 ? null : Direction.values()[side], RandomSource.create(42), ModelData.EMPTY, null)) {
                checkTexture(quad); result++;
            }
        }
        return result;
    }

    private static void checkTexture(BakedQuad quad) {
        ResourceLocation texture = quad.getSprite().contents().name();
        if (texture.equals(MissingTextureAtlasSprite.getLocation())) throw new AssertionError("Repaired model still uses the missing texture");
    }
}
