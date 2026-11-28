package com.hbm_m.block.machines;

import java.util.Map;
import java.util.function.Supplier;

import org.jetbrains.annotations.Nullable;

import com.hbm_m.api.energy.EnergyNetworkManager;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.ModBlockEntities;
import com.hbm_m.blockentity.machines.MachineIndustrialTurbineBlockEntity;
import com.hbm_m.interfaces.IMultiblockController;
import com.hbm_m.multiblock.MultiblockStructureHelper;
import com.hbm_m.multiblock.PartRole;
import com.hbm_m.multiblock.MultiblockSideTuples;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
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
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Industrial Turbine - converts steam to energy (HE).
 * Multiblock structure: 3x3x7 (в плане 3x7, высота 3 блока).
 * Model parts: Turbine (body), Flywheel (animated), Gauge
 */
public class MachineIndustrialTurbineBlock extends BaseEntityBlock implements IMultiblockController, com.hbm_m.interfaces.ILookOverlay {

    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;

    private final MultiblockStructureHelper structureHelper;

    public MachineIndustrialTurbineBlock(BlockBehaviour.Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
        this.structureHelper = defineStructure();
    }

    private static MultiblockStructureHelper defineStructure() {
        // Original3wide×7deep, controller at the center of the lower layer.
        String[] base={"LOR","OOO","OOO","OCO","LOR","OOO","OOO"};
        String[] medium={"OOO","OOO","OOO","OOO","OOO","OOO","OEO"};
        String[] upper={"OTO","OOO","OOO","OOO","OTO","OOO","OOO"};

        Map<Character, PartRole> roleMap = Map.of(
                'C', PartRole.CONTROLLER,
                'O', PartRole.DEFAULT,
                'E', PartRole.ENERGY_CONNECTOR,
                'L', PartRole.FLUID_CONNECTOR,
                'R', PartRole.FLUID_CONNECTOR,
                'T', PartRole.FLUID_CONNECTOR
        );

        Map<Character, Supplier<BlockState>> symbolMap = Map.of();

        return MultiblockStructureHelper.createFromLayersWithRolesAndSides(
                new String[][] { base, medium, upper },
                symbolMap,
                () -> ModBlocks.UNIVERSAL_MACHINE_PART.get().defaultBlockState(),
                roleMap,
                null,
                Map.of('E',MultiblockSideTuples.energy(false,true,false,false,false,false)),
                Map.of('L',MultiblockSideTuples.fluid(false,false,true,false,false,false),
                       'R',MultiblockSideTuples.fluid(false,false,false,true,false,false),
                       'T',MultiblockSideTuples.fluid(false,false,false,false,true,false))
        );
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.ENTITYBLOCK_ANIMATED;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean isMoving) {
        super.onPlace(state, level, pos, oldState, isMoving);

        if (!state.is(oldState.getBlock()) && !level.isClientSide()) {
            BlockPos core = placeMultiblockStructure(level, pos, state);
            if (core == null) {
                return;
            }
            Direction facing = state.getValue(FACING);
            EnergyNetworkManager.get((ServerLevel) level).addNode(core);

            for (BlockPos gridPos : structureHelper.getStructureMap().keySet()) {
                PartRole role = structureHelper.resolvePartRole(gridPos, this);
                if (role.canReceiveEnergy()) {
                    BlockPos worldPos = structureHelper.getRotatedPos(core, gridPos, facing);
                    EnergyNetworkManager.get((ServerLevel) level).addNode(worldPos);
                }
            }
        }
    }


    @Override
    public boolean canSurvive(BlockState state, net.minecraft.world.level.LevelReader level, BlockPos pos) {
        if(!super.canSurvive(state,level,pos))return false;Direction facing=state.getValue(FACING);
        for(var local:structureHelper.getStructureMap().keySet()){
            if(local.equals(structureHelper.getControllerOffset()))continue;var part=structureHelper.getRotatedPos(pos,local,facing);
            if(level.isOutsideBuildHeight(part)||!level.hasChunkAt(part))return false;
            if(level.getBlockEntity(part) instanceof com.hbm_m.blockentity.machines.UniversalMachinePartBlockEntity existing&&pos.equals(existing.getControllerPos()))continue;
            if(!level.getBlockState(part).canBeReplaced())return false;
        }return true;
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (state.getBlock() != newState.getBlock() && !level.isClientSide()) {
            Direction facing = state.getValue(FACING);

            EnergyNetworkManager.get((ServerLevel) level).removeNode(pos);

            for (BlockPos gridPos : structureHelper.getStructureMap().keySet()) {
                BlockPos worldPos = structureHelper.getRotatedPos(pos, gridPos, facing);
                EnergyNetworkManager.get((ServerLevel) level).removeNode(worldPos);
            }

            BlockEntity blockEntity = level.getBlockEntity(pos);
            if (blockEntity instanceof MachineIndustrialTurbineBlockEntity turbine) {
                turbine.drops();
            }

            structureHelper.destroyStructure(level, pos, facing);
        }
        super.onRemove(state, level, pos, newState, isMoving);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new MachineIndustrialTurbineBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return createTickerHelper(type, ModBlockEntities.INDUSTRIAL_TURBINE_BE.get(), MachineIndustrialTurbineBlockEntity::tick);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return structureHelper.generateShapeFromParts(state.getValue(FACING));
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return structureHelper.getSpecificCollisionShape(structureHelper.getControllerOffset(), state.getValue(FACING));
    }

    @Override
    public VoxelShape getOcclusionShape(BlockState state, BlockGetter level, BlockPos pos) {
        if (structureHelper.isFullBlock(structureHelper.getControllerOffset(), state.getValue(FACING))) {
            return Shapes.block();
        }
        return Shapes.empty();
    }

    // --- IMultiblockController ---

    @Override
    public MultiblockStructureHelper getStructureHelper() {
        return structureHelper;
    }

    @Override
    public PartRole getPartRole(BlockPos localOffset) {
        return structureHelper.resolvePartRole(localOffset, this);
    }
    @Override public BlockPos getLegacyControllerOffset(){return new BlockPos(3,0,2);}
    @Override public net.minecraft.world.InteractionResult use(BlockState state,Level level,BlockPos pos,net.minecraft.world.entity.player.Player player,net.minecraft.world.InteractionHand hand,net.minecraft.world.phys.BlockHitResult hit){
        if(level.getBlockEntity(pos) instanceof MachineIndustrialTurbineBlockEntity be){
            if(player.getItemInHand(hand).getItem() instanceof com.hbm_m.interfaces.IItemFluidIdentifier identifier){if(!level.isClientSide)be.trySetSteamType(identifier.getType(level,pos,player.getItemInHand(hand)));return net.minecraft.world.InteractionResult.sidedSuccess(level.isClientSide);}
            if(hit.getBlockPos().equals(pos.relative(state.getValue(FACING),3).above())){if(!level.isClientSide){boolean changed=be.cycleSteamType();if(changed)level.playSound(null,pos,net.minecraft.sounds.SoundEvents.LEVER_CLICK,net.minecraft.sounds.SoundSource.BLOCKS,1,.8f);else player.displayClientMessage(net.minecraft.network.chat.Component.translatable("gui.hbm_m.turbine.setting_blocked"),true);}return net.minecraft.world.InteractionResult.sidedSuccess(level.isClientSide);}
        }return super.use(state,level,pos,player,hand,hit);
    }
    @Override @net.minecraftforge.api.distmarker.OnlyIn(net.minecraftforge.api.distmarker.Dist.CLIENT)
    public void printHook(net.minecraft.client.gui.GuiGraphics graphics,Level level,BlockPos pos){com.hbm_m.client.overlay.SteamFacilityLookOverlay.render(graphics,level,pos);}
}
