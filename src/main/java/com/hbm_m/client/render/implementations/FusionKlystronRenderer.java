package com.hbm_m.client.render.implementations;
import com.hbm_m.blockentity.machines.fusion.MachineFusionKlystronBlockEntity;
import com.hbm_m.client.model.SteamFacilityBakedModel;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
public final class FusionKlystronRenderer implements BlockEntityRenderer<MachineFusionKlystronBlockEntity>{
    public static boolean smokeBody,smokeRotor,smokeMotion;private static float first=Float.NaN;
    public FusionKlystronRenderer(BlockEntityRendererProvider.Context context){}
    public static void resetSmoke(){smokeBody=smokeRotor=smokeMotion=false;first=Float.NaN;}
    @Override public void render(MachineFusionKlystronBlockEntity be,float partial,PoseStack pose,MultiBufferSource buffers,int light,int overlay){if(!(Minecraft.getInstance().getBlockRenderer().getBlockModel(be.getBlockState()) instanceof SteamFacilityBakedModel model))return;float fan=be.getFan(partial);pose.pushPose();pose.translate(.5,0,.5);pose.mulPose(Axis.YP.rotationDegrees(270-be.getBlockState().getValue(HorizontalDirectionalBlock.FACING).toYRot()));pose.translate(-1,0,0);FusionAttachmentRenderer.draw(model,"Klystron",pose,buffers,light,overlay);pose.pushPose();pose.translate(0,2.5,0);pose.mulPose(Axis.XP.rotationDegrees(fan));pose.translate(0,-2.5,0);FusionAttachmentRenderer.draw(model,"Rotor",pose,buffers,light,overlay);pose.popPose();pose.popPose();if(Boolean.getBoolean("hbm_m.clientSmoke")){smokeBody=!model.part("Klystron").isEmpty();smokeRotor=!model.part("Rotor").isEmpty();if(Float.isNaN(first))first=fan;else smokeMotion|=Math.abs(fan-first)>1;}}
    @Override public boolean shouldRenderOffScreen(MachineFusionKlystronBlockEntity be){return true;}
}
