package com.hbm_m.client.render.implementations;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.fusion.FusionTorusAssembly;
import com.hbm_m.blockentity.machines.fusion.FusionTorusCoreBlockEntity;
import com.hbm_m.client.ClientRenderHandler;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraftforge.client.model.data.ModelData;
/** Original SmallBlockPronter guide:925small translucent cubes at actual construction cells, not a fake miniature torus. */
public final class FusionTorusCoreRenderer implements BlockEntityRenderer<FusionTorusCoreBlockEntity>{
    private record Vertex(float x,float y,float z,float u,float v){}
    private static BakedModel cacheKey;private static List<Vertex> guide=List.of();
    public static boolean smokePreview;public static int smokeCells;
    public FusionTorusCoreRenderer(BlockEntityRendererProvider.Context context){}
    @Override public void render(FusionTorusCoreBlockEntity be,float partial,PoseStack pose,MultiBufferSource buffers,int light,int overlay){var client=Minecraft.getInstance();var key=client.getBlockRenderer().getBlockModel(ModBlocks.FUSION_COMPONENT_MOTOR.get().defaultBlockState());if(key!=cacheKey){cacheKey=key;guide=build(client);}var out=buffers.getBuffer(ClientRenderHandler.CustomRenderTypes.BHOLE_DISC.apply(InventoryMenu.BLOCK_ATLAS));for(var vertex:guide)out.vertex(pose.last().pose(),vertex.x,vertex.y,vertex.z).uv(vertex.u,vertex.v).color(1F,1F,1F,.75F).endVertex();if(Boolean.getBoolean("hbm_m.clientSmoke")){smokePreview=!guide.isEmpty();smokeCells=FusionTorusAssembly.layout().size();}}
    private static List<Vertex> build(Minecraft client){var vertices=new java.util.ArrayList<Vertex>();for(var cell:FusionTorusAssembly.layout()){var kind=cell.kind()==FusionTorusAssembly.Kind.CORE?FusionTorusAssembly.Kind.MOTOR:cell.kind();var state=FusionTorusAssembly.component(kind).defaultBlockState();var model=client.getBlockRenderer().getBlockModel(state);for(int side=-1;side<6;side++)for(var quad:model.getQuads(state,side<0?null:Direction.values()[side],RandomSource.create(42),ModelData.EMPTY,null)){var data=quad.getVertices();int stride=data.length/4;for(int i=0;i<4;i++){int off=i*stride;vertices.add(new Vertex(cell.offset().getX()+11F/32+Float.intBitsToFloat(data[off])*5F/16,cell.offset().getY()+11F/32+Float.intBitsToFloat(data[off+1])*5F/16,cell.offset().getZ()+11F/32+Float.intBitsToFloat(data[off+2])*5F/16,Float.intBitsToFloat(data[off+4]),Float.intBitsToFloat(data[off+5])));}}}return List.copyOf(vertices);}
    @Override public boolean shouldRenderOffScreen(FusionTorusCoreBlockEntity be){return true;}@Override public int getViewDistance(){return 256;}
}
