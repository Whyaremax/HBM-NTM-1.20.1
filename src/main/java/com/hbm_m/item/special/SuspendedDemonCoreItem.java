package com.hbm_m.item.special;

import com.hbm_m.item.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** The legacy suspended component settles when the dropped Minecraft item lands. */
public final class SuspendedDemonCoreItem extends Item {
    public SuspendedDemonCoreItem(Properties properties) { super(properties); }

    @Override
    public boolean onEntityItemUpdate(ItemStack stack, ItemEntity item) {
        if (stack.isEmpty() || item.isRemoved() || !item.onGround() || !(item.level() instanceof ServerLevel level)) return false;

        // Process one component per tick, including pre-port stacks and Q+Ctrl tosses.
        // Stage every output before changing the original entity. A canceled spawn
        // leaves the original untouched and cannot grant a tool by itself.
        ItemEntity remainder = null;
        if (stack.getCount() > 1) {
            remainder = item.copy();
            remainder.setItem(stack.copyWithCount(stack.getCount() - 1));
            remainder.setDefaultPickUpDelay();
            if (!level.addFreshEntity(remainder)) return false;
        }
        var tool = new ItemEntity(level, item.getX(), item.getY() + .05, item.getZ(),
                new ItemStack(ModItems.SCREWDRIVER.get()), .10, .14, 0);
        tool.setDefaultPickUpDelay();
        if (!level.addFreshEntity(tool)) {
            if (remainder != null) remainder.discard();
            return false;
        }

        var settled = new ItemStack(ModItems.DEMON_CORE_CLOSED.get());
        if (stack.hasCustomHoverName()) settled.setHoverName(stack.getHoverName());
        item.setItem(settled);
        return false; // Keep vanilla item aging, pickup delay and movement working.
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        tooltip.add(Component.translatable("tooltip.hbm_m.demon_core_open.land").withStyle(ChatFormatting.GOLD));
    }
}
