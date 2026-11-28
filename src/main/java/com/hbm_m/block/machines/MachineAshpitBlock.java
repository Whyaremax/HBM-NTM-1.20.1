package com.hbm_m.block.machines;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.ModBlockEntities;
import com.hbm_m.blockentity.machines.MachineAshpitBlockEntity;
import com.hbm_m.multiblock.*;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockState;
/** Original3x3x1 five-output ash drawer; all eight proxies expose take-only items. */
public final class MachineAshpitBlock extends AshFacilityBlock {
    public MachineAshpitBlock(Properties properties){super(properties,1);structure=MultiblockStructureHelper.createFromLayersWithRolesAndSides(new String[][]{{"III","ICI","III"}},Map.of(),()->ModBlocks.UNIVERSAL_MACHINE_PART.get().defaultBlockState(),Map.of('C',PartRole.CONTROLLER,'I',PartRole.ITEM_OUTPUT),null,Map.of(),Map.of());}
    @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState state){return new MachineAshpitBlockEntity(pos,state);}
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level,BlockState state,BlockEntityType<T> type){return createTickerHelper(type,ModBlockEntities.ASHPIT_BE.get(),MachineAshpitBlockEntity::tick);}
}

