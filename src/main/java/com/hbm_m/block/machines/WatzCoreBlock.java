package com.hbm_m.block.machines;

import com.hbm_m.advancement.IndustryAdvancements;

import com.hbm_m.blockentity.ModBlockEntities;
import com.hbm_m.blockentity.machines.watz.WatzAssembly;
import com.hbm_m.blockentity.machines.watz.WatzCoreBlockEntity;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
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

public final class WatzCoreBlock extends BaseEntityBlock {
    public WatzCoreBlock(Properties properties){super(properties);}
    @Override public RenderShape getRenderShape(BlockState state){return RenderShape.MODEL;}
    @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState state){return new WatzCoreBlockEntity(pos,state);}
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level,BlockState state,BlockEntityType<T> type){return createTickerHelper(type,ModBlockEntities.STRUCT_WATZ_CORE_BE.get(),WatzCoreBlockEntity::tick);}
    @Override public InteractionResult use(BlockState state,Level level,BlockPos pos,Player player,InteractionHand hand,BlockHitResult hit){
        if (level instanceof ServerLevel server) {
            boolean assembled = WatzAssembly.assemble(server, pos);
            if (assembled) IndustryAdvancements.reactorBuilt(player, server.getBlockEntity(pos));
            player.displayClientMessage(Component.translatable(assembled ? "message.hbm_m.watz.assembled" : "message.hbm_m.watz.incomplete"), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
    @Override public List<ItemStack> getDrops(BlockState state,LootParams.Builder params){
        var stack=new ItemStack(this);
        if(params.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof WatzCoreBlockEntity core){
            var retained=core.getRetainedState();
            if(!retained.isEmpty()){var data=new net.minecraft.nbt.CompoundTag();data.put("RetainedWatz",retained);stack.getOrCreateTag().put("BlockEntityTag",data);}
        }
        return List.of(stack);
    }
}
