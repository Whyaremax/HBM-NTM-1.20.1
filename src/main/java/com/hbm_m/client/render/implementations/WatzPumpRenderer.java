package com.hbm_m.client.render.implementations;
import com.hbm_m.blockentity.machines.watz.WatzPumpBlockEntity;
import com.hbm_m.client.model.SteamFacilityBakedModel;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
public final class WatzPumpRenderer implements BlockEntityRenderer<WatzPumpBlockEntity> {
    public static boolean smokeRendered;
    public WatzPumpRenderer(BlockEntityRendererProvider.Context context){}
    @Override public void render(WatzPumpBlockEntity be,float partial,PoseStack pose,MultiBufferSource buffers,int light,int overlay){
        if(!(Minecraft.getInstance().getBlockRenderer().getBlockModel(be.getBlockState()) instanceof SteamFacilityBakedModel model))return;
        pose.pushPose();pose.translate(.5,0,.5);var quads=model.part("Plane");var out=buffers.getBuffer(RenderType.cutout());
        for(var quad:quads)out.putBulkData(pose.last(),quad,1,1,1,1,light,overlay,true);if(!quads.isEmpty()&&Boolean.getBoolean("hbm_m.clientSmoke"))smokeRendered=true;pose.popPose();
    }
    @Override public boolean shouldRenderOffScreen(WatzPumpBlockEntity be){return true;}
}
