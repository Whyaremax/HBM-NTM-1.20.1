package com.hbm_m.client.render.implementations;

import com.hbm_m.block.machines.MachineOreSlopperBlock;
import com.hbm_m.blockentity.machines.MachineOreSlopperBlockEntity;
import com.hbm_m.client.model.SteamFacilityBakedModel;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;

/** Full source seven-part machine: translated carriage, two-stage hydraulics, bucket, cutters and fan. */
public final class MachineOreSlopperRenderer implements BlockEntityRenderer<MachineOreSlopperBlockEntity>{
    public static final Set<String> smokeParts=new HashSet<>();
    public static boolean smokeSlider,smokeBucket,smokeBlades,smokeFan,smokeOre,smokeDust;
    private static final java.util.Map<MachineOreSlopperBlockEntity,Long> dustTicks=new java.util.WeakHashMap<>();
    private static double firstSlider=Double.NaN,firstBucket=Double.NaN,firstBlades=Double.NaN,firstFan=Double.NaN;
    public MachineOreSlopperRenderer(BlockEntityRendererProvider.Context context){}
    public static void resetSmoke(){smokeParts.clear();smokeSlider=smokeBucket=smokeBlades=smokeFan=smokeOre=smokeDust=false;firstSlider=firstBucket=firstBlades=firstFan=Double.NaN;dustTicks.clear();}
    @Override public void render(MachineOreSlopperBlockEntity be,float partial,PoseStack pose,MultiBufferSource buffers,int light,int overlay){
        var client=Minecraft.getInstance();if(!(client.getBlockRenderer().getBlockModel(be.getBlockState()) instanceof SteamFacilityBakedModel model))return;
        double slide=be.getSlider(partial),bucket=be.getBucket(partial),blades=be.getBlades(partial),fan=be.getFan(partial);
        if(be.isActive()&&be.getAnimation()==MachineOreSlopperBlockEntity.SlopperAnimation.DUMPING&&client.player!=null&&client.player.distanceToSqr(be.getBlockPos().getX()+.5,be.getBlockPos().getY()+4,be.getBlockPos().getZ()+.5)<=2500){
            long tick=be.getLevel().getGameTime();if(!java.util.Objects.equals(dustTicks.put(be,tick),tick)){
                var facing=be.getBlockState().getValue(MachineOreSlopperBlock.FACING);var random=be.getLevel().random;
                be.getLevel().addParticle(new net.minecraft.core.particles.BlockParticleOption(net.minecraft.core.particles.ParticleTypes.BLOCK,net.minecraft.world.level.block.Blocks.IRON_BLOCK.defaultBlockState()),be.getBlockPos().getX()+.5+facing.getStepX()+random.nextGaussian()*.25,be.getBlockPos().getY()+4.25,be.getBlockPos().getZ()+.5+facing.getStepZ()+random.nextGaussian()*.25,0,-.2,0);
                if(Boolean.getBoolean("hbm_m.clientSmoke"))smokeDust=true;
            }
        }
        if(Boolean.getBoolean("hbm_m.clientSmoke")){
            if(Double.isNaN(firstSlider)){firstSlider=slide;firstBucket=bucket;firstBlades=blades;firstFan=fan;}
            else{smokeSlider|=Math.abs(slide-firstSlider)>.1;smokeBucket|=Math.abs(bucket-firstBucket)>.1;smokeBlades|=Math.abs(blades-firstBlades)>1;smokeFan|=Math.abs(fan-firstFan)>1;}
        }
        pose.pushPose();pose.translate(.5,0,.5);pose.mulPose(Axis.YP.rotationDegrees(180-be.getBlockState().getValue(MachineOreSlopperBlock.FACING).toYRot()));
        draw(model,"Base",pose,buffers,light,overlay);
        pose.pushPose();pose.translate(0,0,-3*slide);draw(model,"Slider",pose,buffers,light,overlay);
        pose.pushPose();double extension=bucket*1.5;pose.translate(0,-Mth.clamp(extension-.25,0,1.25),0);draw(model,"Hydraulics",pose,buffers,light,overlay);pose.translate(0,-Mth.clamp(extension,0,1.25),0);draw(model,"Bucket",pose,buffers,light,overlay);
        var carried=be.getInventory().getStackInSlot(2);
        if(be.isLifting()&&!carried.isEmpty()){
            pose.pushPose();pose.translate(.0625,4.3125,2);pose.mulPose(Axis.YP.rotationDegrees(90));pose.mulPose(Axis.XP.rotationDegrees(-90));pose.scale(1.75F,1.75F,1.75F);
            client.getItemRenderer().renderStatic(carried,ItemDisplayContext.FIXED,light,overlay,pose,buffers,be.getLevel(),0);pose.popPose();if(Boolean.getBoolean("hbm_m.clientSmoke"))smokeOre=true;
        }
        pose.popPose();pose.popPose();
        pose.pushPose();pose.translate(.375,2.75,0);pose.mulPose(Axis.ZP.rotationDegrees((float)blades));pose.translate(-.375,-2.75,0);draw(model,"BladesLeft",pose,buffers,light,overlay);pose.popPose();
        pose.pushPose();pose.translate(-.375,2.75,0);pose.mulPose(Axis.ZP.rotationDegrees((float)-blades));pose.translate(.375,-2.75,0);draw(model,"BladesRight",pose,buffers,light,overlay);pose.popPose();
        pose.pushPose();pose.translate(0,1.875,-1);pose.mulPose(Axis.XP.rotationDegrees((float)-fan));pose.translate(0,-1.875,1);draw(model,"Fan",pose,buffers,light,overlay);pose.popPose();pose.popPose();
    }
    private static void draw(SteamFacilityBakedModel model,String part,PoseStack pose,MultiBufferSource buffers,int light,int overlay){var quads=model.part(part);var out=buffers.getBuffer(RenderType.cutout());for(var quad:quads)out.putBulkData(pose.last(),quad,1,1,1,1,light,overlay,true);if(!quads.isEmpty()&&Boolean.getBoolean("hbm_m.clientSmoke"))smokeParts.add(part);}
    @Override public boolean shouldRenderOffScreen(MachineOreSlopperBlockEntity be){return true;}
}
