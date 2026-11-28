package com.hbm_m.block.machines.icf;
import com.hbm_m.advancement.Milestones;
import com.hbm_m.blockentity.ModBlockEntities;
import com.hbm_m.blockentity.machines.icf.*;
import java.util.List;
import net.minecraft.core.*;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.network.NetworkHooks;
/** Internal formed identity; placing this controller alone never assembles a vessel. */
public final class MachineIcfBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING=HorizontalDirectionalBlock.FACING;
    public MachineIcfBlock(Properties properties){super(properties);registerDefaultState(stateDefinition.any().setValue(FACING,Direction.NORTH));}
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder){builder.add(FACING);}
    @Override public RenderShape getRenderShape(BlockState state){return RenderShape.ENTITYBLOCK_ANIMATED;}
    @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState state){return new MachineIcfBlockEntity(pos,state);}
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level,BlockState state,BlockEntityType<T> type){return createTickerHelper(type,ModBlockEntities.ICF_BE.get(),MachineIcfBlockEntity::tick);}
    @Override public InteractionResult use(BlockState state,Level level,BlockPos pos,Player player,InteractionHand hand,BlockHitResult hit){if(!level.isClientSide&&player instanceof ServerPlayer server&&level.getBlockEntity(pos) instanceof MachineIcfBlockEntity vessel)NetworkHooks.openScreen(server,vessel,pos);return InteractionResult.sidedSuccess(level.isClientSide);}
    @Override public void onRemove(BlockState state,Level level,BlockPos pos,BlockState next,boolean moving){if(level instanceof ServerLevel server&&!state.is(next.getBlock())&&!IcfVesselAssembly.isMutating()&&level.getBlockEntity(pos) instanceof MachineIcfBlockEntity vessel)IcfVesselAssembly.dismantle(server,vessel,pos);super.onRemove(state,level,pos,next,moving);}
    @Override public void onBlockExploded(BlockState state, Level level, BlockPos pos, Explosion explosion) {
        var vessel = Milestones.fusionBlastTarget(level, pos, state);
        super.onBlockExploded(state, level, pos, explosion);
        Milestones.fusionBlownUpByExplosion(vessel, explosion);
    }
    @Override public List<ItemStack> getDrops(BlockState state,LootParams.Builder params){return List.of();}
}
