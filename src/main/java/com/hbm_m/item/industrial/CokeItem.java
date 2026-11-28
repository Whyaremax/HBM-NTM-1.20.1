package com.hbm_m.item.industrial;

import java.util.stream.Stream;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeType;
import org.jetbrains.annotations.Nullable;

/** Three distinct original EnumCokeType items share fuel/ANY_COKE behavior, not identity. */
public class CokeItem extends Item {
    public static final int BURN_TICKS=3200;
    public static final TagKey<Item> ANY_COKE=forge("gems/coke"),COAL_COKE_COMPAT=forge("coal_coke");
    private static TagKey<Item> forge(String path){return TagKey.create(Registries.ITEM,ResourceLocation.fromNamespaceAndPath("forge",path));}
    public CokeItem(Properties properties){super(properties);}
    @Override public int getBurnTime(ItemStack stack,@Nullable RecipeType<?> recipeType){return BURN_TICKS;}
    /** Original ANY_COKE plus the pre-existing ordinary coal-coke compatibility contract. */
    public static Ingredient anyCokeIngredient(){return Ingredient.fromValues(Stream.of(new Ingredient.TagValue(ANY_COKE),new Ingredient.TagValue(COAL_COKE_COMPAT)));}
    public static boolean isAnyCoke(ItemStack stack){return !stack.isEmpty()&&(stack.is(ANY_COKE)||stack.is(COAL_COKE_COMPAT));}
}
