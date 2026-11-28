package com.hbm_m.client.render.implementations;
import com.hbm_m.blockentity.machines.fusion.MachineFusionBreederBlockEntity;
import com.hbm_m.client.model.SteamFacilityBakedModel;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
/** The original Fusion Breeder group, not the unrelated breeding-reactor mesh or unused BreederAlt. */
public final class FusionBreederRenderer implements BlockEntityRenderer<MachineFusionBreederBlockEntity>{
    public static boolean smokeBody;
    public FusionBreederRenderer(BlockEntityRendererProvider.Context context){}
    @Override public void render(MachineFusionBreederBlockEntity be,float partial,PoseStack pose,MultiBufferSource buffers,int light,int overlay){if(!(Minecraft.getInstance().getBlockRenderer().getBlockModel(be.getBlockState()) instanceof SteamFacilityBakedModel model))return;pose.pushPose();pose.translate(.5,0,.5);pose.mulPose(Axis.YP.rotationDegrees(270-be.getBlockState().getValue(HorizontalDirectionalBlock.FACING).toYRot()));FusionAttachmentRenderer.draw(model,"Breeder",pose,buffers,light,overlay);pose.popPose();if(Boolean.getBoolean("hbm_m.clientSmoke"))smokeBody=!model.part("Breeder").isEmpty();}
    @Override public boolean shouldRenderOffScreen(MachineFusionBreederBlockEntity be){return true;}@Override public int getViewDistance(){return 256;}
}
