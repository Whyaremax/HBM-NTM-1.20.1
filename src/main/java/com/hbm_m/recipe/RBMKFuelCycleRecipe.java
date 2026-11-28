package com.hbm_m.recipe;

import com.google.gson.JsonObject;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.rbmk.RBMKFuelCycle;
import java.util.Locale;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

/** Original eight-billet rods and burnup-preserving recycling, with explicit old-save quarantine. */
public final class RBMKFuelCycleRecipe extends CustomRecipe {
    public enum Mode { ASSEMBLE, LEGACY_ASSEMBLE, DISASSEMBLE, LEGACY_RECYCLE, UPGRADE }
    public final RBMKFuelCycle.Kind fuel;
    public final Mode mode;
    public RBMKFuelCycleRecipe(ResourceLocation id, RBMKFuelCycle.Kind fuel, Mode mode) {
        super(id, CraftingBookCategory.MISC);
        if (mode == Mode.ASSEMBLE && fuel.upgradesFromRod() || mode == Mode.UPGRADE && !fuel.upgradesFromRod())
            throw new IllegalArgumentException("Fuel-cycle mode does not match family: " + id);
        this.fuel = fuel;
        this.mode = mode;
    }
    private ItemStack singleRod(CraftingContainer grid) {
        ItemStack found = ItemStack.EMPTY;
        for (int i = 0; i < grid.getContainerSize(); i++) if (!grid.getItem(i).isEmpty()) {
            if (!found.isEmpty()) return ItemStack.EMPTY;
            found = grid.getItem(i);
        }
        return found.is(RBMKFuelCycle.item(fuel.rod)) ? found : ItemStack.EMPTY;
    }
    private boolean assemblyMatches(CraftingContainer grid) {
        if (mode == Mode.LEGACY_ASSEMBLE && !fuel.supportsLegacyAssembly()) return false;
        int empty = 0, material = 0;
        var input = RBMKFuelCycle.item(mode == Mode.ASSEMBLE ? fuel.billet : fuel.legacyPellet);
        for (int i = 0; i < grid.getContainerSize(); i++) {
            var stack = grid.getItem(i); if (stack.isEmpty()) continue;
            if (stack.is(ModItems.RBMK_FUEL_EMPTY.get())) empty++;
            else if (stack.is(input)) material++;
            else return false;
        }
        return empty == 1 && material == (mode == Mode.ASSEMBLE ? 8 : 1);
    }
    private boolean upgradeMatches(CraftingContainer grid) {
        int rods = 0, digamma = 0;
        for (int i = 0; i < grid.getContainerSize(); i++) {
            var stack = grid.getItem(i);
            if (stack.isEmpty()) continue;
            if (RBMKFuelCycle.canUpgradeDrx(stack)) rods++;
            else if (stack.is(ModItems.PARTICLE_DIGAMMA.get())) digamma++;
            else return false;
        }
        return rods == 1 && digamma == 1;
    }
    @Override public boolean matches(CraftingContainer grid, Level level) {
        if (mode == Mode.ASSEMBLE || mode == Mode.LEGACY_ASSEMBLE) return assemblyMatches(grid);
        if (mode == Mode.UPGRADE) return upgradeMatches(grid);
        var rod = singleRod(grid);
        return !rod.isEmpty() && (mode == Mode.DISASSEMBLE ? RBMKFuelCycle.canDisassemble(rod, fuel) : !RBMKFuelCycle.proven(rod, fuel));
    }
    @Override public ItemStack assemble(CraftingContainer grid, RegistryAccess access) {
        if (mode == Mode.ASSEMBLE || mode == Mode.LEGACY_ASSEMBLE)
            return assemblyMatches(grid) ? getResultItem(access) : ItemStack.EMPTY;
        // The existing casing becomes part of the upgraded rod. Do not also
        // return an empty casing or reset partially spent/legacy fuel.
        if (mode == Mode.UPGRADE) return upgradeMatches(grid) ? getResultItem(access) : ItemStack.EMPTY;
        var rod = singleRod(grid);
        if (rod.isEmpty()) return ItemStack.EMPTY;
        return mode == Mode.DISASSEMBLE ? RBMKFuelCycle.disassemble(rod, fuel)
                : RBMKFuelCycle.proven(rod, fuel) ? ItemStack.EMPTY : new ItemStack(ModItems.NUCLEAR_WASTE_TINY.get(), 36);
    }
    @Override public NonNullList<ItemStack> getRemainingItems(CraftingContainer grid) {
        var result = NonNullList.withSize(grid.getContainerSize(), ItemStack.EMPTY);
        if (mode == Mode.DISASSEMBLE || mode == Mode.LEGACY_RECYCLE)
            for (int i = 0; i < grid.getContainerSize(); i++) if (grid.getItem(i).is(RBMKFuelCycle.item(fuel.rod)))
                result.set(i, new ItemStack(ModItems.RBMK_FUEL_EMPTY.get()));
        return result;
    }
    @Override public NonNullList<Ingredient> getIngredients() {
        var result = NonNullList.<Ingredient>create();
        if (mode == Mode.ASSEMBLE || mode == Mode.LEGACY_ASSEMBLE) {
            result.add(Ingredient.of(ModItems.RBMK_FUEL_EMPTY.get()));
            for (int i = 0; i < (mode == Mode.ASSEMBLE ? 8 : 1); i++)
                result.add(Ingredient.of(RBMKFuelCycle.item(mode == Mode.ASSEMBLE ? fuel.billet : fuel.legacyPellet)));
        } else if (mode == Mode.UPGRADE) {
            result.add(Ingredient.of(ModItems.RBMK_FUEL_BALEFIRE.get()));
            result.add(Ingredient.of(ModItems.PARTICLE_DIGAMMA.get()));
        } else result.add(Ingredient.of(RBMKFuelCycle.item(fuel.rod)));
        return result;
    }
    @Override public ItemStack getResultItem(RegistryAccess access) {
        return switch (mode) {
            case ASSEMBLE, UPGRADE -> RBMKFuelCycle.fresh(fuel);
            case LEGACY_ASSEMBLE -> new ItemStack(RBMKFuelCycle.item(fuel.rod));
            case DISASSEMBLE -> RBMKFuelCycle.pellet(fuel, 4, false, 8);
            case LEGACY_RECYCLE -> new ItemStack(ModItems.NUCLEAR_WASTE_TINY.get(), 36);
        };
    }
    @Override public boolean canCraftInDimensions(int width, int height) { return width * height >= (mode == Mode.ASSEMBLE ? 9 : mode == Mode.LEGACY_ASSEMBLE || mode == Mode.UPGRADE ? 2 : 1); }
    @Override public RecipeSerializer<?> getSerializer() { return Serializer.INSTANCE; }
    public static final class Serializer implements RecipeSerializer<RBMKFuelCycleRecipe> {
        public static final Serializer INSTANCE = new Serializer();
        @Override public RBMKFuelCycleRecipe fromJson(ResourceLocation id, JsonObject json) {
            return new RBMKFuelCycleRecipe(id, RBMKFuelCycle.Kind.valueOf(GsonHelper.getAsString(json, "fuel").toUpperCase(Locale.ROOT)),
                    Mode.valueOf(GsonHelper.getAsString(json, "mode").toUpperCase(Locale.ROOT)));
        }
        @Override public RBMKFuelCycleRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buffer) {
            return new RBMKFuelCycleRecipe(id, buffer.readEnum(RBMKFuelCycle.Kind.class), buffer.readEnum(Mode.class));
        }
        @Override public void toNetwork(FriendlyByteBuf buffer, RBMKFuelCycleRecipe recipe) { buffer.writeEnum(recipe.fuel); buffer.writeEnum(recipe.mode); }
    }
}
