package com.hbm_m.block.machines.icf;
import com.hbm_m.advancement.Milestones;
import com.hbm_m.blockentity.ModBlockEntities;
import com.hbm_m.blockentity.machines.icf.*;
import java.util.List;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
public final class IcfStructuralCoreBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING=HorizontalDirectionalBlock.FACING;
    public IcfStructuralCoreBlock(Properties properties){super(properties);registerDefaultState(stateDefinition.any().setValue(FACING,Direction.NORTH));}
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder){builder.add(FACING);}
    @Override public BlockState getStateForPlacement(BlockPlaceContext context){return defaultBlockState().setValue(FACING,context.getHorizontalDirection().getOpposite());}
    @Override public RenderShape getRenderShape(BlockState state){return RenderShape.MODEL;}
    @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState state){return new IcfCoreBlockEntity(pos,state);}
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level,BlockState state,BlockEntityType<T> type){return createTickerHelper(type,ModBlockEntities.ICF_CORE_BE.get(),IcfCoreBlockEntity::tick);}
    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level instanceof ServerLevel server) {
            if (!IcfVesselAssembly.assemble(server, pos)) return InteractionResult.PASS;
            if (level.getBlockEntity(pos) instanceof MachineIcfBlockEntity vessel) Milestones.rememberOperatorIfAbsent(vessel, player);
            return InteractionResult.CONSUME;
        }
        return InteractionResult.SUCCESS;
    }
    @Override public List<ItemStack> getDrops(BlockState state,LootParams.Builder params){var item=new ItemStack(this);if(params.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof IcfCoreBlockEntity core&&!core.getRetainedState().isEmpty()){var tag=new net.minecraft.nbt.CompoundTag();tag.put("RetainedIcf",IcfVesselAssembly.portableRetainedState(core.getRetainedState()));item.getOrCreateTag().put("BlockEntityTag",tag);}return List.of(item);}
}
