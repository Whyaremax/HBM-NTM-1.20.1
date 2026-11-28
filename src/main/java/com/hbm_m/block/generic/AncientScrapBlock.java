package com.hbm_m.block.generic;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.config.ModClothConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

public final class AncientScrapBlock extends Block {
    public AncientScrapBlock(Properties properties) { super(properties); }

    @Override
    public void playerDestroy(Level level, Player player, BlockPos pos, BlockState state, @Nullable BlockEntity blockEntity, ItemStack tool) {
        super.playerDestroy(level, player, pos, state, blockEntity, tool);
        if (!level.isClientSide && ModClothConfig.get().enableRadiation && level.getBlockState(pos).isAir()) {
            // Bounded release at the broken block instead of spreading through other chunks.
            level.setBlockAndUpdate(pos, ModBlocks.GAS_RADON_TOMB.get().defaultBlockState());
        }
    }
}
