package com.hbm_m.item.special;

import java.util.List;
import java.util.function.Supplier;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/** A reheatable smithing stage. Heat is saved separately from its immutable fold stage. */
public class HotForgingIngot extends Item {
    private final Supplier<? extends Item> cold;
    private final int maxHeat;
    private final String heatKey;

    public HotForgingIngot(Supplier<? extends Item> cold, int maxHeat) {
        this(cold, maxHeat, "hbm_forging_heat");
    }

    protected HotForgingIngot(Supplier<? extends Item> cold, int maxHeat, String heatKey) {
        super(new Properties());
        if (maxHeat < 2) throw new IllegalArgumentException("Invalid ingot heat capacity");
        this.cold = cold;
        this.maxHeat = maxHeat;
        this.heatKey = heatKey;
    }

    public final int maximumHeat() { return maxHeat; }
    public final Item getCooledItem() { return cold.get(); }

    public static int heat(ItemStack stack) {
        if (!(stack.getItem() instanceof HotForgingIngot ingot)) return 0;
        var tag = stack.getTag();
        if (tag == null || !tag.contains(ingot.heatKey)) return ingot.maxHeat;
        return tag.contains(ingot.heatKey, Tag.TAG_INT) ? Mth.clamp(tag.getInt(ingot.heatKey), 0, ingot.maxHeat) : 0;
    }

    public static boolean canForge(ItemStack stack) {
        return stack.getItem() instanceof HotForgingIngot ingot && heat(stack) * 2 >= ingot.maxHeat;
    }

    /** A fold carries over the mean of the two input heat fractions, not a fresh reheating. */
    public static ItemStack inheritHeat(ItemStack output, ItemStack left, ItemStack right) {
        if (output.getItem() instanceof HotForgingIngot result
                && left.getItem() instanceof HotForgingIngot a && right.getItem() instanceof HotForgingIngot b) {
            // Integer ratio preserves exact half-heat boundaries without rounding fully hot inputs down.
            int remaining = (int) ((long) result.maxHeat * (heat(left) * (long) b.maxHeat + heat(right) * (long) a.maxHeat)
                    / (2L * a.maxHeat * b.maxHeat));
            if (remaining != result.maxHeat) output.getOrCreateTag().putInt(result.heatKey, remaining);
        }
        return output;
    }

    //? if forge {
    @Override
    public final void onInventoryTick(ItemStack stack, Level level, Player player, int slotIndex, int selectedIndex) {
        // Preserve the actual global offhand index for exact replacement.
        stack.inventoryTick(level, player, slotIndex, slotIndex == selectedIndex);
    }
    //?}

    @Override
    public final void inventoryTick(ItemStack stack, Level level, Entity owner, int slot, boolean selected) {
        if (level.isClientSide || !(owner instanceof Player player)
                || slot < 0 || slot >= player.getInventory().getContainerSize()
                || player.getInventory().getItem(slot) != stack) return;
        int remaining = heat(stack) - 1;
        if (remaining > 0) {
            stack.getOrCreateTag().putInt(heatKey, remaining);
        } else {
            var result = new ItemStack(getCooledItem(), stack.getCount());
            var tag = stack.getTag();
            if (tag != null) {
                var copy = tag.copy();
                copy.remove(heatKey);
                if (!copy.isEmpty()) result.setTag(copy);
            }
            player.getInventory().setItem(slot, result);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flags) {
        tooltip.add(Component.translatable("tooltip.hbm_m.meteorite_heat", heat(stack) * 100 / maxHeat)
                .withStyle(canForge(stack) ? ChatFormatting.GOLD : ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.hbm_m.hot_ingot_cooling", getCooledItem().getDescription())
                .withStyle(ChatFormatting.GRAY));
    }
}
