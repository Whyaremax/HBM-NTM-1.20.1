package com.hbm_m.block.machines.icf;

import com.hbm_m.blockentity.ModBlockEntities;
import com.hbm_m.blockentity.machines.icf.MachineIcfControllerBlockEntity;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;

/** Original front-facing emitter control; the configurable sealed laser is assembled behind it. */
public final class MachineIcfControllerBlock extends BaseEntityBlock implements com.hbm_m.interfaces.ILookOverlay {
    public static final DirectionProperty FACING=HorizontalDirectionalBlock.FACING;
    public MachineIcfControllerBlock(Properties properties){super(properties);registerDefaultState(stateDefinition.any().setValue(FACING,net.minecraft.core.Direction.NORTH));}
    @Override public void printHook(net.minecraft.client.gui.GuiGraphics graphics,Level level,BlockPos pos){com.hbm_m.client.overlay.IcfLookOverlay.renderLaser(graphics,level,pos);}
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<net.minecraft.world.level.block.Block,BlockState> builder){builder.add(FACING);}
    @Override public BlockState getStateForPlacement(BlockPlaceContext context){return defaultBlockState().setValue(FACING,context.getHorizontalDirection().getOpposite());}
    @Override public RenderShape getRenderShape(BlockState state){return RenderShape.MODEL;}
    @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState state){return new MachineIcfControllerBlockEntity(pos,state);}
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level,BlockState state,BlockEntityType<T> type){return createTickerHelper(type,ModBlockEntities.ICF_CONTROLLER_BE.get(),MachineIcfControllerBlockEntity::tick);}
    @Override public InteractionResult use(BlockState state,Level level,BlockPos pos,Player player,InteractionHand hand,BlockHitResult hit){
        if(!(level.getBlockEntity(pos) instanceof MachineIcfControllerBlockEntity controller))return InteractionResult.PASS;
        if(level.isClientSide)return InteractionResult.SUCCESS;
        if(!controller.canUse(player)||!level.mayInteract(player,pos))return InteractionResult.FAIL;
        if(player.isShiftKeyDown()&&player.getItemInHand(hand).isEmpty())controller.setRecoveryPaused(!controller.isRecoveryPaused());
        else if(!player.isShiftKeyDown())controller.assemble();else return InteractionResult.PASS;
        player.displayClientMessage(controller.status(),true);return InteractionResult.CONSUME;
    }
    @Override public List<ItemStack> getDrops(BlockState state,LootParams.Builder params){
        var stack=new ItemStack(this);if(params.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof MachineIcfControllerBlockEntity be)stack.getOrCreateTag().put("BlockEntityTag",be.portableState());return List.of(stack);
    }
    @Override public void onRemove(BlockState state,Level level,BlockPos pos,BlockState next,boolean moving){
        if(!state.is(next.getBlock())&&level.getBlockEntity(pos) instanceof MachineIcfControllerBlockEntity be)be.disassemble(null);
        super.onRemove(state,level,pos,next,moving);
    }
}
