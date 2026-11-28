package com.hbm_m.client.render.implementations;

import com.hbm_m.block.machines.MachineCompressorBlock;
import com.hbm_m.blockentity.machines.MachineCompressorBlockEntity;
import com.hbm_m.client.model.SteamFacilityBakedModel;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;

/** Original nine-block tower, translating piston and X-axis fan. No invented continuous loop. */
public final class MachineCompressorRenderer implements BlockEntityRenderer<MachineCompressorBlockEntity>{
    public static final java.util.Set<String> smokeParts=new java.util.HashSet<>();
    public static boolean smokePiston,smokeFan;
    private static float firstPiston=Float.NaN,firstFan=Float.NaN;
    public MachineCompressorRenderer(BlockEntityRendererProvider.Context context){}
    public static void resetSmoke(){smokeParts.clear();smokePiston=smokeFan=false;firstPiston=firstFan=Float.NaN;}
    @Override public void render(MachineCompressorBlockEntity be,float partial,PoseStack pose,MultiBufferSource buffers,int light,int overlay){
        if(!(Minecraft.getInstance().getBlockRenderer().getBlockModel(be.getBlockState()) instanceof SteamFacilityBakedModel model))return;
        float piston=be.getPiston(partial),fan=be.getFan(partial);
        if(Boolean.getBoolean("hbm_m.clientSmoke")){if(Float.isNaN(firstPiston)){firstPiston=piston;firstFan=fan;}else{smokePiston|=Math.abs(firstPiston-piston)>.1;smokeFan|=Math.abs(firstFan-fan)>1;}}
        pose.pushPose();pose.translate(.5,0,.5);pose.mulPose(Axis.YP.rotationDegrees(270-be.getBlockState().getValue(MachineCompressorBlock.FACING).toYRot()));draw(model,"Compressor",pose,buffers,light,overlay);
        pose.pushPose();pose.translate(0,piston*3-3,0);draw(model,"Pump",pose,buffers,light,overlay);pose.popPose();
        pose.pushPose();pose.translate(0,1.5,0);pose.mulPose(Axis.XP.rotationDegrees(fan));pose.translate(0,-1.5,0);draw(model,"Fan",pose,buffers,light,overlay);pose.popPose();pose.popPose();
    }
    private static void draw(SteamFacilityBakedModel model,String part,PoseStack pose,MultiBufferSource buffers,int light,int overlay){var quads=model.part(part);var out=buffers.getBuffer(RenderType.entityCutoutNoCull(net.minecraft.world.inventory.InventoryMenu.BLOCK_ATLAS));for(var quad:quads)out.putBulkData(pose.last(),quad,1,1,1,1,light,overlay,true);if(!quads.isEmpty()&&Boolean.getBoolean("hbm_m.clientSmoke"))smokeParts.add(part);}
    @Override public boolean shouldRenderOffScreen(MachineCompressorBlockEntity be){return true;}
}
