package com.hbm_m.block.machines.icf;
import com.hbm_m.advancement.Milestones;
import com.hbm_m.blockentity.ModBlockEntities;
import com.hbm_m.blockentity.machines.icf.*;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;
import net.minecraftforge.network.NetworkHooks;
public final class IcfVesselComponentBlock extends BaseEntityBlock {
    public static final BooleanProperty ASSEMBLED=BooleanProperty.create("assembled");
    private final IcfVesselAssembly.Kind kind;
    public IcfVesselComponentBlock(Properties properties,IcfVesselAssembly.Kind kind){super(properties);this.kind=kind;registerDefaultState(stateDefinition.any().setValue(ASSEMBLED,false));}
    public IcfVesselAssembly.Kind kind(){return kind;}
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder){builder.add(ASSEMBLED);}
    @Override public RenderShape getRenderShape(BlockState state){return state.getValue(ASSEMBLED)?RenderShape.ENTITYBLOCK_ANIMATED:RenderShape.MODEL;}
    @Override public int getLightBlock(BlockState state,BlockGetter level,BlockPos pos){return state.getValue(ASSEMBLED)?0:super.getLightBlock(state,level,pos);}
    @Override public boolean propagatesSkylightDown(BlockState state,BlockGetter level,BlockPos pos){return state.getValue(ASSEMBLED)||super.propagatesSkylightDown(state,level,pos);}
    @Override public VoxelShape getOcclusionShape(BlockState state,BlockGetter level,BlockPos pos){return state.getValue(ASSEMBLED)?Shapes.empty():super.getOcclusionShape(state,level,pos);}
    @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState state){return new IcfComponentBlockEntity(pos,state);}
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level,BlockState state,BlockEntityType<T> type){return createTickerHelper(type,ModBlockEntities.ICF_COMPONENT_BE.get(),IcfComponentBlockEntity::tick);}
    @Override public InteractionResult use(BlockState state,Level level,BlockPos pos,Player player,InteractionHand hand,BlockHitResult hit){if(!state.getValue(ASSEMBLED)){var result=com.hbm_m.item.tool.IcfComponentConversions.tryConvert(level,pos,player,hand);if(result!=InteractionResult.PASS)return result;}if(level.getBlockEntity(pos) instanceof IcfComponentBlockEntity part&&part.reactor()!=null){if(!level.isClientSide&&player instanceof ServerPlayer server)NetworkHooks.openScreen(server,part.reactor(),part.reactor().getBlockPos());return InteractionResult.sidedSuccess(level.isClientSide);}return InteractionResult.PASS;}
    @Override public void onRemove(BlockState state,Level level,BlockPos pos,BlockState next,boolean moving){if(level instanceof ServerLevel server&&!state.is(next.getBlock())&&!IcfVesselAssembly.isMutating()&&level.getBlockEntity(pos) instanceof IcfComponentBlockEntity part&&part.reactor()!=null)IcfVesselAssembly.dismantle(server,part.reactor(),pos);super.onRemove(state,level,pos,next,moving);}
    @Override public void onBlockExploded(BlockState state, Level level, BlockPos pos, Explosion explosion) {
        var vessel = Milestones.fusionBlastTarget(level, pos, state);
        super.onBlockExploded(state, level, pos, explosion);
        Milestones.fusionBlownUpByExplosion(vessel, explosion);
    }
    @Override public List<ItemStack> getDrops(BlockState state,LootParams.Builder params){if(state.getValue(ASSEMBLED)&&params.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof IcfComponentBlockEntity part&&part.reactor()!=null)return List.of();return List.of(new ItemStack(this));}
}
