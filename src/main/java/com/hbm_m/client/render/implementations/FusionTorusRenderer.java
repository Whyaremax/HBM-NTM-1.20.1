package com.hbm_m.client.render.implementations;
import com.hbm_m.blockentity.machines.fusion.MachineFusionTorusBlockEntity;
import com.hbm_m.client.ClientRenderHandler;
import com.hbm_m.client.model.SteamFacilityBakedModel;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
/** Original dynamic torus: independent magnet, live flange mask and three recipe-colored additive plasma layers. */
public final class FusionTorusRenderer implements BlockEntityRenderer<MachineFusionTorusBlockEntity>{
    private static final ResourceLocation[] PLASMA={texture("plasma"),texture("plasma_glow"),texture("plasma_sparkle")};
    private static final String[] BOLTS={"Bolts2","Bolts4","Bolts3","Bolts1"};
    private record Vertex(float x,float y,float z,float u,float v){}
    private static final java.util.Map<SteamFacilityBakedModel,List<Vertex>> plasmaGeometry=new java.util.WeakHashMap<>();
    public static boolean smokeBody,smokeMagnet,smokePlasma,smokeUvMotion;public static int smokeBoltMask,smokeLayers;private static float firstMagnet=Float.NaN;private static double firstUv=Double.NaN;
    public FusionTorusRenderer(BlockEntityRendererProvider.Context context){}
    private static ResourceLocation texture(String name){return ResourceLocation.fromNamespaceAndPath("hbm_m","textures/block/machine/"+name+".png");}
    public static void resetSmoke(){smokeBody=smokeMagnet=smokePlasma=smokeUvMotion=false;smokeBoltMask=smokeLayers=0;firstMagnet=Float.NaN;firstUv=Double.NaN;}
    @Override public void render(MachineFusionTorusBlockEntity be,float partial,PoseStack pose,MultiBufferSource buffers,int light,int overlay){
        var client=Minecraft.getInstance();if(!(client.getBlockRenderer().getBlockModel(be.getBlockState()) instanceof SteamFacilityBakedModel model))return;pose.pushPose();pose.translate(.5,0,.5);if(be.isTilted()){pose.translate(0,-1,0);pose.mulPose(Axis.ZP.rotationDegrees(10));pose.mulPose(Axis.YP.rotationDegrees(5));}FusionAttachmentRenderer.draw(model,"Torus",pose,buffers,light,overlay);float magnet=be.getMagnet(partial);pose.pushPose();pose.mulPose(Axis.YP.rotationDegrees(magnet));FusionAttachmentRenderer.draw(model,"Magnet",pose,buffers,light,overlay);pose.popPose();int mask=be.getConnectionMask()&15;for(int bit=0;bit<4;bit++)if((mask&(1<<bit))!=0)FusionAttachmentRenderer.draw(model,BOLTS[bit],pose,buffers,light,overlay);
        var recipe=be.getCurrentRecipe();int layers=0;double time=(be.getLevel().getGameTime()+partial)*50D+(be.getBlockPos().hashCode()&32767);double main=Math.sin(Math.PI/2D*Math.cos(time/1000D))%1D;
        if(be.getPlasmaEnergy()>0&&recipe!=null){float alpha=.35F+(float)Math.sin(time/1000D)*.25F;var vertices=plasmaGeometry.computeIfAbsent(model,FusionTorusRenderer::vertices);layer(vertices,pose,buffers,PLASMA[0],recipe.red(),recipe.green(),recipe.blue(),alpha,0,main);layers=1;if(client.player!=null&&client.player.distanceToSqr(be.getBlockPos().getX()+.5,be.getBlockPos().getY()+2.5,be.getBlockPos().getZ()+.5)<10000){layer(vertices,pose,buffers,PLASMA[1],recipe.red()*2,recipe.green()*2,recipe.blue()*2,alpha*2,0,Math.sin(time/2000D)+time/10000D);layer(vertices,pose,buffers,PLASMA[2],recipe.red()*2,recipe.green()*2,recipe.blue()*2,.75F,-time/500D,Math.sin(time/1000D)*.5);layers=3;}}
        pose.popPose();if(Boolean.getBoolean("hbm_m.clientSmoke")){smokeBody=!model.part("Torus").isEmpty();if(Float.isNaN(firstMagnet))firstMagnet=magnet;else smokeMagnet|=Math.abs(magnet-firstMagnet)>1;smokeBoltMask=mask;smokeLayers=layers;smokePlasma|=layers>0;if(layers>0){if(Double.isNaN(firstUv))firstUv=main;else smokeUvMotion|=Math.abs(main-firstUv)>.01;}}
    }
    private static List<Vertex> vertices(SteamFacilityBakedModel model){var result=new java.util.ArrayList<Vertex>();for(var quad:model.part("Plasma")){var sprite=quad.getSprite();var data=quad.getVertices();int stride=data.length/4;for(int i=0;i<4;i++){int off=i*stride;float u=(Float.intBitsToFloat(data[off+4])-sprite.getU0())/(sprite.getU1()-sprite.getU0()),v=(Float.intBitsToFloat(data[off+5])-sprite.getV0())/(sprite.getV1()-sprite.getV0());result.add(new Vertex(Float.intBitsToFloat(data[off]),Float.intBitsToFloat(data[off+1]),Float.intBitsToFloat(data[off+2]),u,v));}}return List.copyOf(result);}
    private static void layer(List<Vertex> geometry,PoseStack pose,MultiBufferSource buffers,ResourceLocation texture,float r,float g,float b,float alpha,double u,double v){var out=buffers.getBuffer(ClientRenderHandler.CustomRenderTypes.BHOLE_DISC_ADDITIVE.apply(texture));float du=(float)(u%1),dv=(float)(v%1);for(var point:geometry)out.vertex(pose.last().pose(),point.x,point.y,point.z).uv(point.u+du,point.v+dv).color(Mth.clamp(r,0,1),Mth.clamp(g,0,1),Mth.clamp(b,0,1),Mth.clamp(alpha,0,1)).endVertex();}
    @Override public boolean shouldRenderOffScreen(MachineFusionTorusBlockEntity be){return true;}@Override public int getViewDistance(){return 256;}
}
