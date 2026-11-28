package com.hbm_m.block.machines.fusion;
import com.hbm_m.blockentity.ModBlockEntities;
import com.hbm_m.blockentity.machines.fusion.MachineFusionBoilerBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockState;
public final class MachineFusionBoilerBlock extends FusionAttachmentBlock implements com.hbm_m.interfaces.ILookOverlay {
    public MachineFusionBoilerBlock(Properties properties){super(properties,3,9,4,4,true);}
    @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState state){return new MachineFusionBoilerBlockEntity(pos,state);}
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level,BlockState state,BlockEntityType<T> type){return level.isClientSide?null:createTickerHelper(type,ModBlockEntities.FUSION_BOILER_BE.get(),MachineFusionBoilerBlockEntity::tick);}
    @Override public void printHook(net.minecraft.client.gui.GuiGraphics graphics,Level level,BlockPos pos){com.hbm_m.client.overlay.FusionLookOverlay.render(graphics,level,pos);}
    @Override public net.minecraft.world.InteractionResult use(BlockState state,Level level,BlockPos pos,net.minecraft.world.entity.player.Player player,net.minecraft.world.InteractionHand hand,net.minecraft.world.phys.BlockHitResult hit){if(player.isShiftKeyDown()&&player.getItemInHand(hand).isEmpty()){if(!level.isClientSide&&level.getBlockEntity(pos) instanceof MachineFusionBoilerBlockEntity be){be.setRecoveryPaused(!be.isRecoveryPaused());player.displayClientMessage(net.minecraft.network.chat.Component.translatable("gui.hbm_m.fusion.recovery_state",net.minecraft.network.chat.Component.translatable(be.isRecoveryPaused()?"gui.yes":"gui.no")),true);}return net.minecraft.world.InteractionResult.sidedSuccess(level.isClientSide);}return super.use(state,level,pos,player,hand,hit);}
}
