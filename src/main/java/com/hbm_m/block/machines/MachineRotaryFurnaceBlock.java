package com.hbm_m.block.machines;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.ModBlockEntities;
import com.hbm_m.blockentity.machines.MachineRotaryFurnaceBlockEntity;
import com.hbm_m.blockentity.machines.UniversalMachinePartBlockEntity;
import com.hbm_m.interfaces.IItemFluidIdentifier;
import com.hbm_m.interfaces.IMultiblockController;
import com.hbm_m.multiblock.MultiblockStructureHelper;
import com.hbm_m.multiblock.PartRole;
import dev.architectury.registry.menu.MenuRegistry;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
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
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/** Original5high×5wide×3deep rotary furnace with real item/fluid ports. */
public final class MachineRotaryFurnaceBlock extends BaseEntityBlock implements IMultiblockController {
    public static final DirectionProperty FACING=HorizontalDirectionalBlock.FACING;
    private final MultiblockStructureHelper helper;
    public MachineRotaryFurnaceBlock(Properties properties){super(properties);registerDefaultState(stateDefinition.any().setValue(FACING,Direction.NORTH));
        String[] base={"FFIII","OOCOO","OOOIF"},body={"OOOOO","OOOOO","OOOOO"};
        helper=MultiblockStructureHelper.createFromLayersWithRoles(new String[][]{base,body,body,body,body},Map.of(),
                ()->ModBlocks.UNIVERSAL_MACHINE_PART.get().defaultBlockState(),Map.of('O',PartRole.DEFAULT,'I',PartRole.ITEM_INPUT,'F',PartRole.FLUID_CONNECTOR,'C',PartRole.CONTROLLER),null,null);
    }
    @Override public MultiblockStructureHelper getStructureHelper(){return helper;}
    @Override public PartRole getPartRole(BlockPos local){return helper.resolvePartRole(local,this);}
    @Override public @Nullable BlockEntity newBlockEntity(BlockPos pos,BlockState state){return new MachineRotaryFurnaceBlockEntity(pos,state);}
    @Override public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level,BlockState state,BlockEntityType<T> type){return createTickerHelper(type,ModBlockEntities.ROTARY_FURNACE_BE.get(),MachineRotaryFurnaceBlockEntity::tick);}
    @Override public void onPlace(BlockState state,Level level,BlockPos pos,BlockState old,boolean moving){super.onPlace(state,level,pos,old,moving);if(!level.isClientSide&&!state.is(old.getBlock()))placeMultiblockStructure(level,pos,state);}
    @Override public boolean canSurvive(BlockState state,LevelReader level,BlockPos pos){
        if(!super.canSurvive(state,level,pos))return false;var face=state.getValue(FACING);var right=face.getClockWise();
        for(var local:helper.getStructureMap().keySet()){
            if(local.equals(BlockPos.ZERO))continue;var part=pos.offset(right.getStepX()*local.getX()-face.getStepX()*local.getZ(),local.getY(),right.getStepZ()*local.getX()-face.getStepZ()*local.getZ());
            if(level.isOutsideBuildHeight(part)||!level.hasChunkAt(part))return false;
            if(level.getBlockEntity(part) instanceof UniversalMachinePartBlockEntity existing&&pos.equals(existing.getControllerPos()))continue;
            if(!level.getBlockState(part).canBeReplaced())return false;
        }return true;
    }
    @Override public void onRemove(BlockState state,Level level,BlockPos pos,BlockState replacement,boolean moving){
        if(!state.is(replacement.getBlock())&&!level.isClientSide){if(level.getBlockEntity(pos) instanceof MachineRotaryFurnaceBlockEntity be)be.dropInventoryContents();helper.destroyStructure(level,pos,state.getValue(FACING));}
        super.onRemove(state,level,pos,replacement,moving);
    }
    @Override public InteractionResult use(BlockState state,Level level,BlockPos pos,Player player,InteractionHand hand,BlockHitResult hit){
        if(player.getItemInHand(hand).getItem() instanceof IItemFluidIdentifier type){if(!level.isClientSide&&level.getBlockEntity(pos) instanceof MachineRotaryFurnaceBlockEntity be){if(!be.setSelectedFluid(type.getType(level,pos,player.getItemInHand(hand))))player.displayClientMessage(net.minecraft.network.chat.Component.translatable("gui.hbm_m.rotary.selection_blocked"),true);}return InteractionResult.sidedSuccess(level.isClientSide);}
        if(!level.isClientSide&&net.minecraftforge.fluids.FluidUtil.interactWithFluidHandler(player,hand,level,pos,hit.getDirection()))return InteractionResult.SUCCESS;
        if(!level.isClientSide&&level.getBlockEntity(pos) instanceof MachineRotaryFurnaceBlockEntity be){if(player.isShiftKeyDown())be.setRecoveryPaused(!be.isRecoveryPaused());else MenuRegistry.openExtendedMenu((ServerPlayer)player,be,buffer->buffer.writeBlockPos(pos));}
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
    @Override public RenderShape getRenderShape(BlockState state){return RenderShape.ENTITYBLOCK_ANIMATED;}
    @Override public VoxelShape getShape(BlockState state,BlockGetter level,BlockPos pos,CollisionContext context){return helper.generateShapeFromParts(state.getValue(FACING));}
    @Override public VoxelShape getCollisionShape(BlockState state,BlockGetter level,BlockPos pos,CollisionContext context){return Shapes.block();}
    @Override public @Nullable BlockState getStateForPlacement(BlockPlaceContext context){return defaultBlockState().setValue(FACING,context.getHorizontalDirection().getOpposite());}
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder){builder.add(FACING);}
}
