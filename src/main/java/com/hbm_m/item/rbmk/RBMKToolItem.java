package com.hbm_m.item.rbmk;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/** The original survey tool, storing only a bound RBMK column and its dimension. */
public final class RBMKToolItem extends Item {
    public RBMKToolItem(Properties props) { super(props.stacksTo(1)); }

    public static void mark(ItemStack stack, Level level, BlockPos pos) {
        var tag = stack.getOrCreateTag();
        tag.putLong("rbmkCenter", pos.asLong());
        tag.putString("rbmkDimension", level.dimension().location().toString());
    }

    public static @Nullable BlockPos readCenter(ItemStack stack, Level level) {
        var tag = stack.getTag();
        return tag != null && tag.contains("rbmkCenter", Tag.TAG_LONG)
                && level.dimension().location().toString().equals(tag.getString("rbmkDimension"))
                ? BlockPos.of(tag.getLong("rbmkCenter")) : null;
    }

    @Override public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("gui.hbm_m.rbmk_crane.tool_help"));
        BlockPos pos = level == null ? null : readCenter(stack, level);
        if (pos != null)
            lines.add(Component.translatable("gui.hbm_m.rbmk_crane.center", pos.toShortString()));
    }
}
