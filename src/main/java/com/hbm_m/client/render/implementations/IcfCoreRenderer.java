package com.hbm_m.client.render.implementations;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.icf.IcfCoreBlockEntity;
import com.hbm_m.blockentity.machines.icf.IcfVesselAssembly;
import com.hbm_m.client.ClientRenderHandler;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraftforge.client.model.data.ModelData;
/** Source SmallBlockPronter guide:407miniature component cells plus the real placed core. */
public final class IcfCoreRenderer implements BlockEntityRenderer<IcfCoreBlockEntity>{
    private record Vertex(float x,float y,float z,float u,float v){}
    private static BakedModel cacheKey;private static final Map<Direction,List<Vertex>> guide=new EnumMap<>(Direction.class);
    public static boolean smokePreview;public static int smokeCells,smokeGuideCells;
    public IcfCoreRenderer(BlockEntityRendererProvider.Context context){}
    @Override public void render(IcfCoreBlockEntity be,float partial,PoseStack pose,MultiBufferSource buffers,int light,int overlay){var client=Minecraft.getInstance();var key=client.getBlockRenderer().getBlockModel(ModBlocks.ICF_COMPONENT.get().defaultBlockState());if(key!=cacheKey){cacheKey=key;guide.clear();}var facing=be.getBlockState().getValue(HorizontalDirectionalBlock.FACING);var vertices=guide.computeIfAbsent(facing,value->build(client,value));var out=buffers.getBuffer(ClientRenderHandler.CustomRenderTypes.BHOLE_DISC.apply(InventoryMenu.BLOCK_ATLAS));for(var v:vertices)out.vertex(pose.last().pose(),v.x,v.y,v.z).uv(v.u,v.v).color(1F,1F,1F,.75F).endVertex();if(Boolean.getBoolean("hbm_m.clientSmoke")){smokePreview=!vertices.isEmpty();smokeCells=IcfVesselAssembly.layout().size();smokeGuideCells=smokeCells-1;}}
    private static List<Vertex> build(Minecraft client,Direction facing){var result=new java.util.ArrayList<Vertex>();for(var cell:IcfVesselAssembly.layout()){if(cell.kind()==IcfVesselAssembly.Kind.CORE)continue;var offset=IcfVesselAssembly.position(BlockPos.ZERO,cell.offset(),facing);var state=IcfVesselAssembly.component(cell.kind()).defaultBlockState();var model=client.getBlockRenderer().getBlockModel(state);for(int side=-1;side<6;side++)for(var quad:model.getQuads(state,side<0?null:Direction.values()[side],RandomSource.create(42),ModelData.EMPTY,null)){var data=quad.getVertices();int stride=data.length/4;for(int i=0;i<4;i++){int off=i*stride;result.add(new Vertex(offset.getX()+11F/32+Float.intBitsToFloat(data[off])*5F/16,offset.getY()+11F/32+Float.intBitsToFloat(data[off+1])*5F/16,offset.getZ()+11F/32+Float.intBitsToFloat(data[off+2])*5F/16,Float.intBitsToFloat(data[off+4]),Float.intBitsToFloat(data[off+5])));}}}return List.copyOf(result);}
    @Override public boolean shouldRenderOffScreen(IcfCoreBlockEntity be){return true;}@Override public int getViewDistance(){return 256;}
}
