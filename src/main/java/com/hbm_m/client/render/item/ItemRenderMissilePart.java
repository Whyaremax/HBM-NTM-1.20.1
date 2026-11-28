//? if forge {
package com.hbm_m.client.render.item;

import com.hbm_m.item.missile.MissilePartItem;
import com.hbm_m.missile.part.MissilePartDefinition;
import com.hbm_m.missile.part.MissilePartRenderCatalog;
import com.hbm_m.client.render.missile.MissileRenderHelper;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** Legacy-inspired 3D inventory/hand renderer for each physical custom-missile component. */
public final class ItemRenderMissilePart extends BlockEntityWithoutLevelRenderer {
    public static final ItemRenderMissilePart INSTANCE = new ItemRenderMissilePart();

    private ItemRenderMissilePart() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack poseStack,
                             MultiBufferSource buffer, int packedLight, int packedOverlay) {
        if (!(stack.getItem() instanceof MissilePartItem partItem)) return;
        MissilePartRenderCatalog.RenderInfo render = MissilePartRenderCatalog.find(partItem.definitionId()).orElse(null);
        if (render == null) return; // Guidance chips retain their ordinary flat item model.

        float visualHeight = render.guiHeight() == 0F ? 4F : render.guiHeight();
        poseStack.pushPose();
        poseStack.translate(0.5F, 0.5F, 0.5F);
        switch (context) {
            case GUI -> {
                Lighting.setupFor3DItems();
                poseStack.mulPose(Axis.ZP.rotationDegrees(135F));
                poseStack.mulPose(Axis.XP.rotationDegrees(35F));
                poseStack.mulPose(Axis.YP.rotationDegrees((System.currentTimeMillis() / 25L) % 360));
                float scale = 0.78F / visualHeight;
                poseStack.scale(scale, scale, scale);
                float yOffset = render.type() == MissilePartDefinition.PartType.WARHEAD ? -render.height() * 0.38F
                        : render.type() == MissilePartDefinition.PartType.FUSELAGE ? -render.height() * 0.5F : -render.height() * 0.35F;
                poseStack.translate(0F, yOffset, 0F);
            }
            case FIRST_PERSON_RIGHT_HAND, FIRST_PERSON_LEFT_HAND -> {
                poseStack.mulPose(Axis.ZP.rotationDegrees(-75F));
                poseStack.scale(0.18F, 0.18F, 0.18F);
                poseStack.translate(0F, -render.height() * 0.5F, 0F);
            }
            case THIRD_PERSON_RIGHT_HAND, THIRD_PERSON_LEFT_HAND, HEAD -> {
                poseStack.mulPose(Axis.ZP.rotationDegrees(-90F));
                poseStack.scale(0.14F, 0.14F, 0.14F);
                poseStack.translate(0F, -render.height() * 0.5F, 0F);
            }
            case GROUND, FIXED -> {
                poseStack.scale(0.18F, 0.18F, 0.18F);
                poseStack.translate(0F, -render.height() * 0.5F, 0F);
            }
            default -> {
            }
        }

        RenderSystem.disableCull();
        MissileRenderHelper.drawBakedQuads(poseStack, buffer, packedLight, stack);
        RenderSystem.enableCull();
        if (context == ItemDisplayContext.GUI) Lighting.setupForFlatItems();
        poseStack.popPose();
    }
}
//?}

