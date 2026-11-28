package com.hbm_m.recipe;

import com.google.gson.JsonObject;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.liquids.FluidIdentifierItem;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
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

/** One dissolved source, deterministic weighted separation driven by an external FEL pulse. */
public final class SilexRecipe implements Recipe<SimpleContainer> {
    public static final int DURATION=100,PRIME=137,MAX_FILL=16000;
    public record WeightedOutput(ItemStack stack,int weight){
        public WeightedOutput {if(stack!=null)stack=stack.copy();}
        @Override public ItemStack stack(){return stack==null?null:stack.copy();}
    }
    private final ResourceLocation id,fluidInput;
    private final Ingredient itemInput;
    private final int dissolvedAmount,consumedAmount,totalWeight;
    private final SilexWavelength wavelength;
    private final List<WeightedOutput> outputs;
    public SilexRecipe(ResourceLocation id,Ingredient itemInput,@Nullable ResourceLocation fluidInput,int dissolvedAmount,int consumedAmount,SilexWavelength wavelength,List<WeightedOutput> outputs){
        boolean solid=itemInput!=null&&itemInput!=Ingredient.EMPTY;
        if(id==null||solid==(fluidInput!=null)||dissolvedAmount<=0||dissolvedAmount>MAX_FILL||consumedAmount<=0||consumedAmount>MAX_FILL||wavelength==null||wavelength==SilexWavelength.NULL||outputs==null||outputs.isEmpty()||outputs.size()>7)
            throw new IllegalArgumentException("Invalid SILEX recipe envelope: "+id);
        if(fluidInput!=null&&(!BuiltInRegistries.FLUID.containsKey(fluidInput)||BuiltInRegistries.FLUID.get(fluidInput)==Fluids.EMPTY||fluidInput.getPath().equals("none")))throw new IllegalArgumentException("Unknown SILEX feed: "+fluidInput);
        int sum=0;for(var output:outputs){if(output==null||output.stack()==null||output.stack().isEmpty()||output.stack().getCount()>output.stack().getMaxStackSize()||output.weight()<=0||output.weight()>1_000_000-sum)throw new IllegalArgumentException("Invalid SILEX weighted output: "+id);sum+=output.weight();}
        if(sum%PRIME==0)throw new IllegalArgumentException("SILEX weights cannot share factor137 with cursor: "+id);
        this.id=id;this.itemInput=solid?itemInput:Ingredient.EMPTY;this.fluidInput=fluidInput;this.dissolvedAmount=dissolvedAmount;this.consumedAmount=consumedAmount;this.wavelength=wavelength;this.totalWeight=sum;
        this.outputs=outputs.stream().map(output->new WeightedOutput(output.stack().copy(),output.weight())).toList();
    }
    public Ingredient getItemInput(){return itemInput;}
    public @Nullable ResourceLocation getFluidInput(){return fluidInput;}
    public int getDissolvedAmount(){return dissolvedAmount;}
    public int getConsumedAmount(){return consumedAmount;}
    public SilexWavelength getWavelength(){return wavelength;}
    public List<WeightedOutput> getOutputs(){return outputs;}
    public int getTotalWeight(){return totalWeight;}
    public int getDuration(){return DURATION;}
    public int getPowerConsumption(){return 0;}
    public ItemStack outputAt(long cursor){int roll=(int)Math.floorMod(cursor,totalWeight),weight=0;for(var output:outputs){weight+=output.weight();if(roll<weight)return output.stack().copy();}throw new IllegalStateException("Invalid SILEX weight sum");}
    public ItemStack getInputIcon(){if(fluidInput==null){var variants=itemInput.getItems();return variants.length==0?ItemStack.EMPTY:variants[0].copy();}var icon=new ItemStack(ModItems.FLUID_IDENTIFIER.get());FluidIdentifierItem.setType(icon,BuiltInRegistries.FLUID.get(fluidInput),true);return icon;}
    @Override public ResourceLocation getId(){return id;}
    @Override public RecipeSerializer<?> getSerializer(){return Serializer.INSTANCE;}
    @Override public RecipeType<?> getType(){return Type.INSTANCE;}
    @Override public boolean isSpecial(){return true;}
    @Override public boolean matches(SimpleContainer inventory,Level level){return false;}
    @Override public ItemStack assemble(SimpleContainer inventory,RegistryAccess registries){return ItemStack.EMPTY;}
    @Override public boolean canCraftInDimensions(int x,int y){return true;}
    @Override public ItemStack getResultItem(RegistryAccess registries){return outputs.get(0).stack().copy();}
    @Override public NonNullList<Ingredient> getIngredients(){var list=NonNullList.<Ingredient>create();if(fluidInput==null)list.add(itemInput);return list;}
    public static final class Type implements RecipeType<SilexRecipe>{public static final Type INSTANCE=new Type();public static final String ID="silex";}
    public static final class Serializer implements RecipeSerializer<SilexRecipe>{
        public static final Serializer INSTANCE=new Serializer();
        public static final ResourceLocation ID=ResourceLocation.fromNamespaceAndPath("hbm_m","silex");
        @Override public SilexRecipe fromJson(ResourceLocation id,JsonObject json){
            Ingredient item=Ingredient.EMPTY;
            if(json.has("item_inputs")){var inputs=GsonHelper.getAsJsonArray(json,"item_inputs");if(inputs.size()!=1)throw new IllegalArgumentException("SILEX requires exactly one item input");var obj=inputs.get(0).getAsJsonObject();if(GsonHelper.getAsInt(obj,"count",1)!=1)throw new IllegalArgumentException("SILEX dissolves one source item");var value=obj.deepCopy();value.remove("count");item=Ingredient.fromJson(obj.has("items")?obj.get("items"):value);}
            ResourceLocation fluid=json.has("fluid_input")?ResourceLocation.parse(GsonHelper.getAsString(json,"fluid_input")):null;
            var outputs=new ArrayList<WeightedOutput>();var array=GsonHelper.getAsJsonArray(json,"outputs");if(array.size()>7)throw new IllegalArgumentException("Oversized SILEX outputs");
            for(var element:array){var output=element.getAsJsonObject();outputs.add(new WeightedOutput(ShapedRecipe.itemStackFromJson(output),GsonHelper.getAsInt(output,"weight")));}
            return new SilexRecipe(id,item,fluid,GsonHelper.getAsInt(json,"dissolved_amount"),GsonHelper.getAsInt(json,"consumed_amount"),SilexWavelength.parse(GsonHelper.getAsString(json,"wavelength")),outputs);
        }
        @Override public SilexRecipe fromNetwork(ResourceLocation id,FriendlyByteBuf buffer){
            Ingredient item=buffer.readBoolean()?Ingredient.fromNetwork(buffer):Ingredient.EMPTY;ResourceLocation fluid=buffer.readBoolean()?buffer.readResourceLocation():null;
            int dissolved=buffer.readVarInt(),consumed=buffer.readVarInt();SilexWavelength wavelength=buffer.readEnum(SilexWavelength.class);int count=buffer.readVarInt();if(count<1||count>7)throw new IllegalArgumentException("Invalid SILEX output count");var outputs=new ArrayList<WeightedOutput>();for(int i=0;i<count;i++)outputs.add(new WeightedOutput(buffer.readItem(),buffer.readVarInt()));return new SilexRecipe(id,item,fluid,dissolved,consumed,wavelength,outputs);
        }
        @Override public void toNetwork(FriendlyByteBuf buffer,SilexRecipe recipe){buffer.writeBoolean(recipe.fluidInput==null);if(recipe.fluidInput==null)recipe.itemInput.toNetwork(buffer);buffer.writeBoolean(recipe.fluidInput!=null);if(recipe.fluidInput!=null)buffer.writeResourceLocation(recipe.fluidInput);buffer.writeVarInt(recipe.dissolvedAmount);buffer.writeVarInt(recipe.consumedAmount);buffer.writeEnum(recipe.wavelength);buffer.writeVarInt(recipe.outputs.size());for(var output:recipe.outputs){buffer.writeItem(output.stack());buffer.writeVarInt(output.weight());}}
    }
}
