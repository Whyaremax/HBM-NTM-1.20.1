package com.hbm_m.item.special;

import com.hbm_m.item.ModItems;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** The contained armor components leave the legacy spent waste after crafting. */
public final class SingularityComponentItem extends Item {
    public SingularityComponentItem() {
        super(new Properties().stacksTo(1));
    }

    @Override public boolean hasCraftingRemainingItem(ItemStack stack) { return true; }

    @Override public ItemStack getCraftingRemainingItem(ItemStack stack) {
        return new ItemStack(ModItems.NUCLEAR_WASTE.get());
    }
}
