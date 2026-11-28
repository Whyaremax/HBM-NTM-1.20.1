package com.hbm_m.client.render.implementations;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.fusion.MachineFusionPlasmaForgeBlockEntity;
import com.hbm_m.client.ClientRenderHandler;
import com.hbm_m.client.model.SteamFacilityBakedModel;
import com.hbm_m.client.render.PlasmaForgeAnimation;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
/** Original mesh, articulated ring/arms, three-layer plasma, displayed output and fading beam/jet. */
public final class FusionPlasmaForgeRenderer implements BlockEntityRenderer<MachineFusionPlasmaForgeBlockEntity>{
    private record Vertex(float x,float y,float z,float u,float v){}
    private static final ResourceLocation[] TEXTURES={texture("plasma"),texture("plasma_glow"),texture("plasma_sparkle")};
    private static final ResourceLocation BEAM=ResourceLocation.fromNamespaceAndPath("hbm_m","textures/block/fluids/stellar_flux.png");
    private static final Map<SteamFacilityBakedModel,List<Vertex>> geometry=new WeakHashMap<>();
    private final Map<MachineFusionPlasmaForgeBlockEntity,PlasmaForgeAnimation> animation=new WeakHashMap<>();
    public static boolean smokeBody,smokeRing,smokeStriker,smokeJetArm,smokeJet,smokePlasma,smokeBeam,smokeItem,smokeBolts,smokeStroke;
    private static float firstRing=Float.NaN;private static double firstStriker=Double.NaN,firstJet=Double.NaN;
    public FusionPlasmaForgeRenderer(BlockEntityRendererProvider.Context context){}
    private static ResourceLocation texture(String name){return ResourceLocation.fromNamespaceAndPath("hbm_m","textures/block/machine/"+name+".png");}
    public static void resetSmoke(){smokeBody=smokeRing=smokeStriker=smokeJetArm=smokeJet=smokePlasma=smokeBeam=smokeItem=smokeBolts=smokeStroke=false;firstRing=Float.NaN;firstStriker=firstJet=Double.NaN;}
    @Override public void render(MachineFusionPlasmaForgeBlockEntity be,float partial,PoseStack pose,MultiBufferSource buffers,int light,int overlay){
        var client=Minecraft.getInstance();if(!(client.getBlockRenderer().getBlockModel(be.getBlockState()) instanceof SteamFacilityBakedModel model))return;
        var anim=animation.computeIfAbsent(be,key->new PlasmaForgeAnimation(key.getBlockPos().asLong()));anim.update(be);var striker=anim.striker.positions(partial);var jet=anim.jet.positions(partial);float ring=anim.ring(partial);
        pose.pushPose();pose.translate(.5,0,.5);pose.mulPose(Axis.YP.rotationDegrees(360-be.getBlockState().getValue(HorizontalDirectionalBlock.FACING).toYRot()));
        if(be.isConnected()&&client.getBlockRenderer().getBlockModel(ModBlocks.TORUS.get().defaultBlockState()) instanceof SteamFacilityBakedModel torus){pose.pushPose();pose.translate(-2,0,0);draw(torus,"Bolts1",pose,buffers,light,overlay);pose.popPose();if(Boolean.getBoolean("hbm_m.clientSmoke"))smokeBolts=true;}
        draw(model,"Body",pose,buffers,light,overlay);plasma(model,be,anim,partial,pose,buffers,light,overlay);var recipe=be.getCurrentRecipe();
        if(recipe!=null&&client.player!=null){double distance=client.player.distanceToSqr(be.getBlockPos().getX()+.5,be.getBlockPos().getY()+1,be.getBlockPos().getZ()+.5);if(distance<=1225){pose.pushPose();pose.mulPose(Axis.YP.rotationDegrees(90));pose.translate(0,1.75,0);var stack=recipe.getOutput();stack.setCount(1);var itemModel=client.getItemRenderer().getModel(stack,be.getLevel(),client.player,0);if(stack.getItem() instanceof BlockItem){if(itemModel.isGui3d())pose.translate(0,-.0625,0);else pose.scale(.5F,.5F,.5F);}else pose.mulPose(Axis.YP.rotationDegrees(90));pose.translate(0,Math.sin((client.player.tickCount+partial)*.1)*.0625,0);pose.scale(1.5F,1.5F,1.5F);client.getItemRenderer().renderStatic(stack,ItemDisplayContext.FIXED,light,overlay,pose,buffers,be.getLevel(),0);pose.popPose();if(Boolean.getBoolean("hbm_m.clientSmoke"))smokeItem=true;}if(distance<=2500){beam(be,partial,pose,buffers);if(Boolean.getBoolean("hbm_m.clientSmoke"))smokeBeam=true;}}
        pose.pushPose();pose.mulPose(Axis.YP.rotationDegrees(ring));
        pose.pushPose();draw(model,"SliderStriker",pose,buffers,light,overlay);pivotZ(pose,-2.75,2.5,-striker[0]);draw(model,"ArmLowerStriker",pose,buffers,light,overlay);pivotZ(pose,-2.75,3.75,-striker[1]);draw(model,"ArmUpperStriker",pose,buffers,light,overlay);pivotZ(pose,-1.5,3.75,-striker[2]);draw(model,"StrikerMount",pose,buffers,light,overlay);
        pose.pushPose();pivotX(pose,3.375,.5,striker[3]);draw(model,"StrikerRight",pose,buffers,light,overlay);pose.translate(0,-striker[4],0);draw(model,"PistonRight",pose,buffers,light,overlay);pose.popPose();pose.pushPose();pivotX(pose,3.375,-.5,-striker[3]);draw(model,"StrikerLeft",pose,buffers,light,overlay);pose.translate(0,-striker[5],0);draw(model,"PistonLeft",pose,buffers,light,overlay);pose.popPose();pose.popPose();
        pose.pushPose();draw(model,"SliderJet",pose,buffers,light,overlay);pivotZ(pose,2.75,2.5,jet[0]);draw(model,"ArmLowerJet",pose,buffers,light,overlay);pivotZ(pose,2.75,3.75,jet[1]);draw(model,"ArmUpperJet",pose,buffers,light,overlay);pivotZ(pose,1.5,3.75,jet[2]);draw(model,"Jet",pose,buffers,light,overlay);if(anim.jet.stableJet()){jet(be,partial,pose,buffers);if(Boolean.getBoolean("hbm_m.clientSmoke"))smokeJet=true;}pose.popPose();pose.popPose();pose.popPose();
        if(Boolean.getBoolean("hbm_m.clientSmoke")){smokeBody=!model.part("Body").isEmpty();if(Float.isNaN(firstRing))firstRing=ring;else smokeRing|=Math.abs(ring-firstRing)>1;if(Double.isNaN(firstStriker))firstStriker=striker[0]+striker[1]+striker[4];else smokeStriker|=Math.abs(striker[0]+striker[1]+striker[4]-firstStriker)>1;if(Double.isNaN(firstJet))firstJet=jet[0]+jet[1]+jet[2];else smokeJetArm|=Math.abs(jet[0]+jet[1]+jet[2]-firstJet)>1;smokeStroke|=anim.strokes>0;}
    }
    private static void draw(SteamFacilityBakedModel model,String part,PoseStack pose,MultiBufferSource buffers,int light,int overlay){FusionAttachmentRenderer.draw(model,part,pose,buffers,light,overlay);}
    private static void pivotZ(PoseStack pose,double x,double y,double degrees){pose.translate(x,y,0);pose.mulPose(Axis.ZP.rotationDegrees((float)degrees));pose.translate(-x,-y,0);}
    private static void pivotX(PoseStack pose,double y,double z,double degrees){pose.translate(0,y,z);pose.mulPose(Axis.XP.rotationDegrees((float)degrees));pose.translate(0,-y,-z);}
    private static List<Vertex> vertices(SteamFacilityBakedModel model){var result=new ArrayList<Vertex>();for(var quad:model.part("Plasma")){var sprite=quad.getSprite();var data=quad.getVertices();int stride=data.length/4;for(int i=0;i<4;i++){int off=i*stride;result.add(new Vertex(Float.intBitsToFloat(data[off]),Float.intBitsToFloat(data[off+1]),Float.intBitsToFloat(data[off+2]),(Float.intBitsToFloat(data[off+4])-sprite.getU0())/(sprite.getU1()-sprite.getU0()),(Float.intBitsToFloat(data[off+5])-sprite.getV0())/(sprite.getV1()-sprite.getV0())));}}return List.copyOf(result);}
    private static void plasma(SteamFacilityBakedModel model,MachineFusionPlasmaForgeBlockEntity be,PlasmaForgeAnimation anim,float partial,PoseStack pose,MultiBufferSource buffers,int light,int overlay){if(be.getPlasmaEnergySync()<=0){draw(model,"Plasma",pose,buffers,light,overlay);return;}double time=(be.getLevel().getGameTime()+partial)*50D+anim.timeOffset;float alpha=.5F+(float)Math.sin(time/500)*.25F;var vertices=geometry.computeIfAbsent(model,FusionPlasmaForgeRenderer::vertices);double main=Math.sin(Math.PI/2*Math.cos(time/750))%1;layer(vertices,be,pose,buffers,TEXTURES[0],alpha,main,true);layer(vertices,be,pose,buffers,TEXTURES[1],alpha*2,Math.sin(time/1000)%1+(time/10000)%1,false);layer(vertices,be,pose,buffers,TEXTURES[2],alpha*2,Math.sin(time/600+2)%1+(time/5000)%1,false);if(Boolean.getBoolean("hbm_m.clientSmoke"))smokePlasma=true;}
    private static void layer(List<Vertex> vertices,MachineFusionPlasmaForgeBlockEntity be,PoseStack pose,MultiBufferSource buffers,ResourceLocation texture,float factor,double v,boolean base){var out=buffers.getBuffer(base?RenderType.entitySolid(texture):ClientRenderHandler.CustomRenderTypes.BHOLE_DISC_ADDITIVE.apply(texture));float r=Mth.clamp(be.getPlasmaRed()*factor,0,1),g=Mth.clamp(be.getPlasmaGreen()*factor,0,1),b=Mth.clamp(be.getPlasmaBlue()*factor,0,1);for(var p:vertices)layerVertex(out,pose,p,r,g,b,(float)v,base);}
    private static void layerVertex(VertexConsumer out,PoseStack pose,Vertex p,float r,float g,float b,float v,boolean base){
        // BufferBuilder consumes attributes in format order: NEW_ENTITY is color→UV, additive is UV→color.
        if(base)out.vertex(pose.last().pose(),p.x,p.y,p.z).color(r,g,b,1F).uv(p.u,p.v+v).overlayCoords(0).uv2(15728880).normal(pose.last().normal(),0,1,0).endVertex();
        else out.vertex(pose.last().pose(),p.x,p.y,p.z).uv(p.u,p.v+v).color(r,g,b,1F).endVertex();
    }
    /** Fail before ignition if either actual render type's BufferBuilder attribute contract changes. */
    public static void verifyVertexFormats(){var pose=new PoseStack();for(boolean base:new boolean[]{true,false}){var type=base?RenderType.entitySolid(TEXTURES[0]):ClientRenderHandler.CustomRenderTypes.BHOLE_DISC_ADDITIVE.apply(TEXTURES[1]);var builder=new com.mojang.blaze3d.vertex.BufferBuilder(256);builder.begin(com.mojang.blaze3d.vertex.VertexFormat.Mode.QUADS,type.format());for(int i=0;i<4;i++)layerVertex(builder,pose,new Vertex(i&1,(i>>1)&1,0,i&1,(i>>1)&1),1,.5F,1,.25F,base);var rendered=builder.end();try{if(rendered.drawState().vertexCount()!=4)throw new AssertionError("Plasma Forge layer vertex count mismatch");}finally{rendered.release();}}}
    private static void beam(MachineFusionPlasmaForgeBlockEntity be,float partial,PoseStack pose,MultiBufferSource buffers){var out=buffers.getBuffer(ClientRenderHandler.CustomRenderTypes.BHOLE_DISC_ADDITIVE.apply(BEAM));float offset=(float)(((be.getLevel().getGameTime()+partial)/15)%1);float n=.4375F;float[][] corners={{-n,n},{n,n},{n,-n},{-n,-n}};for(int i=0;i<4;i++){var a=corners[i];var b=corners[(i+1)%4];beamVertex(out,pose,a[0],1,a[1],offset+1.5F,0,1);beamVertex(out,pose,a[0],2.5F,a[1],offset,0,0);beamVertex(out,pose,b[0],2.5F,b[1],offset,1,0);beamVertex(out,pose,b[0],1,b[1],offset+1.5F,1,1);}}
    private static void beamVertex(VertexConsumer out,PoseStack pose,float x,float y,float z,float u,float v,float alpha){out.vertex(pose.last().pose(),x,y,z).uv(u,v).color(1F,1F,1F,alpha).endVertex();}
    private static void jet(MachineFusionPlasmaForgeBlockEntity be,float partial,PoseStack pose,MultiBufferSource buffers){var out=buffers.getBuffer(ClientRenderHandler.CustomRenderTypes.BHOLE_JETS);double length=1+(Math.sin((be.getLevel().getGameTime()+partial)*7)+1)*.0625;for(int pass=0;pass<2;pass++){float narrow=pass==0?.01F:.09375F,len=(float)(length*(pass==0?1:1.5));float[][] top={{1.375F,.125F},{1.625F,.125F},{1.625F,-.125F},{1.375F,-.125F}},bottom={{1.375F+narrow,.125F-narrow},{1.625F-narrow,.125F-narrow},{1.625F-narrow,-.125F+narrow},{1.375F+narrow,-.125F+narrow}};for(int side=0;side<4;side++){int next=(side+1)%4;float[][] points={{top[side][0],3,top[side][1],1},{top[next][0],3,top[next][1],1},{bottom[next][0],3-len,bottom[next][1],0},{bottom[side][0],3-len,bottom[side][1],0}};for(int index:new int[]{0,1,2,0,2,3}){var p=points[index];out.vertex(pose.last().pose(),p[0],p[1],p[2]).color(be.getPlasmaRed(),be.getPlasmaGreen(),be.getPlasmaBlue(),p[3]).endVertex();}}}}
    @Override public boolean shouldRenderOffScreen(MachineFusionPlasmaForgeBlockEntity be){return true;}@Override public int getViewDistance(){return 256;}
}
