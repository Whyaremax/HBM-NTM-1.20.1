package com.hbm_m.recipe;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.liquids.FluidIdentifierItem;
import dev.architectury.fluid.FluidStack;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluids;
import org.jetbrains.annotations.Nullable;
import net.minecraftforge.common.crafting.conditions.ICondition;

/** Original PUREX envelope: three item/fluid inputs, six coproducts, one fluid output. */
public final class PurexRecipe implements Recipe<SimpleContainer> {
    public record CountedIngredient(Ingredient ingredient, int count) { }
    public record FluidIngredient(ResourceLocation fluidId, int amount) { }
    private final ResourceLocation id;
    private final List<CountedIngredient> itemInputs;
    private final List<FluidIngredient> fluidInputs;
    private final List<ItemStack> itemOutputs;
    private final List<FluidStack> fluidOutputs;
    private final int duration, power;
    private final ItemStack iconItem;
    private final ResourceLocation iconFluid;
    private final String blueprintPool;

    public PurexRecipe(ResourceLocation id, List<CountedIngredient> itemInputs, List<FluidIngredient> fluidInputs,
            List<ItemStack> itemOutputs, List<FluidStack> fluidOutputs, int duration, int power,
            @Nullable ItemStack iconItem, @Nullable ResourceLocation iconFluid, @Nullable String blueprintPool) {
        if (id == null || itemInputs == null || fluidInputs == null || itemOutputs == null || fluidOutputs == null
                || itemInputs.size() > 3 || fluidInputs.size() > 3 || itemOutputs.size() > 6 || fluidOutputs.size() > 1
                || itemInputs.isEmpty() && fluidInputs.isEmpty() || itemOutputs.isEmpty() && fluidOutputs.isEmpty()
                || duration <= 0 || power <= 0) throw new IllegalArgumentException("Invalid PUREX recipe envelope: " + id);
        for (var input : itemInputs) if (input == null || input.ingredient() == null || input.count() <= 0 || input.count() > 64)
            throw new IllegalArgumentException("Invalid PUREX counted ingredient: " + id);
        for (var input : fluidInputs) if (input == null || !validFluid(input.fluidId()) || input.amount() <= 0 || input.amount() > 24000)
            throw new IllegalArgumentException("Invalid PUREX fluid input: " + id);
        for (var output : itemOutputs) if (output == null || output.isEmpty() || output.getCount() > output.getMaxStackSize())
            throw new IllegalArgumentException("Invalid PUREX item coproduct: " + id);
        for (var output : fluidOutputs) if (output == null || output.isEmpty() || !validFluid(BuiltInRegistries.FLUID.getKey(output.getFluid()))
                || output.getAmount() > 24000) throw new IllegalArgumentException("Invalid PUREX fluid coproduct: " + id);
        if (blueprintPool != null && blueprintPool.length() > 256) throw new IllegalArgumentException("Oversized PUREX blueprint pool");
        this.id = id; this.itemInputs = List.copyOf(itemInputs); this.fluidInputs = List.copyOf(fluidInputs);
        this.itemOutputs = itemOutputs.stream().map(ItemStack::copy).toList();
        this.fluidOutputs = fluidOutputs.stream().map(f -> FluidStack.create(f.getFluid(), f.getAmount())).toList();
        this.duration = duration; this.power = power; this.iconItem = iconItem == null ? ItemStack.EMPTY : iconItem.copy();
        this.iconFluid = iconFluid; this.blueprintPool = blueprintPool;
    }
    private static boolean validFluid(ResourceLocation id) {
        return id != null && BuiltInRegistries.FLUID.containsKey(id) && BuiltInRegistries.FLUID.get(id) != Fluids.EMPTY
                && !id.equals(ResourceLocation.fromNamespaceAndPath("hbm_m", "none"));
    }
    public List<CountedIngredient> getItemInputs() { return itemInputs; }
    public List<FluidIngredient> getFluidInputs() { return fluidInputs; }
    public List<ItemStack> getItemOutputs() { return itemOutputs; }
    public List<FluidStack> getFluidOutputs() { return fluidOutputs; }
    public int getDuration() { return duration; }
    public int getPowerConsumption() { return power; }
    public String getBlueprintPool() { return blueprintPool; }
    public boolean requiresBlueprint() { return blueprintPool != null && !blueprintPool.isEmpty(); }
    @Override public ResourceLocation getId() { return id; }
    @Override public RecipeSerializer<?> getSerializer() { return Serializer.INSTANCE; }
    @Override public RecipeType<?> getType() { return Type.INSTANCE; }
    @Override public boolean isSpecial() { return true; }
    @Override public boolean matches(SimpleContainer container, Level level) { return false; }
    @Override public ItemStack assemble(SimpleContainer container, RegistryAccess registries) { return ItemStack.EMPTY; }
    @Override public boolean canCraftInDimensions(int x, int y) { return true; }
    @Override public ItemStack getResultItem(RegistryAccess registries) {
        if (!iconItem.isEmpty()) return iconItem.copy();
        if (iconFluid != null && validFluid(iconFluid)) {
            var icon = new ItemStack(ModItems.FLUID_IDENTIFIER.get()); FluidIdentifierItem.setType(icon, BuiltInRegistries.FLUID.get(iconFluid), true); return icon;
        }
        if (!itemOutputs.isEmpty()) return itemOutputs.get(0).copy();
        var icon = new ItemStack(ModItems.FLUID_IDENTIFIER.get()); FluidIdentifierItem.setType(icon, fluidOutputs.get(0).getFluid(), true); return icon;
    }
    @Override public NonNullList<Ingredient> getIngredients() {
        var inputs = NonNullList.<Ingredient>create();
        for (var counted : itemInputs) for (int i = 0; i < counted.count(); i++) inputs.add(counted.ingredient());
        return inputs;
    }
    public static final class Type implements RecipeType<PurexRecipe> {
        public static final Type INSTANCE = new Type(); public static final String ID = "purex";
    }
    public static final class Serializer implements RecipeSerializer<PurexRecipe> {
        public static final Serializer INSTANCE = new Serializer();
        public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath("hbm_m", "purex");
        private static JsonArray array(JsonObject json, String name, int maximum) {
            JsonArray result = json.has(name) ? GsonHelper.getAsJsonArray(json, name) : new JsonArray();
            if (result.size() > maximum) throw new IllegalArgumentException("Too many PUREX " + name);
            return result;
        }
        @Override public PurexRecipe fromJson(ResourceLocation id, JsonObject json) {
            return fromJson(id,json,ICondition.IContext.EMPTY);
        }
        /** Tags come from Forge's pending reload context, not the previous world's bound registry tags. */
        @Override public PurexRecipe fromJson(ResourceLocation id, JsonObject json, ICondition.IContext context) {
            var items = new ArrayList<CountedIngredient>(); var fluids = new ArrayList<FluidIngredient>();
            var outputs = new ArrayList<ItemStack>(); var fluidOutputs = new ArrayList<FluidStack>();
            for (var element : array(json, "item_inputs", 3)) {
                JsonObject input = element.getAsJsonObject(); var ingredient = input.deepCopy(); ingredient.remove("count");
                items.add(new CountedIngredient(Ingredient.fromJson(input.has("items") ? input.get("items") : ingredient), GsonHelper.getAsInt(input, "count", 1)));
            }
            for (var element : array(json, "fluid_inputs", 3)) {
                var input = element.getAsJsonObject(); fluids.add(new FluidIngredient(ResourceLocation.parse(GsonHelper.getAsString(input, "fluid")), GsonHelper.getAsInt(input, "amount")));
            }
            for (var element : array(json, "item_outputs", 6)) {
                var output=element.getAsJsonObject();
                if(!output.has("output_tag")){outputs.add(ShapedRecipe.itemStackFromJson(output));continue;}
                for(var key:output.keySet())if(!key.equals("output_tag")&&!key.equals("count"))
                    throw new IllegalArgumentException("Unknown PUREX tagged output field: "+key);
                var tag=TagKey.create(Registries.ITEM,ResourceLocation.parse(GsonHelper.getAsString(output,"output_tag")));
                int amount=GsonHelper.getAsInt(output,"count",1);
                if(amount<=0||amount>64)throw new IllegalArgumentException("Invalid PUREX tagged output count");
                var selected=context.getTag(tag).stream().map(holder->holder.value())
                        .filter(item->item!=net.minecraft.world.item.Items.AIR&&BuiltInRegistries.ITEM.containsKey(BuiltInRegistries.ITEM.getKey(item)))
                        .sorted(java.util.Comparator.comparing(item->BuiltInRegistries.ITEM.getKey(item).toString()))
                        .findFirst().orElseThrow(()->new IllegalArgumentException("Empty PUREX output tag requires a tag-present recipe condition: "+tag.location()));
                var stack=new ItemStack(selected,amount);
                if(amount>stack.getMaxStackSize())throw new IllegalArgumentException("PUREX tagged output exceeds item stack limit");
                outputs.add(stack);
            }
            for (var element : array(json, "fluid_outputs", 1)) {
                var output = element.getAsJsonObject(); var fluid = ResourceLocation.parse(GsonHelper.getAsString(output, "fluid"));
                if (!validFluid(fluid)) throw new IllegalArgumentException("Unknown PUREX output fluid " + fluid);
                fluidOutputs.add(FluidStack.create(BuiltInRegistries.FLUID.get(fluid), GsonHelper.getAsInt(output, "amount")));
            }
            ItemStack icon = json.has("icon_item") ? ShapedRecipe.itemStackFromJson(GsonHelper.getAsJsonObject(json, "icon_item")) : ItemStack.EMPTY;
            ResourceLocation iconFluid = json.has("icon_fluid") ? ResourceLocation.parse(GsonHelper.getAsString(json, "icon_fluid")) : null;
            return new PurexRecipe(id, items, fluids, outputs, fluidOutputs, GsonHelper.getAsInt(json, "duration", 100), GsonHelper.getAsInt(json, "power", 2500),
                    icon, iconFluid, GsonHelper.getAsString(json, "blueprint_pool", null));
        }
        private static int count(FriendlyByteBuf buffer, int max) {
            int count = buffer.readVarInt(); if (count < 0 || count > max) throw new IllegalArgumentException("Invalid network PUREX list length"); return count;
        }
        @Override public PurexRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buffer) {
            int duration = buffer.readVarInt(), power = buffer.readVarInt();
            String pool = buffer.readBoolean() ? buffer.readUtf(256) : null;
            ItemStack icon = buffer.readBoolean() ? buffer.readItem() : ItemStack.EMPTY;
            ResourceLocation iconFluid = buffer.readBoolean() ? buffer.readResourceLocation() : null;
            var items = new ArrayList<CountedIngredient>(); var fluids = new ArrayList<FluidIngredient>();
            var outputs = new ArrayList<ItemStack>(); var fluidOutputs = new ArrayList<FluidStack>();
            int size = count(buffer, 3); for (int i = 0; i < size; i++) items.add(new CountedIngredient(Ingredient.fromNetwork(buffer), buffer.readVarInt()));
            size = count(buffer, 3); for (int i = 0; i < size; i++) fluids.add(new FluidIngredient(buffer.readResourceLocation(), buffer.readVarInt()));
            size = count(buffer, 6); for (int i = 0; i < size; i++) outputs.add(buffer.readItem());
            size = count(buffer, 1); for (int i = 0; i < size; i++) fluidOutputs.add(FluidStack.create(BuiltInRegistries.FLUID.get(buffer.readResourceLocation()), buffer.readVarLong()));
            return new PurexRecipe(id, items, fluids, outputs, fluidOutputs, duration, power, icon, iconFluid, pool);
        }
        @Override public void toNetwork(FriendlyByteBuf buffer, PurexRecipe recipe) {
            buffer.writeVarInt(recipe.duration); buffer.writeVarInt(recipe.power); buffer.writeBoolean(recipe.blueprintPool != null);
            if (recipe.blueprintPool != null) buffer.writeUtf(recipe.blueprintPool, 256);
            buffer.writeBoolean(!recipe.iconItem.isEmpty()); if (!recipe.iconItem.isEmpty()) buffer.writeItem(recipe.iconItem);
            buffer.writeBoolean(recipe.iconFluid != null); if (recipe.iconFluid != null) buffer.writeResourceLocation(recipe.iconFluid);
            buffer.writeVarInt(recipe.itemInputs.size()); for (var item : recipe.itemInputs) { item.ingredient().toNetwork(buffer); buffer.writeVarInt(item.count()); }
            buffer.writeVarInt(recipe.fluidInputs.size()); for (var fluid : recipe.fluidInputs) { buffer.writeResourceLocation(fluid.fluidId()); buffer.writeVarInt(fluid.amount()); }
            buffer.writeVarInt(recipe.itemOutputs.size()); for (var output : recipe.itemOutputs) buffer.writeItem(output);
            buffer.writeVarInt(recipe.fluidOutputs.size()); for (var output : recipe.fluidOutputs) { buffer.writeResourceLocation(BuiltInRegistries.FLUID.getKey(output.getFluid())); buffer.writeVarLong(output.getAmount()); }
        }
    }
}
