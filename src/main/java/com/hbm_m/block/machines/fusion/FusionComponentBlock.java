package com.hbm_m.block.machines.fusion;

import com.hbm_m.advancement.Milestones;
import com.hbm_m.blockentity.ModBlockEntities;
import com.hbm_m.blockentity.machines.fusion.FusionComponentBlockEntity;
import com.hbm_m.blockentity.machines.fusion.FusionTorusAssembly;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.network.NetworkHooks;

public final class FusionComponentBlock extends BaseEntityBlock {
    public static final BooleanProperty ASSEMBLED=BooleanProperty.create("assembled");
    private final FusionTorusAssembly.Kind kind;
    public FusionComponentBlock(Properties properties,FusionTorusAssembly.Kind kind){super(properties);this.kind=kind;registerDefaultState(stateDefinition.any().setValue(ASSEMBLED,false));}
    public FusionTorusAssembly.Kind kind(){return kind;}
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder){builder.add(ASSEMBLED);}
    @Override public RenderShape getRenderShape(BlockState state){return state.getValue(ASSEMBLED)?RenderShape.ENTITYBLOCK_ANIMATED:RenderShape.MODEL;}
    @Override public int getLightBlock(BlockState state,BlockGetter level,BlockPos pos){return state.getValue(ASSEMBLED)?0:super.getLightBlock(state,level,pos);}
    @Override public boolean propagatesSkylightDown(BlockState state,BlockGetter level,BlockPos pos){return state.getValue(ASSEMBLED)||super.propagatesSkylightDown(state,level,pos);}
    @Override public VoxelShape getOcclusionShape(BlockState state,BlockGetter level,BlockPos pos){return state.getValue(ASSEMBLED)?Shapes.empty():super.getOcclusionShape(state,level,pos);}
    @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState state){return new FusionComponentBlockEntity(pos,state);}
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level,BlockState state,BlockEntityType<T> type){return createTickerHelper(type,ModBlockEntities.FUSION_COMPONENT_BE.get(),FusionComponentBlockEntity::tick);}
    @Override public InteractionResult use(BlockState state,Level level,BlockPos pos,Player player,InteractionHand hand,BlockHitResult hit){if(level.getBlockEntity(pos) instanceof FusionComponentBlockEntity part&&part.reactor()!=null){if(!level.isClientSide&&player instanceof ServerPlayer server)NetworkHooks.openScreen(server,part.reactor(),part.reactor().getBlockPos());return InteractionResult.sidedSuccess(level.isClientSide);}if(!state.getValue(ASSEMBLED)&&state.is(com.hbm_m.block.ModBlocks.FUSION_COMPONENT.get()))return com.hbm_m.item.tool.FusionWelding.tryWeld(level,pos,player,hand);return InteractionResult.PASS;}
    @Override public void onRemove(BlockState state,Level level,BlockPos pos,BlockState next,boolean moving){if(level instanceof ServerLevel server&&!state.is(next.getBlock())&&!FusionTorusAssembly.isMutating()&&level.getBlockEntity(pos) instanceof FusionComponentBlockEntity part&&part.reactor()!=null)FusionTorusAssembly.dismantle(server,part.reactor(),pos);super.onRemove(state,level,pos,next,moving);}
    @Override public void onBlockExploded(BlockState state, Level level, BlockPos pos, Explosion explosion) {
        var reactor = Milestones.fusionBlastTarget(level, pos, state);
        super.onBlockExploded(state, level, pos, explosion);
        Milestones.fusionBlownUpByExplosion(reactor, explosion);
    }
    @Override public List<ItemStack> getDrops(BlockState state,LootParams.Builder params){if(state.getValue(ASSEMBLED)&&params.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof FusionComponentBlockEntity part&&part.reactor()!=null)return List.of();return List.of(new ItemStack(this));}
}
