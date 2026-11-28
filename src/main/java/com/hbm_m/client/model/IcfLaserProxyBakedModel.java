package com.hbm_m.client.model;
import com.hbm_m.block.ModBlocks;
import java.util.List;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.model.data.ModelData;
/** Original ICF proxy CTM joins both assembled proxy kinds and the real controller. */
public final class IcfLaserProxyBakedModel extends ConnectedDecoBlockBakedModel{
    public IcfLaserProxyBakedModel(BakedModel original,boolean port){super(original,texture(port?"icf_block_port":"icf_block"),texture(port?"icf_block_port_ct":"icf_block_ct"));}
    private static ResourceLocation texture(String name){return ResourceLocation.fromNamespaceAndPath("hbm_m","block/"+name);}
    @Override protected boolean connects(Block center,Block neighbor){return neighbor==ModBlocks.ICF_BLOCK.get()||neighbor==ModBlocks.ICF_CONTROLLER.get();}
    @Override public List<BakedQuad> getQuads(BlockState state,Direction side,RandomSource random,ModelData data,RenderType type){return state!=null&&side==null?List.of():super.getQuads(state,side,random,data,type);}
}
