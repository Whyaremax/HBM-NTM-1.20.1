package com.hbm_m.item.protection;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

public final class NcrRangedControllerItem extends Item {
    public NcrRangedControllerItem() { super(new Properties().stacksTo(1)); }

    @Override public boolean onLeftClickEntity(ItemStack stack, Player player, Entity target) { return true; }
    @Override public boolean canAttackBlock(BlockState state, Level level, BlockPos pos, Player player) { return false; }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.hbm_m.ncr_ranged.equip").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.hbm_m.ncr_ranged.controls",
                Component.keybind("key.attack"), Component.keybind("key.use")).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.hbm_m.ncr_ranged.ammo").withStyle(ChatFormatting.GRAY));
    }
}
