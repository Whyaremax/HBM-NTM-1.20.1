package com.hbm_m.block.machines;

import com.hbm_m.blockentity.ModBlockEntities;
import com.hbm_m.blockentity.machines.MachineWatzPowerplantBlockEntity;
import com.hbm_m.blockentity.machines.watz.WatzAssembly;
import com.hbm_m.interfaces.IMultiblockController;
import com.hbm_m.multiblock.MultiblockStructureHelper;
import com.hbm_m.multiblock.MultiblockStructureStubs;
import com.hbm_m.multiblock.PartRole;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.network.NetworkHooks;

/** Registry-compatible assembled core. It never creates a free component body when placed by its old admin item. */
public final class MachineWatzPowerplantBlock extends BaseEntityBlock implements IMultiblockController {
    public static final DirectionProperty FACING=HorizontalDirectionalBlock.FACING;
    private final MultiblockStructureHelper adminItemHelper=MultiblockStructureStubs.singleController();
    public MachineWatzPowerplantBlock(Properties properties){super(properties);registerDefaultState(stateDefinition.any().setValue(FACING,Direction.NORTH));}
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder){builder.add(FACING);}
    @Override public BlockState getStateForPlacement(BlockPlaceContext context){return defaultBlockState().setValue(FACING,context.getHorizontalDirection().getOpposite());}
    @Override public int getOffset(){return 0;}
    @Override public MultiblockStructureHelper getStructureHelper(){return adminItemHelper;}
    @Override public PartRole getPartRole(BlockPos local){return PartRole.CONTROLLER;}
    @Override public boolean shouldDestroyOnPartRemoved(){return false;}
    @Override public RenderShape getRenderShape(BlockState state){return RenderShape.ENTITYBLOCK_ANIMATED;}
    @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState state){return new MachineWatzPowerplantBlockEntity(pos,state);}
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level,BlockState state,BlockEntityType<T> type){return createTickerHelper(type,ModBlockEntities.WATZ_POWERPLANT_BE.get(),MachineWatzPowerplantBlockEntity::tick);}
    @Override public InteractionResult use(BlockState state,Level level,BlockPos pos,Player player,InteractionHand hand,BlockHitResult hit){
        if(!level.isClientSide&&player instanceof ServerPlayer serverPlayer&&level.getBlockEntity(pos) instanceof MachineWatzPowerplantBlockEntity be)NetworkHooks.openScreen(serverPlayer,be,pos);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
    @Override public List<ItemStack> getDrops(BlockState state,LootParams.Builder params){return List.of();}
    @Override public void onRemove(BlockState state,Level level,BlockPos pos,BlockState next,boolean moving){
        if(level instanceof ServerLevel server&&!state.is(next.getBlock())&&!WatzAssembly.isMutating()
                &&level.getBlockEntity(pos) instanceof MachineWatzPowerplantBlockEntity be&&be.getFailureId()==null){
            if(be.isAssembled())WatzAssembly.dismantle(server,be,pos);else be.dropFuelForDismantle();
        }
        super.onRemove(state,level,pos,next,moving);
    }
    @Override public void appendHoverText(ItemStack stack,BlockGetter level,List<Component> tooltip,TooltipFlag flag){
        tooltip.add(Component.translatable("tooltip.hbm_m.watz.physical_assembly"));
        tooltip.add(Component.translatable("tooltip.hbm_m.watz.unsafe_dismantle"));
    }
}
