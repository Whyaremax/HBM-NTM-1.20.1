package com.hbm_m.client.render.implementations;

import com.hbm_m.blockentity.machines.MachineCombinationOvenBlockEntity;
import com.hbm_m.client.ClientRenderHandler;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;

/** The original unrotated body stays baked; only its active flame is emissive. */
public final class CombinationOvenRenderer implements BlockEntityRenderer<MachineCombinationOvenBlockEntity> {
    public static final ResourceLocation FIRE_TEXTURE=ResourceLocation.fromNamespaceAndPath("hbm_m","textures/particle/rbmk_fire.png");
    public static BlockPos lastFlameCore;public static long lastFlameEpoch=Long.MIN_VALUE;
    public CombinationOvenRenderer(BlockEntityRendererProvider.Context context){}
    @Override public void render(MachineCombinationOvenBlockEntity be,float partial,PoseStack pose,MultiBufferSource buffers,int light,int overlay){
        if(!be.isActive()||be.getLevel()==null||!be.isFacilityReady())return;
        var client=Minecraft.getInstance();if(client.player==null||client.player.distanceToSqr(be.getBlockPos().getX()+.5,be.getBlockPos().getY()+2,be.getBlockPos().getZ()+.5)>96*96)return;
        long epoch=be.getLevel().getGameTime();int frame=(int)(epoch/2%14);
        // Source atlas/cadence: fourteen32px columns; original renderer cycles
        // its five flame shapes using the same fourteen-step clock.
        float left=(frame%5)/14F,right=left+1/14F;
        pose.pushPose();pose.translate(.5,1.75,.5);pose.mulPose(Axis.YP.rotationDegrees(-client.gameRenderer.getMainCamera().getYRot()));
        var out=buffers.getBuffer(ClientRenderHandler.CustomRenderTypes.BHOLE_DISC_ADDITIVE.apply(FIRE_TEXTURE));
        for(float[] v:new float[][]{{-1,0,right,1},{-1,3,right,0},{1,3,left,0},{1,0,left,1}})
            out.vertex(pose.last().pose(),v[0],v[1],0).uv(v[2],v[3]).color(1F,1F,1F,1F).endVertex();
        pose.popPose();if(Boolean.getBoolean("hbm_m.clientSmoke")){lastFlameCore=be.getBlockPos().immutable();lastFlameEpoch=epoch;}
    }
    @Override public boolean shouldRenderOffScreen(MachineCombinationOvenBlockEntity be){return true;}
    @Override public int getViewDistance(){return 128;}
}
