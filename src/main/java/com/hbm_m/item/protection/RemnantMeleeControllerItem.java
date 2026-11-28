package com.hbm_m.item.protection;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** The original hand controller operates the worn armor; it is not itself a weapon. */
public final class RemnantMeleeControllerItem extends Item {
    public RemnantMeleeControllerItem() { super(new Properties().stacksTo(1)); }

    @Override public boolean onLeftClickEntity(ItemStack stack, Player player, Entity target) { return true; }
    @Override public boolean canAttackBlock(BlockState state, Level level, BlockPos pos, Player player) { return false; }

    @Override public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.hbm_m.remnant_melee.equip").withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("tooltip.hbm_m.remnant_melee.controls",
                Component.keybind("key.attack"), Component.keybind("key.use")).withStyle(ChatFormatting.GRAY));
    }
}
