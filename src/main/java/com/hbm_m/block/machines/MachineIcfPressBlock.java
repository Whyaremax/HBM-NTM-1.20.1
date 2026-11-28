package com.hbm_m.block.machines;

import com.hbm_m.blockentity.ModBlockEntities;
import com.hbm_m.blockentity.machines.MachineIcfPressBlockEntity;
import dev.architectury.registry.menu.MenuRegistry;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

/** Original single-cube passive ICF pellet press, not an electrical assembler. */
public final class MachineIcfPressBlock extends BaseEntityBlock {
    public MachineIcfPressBlock(Properties properties){super(properties);}
    @Override public RenderShape getRenderShape(BlockState state){return RenderShape.MODEL;}
    @Override public @Nullable BlockEntity newBlockEntity(BlockPos pos,BlockState state){return new MachineIcfPressBlockEntity(pos,state);}
    @Override public @Nullable <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level,BlockState state,BlockEntityType<T> type){
        return level.isClientSide?null:createTickerHelper(type,ModBlockEntities.ICF_PRESS_BE.get(),MachineIcfPressBlockEntity::tick);
    }
    @Override public InteractionResult use(BlockState state,Level level,BlockPos pos,Player player,InteractionHand hand,BlockHitResult hit){
        if(player.isShiftKeyDown())return InteractionResult.PASS;
        if(!level.isClientSide&&player instanceof ServerPlayer serverPlayer&&level.getBlockEntity(pos) instanceof MachineIcfPressBlockEntity press)
            MenuRegistry.openExtendedMenu(serverPlayer,press,buffer->buffer.writeBlockPos(pos));
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
    @Override public List<ItemStack> getDrops(BlockState state,LootParams.Builder context){
        var stack=new ItemStack(this);
        if(context.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof MachineIcfPressBlockEntity press)
            stack.getOrCreateTag().put("BlockEntityTag",press.saveWithoutMetadata());
        return List.of(stack);
    }
}
