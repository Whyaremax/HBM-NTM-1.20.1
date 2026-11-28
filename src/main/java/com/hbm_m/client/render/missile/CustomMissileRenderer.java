//? if forge {
package com.hbm_m.client.render.missile;

import com.hbm_m.missile.CustomMissileData;
import com.hbm_m.missile.part.MissilePartRenderCatalog;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

/** Draws a custom missile from its four physical, registry-stable component IDs. */
public final class CustomMissileRenderer {
    private static final AtomicLong SUCCESSFUL_ITEM_RENDERS = new AtomicLong();
    private static final AtomicLong SUCCESSFUL_WORLD_RENDERS = new AtomicLong();

    private CustomMissileRenderer() {
    }

    public static boolean renderItem(ItemStack stack, ItemDisplayContext context, PoseStack poseStack,
                                     MultiBufferSource buffer, int packedLight) {
        Optional<CustomMissileData> data = CustomMissileData.fromStack(stack);
        if (data.isEmpty() || !hasAllModels(data.get())) return false;
        float height = totalHeight(data.get());

        poseStack.pushPose();
        poseStack.translate(0.5F, 0.5F, 0.5F);
        switch (context) {
            case GUI -> {
                Lighting.setupFor3DItems();
                poseStack.mulPose(Axis.ZP.rotationDegrees(135F));
                poseStack.mulPose(Axis.XP.rotationDegrees(35F));
                poseStack.mulPose(Axis.YP.rotationDegrees((System.currentTimeMillis() / 25L) % 360));
                float scale = 0.82F / Math.max(4F, height);
                poseStack.scale(scale, scale, scale);
                poseStack.translate(0F, -height * 0.5F, 0F);
            }
            case FIRST_PERSON_RIGHT_HAND -> {
                poseStack.translate(0.35F, -0.15F, 0.15F);
                poseStack.mulPose(Axis.ZP.rotationDegrees(-65F));
                float scale = 0.75F / Math.max(4F, height);
                poseStack.scale(scale, scale, scale);
                poseStack.translate(0F, -height * 0.45F, 0F);
            }
            case FIRST_PERSON_LEFT_HAND -> {
                poseStack.translate(-0.35F, -0.15F, 0.15F);
                poseStack.mulPose(Axis.ZP.rotationDegrees(65F));
                float scale = 0.75F / Math.max(4F, height);
                poseStack.scale(scale, scale, scale);
                poseStack.translate(0F, -height * 0.45F, 0F);
            }
            case THIRD_PERSON_RIGHT_HAND, THIRD_PERSON_LEFT_HAND, HEAD -> {
                poseStack.mulPose(Axis.ZP.rotationDegrees(-90F));
                float scale = 0.7F / Math.max(4F, height);
                poseStack.scale(scale, scale, scale);
                poseStack.translate(0F, -height * 0.5F, 0F);
            }
            case GROUND -> {
                float scale = 0.65F / Math.max(4F, height);
                poseStack.scale(scale, scale, scale);
                poseStack.translate(0F, -height * 0.5F, 0F);
            }
            case FIXED -> {
                float scale = 0.9F / Math.max(4F, height);
                poseStack.scale(scale, scale, scale);
                poseStack.translate(0F, -height * 0.5F, 0F);
            }
            default -> {
            }
        }

        RenderSystem.disableCull();
        renderMultipart(data.get(), poseStack, buffer, packedLight);
        RenderSystem.enableCull();
        if (context == ItemDisplayContext.GUI) Lighting.setupForFlatItems();
        poseStack.popPose();
        SUCCESSFUL_ITEM_RENDERS.incrementAndGet();
        return true;
    }

    /** World/pad/entity form. Legacy OBJ units intentionally remain world units. */
    public static boolean renderWorld(ItemStack stack, PoseStack poseStack, MultiBufferSource buffer,
                                      int packedLight) {
        Optional<CustomMissileData> data = CustomMissileData.fromStack(stack);
        return data.isPresent() && renderWorld(data.get(), poseStack, buffer, packedLight);
    }

    public static boolean renderWorld(CustomMissileData data, PoseStack poseStack, MultiBufferSource buffer,
                                      int packedLight) {
        if (!hasAllModels(data)) return false;
        poseStack.pushPose();
        RenderSystem.disableCull();
        renderMultipart(data, poseStack, buffer, packedLight);
        RenderSystem.enableCull();
        poseStack.popPose();
        SUCCESSFUL_WORLD_RENDERS.incrementAndGet();
        return true;
    }

    /** Monotonic diagnostics used by the opt-in real-client verification harness. */
    public static long successfulItemRenderCount() {
        return SUCCESSFUL_ITEM_RENDERS.get();
    }

    /** Includes launch-pad, entity, and chunk-independent track renders. */
    public static long successfulWorldRenderCount() {
        return SUCCESSFUL_WORLD_RENDERS.get();
    }

    public static float totalHeight(CustomMissileData data) {
        return height(data.thruster()) + height(data.fuselage()) + height(data.warhead());
    }

    private static void renderMultipart(CustomMissileData data, PoseStack poseStack,
                                        MultiBufferSource buffer, int packedLight) {
        renderPart(data.thruster(), poseStack, buffer, packedLight);
        poseStack.translate(0F, height(data.thruster()), 0F);

        if (data.fins() != null) renderPart(data.fins(), poseStack, buffer, packedLight);
        renderPart(data.fuselage(), poseStack, buffer, packedLight);
        poseStack.translate(0F, height(data.fuselage()), 0F);

        renderPart(data.warhead(), poseStack, buffer, packedLight);
    }

    private static void renderPart(ResourceLocation id, PoseStack poseStack,
                                   MultiBufferSource buffer, int packedLight) {
        Item item = BuiltInRegistries.ITEM.get(id);
        if (item == null) return;
        MissileRenderHelper.drawBakedQuads(poseStack, buffer, packedLight, new ItemStack(item));
    }

    private static float height(ResourceLocation id) {
        return MissilePartRenderCatalog.find(id).map(MissilePartRenderCatalog.RenderInfo::height).orElse(0F);
    }

    private static boolean hasAllModels(CustomMissileData data) {
        return MissilePartRenderCatalog.find(data.thruster()).isPresent()
                && MissilePartRenderCatalog.find(data.fuselage()).isPresent()
                && MissilePartRenderCatalog.find(data.warhead()).isPresent()
                && (data.fins() == null || MissilePartRenderCatalog.find(data.fins()).isPresent());
    }
}
//?}
