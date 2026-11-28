package com.hbm_m.client.render.implementations;

import com.hbm_m.block.machines.SolidFuelHeaterBlock;
import com.hbm_m.blockentity.machines.SolidFuelHeaterBlockEntity;
import com.hbm_m.client.model.HeatingOvenBakedModel;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.blockentity.*;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.core.*;

/** Original body orientation, firebox hinge, oven slide and mutually exclusive emissive inner geometry. */
public class SolidFuelHeaterRenderer<T extends SolidFuelHeaterBlockEntity> implements BlockEntityRenderer<T> {
    public record Frame(int frames,float door,boolean on,boolean recovery,List<String> parts,long epoch){}
    public static final Map<BlockPos,Frame> SMOKE=new HashMap<>();
    public SolidFuelHeaterRenderer(BlockEntityRendererProvider.Context context){}
    @Override public void render(T be,float partial,PoseStack pose,MultiBufferSource buffers,int light,int overlay){
        if(!(Minecraft.getInstance().getBlockRenderer().getBlockModel(be.getBlockState()) instanceof HeatingOvenBakedModel model))return;
        boolean recovery=be.isLegacyRecoveryMode()||!be.isProcessingStateValid();
        float door=recovery?0:be.getInterpolatedDoorAngle(partial);
        pose.pushPose();pose.translate(.5,0,.5);pose.mulPose(Axis.YP.rotationDegrees(270-be.getBlockState().getValue(SolidFuelHeaterBlock.FACING).toYRot()));
        if(recovery){pose.translate(0,.25,0);pose.scale(.2F,.2F,.2F);pose.translate(-.09375,0,0);}
        draw(model,"Main",pose,buffers.getBuffer(RenderType.cutout()),light,overlay);
        pose.pushPose();
        if(be.isHeatingOven())pose.translate(0,0,door*.75D/135D);
        else{pose.translate(1.375,0,.375);pose.mulPose(Axis.YP.rotationDegrees(-door));pose.translate(-1.375,0,-.375);}
        draw(model,"Door",pose,buffers.getBuffer(RenderType.cutout()),light,overlay);pose.popPose();
        boolean on=!recovery&&be.isOn();
        String inner=on?"InnerBurning":model.emptyPartName();
        draw(model,inner,pose,buffers.getBuffer(on?RenderType.entityCutoutNoCull(TextureAtlas.LOCATION_BLOCKS):RenderType.cutout()),on?LightTexture.FULL_BRIGHT:light,overlay);
        pose.popPose();
        if(recovery)LevelRenderer.renderLineBox(pose,buffers.getBuffer(RenderType.lines()),.01,.01,.01,.99,.99,.99,1,.65F,.1F,1);
        if(Boolean.getBoolean("hbm_m.clientSmoke")){var old=SMOKE.get(be.getBlockPos());SMOKE.put(be.getBlockPos().immutable(),new Frame(old==null?1:old.frames()+1,door,on,recovery,List.of("Main","Door",inner),be.getLevel()==null?-1:be.getLevel().getGameTime()));}
    }
    private static void draw(HeatingOvenBakedModel model,String part,PoseStack pose,com.mojang.blaze3d.vertex.VertexConsumer out,int light,int overlay){for(var quad:model.geometry(part))out.putBulkData(pose.last(),quad,1,1,1,1,light,overlay,true);}
    @Override public boolean shouldRenderOffScreen(T be){return true;}
    @Override public int getViewDistance(){return 256;}
}
