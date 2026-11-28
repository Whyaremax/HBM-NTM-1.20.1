package com.hbm_m.block.machines;
import com.hbm_m.blockentity.ModBlockEntities;
import com.hbm_m.blockentity.machines.MachineHydrotreaterBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
public final class MachineHydrotreaterBlock extends PressureOilFacilityBlock {
    public MachineHydrotreaterBlock(Properties properties){super(properties,7);}
    @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState state){return new MachineHydrotreaterBlockEntity(pos,state);}
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level,BlockState state,BlockEntityType<T> type){return createTickerHelper(type,ModBlockEntities.HYDROTREATER_BE.get(),MachineHydrotreaterBlockEntity::tick);}
}
