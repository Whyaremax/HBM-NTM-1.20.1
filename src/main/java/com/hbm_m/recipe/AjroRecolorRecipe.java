package com.hbm_m.recipe;

import com.google.gson.JsonObject;
import com.hbm_m.powerarmor.AJRArmor;
import com.hbm_m.powerarmor.AJROArmor;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.level.Level;

/** Red and black paint changes the chassis appearance, not the player's suit data. */
public final class AjroRecolorRecipe extends ShapelessRecipe {
    private AjroRecolorRecipe(ShapelessRecipe recipe) {
        super(recipe.getId(), recipe.getGroup(), recipe.category(), recipe.getResultItem(RegistryAccess.EMPTY),
                recipe.getIngredients());
    }

    private ItemStack sourceArmor(CraftingContainer grid, RegistryAccess registries) {
        if (!(getResultItem(registries).getItem() instanceof AJROArmor painted)) return ItemStack.EMPTY;
        ItemStack source = ItemStack.EMPTY;
        for (int i = 0; i < grid.getContainerSize(); i++) {
            ItemStack candidate = grid.getItem(i);
            if (candidate.getItem() instanceof AJRArmor original && original.getType() == painted.getType()) {
                if (!source.isEmpty()) return ItemStack.EMPTY;
                source = candidate;
            }
        }
        return source;
    }

    @Override
    public boolean matches(CraftingContainer grid, Level level) {
        return !sourceArmor(grid, level.registryAccess()).isEmpty() && super.matches(grid, level);
    }

    @Override
    public ItemStack assemble(CraftingContainer grid, RegistryAccess registries) {
        ItemStack source = sourceArmor(grid, registries);
        if (source.isEmpty()) return ItemStack.EMPTY;
        CompoundTag result = getResultItem(registries).save(new CompoundTag());
        CompoundTag saved = source.save(new CompoundTag());
        saved.putString("id", result.getString("id"));
        saved.putByte("Count", (byte) 1);
        return ItemStack.of(saved);
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipes.AJRO_RECOLOR_SERIALIZER.get();
    }

    public static final class Serializer extends ShapelessRecipe.Serializer {
        @Override
        public ShapelessRecipe fromJson(ResourceLocation id, JsonObject json) {
            return new AjroRecolorRecipe(super.fromJson(id, json));
        }

        @Override
        public ShapelessRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
            ShapelessRecipe parsed = super.fromNetwork(id, buf);
            return parsed == null ? null : new AjroRecolorRecipe(parsed);
        }
    }
}
