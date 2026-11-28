package com.hbm_m.recipe;

import java.util.List;
import java.util.Objects;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import org.jetbrains.annotations.Nullable;

/** Immutable source recipe. Fluid and items are whole-cycle inputs; power/plasma are per tick. */
public final class PlasmaForgeRecipe {
    public record CountedIngredient(Ingredient ingredient, int count) {
        public CountedIngredient {
            Objects.requireNonNull(ingredient);
            if (count < 1 || count > 64) throw new IllegalArgumentException("Plasma input count must fit one slot");
        }
        public boolean matches(ItemStack stack) {
            // All bound source recipes consume ordinary materials, not charged/portable/stateful items.
            // Forge's synthetic empty-tag BARRIER must never become a source material.
            return !stack.isEmpty() && !stack.is(Items.BARRIER) && !stack.hasTag()
                    && stack.getCount() >= count && ingredient.test(stack);
        }
    }
    public record FluidInput(Fluid fluid, int pressure, int amount) {
        public FluidInput {
            Objects.requireNonNull(fluid);
            if (!CompressorRecipes.validFluid(fluid) || pressure < 0 || pressure > 5
                    || amount < 1 || amount > 1_000_000)
                throw new IllegalArgumentException("Invalid plasma forge whole-cycle fluid");
        }
    }
    private final ResourceLocation id;
    private final List<CountedIngredient> items;
    private final @Nullable FluidInput fluid;
    private final ItemStack output;
    private final int duration;
    private final long power, ignition;
    private final @Nullable ResourceLocation pool;
    private final @Nullable String group;

    public static void validateScalars(int inputCount,int duration,long power,long ignition){
        if(inputCount<1||inputCount>12||duration<1||duration>1_000_000||power<1||power>1_000_000_000L
                ||ignition<1||ignition>1_000_000_000L)throw new IllegalArgumentException("Invalid bounded plasma recipe scalars");
    }

    public PlasmaForgeRecipe(ResourceLocation id, List<CountedIngredient> items, @Nullable FluidInput fluid,
            ItemStack output, int duration, long power, long ignition,
            @Nullable ResourceLocation pool, @Nullable String group) {
        this.id=Objects.requireNonNull(id);
        this.items=List.copyOf(items);
        validateScalars(items.size(),duration,power,ignition);
        if(items.isEmpty() || items.size()>12 || output.isEmpty() || output.is(Items.BARRIER)
                || output.hasTag() || output.getCount()>output.getMaxStackSize()
                || duration<1 || duration>1_000_000 || power<1 || power>1_000_000_000L
                || ignition<1 || ignition>1_000_000_000L)
            throw new IllegalArgumentException("Invalid plasma forge recipe "+id);
        this.fluid=fluid; this.output=output.copy(); this.duration=duration;
        this.power=power; this.ignition=ignition; this.pool=pool; this.group=group;
    }
    public ResourceLocation getId(){return id;}
    public List<CountedIngredient> getItemInputs(){return items;}
    public @Nullable FluidInput getFluidInput(){return fluid;}
    public ItemStack getOutput(){return output.copy();}
    public int getDuration(){return duration;}
    public long getPowerConsumption(){return power;}
    public long getIgnitionPlasma(){return ignition;}
    public @Nullable ResourceLocation getBlueprintPool(){return pool;}
    public @Nullable String getAutoSwitchGroup(){return group;}
    public PlasmaForgeRecipe withBlueprintPool(ResourceLocation blueprintPool){
        return new PlasmaForgeRecipe(id,items,fluid,output,duration,power,ignition,blueprintPool,group);
    }
}
