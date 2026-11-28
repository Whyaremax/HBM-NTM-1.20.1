package com.hbm_m.client.render.implementations;
import com.hbm_m.blockentity.machines.icf.MachineIcfBlockEntity;
import com.hbm_m.client.model.SteamFacilityBakedModel;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
/** Entire original ICF mesh; the source vessel has no invented rotating parts or continuous audio. */
public final class IcfRenderer implements BlockEntityRenderer<MachineIcfBlockEntity>{
    public static boolean smokeBody,smokeHadron;
    private static final net.minecraft.resources.ResourceLocation HADRON=net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("hbm_m","textures/particle/hadron.png");
    private final java.util.Map<MachineIcfBlockEntity,java.util.ArrayDeque<Long>> emissions=new java.util.WeakHashMap<>();
    public IcfRenderer(BlockEntityRendererProvider.Context context){}
    @Override public void render(MachineIcfBlockEntity be,float partial,PoseStack pose,MultiBufferSource buffers,int light,int overlay){if(!(Minecraft.getInstance().getBlockRenderer().getBlockModel(be.getBlockState()) instanceof SteamFacilityBakedModel model))return;pose.pushPose();pose.translate(.5,0,.5);pose.mulPose(Axis.YP.rotationDegrees(270-be.getBlockState().getValue(HorizontalDirectionalBlock.FACING).toYRot()));FusionAttachmentRenderer.draw(model,"Circle",pose,buffers,light,overlay);pose.popPose();hadron(be,partial,pose,buffers);if(Boolean.getBoolean("hbm_m.clientSmoke"))smokeBody=!model.part("Circle").isEmpty();}
    private void hadron(MachineIcfBlockEntity be,float partial,PoseStack pose,MultiBufferSource buffers){var client=Minecraft.getInstance();if(client.player==null||client.player.distanceToSqr(be.getBlockPos().getX()+.5,be.getBlockPos().getY()+3.5,be.getBlockPos().getZ()+.5)>625)return;long now=be.getLevel().getGameTime();var live=emissions.computeIfAbsent(be,key->new java.util.ArrayDeque<>());while(!live.isEmpty()&&now-live.getFirst()>=10)live.removeFirst();if(be.isActive()&&(live.isEmpty()||live.getLast()!=now))live.addLast(now);if(live.isEmpty())return;pose.pushPose();pose.translate(.5,3.5,.5);pose.mulPose(client.gameRenderer.getMainCamera().rotation());var out=buffers.getBuffer(com.hbm_m.client.ClientRenderHandler.CustomRenderTypes.BHOLE_DISC_ADDITIVE.apply(HADRON));for(var tick:live){float age=now-tick+partial,scale=age*.15F,alpha=Math.max(0,1-age/10);for(float[] v:new float[][]{{-scale,-scale,1,1},{-scale,scale,1,0},{scale,scale,0,0},{scale,-scale,0,1}})out.vertex(pose.last().pose(),v[0],v[1],0).uv(v[2],v[3]).color(1F,1F,1F,alpha).endVertex();}pose.popPose();if(Boolean.getBoolean("hbm_m.clientSmoke"))smokeHadron=true;}
    @Override public boolean shouldRenderOffScreen(MachineIcfBlockEntity be){return true;}@Override public int getViewDistance(){return 256;}
}
