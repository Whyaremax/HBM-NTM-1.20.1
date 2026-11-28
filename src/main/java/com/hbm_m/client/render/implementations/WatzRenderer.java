package com.hbm_m.client.render.implementations;
import com.hbm_m.blockentity.machines.MachineWatzPowerplantBlockEntity;
import com.hbm_m.client.model.SteamFacilityBakedModel;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
/** Original complete rounded reactor shell; no invented operating audio or rotation. */
public final class WatzRenderer implements BlockEntityRenderer<MachineWatzPowerplantBlockEntity> {
    public static boolean smokeRendered;
    public static final java.util.Map<net.minecraft.core.BlockPos,Integer> smokeLights=new java.util.HashMap<>();
    public WatzRenderer(BlockEntityRendererProvider.Context context){}
    @Override public void render(MachineWatzPowerplantBlockEntity be,float partial,PoseStack pose,MultiBufferSource buffers,int light,int overlay){
        if(!(Minecraft.getInstance().getBlockRenderer().getBlockModel(be.getBlockState()) instanceof SteamFacilityBakedModel model))return;
        pose.pushPose();pose.translate(.5,0,.5);var quads=model.part("Circle");var out=buffers.getBuffer(RenderType.cutout());
        for(var quad:quads)out.putBulkData(pose.last(),quad,1,1,1,1,light,overlay,true);if(!quads.isEmpty()&&Boolean.getBoolean("hbm_m.clientSmoke")){smokeRendered=true;smokeLights.put(be.getBlockPos(),light);}pose.popPose();
    }
    @Override public boolean shouldRenderOffScreen(MachineWatzPowerplantBlockEntity be){return true;}
}
