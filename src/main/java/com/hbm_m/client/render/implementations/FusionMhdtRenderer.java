package com.hbm_m.client.render.implementations;
import com.hbm_m.blockentity.machines.fusion.MachineFusionMhdtBlockEntity;
import com.hbm_m.client.model.SteamFacilityBakedModel;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
/** Original MHD turbine mesh and coils, with their source15-degree rotational period. */
public final class FusionMhdtRenderer implements BlockEntityRenderer<MachineFusionMhdtBlockEntity>{
    public static boolean smokeBody,smokeCoils,smokeMotion;private static float first=Float.NaN;
    public FusionMhdtRenderer(BlockEntityRendererProvider.Context context){}
    public static void resetSmoke(){smokeBody=smokeCoils=smokeMotion=false;first=Float.NaN;}
    @Override public void render(MachineFusionMhdtBlockEntity be,float partial,PoseStack pose,MultiBufferSource buffers,int light,int overlay){if(!(Minecraft.getInstance().getBlockRenderer().getBlockModel(be.getBlockState()) instanceof SteamFacilityBakedModel model))return;float rotor=be.getRotor(partial);pose.pushPose();pose.translate(.5,0,.5);pose.mulPose(Axis.YP.rotationDegrees(270-be.getBlockState().getValue(HorizontalDirectionalBlock.FACING).toYRot()));FusionAttachmentRenderer.draw(model,"Turbine",pose,buffers,light,overlay);pose.pushPose();pose.translate(0,1.5,0);pose.mulPose(Axis.XP.rotationDegrees(rotor%15));pose.translate(0,-1.5,0);FusionAttachmentRenderer.draw(model,"Coils",pose,buffers,light,overlay);pose.popPose();pose.popPose();if(Boolean.getBoolean("hbm_m.clientSmoke")){smokeBody=!model.part("Turbine").isEmpty();smokeCoils=!model.part("Coils").isEmpty();if(Float.isNaN(first))first=rotor;else smokeMotion|=Math.abs(rotor-first)>1;}}
    @Override public boolean shouldRenderOffScreen(MachineFusionMhdtBlockEntity be){return true;}@Override public int getViewDistance(){return 256;}
}
