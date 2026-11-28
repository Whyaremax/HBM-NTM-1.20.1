package com.hbm_m.client.render.implementations;
import com.hbm_m.blockentity.machines.icf.MachineIcfControllerBlockEntity;
import com.hbm_m.client.ClientRenderHandler;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
/** Source BeamPronter(SPIRAL,SOLID,size0,layers10,thickness.125); only actual paid server beam length is drawn. */
public final class IcfLaserRenderer implements BlockEntityRenderer<MachineIcfControllerBlockEntity>{
    public static boolean smokeBeam;public static int smokeLength;public static long smokePower;
    public IcfLaserRenderer(BlockEntityRendererProvider.Context context){}
    @Override public void render(MachineIcfControllerBlockEntity be,float partial,PoseStack pose,MultiBufferSource buffers,int light,int overlay){if(be.getLaserLength()<=0||be.getBeamPower()<=0)return;pose.pushPose();pose.translate(.5,.5,.5);drawBeam(buffers.getBuffer(ClientRenderHandler.CustomRenderTypes.BHOLE_JETS),pose,be.getFacing(),be.getLaserLength());pose.popPose();if(Boolean.getBoolean("hbm_m.clientSmoke")){smokeBeam=true;smokeLength=be.getLaserLength();smokePower=be.getBeamPower();}}
    private static void drawBeam(VertexConsumer out,PoseStack pose,net.minecraft.core.Direction facing,int length){var along=facing.getNormal();var right=facing.getClockWise().getNormal();for(int layer=1;layer<=10;layer++){float radius=.125F*layer/10,inter=(layer-1)/9F,r=(32+(16-32)*inter)/255F,g=32*(1-inter)/255F,b=g;float[][] square={{radius,radius},{radius,-radius},{-radius,-radius},{-radius,radius}};for(int face=0;face<4;face++){var a=square[face];var c=square[(face+1)%4];float[][] vertices={{right.getX()*a[0],a[1],right.getZ()*a[0]},{right.getX()*c[0],c[1],right.getZ()*c[0]},{along.getX()*length+right.getX()*c[0],c[1],along.getZ()*length+right.getZ()*c[0]},{along.getX()*length+right.getX()*a[0],a[1],along.getZ()*length+right.getZ()*a[0]}};for(int index:new int[]{0,1,2,0,2,3}){var point=vertices[index];out.vertex(pose.last().pose(),point[0],point[1],point[2]).color(r,g,b,1).endVertex();}}}}
    public static void verifyVertexFormat(){var builder=new com.mojang.blaze3d.vertex.BufferBuilder(16384);builder.begin(com.mojang.blaze3d.vertex.VertexFormat.Mode.TRIANGLES,ClientRenderHandler.CustomRenderTypes.BHOLE_JETS.format());drawBeam(builder,new PoseStack(),net.minecraft.core.Direction.NORTH,12);var rendered=builder.end();try{if(rendered.drawState().vertexCount()!=240)throw new AssertionError("ICF source beam must have10shells×4faces×6vertices");}finally{rendered.release();}}
    @Override public boolean shouldRenderOffScreen(MachineIcfControllerBlockEntity be){return true;}@Override public int getViewDistance(){return 256;}
}
