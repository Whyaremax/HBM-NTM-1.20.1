package com.hbm_m.block.generic;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.item.ModItems;
import com.hbm_m.lib.RefStrings;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;

/** One paid opening for a pre-generated Red Room. Never carves a room into an existing build. */
public final class RedRoomLockBlock extends Block {
    public static final BooleanProperty SITE = BooleanProperty.create("site");
    public static final BooleanProperty OPENED = BooleanProperty.create("opened");
    public static final ResourceLocation LOOT = RefStrings.resourceLocation("chests/red_room");

    public RedRoomLockBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(SITE, false).setValue(OPENED, false));
    }

    public static BlockPos rewardPosition(BlockPos lock) { return lock.south(3).below(); }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(SITE, OPENED); }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!state.getValue(SITE) || state.getValue(OPENED) || hit.getDirection() != Direction.SOUTH || player.isSpectator())
            return InteractionResult.PASS;
        var key = player.getItemInHand(hand);
        boolean cracked = key.is(ModItems.KEY_RED_CRACKED.get());
        if (!cracked && !key.is(ModItems.KEY_RED.get())) {
            if (!level.isClientSide) player.displayClientMessage(Component.translatable("message.hbm_m.red_room.key"), true);
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (!(level instanceof ServerLevel server)) return InteractionResult.SUCCESS;
        BlockPos target = rewardPosition(pos);
        if (!server.hasChunkAt(target) || !server.isEmptyBlock(target) || !server.getBlockState(target.below()).is(ModBlocks.BRICK_RED.get())) {
            player.displayClientMessage(Component.translatable("message.hbm_m.red_room.blocked"), true);
            return InteractionResult.CONSUME;
        }
        // Mark first to make a repeated interaction inert. Roll back on placement failure; no key loss.
        if (!server.setBlock(pos, state.setValue(OPENED, true), UPDATE_CLIENTS)) return InteractionResult.FAIL;
        if (!server.setBlock(target, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.SOUTH), UPDATE_CLIENTS)
                || !(server.getBlockEntity(target) instanceof ChestBlockEntity chest)) {
            server.setBlock(pos, state, UPDATE_CLIENTS);
            return InteractionResult.FAIL;
        }
        long seed = (server.getSeed() ^ pos.asLong()) * 0x9e3779b97f4a7c15L;
        chest.setLootTable(LOOT, seed == 0 ? 1 : seed);
        chest.setChanged();
        if (cracked && !player.getAbilities().instabuild) key.shrink(1);
        server.playSound(null, pos, SoundEvents.IRON_DOOR_OPEN, SoundSource.BLOCKS, .9F, .8F);
        return InteractionResult.CONSUME;
    }
}
