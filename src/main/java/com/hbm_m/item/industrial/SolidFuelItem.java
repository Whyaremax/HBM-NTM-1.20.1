package com.hbm_m.item.industrial;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import org.jetbrains.annotations.Nullable;

/** Original solid fuels' furnace contract; a stack's NBT can never add fuel energy. */
public final class SolidFuelItem extends Item {
    public static final int NORMAL_BURN_TICKS = 3200;
    public static final int BALEFIRE_BURN_TICKS = 32000;
    private final boolean balefire;

    public SolidFuelItem(Properties properties, boolean balefire) {
        super(properties);
        this.balefire = balefire;
    }

    public boolean isBalefire() { return balefire; }

    @Override
    public int getBurnTime(ItemStack stack, @Nullable RecipeType<?> recipeType) {
        return balefire ? BALEFIRE_BURN_TICKS : NORMAL_BURN_TICKS;
    }
}
