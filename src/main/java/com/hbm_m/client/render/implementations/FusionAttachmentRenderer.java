package com.hbm_m.client.render.implementations;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.client.model.SteamFacilityBakedModel;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
/** The Collector, Boiler and Coupler are original static attachments, not generic one-block substitutes. */
public final class FusionAttachmentRenderer<T extends BlockEntity> implements BlockEntityRenderer<T>{
    public static final java.util.Set<String> smokeParts=new java.util.HashSet<>();
    public FusionAttachmentRenderer(BlockEntityRendererProvider.Context context){}
    @Override public void render(T be,float partial,PoseStack pose,MultiBufferSource buffers,int light,int overlay){if(!(Minecraft.getInstance().getBlockRenderer().getBlockModel(be.getBlockState()) instanceof SteamFacilityBakedModel model))return;pose.pushPose();pose.translate(.5,0,.5);float angle=270-be.getBlockState().getValue(HorizontalDirectionalBlock.FACING).toYRot();if(be.getBlockState().is(ModBlocks.COUPLER.get()))angle+=90;pose.mulPose(Axis.YP.rotationDegrees(angle));for(var part:model.partNames()){draw(model,part,pose,buffers,light,overlay);if(Boolean.getBoolean("hbm_m.clientSmoke"))smokeParts.add(part);}pose.popPose();}
    public static void draw(SteamFacilityBakedModel model,String part,PoseStack pose,MultiBufferSource buffers,int light,int overlay){var out=buffers.getBuffer(RenderType.cutout());for(var quad:model.part(part))out.putBulkData(pose.last(),quad,1,1,1,1,light,overlay,true);}
    @Override public boolean shouldRenderOffScreen(T be){return true;}
}
