package com.hbm_m.client.render.implementations;
import com.hbm_m.blockentity.machines.watz.WatzAssembly;
import com.hbm_m.blockentity.machines.watz.WatzCoreBlockEntity;
import com.hbm_m.block.machines.WatzComponentBlock;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraftforge.client.model.data.ModelData;
/** Original spaced small-block construction guide, using the actual111-cell engineering layout. */
public final class WatzStructurePreviewRenderer implements BlockEntityRenderer<WatzCoreBlockEntity> {
    public static boolean smokeRendered;
    public WatzStructurePreviewRenderer(BlockEntityRendererProvider.Context context){}
    @Override public void render(WatzCoreBlockEntity be,float partial,PoseStack pose,MultiBufferSource buffers,int light,int overlay){
        var renderer=Minecraft.getInstance().getBlockRenderer();var out=buffers.getBuffer(RenderType.translucent());
        for(var cell:WatzAssembly.layout()){
            if(cell.kind()==WatzAssembly.Kind.CORE)continue;var state=WatzAssembly.component(cell.kind()).defaultBlockState();
            if(cell.kind()==WatzAssembly.Kind.END)state=state.setValue(WatzComponentBlock.BOLTED,true);
            var model=renderer.getBlockModel(state);pose.pushPose();pose.translate(cell.offset().getX()+.34375,cell.offset().getY()+.34375,cell.offset().getZ()+.34375);pose.scale(.3125F,.3125F,.3125F);
            for(int side=-1;side<6;side++)for(var quad:model.getQuads(state,side<0?null:Direction.values()[side],RandomSource.create(42),ModelData.EMPTY,null))out.putBulkData(pose.last(),quad,1,1,1,.75F,light,overlay,true);pose.popPose();
        }
        if(Boolean.getBoolean("hbm_m.clientSmoke"))smokeRendered=true;
    }
    @Override public boolean shouldRenderOffScreen(WatzCoreBlockEntity be){return true;}
}
