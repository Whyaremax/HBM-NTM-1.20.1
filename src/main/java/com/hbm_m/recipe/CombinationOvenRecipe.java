package com.hbm_m.recipe;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import com.google.gson.JsonObject;
import com.hbm_m.lib.RefStrings;

import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

/**
 * Datapack-facing recipe shape ({@code hbm_m:combination_oven}) for the Combination Oven —
 * generic port of the 1.7.10 {@code TileEntityFurnaceCombination}/{@code CombinationRecipes}.
 *
 * <p>Source thermal reactions consume counted solids and paid heat, producing
 * an item, a fluid, or both. Published fixed-duration fluid-input datapacks are
 * a separate compatibility mode, never inferred from missing coproducts.</p>
 */
public class CombinationOvenRecipe implements Recipe<Container> {

    private final ResourceLocation id;
    private final Ingredient input;
    private final int inputCount;
    private final ResourceLocation fluidId;
    private final int fluidAmount;
    private final ItemStack output;
    private final int duration;
    private final ResourceLocation fluidOutputId;
    private final int fluidOutputAmount;
    public enum Mode {
        THERMAL("thermal"), FLUID_INPUT_COMPAT("fluid_input_compat");
        private final String id;
        Mode(String id){this.id=id;}
        public String id(){return id;}
        public static Mode parse(String id){
            for(var mode:values())if(mode.id.equals(id))return mode;
            throw new IllegalArgumentException("Unknown Combination Oven mode: "+id);
        }
    }
    private final Mode mode;

    public CombinationOvenRecipe(ResourceLocation id, Ingredient input, int inputCount,
                                  ResourceLocation fluidId, int fluidAmount,
                                  ItemStack output, int duration) {
        this(id,input,inputCount,fluidId,fluidAmount,output,duration,null,0);
    }
    public CombinationOvenRecipe(ResourceLocation id,Ingredient input,int inputCount,ResourceLocation fluidId,int fluidAmount,
            ItemStack output,int duration,@Nullable ResourceLocation fluidOutputId,int fluidOutputAmount){
        this(id,input,inputCount,fluidId,fluidAmount,output,duration,fluidOutputId,fluidOutputAmount,
                fluidOutputId==null?Mode.FLUID_INPUT_COMPAT:Mode.THERMAL);
    }
    public CombinationOvenRecipe(ResourceLocation id,Ingredient input,int inputCount,@Nullable ResourceLocation fluidId,int fluidAmount,
            ItemStack output,int duration,@Nullable ResourceLocation fluidOutputId,int fluidOutputAmount,Mode mode){
        if(id==null||input==null||input==Ingredient.EMPTY||output==null||mode==null
                ||inputCount<1||inputCount>64||!output.isEmpty()&&output.getCount()>output.getMaxStackSize()||duration<1||duration>1_000_000
                ||fluidAmount<0||fluidAmount>24000||fluidOutputAmount<0||fluidOutputAmount>24000
                ||(fluidId==null)!=(fluidAmount==0)||(fluidOutputId==null)!=(fluidOutputAmount==0)
                ||mode==Mode.THERMAL&&fluidId!=null
                ||mode==Mode.FLUID_INPUT_COMPAT&&(fluidOutputId!=null||output.isEmpty())
                ||output.isEmpty()&&fluidOutputId==null)throw new IllegalArgumentException("Invalid combination oven recipe");
        this.id = id;
        this.input = input;
        this.inputCount = Math.max(1, inputCount);
        this.fluidId = fluidId;
        this.fluidAmount = Math.max(0, fluidAmount);
        this.output = output.copy();
        this.duration = Math.max(1, duration);
        this.fluidOutputId=fluidOutputId;this.fluidOutputAmount=fluidOutputAmount;
        this.mode=mode;
        if(fluidOutputId!=null&&(!BuiltInRegistries.FLUID.containsKey(fluidOutputId)||!CompressorRecipes.validFluid(BuiltInRegistries.FLUID.get(fluidOutputId))))throw new IllegalArgumentException("Pyrolysis requires a registered nonempty source-fluid coproduct");
    }
    public Mode getMode(){return mode;}
    public boolean isThermal(){return mode==Mode.THERMAL;}
    /** Retained public API: source roasting/coking is thermal even without a fluid output. */
    public boolean isPyrolysis(){return isThermal();}
    public boolean hasItemOutput(){return !output.isEmpty();}
    public boolean hasFluidOutput(){return fluidOutputId!=null;}
    public int getHeatRequired(){return isPyrolysis()?duration:0;}
    public @Nullable ResourceLocation getFluidOutputId(){return fluidOutputId;}
    public Fluid getFluidOutput(){return fluidOutputId==null?Fluids.EMPTY:BuiltInRegistries.FLUID.get(fluidOutputId);}
    public int getFluidOutputAmount(){return fluidOutputAmount;}

    public Ingredient getInput() {
        return input;
    }

    public int getInputCount() {
        return inputCount;
    }

    @Nullable
    public ResourceLocation getFluidId() {
        return fluidId;
    }

    /** Resolves the required fluid lazily (registries may not be fully populated at recipe-load time). */
    @NotNull
    public Fluid getFluid() {
        if (fluidId == null) return Fluids.EMPTY;
        Fluid f = BuiltInRegistries.FLUID.get(fluidId);
        return f != null ? f : Fluids.EMPTY;
    }

    public int getFluidAmount() {
        return fluidAmount;
    }

    public ItemStack getOutput() {
        return output.copy();
    }

    public int getDuration() {
        return duration;
    }

    public boolean matchesInput(ItemStack stack) {
        return input.test(stack);
    }

    public boolean matchesFluid(Fluid tankFluid) {
        if (fluidAmount <= 0 || fluidId == null) return true;
        return getFluid() == tankFluid;
    }

    @Override
    public boolean matches(@NotNull Container container, @NotNull Level level) {
        return input.test(container.getItem(0));
    }

    @Override
    public @NotNull ItemStack assemble(@NotNull Container container, @NotNull RegistryAccess registryAccess) {
        return output.copy();
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return true;
    }

    @Override
    public @NotNull ItemStack getResultItem(@NotNull RegistryAccess registryAccess) {
        return output.copy();
    }

    @Override
    public @NotNull ResourceLocation getId() {
        return id;
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public @NotNull RecipeSerializer<?> getSerializer() {
        return Serializer.INSTANCE;
    }

    @Override
    public @NotNull RecipeType<?> getType() {
        return Type.INSTANCE;
    }

    public static class Type implements RecipeType<CombinationOvenRecipe> {
        public static final Type INSTANCE = new Type();
        public static final String ID = "combination_oven";
    }

    public static class Serializer implements RecipeSerializer<CombinationOvenRecipe> {
        public static final Serializer INSTANCE = new Serializer();
        //? if fabric && < 1.21.1 {
        /*public static final ResourceLocation ID = new ResourceLocation(RefStrings.MODID, "combination_oven");
        *///?} else {
        public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(RefStrings.MODID, "combination_oven");
        //?}

        @Override
        public @NotNull CombinationOvenRecipe fromJson(@NotNull ResourceLocation recipeId, @NotNull JsonObject json) {
            Ingredient input = Ingredient.fromJson(json.get("ingredient"));
            int inputCount = GsonHelper.getAsInt(json, "count", 1);

            ResourceLocation fluidId = null;
            int fluidAmount = 0;
            if (json.has("fluid")) {
                JsonObject fluidObj = GsonHelper.getAsJsonObject(json, "fluid");
                fluidId = ResourceLocation.parse(GsonHelper.getAsString(fluidObj, "fluid"));
                fluidAmount = GsonHelper.getAsInt(fluidObj, "amount", 0);
            }

            ItemStack output = json.has("result")?ShapedRecipe.itemStackFromJson(GsonHelper.getAsJsonObject(json,"result")):ItemStack.EMPTY;
            ResourceLocation fluidOutputId=null;int fluidOutputAmount=0;
            if(json.has("fluid_output")){var fluid=GsonHelper.getAsJsonObject(json,"fluid_output");fluidOutputId=ResourceLocation.parse(GsonHelper.getAsString(fluid,"fluid"));fluidOutputAmount=GsonHelper.getAsInt(fluid,"amount");}
            Mode mode=json.has("mode")?Mode.parse(GsonHelper.getAsString(json,"mode")):
                    json.has("fluid_output")||json.has("heat")?Mode.THERMAL:Mode.FLUID_INPUT_COMPAT;
            int duration=mode==Mode.THERMAL?GsonHelper.getAsInt(json,"heat",20_000):GsonHelper.getAsInt(json,"duration",200);
            return new CombinationOvenRecipe(recipeId,input,inputCount,fluidId,fluidAmount,output,duration,fluidOutputId,fluidOutputAmount,mode);
        }

        @Override
        public @Nullable CombinationOvenRecipe fromNetwork(@NotNull ResourceLocation recipeId, @NotNull FriendlyByteBuf buf) {
            Ingredient input = Ingredient.fromNetwork(buf);
            int inputCount = buf.readVarInt();

            boolean hasFluid = buf.readBoolean();
            ResourceLocation fluidId = hasFluid ? buf.readResourceLocation() : null;
            int fluidAmount = buf.readVarInt();

            ItemStack output = buf.readItem();
            int duration = buf.readVarInt();

            ResourceLocation outputId=buf.readBoolean()?buf.readResourceLocation():null;int outputAmount=buf.readVarInt();
            Mode mode=Mode.parse(buf.readUtf(32));
            return new CombinationOvenRecipe(recipeId,input,inputCount,fluidId,fluidAmount,output,duration,outputId,outputAmount,mode);
        }

        @Override
        public void toNetwork(@NotNull FriendlyByteBuf buf, @NotNull CombinationOvenRecipe recipe) {
            recipe.input.toNetwork(buf);
            buf.writeVarInt(recipe.inputCount);

            buf.writeBoolean(recipe.fluidId != null);
            if (recipe.fluidId != null) {
                buf.writeResourceLocation(recipe.fluidId);
            }
            buf.writeVarInt(recipe.fluidAmount);

            buf.writeItem(recipe.output);
            buf.writeVarInt(recipe.duration);
            buf.writeBoolean(recipe.fluidOutputId!=null);if(recipe.fluidOutputId!=null)buf.writeResourceLocation(recipe.fluidOutputId);
            buf.writeVarInt(recipe.fluidOutputAmount);
            buf.writeUtf(recipe.mode.id(),32);
        }
    }
}
