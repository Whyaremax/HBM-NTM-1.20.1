package com.hbm_m.client.render.implementations;
import com.hbm_m.block.machines.MachineRotaryFurnaceBlock;
import com.hbm_m.blockentity.machines.MachineRotaryFurnaceBlockEntity;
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
/** Original Furnace and vertically reciprocating Piston; original mesh/pivots are unchanged. */
public final class RotaryFurnaceRenderer implements BlockEntityRenderer<MachineRotaryFurnaceBlockEntity>{
    public static final Set<String> smokeParts=new HashSet<>();public static boolean smokeMoved;private static double first=Double.NaN;
    public RotaryFurnaceRenderer(BlockEntityRendererProvider.Context context){}
    public static void resetSmoke(){smokeParts.clear();smokeMoved=false;first=Double.NaN;}
    @Override public void render(MachineRotaryFurnaceBlockEntity be,float partial,PoseStack pose,MultiBufferSource buffers,int light,int overlay){
        if(!(Minecraft.getInstance().getBlockRenderer().getBlockModel(be.getBlockState()) instanceof SteamFacilityBakedModel model))return;
        double y=Math.sin(Math.PI*.5*Math.cos(be.getAnim(partial)*.75*.125))*.5-.5;
        if(Boolean.getBoolean("hbm_m.clientSmoke")){if(Double.isNaN(first))first=y;else smokeMoved|=Math.abs(y-first)>.01;}
        pose.pushPose();pose.translate(.5,0,.5);pose.mulPose(Axis.YP.rotationDegrees(270-be.getBlockState().getValue(MachineRotaryFurnaceBlock.FACING).toYRot()));draw(model,"Furnace",pose,buffers,light,overlay);pose.translate(0,y,0);draw(model,"Piston",pose,buffers,light,overlay);pose.popPose();
    }
    private static void draw(SteamFacilityBakedModel model,String part,PoseStack pose,MultiBufferSource buffers,int light,int overlay){var quads=model.part(part);var consumer=buffers.getBuffer(RenderType.cutout());for(var quad:quads)consumer.putBulkData(pose.last(),quad,1,1,1,1,light,overlay,true);if(!quads.isEmpty()&&Boolean.getBoolean("hbm_m.clientSmoke"))smokeParts.add(part);}
    @Override public boolean shouldRenderOffScreen(MachineRotaryFurnaceBlockEntity be){return true;}
}
