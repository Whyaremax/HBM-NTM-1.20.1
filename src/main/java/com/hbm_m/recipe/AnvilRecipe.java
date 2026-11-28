package com.hbm_m.recipe;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

import org.jetbrains.annotations.Nullable;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.hbm_m.block.machines.anvils.AnvilTier;

import net.minecraft.core.RegistryAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;

public class AnvilRecipe implements Recipe<Container> {

    private final ResourceLocation id;
    private final ItemStack inputA;
    private final ItemStack inputB;
    private final boolean consumeA;
    private final boolean consumeB;
    private final List<ItemStack> inventoryInputs;
    private final List<InventoryRequirement> additionalRequirements;
    private final List<InventoryRequirement> inventoryRequirements;
    private final List<ResultEntry> outputs;
    private final ItemStack displayStack;
    private final AnvilTier requiredTier;
    @Nullable
    private final AnvilTier upperTier;
    @Nullable
    private final String blueprintPool;
    private final OverlayType overlay;

    public AnvilRecipe(ResourceLocation id, ItemStack inputA, ItemStack inputB,
                       List<ItemStack> inventoryInputs, List<ResultEntry> outputs,
                       AnvilTier requiredTier, @Nullable AnvilTier upperTier,
                       @Nullable String blueprintPool, OverlayType overlay, boolean consumeA, boolean consumeB) {
        this(id,inputA,inputB,inventoryInputs,outputs,requiredTier,upperTier,blueprintPool,overlay,consumeA,consumeB,List.of());
    }

    public AnvilRecipe(ResourceLocation id,ItemStack inputA,ItemStack inputB,List<ItemStack> inventoryInputs,
            List<ResultEntry> outputs,AnvilTier requiredTier,@Nullable AnvilTier upperTier,@Nullable String blueprintPool,
            OverlayType overlay,boolean consumeA,boolean consumeB,List<InventoryRequirement> additionalRequirements) {
        this.id = id;
        this.inputA = inputA == null ? ItemStack.EMPTY : inputA;
        this.inputB = inputB == null ? ItemStack.EMPTY : inputB;
        this.consumeA = consumeA;
        this.consumeB = consumeB;
        this.inventoryInputs = inventoryInputs.stream().filter(stack->!stack.isEmpty()).map(ItemStack::copy).toList();
        this.additionalRequirements=List.copyOf(additionalRequirements);
        var requirements=new ArrayList<InventoryRequirement>();
        for(var stack:this.inventoryInputs)requirements.add(InventoryRequirement.exact(stack));
        requirements.addAll(additionalRequirements);
        if(requirements.size()>128)throw new IllegalArgumentException("Too many anvil inventory requirements");
        this.inventoryRequirements=List.copyOf(requirements);
        if (outputs.isEmpty()) {
            throw new IllegalArgumentException("Anvil recipe " + id + " must define at least one output");
        }
        this.outputs = Collections.unmodifiableList(new ArrayList<>(outputs));
        this.displayStack = computeDisplayStack();
        this.requiredTier = requiredTier;
        this.upperTier = upperTier;
        this.blueprintPool = blueprintPool;
        this.overlay = overlay;
    }

    @Override
    public boolean matches(Container container, Level level) {
        if (container.getContainerSize() < 2) return false;

        if (!usesMachineInputs()) {
            return false;
        }
        return matches(container.getItem(0), container.getItem(1));
    }

    public boolean matches(ItemStack slotA, ItemStack slotB) {
        if (!usesMachineInputs()) {
            return false;
        }
        return matchesExact(slotA, slotB) || matchesExact(slotB, slotA);
    }

    private boolean matchesExact(ItemStack slotA, ItemStack slotB) {
        return matchesSmithingInput(slotA, inputA) &&
               matchesSmithingInput(slotB, inputB) &&
               slotA.getCount() >= inputA.getCount() &&
               slotB.getCount() >= inputB.getCount();
    }

    public static boolean matchesSmithingInput(ItemStack actual, ItemStack required) {
        if (required.getItem() instanceof com.hbm_m.item.special.HotForgingIngot && !required.hasTag()) {
            return actual.is(required.getItem()) && com.hbm_m.item.special.HotForgingIngot.canForge(actual);
        }
        return ItemStack.isSameItemSameTags(actual, required);
    }

    public boolean canCraftOn(AnvilTier tier) {
        int current = tier.getLegacyId();
        int min = this.requiredTier.getLegacyId();
        if (current < min) {
            return false;
        }
        if (upperTier != null) {
            return current <= upperTier.getLegacyId();
        }
        return true;
    }

    @Override
    public ItemStack assemble(Container container, RegistryAccess registryAccess) {
        if (usesMachineInputs() && container.getContainerSize() >= 2) {
            return assembleMachineOutput(container.getItem(0), container.getItem(1), registryAccess);
        }
        return getResultItem(registryAccess);
    }

    public ItemStack assembleMachineOutput(ItemStack a, ItemStack b, RegistryAccess registryAccess) {
        return com.hbm_m.item.special.HotForgingIngot.inheritHeat(getResultItem(registryAccess), a, b);
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return true;
    }

    @Override
    public ItemStack getResultItem(RegistryAccess registryAccess) {
        return outputs.get(0).stack().copy();
    }

    @Override
    public ResourceLocation getId() {
        return id;
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return Serializer.INSTANCE;
    }

    @Override
    public RecipeType<?> getType() {
        return Type.INSTANCE;
    }

    public ItemStack getInputA() { return inputA; }
    public ItemStack getInputB() { return inputB; }

    public boolean consumesA() { return consumeA; }
    public boolean consumesB() { return consumeB; }

    public List<ItemStack> getRequiredItems() {
        return inventoryInputs;
    }

    public List<ItemStack> getInventoryInputs() {
        return inventoryInputs;
    }

    /** All inventory bills. Legacy exact-stack APIs remain available unchanged. */
    public List<InventoryRequirement> getInventoryRequirements(){return inventoryRequirements;}

    private record InventoryBill(int[] available,int[] counts,boolean[][] matches){}
    private InventoryBill inventoryBill(Container inventory){
        int[] available=new int[inventory.getContainerSize()],counts=new int[inventoryRequirements.size()];
        boolean[][] matches=new boolean[available.length][counts.length];
        for(int req=0;req<counts.length;req++)counts[req]=inventoryRequirements.get(req).count();
        for(int slot=0;slot<available.length;slot++){var stack=inventory.getItem(slot);available[slot]=stack.isEmpty()?0:stack.getCount();
            for(int req=0;req<counts.length;req++)matches[slot][req]=inventoryRequirements.get(req).matches(stack);}
        return new InventoryBill(available,counts,matches);
    }
    public int maxInventoryCrafts(Container inventory,int upper){var bill=inventoryBill(inventory);return InventoryRequirementAllocator.maxCrafts(bill.available(),bill.counts(),bill.matches(),upper);}
    public int[] planInventory(Container inventory,int crafts){var bill=inventoryBill(inventory);return InventoryRequirementAllocator.plan(bill.available(),bill.counts(),bill.matches(),crafts);}

    public static final class InventoryRequirement {
        private final Ingredient ingredient;
        private final int count;
        private final @Nullable ItemStack exact;
        public InventoryRequirement(Ingredient ingredient,int count){this(ingredient,count,null);}
        private InventoryRequirement(Ingredient ingredient,int count,@Nullable ItemStack exact){
            if(ingredient==null||ingredient==Ingredient.EMPTY||count<1||count>1_000_000)throw new IllegalArgumentException("Invalid anvil requirement");
            this.ingredient=ingredient;this.count=count;this.exact=exact==null?null:exact.copyWithCount(1);
        }
        public static InventoryRequirement exact(ItemStack stack){return new InventoryRequirement(Ingredient.of(stack.copyWithCount(1)),stack.getCount(),stack);}
        public Ingredient ingredient(){return ingredient;}
        public int count(){return count;}
        public ItemStack exactStack(){return exact==null?ItemStack.EMPTY:exact.copyWithCount(count);}
        public boolean matches(ItemStack stack){return !stack.isEmpty()&&(exact==null?ingredient.test(stack):
                exact.hasTag()?ItemStack.isSameItemSameTags(exact,stack):stack.is(exact.getItem()));}
        public List<ItemStack> displayStacks(){return exact!=null?List.of(exact.copyWithCount(count)):
                java.util.Arrays.stream(ingredient.getItems()).map(stack->stack.copyWithCount(count)).toList();}
    }

    public List<ResultEntry> getOutputs() {
        return outputs;
    }

    public AnvilTier getRequiredTier() {
        return requiredTier;
    }

    @Nullable
    public String getBlueprintPool() {
        return blueprintPool;
    }

    public boolean requiresBlueprint() {
        return blueprintPool != null && !blueprintPool.isEmpty();
    }

    public OverlayType getOverlay() {
        return overlay;
    }

    public ItemStack getDisplayStack() {
        return displayStack.copy();
    }

    public boolean usesMachineInputs() {
        return !inputA.isEmpty() || !inputB.isEmpty();
    }

    public boolean isRecycling() {
        return overlay == OverlayType.RECYCLING;
    }
    

    // Возвращает входной предмет для отображения иконки при разборке

    public ItemStack getRecyclingInputStack() {
        if (!isRecycling()) {
            return ItemStack.EMPTY;
        }
        
        // Приоритет: inventoryInputs > inputA > inputB
        if (!inventoryInputs.isEmpty()) {
            return inventoryInputs.get(0).copy();
        }
        
        if (!inputA.isEmpty()) {
            return inputA.copy();
        }
        
        if (!inputB.isEmpty()) {
            return inputB.copy();
        }
        
        return ItemStack.EMPTY;
    }

    private ItemStack computeDisplayStack() {
        if (overlay == OverlayType.RECYCLING) {
            if (!inventoryInputs.isEmpty()) {
                return inventoryInputs.get(0).copy();
            }
            if (!inputA.isEmpty()) {
                return inputA.copy();
            }
        }
        if (!outputs.isEmpty()) {
            return outputs.get(0).stack().copy();
        }
        return ItemStack.EMPTY;
    }

    public record ResultEntry(ItemStack stack, float chance) { }

    public static class Type implements RecipeType<AnvilRecipe> {
        public static final Type INSTANCE = new Type();
        public static final String ID = "anvil";
    }

    public static class Serializer implements RecipeSerializer<AnvilRecipe> {
        public static final Serializer INSTANCE = new Serializer();

        @Override
        public AnvilRecipe fromJson(ResourceLocation id, JsonObject json) {
            ItemStack inputA = json.has("input_a")
                    ? itemStackFromJson(GsonHelper.getAsJsonObject(json, "input_a"))
                    : ItemStack.EMPTY;
            ItemStack inputB = json.has("input_b")
                    ? itemStackFromJson(GsonHelper.getAsJsonObject(json, "input_b"))
                    : ItemStack.EMPTY;

            boolean consumeA = GsonHelper.getAsBoolean(json, "consume_a", true);
            boolean consumeB = GsonHelper.getAsBoolean(json, "consume_b", true);

            List<ItemStack> inventoryInputs = new ArrayList<>();
            if (json.has("required_items")) {
                JsonArray reqArray = GsonHelper.getAsJsonArray(json, "required_items");
                reqArray.forEach(element -> inventoryInputs.add(itemStackFromJson(element.getAsJsonObject())));
            }
            if (json.has("inventory_inputs")) {
                JsonArray reqArray = GsonHelper.getAsJsonArray(json, "inventory_inputs");
                reqArray.forEach(element -> inventoryInputs.add(itemStackFromJson(element.getAsJsonObject())));
            }
            List<InventoryRequirement> extra=new ArrayList<>();
            if(json.has("requirements"))for(var element:GsonHelper.getAsJsonArray(json,"requirements")){
                var requirement=GsonHelper.convertToJsonObject(element,"anvil requirement");
                extra.add(new InventoryRequirement(Ingredient.fromJson(requirement.get("ingredient")),GsonHelper.getAsInt(requirement,"count",1)));
            }

            List<ResultEntry> outputs = new ArrayList<>();
            if (json.has("outputs")) {
                JsonArray outArray = GsonHelper.getAsJsonArray(json, "outputs");
                outArray.forEach(element -> outputs.add(outputFromJson(element.getAsJsonObject())));
            } else if (json.has("output")) {
                ItemStack output = itemStackFromJson(GsonHelper.getAsJsonObject(json, "output"));
                float chance = Mth.clamp(GsonHelper.getAsFloat(json, "output_chance", 1.0F), 0.0F, 1.0F);
                outputs.add(new ResultEntry(output, chance));
            }

            String tierName = GsonHelper.getAsString(json, "tier", "iron");
            AnvilTier tier = AnvilTier.valueOf(tierName.toUpperCase(Locale.ROOT));
            AnvilTier upper = null;
            if (json.has("tier_upper")) {
                upper = AnvilTier.valueOf(GsonHelper.getAsString(json, "tier_upper").toUpperCase(Locale.ROOT));
            }
            String blueprintPool = GsonHelper.getAsString(json, "blueprint_pool", null);
            OverlayType overlay = OverlayType.byName(GsonHelper.getAsString(json, "overlay", "none"));

            return new AnvilRecipe(id, inputA, inputB, inventoryInputs, outputs, tier, upper, blueprintPool, overlay, consumeA, consumeB,extra);
        }

        @Override
        public AnvilRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buffer) {
            ItemStack inputA = buffer.readItem();
            ItemStack inputB = buffer.readItem();

            boolean consumeA = buffer.readBoolean();
            boolean consumeB = buffer.readBoolean();

            int size = buffer.readInt();
            if(size<0||size>128)throw new IllegalArgumentException("Invalid anvil inventory bill length");
            List<ItemStack> inventoryInputs = new ArrayList<>();
            for (int i = 0; i < size; i++) {
                var stack=buffer.readItem();int count=buffer.readVarInt();
                if(stack.isEmpty()||count<1||count>1_000_000)throw new IllegalArgumentException("Invalid anvil exact bill");
                inventoryInputs.add(stack.copyWithCount(count));
            }

            int outputsSize = buffer.readInt();
            List<ResultEntry> outputs = new ArrayList<>();
            for (int i = 0; i < outputsSize; i++) {
                ItemStack stack = buffer.readItem();
                float chance = buffer.readFloat();
                outputs.add(new ResultEntry(stack, chance));
            }

            AnvilTier tier = AnvilTier.values()[buffer.readVarInt()];
            AnvilTier upper = null;
            int upperVal = buffer.readVarInt();
            if (upperVal >= 0 && upperVal < AnvilTier.values().length) {
                upper = AnvilTier.values()[upperVal];
            }
            String blueprintPool = buffer.readBoolean() ? buffer.readUtf() : null;
            OverlayType overlay = OverlayType.values()[buffer.readVarInt()];
            int extras=buffer.readVarInt();if(extras<0||extras>128)throw new IllegalArgumentException("Invalid anvil tagged bill length");
            var extra=new ArrayList<InventoryRequirement>();
            for(int i=0;i<extras;i++){
                if(buffer.readBoolean()){var stack=buffer.readItem();int count=buffer.readVarInt();if(stack.isEmpty())throw new IllegalArgumentException("Empty exact requirement");extra.add(InventoryRequirement.exact(stack.copyWithCount(count)));}
                else extra.add(new InventoryRequirement(Ingredient.fromNetwork(buffer),buffer.readVarInt()));
            }
            return new AnvilRecipe(id, inputA, inputB, inventoryInputs, outputs, tier, upper, blueprintPool, overlay, consumeA, consumeB,extra);
        }

        @Override
        public void toNetwork(FriendlyByteBuf buffer, AnvilRecipe recipe) {
            buffer.writeItem(recipe.inputA);
            buffer.writeItem(recipe.inputB);

            buffer.writeBoolean(recipe.consumeA);
            buffer.writeBoolean(recipe.consumeB);

            buffer.writeInt(recipe.inventoryInputs.size());
            for (ItemStack item : recipe.inventoryInputs) {
                buffer.writeItem(item.copyWithCount(1));buffer.writeVarInt(item.getCount());
            }

            buffer.writeInt(recipe.outputs.size());
            for (ResultEntry entry : recipe.outputs) {
                buffer.writeItem(entry.stack());
                buffer.writeFloat(entry.chance());
            }

            buffer.writeVarInt(recipe.requiredTier.ordinal());
            buffer.writeVarInt(recipe.upperTier != null ? recipe.upperTier.ordinal() : -1);
            if (recipe.blueprintPool != null) {
                buffer.writeBoolean(true);
                buffer.writeUtf(recipe.blueprintPool);
            } else {
                buffer.writeBoolean(false);
            }
            buffer.writeVarInt(recipe.overlay.ordinal());
            buffer.writeVarInt(recipe.additionalRequirements.size());
            for(var requirement:recipe.additionalRequirements){var exact=requirement.exactStack();buffer.writeBoolean(!exact.isEmpty());
                if(!exact.isEmpty()){buffer.writeItem(exact.copyWithCount(1));buffer.writeVarInt(requirement.count());}
                else{requirement.ingredient().toNetwork(buffer);buffer.writeVarInt(requirement.count());}}
        }

        private static ItemStack itemStackFromJson(JsonObject object) {
            return ShapedRecipe.itemStackFromJson(object);
        }

        private static ResultEntry outputFromJson(JsonObject object) {
            ItemStack stack = itemStackFromJson(object);
            float chance = 1.0F;
            if (object.has("chance")) {
                chance = Mth.clamp(GsonHelper.getAsFloat(object, "chance"), 0.0F, 1.0F);
            }
            return new ResultEntry(stack, chance);
        }
    }

    public enum OverlayType {
        NONE,
        CONSTRUCTION,
        RECYCLING,
        SMITHING;

        private static OverlayType byName(String name) {
            for (OverlayType type : values()) {
                if (type.name().equalsIgnoreCase(name)) {
                    return type;
                }
            }
            return NONE;
        }
    }
}
