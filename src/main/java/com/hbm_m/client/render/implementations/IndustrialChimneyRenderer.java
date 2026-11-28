package com.hbm_m.client.render.implementations;
import com.hbm_m.blockentity.machines.MachineChimneyIndustrialBlockEntity;
import com.hbm_m.client.model.SteamFacilityBakedModel;
import com.hbm_m.particle.ModExplosionParticles;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.*;
import net.minecraft.world.inventory.InventoryMenu;
/** Original whole industrial stack with source180-degree pose and uncullled exterior, not a fake pipe pillar. */
public final class IndustrialChimneyRenderer implements BlockEntityRenderer<MachineChimneyIndustrialBlockEntity>{
 public static boolean smokeBody;private final java.util.Map<MachineChimneyIndustrialBlockEntity,Long> lastEmission=new java.util.WeakHashMap<>();
 public IndustrialChimneyRenderer(BlockEntityRendererProvider.Context context){}
 @Override public void render(MachineChimneyIndustrialBlockEntity be,float partial,PoseStack pose,MultiBufferSource buffers,int light,int overlay){var client=Minecraft.getInstance();if(!(client.getBlockRenderer().getBlockModel(be.getBlockState()) instanceof SteamFacilityBakedModel model))return;pose.pushPose();pose.translate(.5,0,.5);pose.mulPose(Axis.YP.rotationDegrees(180));var out=buffers.getBuffer(RenderType.entityCutoutNoCull(InventoryMenu.BLOCK_ATLAS));for(var q:model.part("Plane"))out.putBulkData(pose.last(),q,1,1,1,1,light,overlay,true);pose.popPose();if(Boolean.getBoolean("hbm_m.clientSmoke"))smokeBody=!model.part("Plane").isEmpty();emit(be,client);}
 private void emit(MachineChimneyIndustrialBlockEntity be,Minecraft client){if(!be.isActive()||client.level==null||client.player==null||client.player.distanceToSqr(be.getBlockPos().getX()+.5,be.getBlockPos().getY()+22,be.getBlockPos().getZ()+.5)>96*96)return;long tick=client.level.getGameTime();if((tick&1)!=0||java.util.Objects.equals(lastEmission.get(be),tick))return;lastEmission.put(be,tick);var setting=client.options.particles().get();if(setting==ParticleStatus.MINIMAL||setting==ParticleStatus.DECREASED&&client.level.random.nextBoolean())return;client.level.addParticle((net.minecraft.core.particles.SimpleParticleType)ModExplosionParticles.INDUSTRIAL_VENT.get(),true,be.getBlockPos().getX()+.5,be.getBlockPos().getY()+22,be.getBlockPos().getZ()+.5,0,0,0);}
 @Override public boolean shouldRenderOffScreen(MachineChimneyIndustrialBlockEntity be){return true;}@Override public int getViewDistance(){return 256;}
}
