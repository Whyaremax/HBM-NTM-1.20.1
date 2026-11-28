package com.hbm_m.blockentity.machines.fusion;
import com.hbm_m.blockentity.ModBlockEntities;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
public final class MachineFusionCollectorBlockEntity extends FusionAttachmentBlockEntity {
    public MachineFusionCollectorBlockEntity(BlockPos pos,BlockState state){super(ModBlockEntities.COLLECTOR_BE.get(),pos,state);}
    @Override public boolean isFusionCollector(){return true;}
    @Override public List<FusionPort> getFusionPorts(){var facing=getBlockState().getValue(HorizontalDirectionalBlock.FACING);return List.of(new FusionPort(worldPosition.relative(facing,-2).above(2),facing.getOpposite(),FusionPort.Kind.PLASMA_INPUT));}
}
