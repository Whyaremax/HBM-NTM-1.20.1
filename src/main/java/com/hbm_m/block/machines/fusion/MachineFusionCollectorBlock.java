package com.hbm_m.block.machines.fusion;
import com.hbm_m.blockentity.machines.fusion.MachineFusionCollectorBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
public final class MachineFusionCollectorBlock extends FusionAttachmentBlock implements com.hbm_m.interfaces.ILookOverlay {
    public MachineFusionCollectorBlock(Properties properties){super(properties,5,4,1,1,false);}
    @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState state){return new MachineFusionCollectorBlockEntity(pos,state);}
    @Override public void printHook(net.minecraft.client.gui.GuiGraphics graphics,net.minecraft.world.level.Level level,BlockPos pos){com.hbm_m.client.overlay.FusionLookOverlay.render(graphics,level,pos);}
}
