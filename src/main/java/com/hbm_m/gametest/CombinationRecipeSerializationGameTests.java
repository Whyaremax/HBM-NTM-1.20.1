package com.hbm_m.gametest;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.recipe.CombinationOvenRecipe;
import io.netty.buffer.Unpooled;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Real registered-fluid and recipe-packet contracts, including absent outputs. */
@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class CombinationRecipeSerializationGameTests {
    private static ResourceLocation id(String path){return ResourceLocation.fromNamespaceAndPath("hbm_m",path);}
    @GameTest(template="empty",batch="combination_schema")
    public static void allThreeThermalOutputShapesRoundTripWithoutAirOrUnpaidDuration(GameTestHelper h){
        for(int shape=0;shape<3;shape++){
            var json=new JsonObject();json.addProperty("mode","thermal");json.addProperty("heat",20000);
            json.add("ingredient",Ingredient.of(Items.COAL).toJson());json.addProperty("count",2);
            if(shape!=1){var out=new JsonObject();out.addProperty("item","minecraft:charcoal");out.addProperty("count",3);json.add("result",out);}
            if(shape!=0){var out=new JsonObject();out.addProperty("fluid",BuiltInRegistries.FLUID.getKey(ModFluids.WOODOIL.getSource()).toString());out.addProperty("amount",100);json.add("fluid_output",out);}
            var recipe=CombinationOvenRecipe.Serializer.INSTANCE.fromJson(id("qa/shape_"+shape),json);
            h.assertTrue(recipe.isThermal()&&recipe.isPyrolysis()&&recipe.getMode()==CombinationOvenRecipe.Mode.THERMAL&&recipe.getHeatRequired()==20000&&recipe.getDuration()==20000&&recipe.getInputCount()==2,"Thermal mode/work was inferred from a missing output");
            h.assertTrue(recipe.hasItemOutput()==(shape!=1)&&recipe.hasFluidOutput()==(shape!=0)&&recipe.getFluidAmount()==0,"Optional output fabricated AIR/fluid or an input");
            var buffer=new FriendlyByteBuf(Unpooled.buffer());try{
                CombinationOvenRecipe.Serializer.INSTANCE.toNetwork(buffer,recipe);
                var copy=CombinationOvenRecipe.Serializer.INSTANCE.fromNetwork(recipe.getId(),buffer);
                h.assertTrue(buffer.readableBytes()==0&&copy.getMode()==recipe.getMode()&&copy.getInputCount()==2&&copy.getHeatRequired()==20000&&copy.hasItemOutput()==recipe.hasItemOutput()&&copy.hasFluidOutput()==recipe.hasFluidOutput()&&ItemStack.isSameItemSameTags(copy.getOutput(),recipe.getOutput())&&copy.getOutput().getCount()==recipe.getOutput().getCount()&&copy.getFluidOutputAmount()==recipe.getFluidOutputAmount(),"Recipe packet lost explicit mode/optional outputs/counts or left unread bytes");
            }finally{buffer.release();}
        }
        h.succeed();
    }
    @GameTest(template="empty",batch="combination_schema")
    public static void publishedCompatibilityAndDualOutputConstructorsKeepTheirMeaning(GameTestHelper h){
        var acid=BuiltInRegistries.FLUID.getKey(ModFluids.VITRIOL.getSource());
        var legacy=new CombinationOvenRecipe(id("qa/compat"),Ingredient.of(Items.COAL),1,acid,50,new ItemStack(Items.CHARCOAL),200);
        h.assertTrue(!legacy.isThermal()&&!legacy.isPyrolysis()&&legacy.getMode()==CombinationOvenRecipe.Mode.FLUID_INPUT_COMPAT&&legacy.getHeatRequired()==0&&legacy.getDuration()==200&&legacy.getFluidAmount()==50&&!legacy.hasFluidOutput(),"Published fluid-input constructor was reinterpreted as thermal");
        var output=BuiltInRegistries.FLUID.getKey(ModFluids.WOODOIL.getSource());
        var dual=new CombinationOvenRecipe(id("qa/dual"),Ingredient.of(Items.COAL),1,null,0,new ItemStack(Items.CHARCOAL),20000,output,100);
        h.assertTrue(dual.isThermal()&&dual.getHeatRequired()==20000&&dual.hasItemOutput()&&dual.hasFluidOutput(),"Published dual-output constructor changed");
        var oldJson=JsonParser.parseString("{\"ingredient\":{\"item\":\"minecraft:coal\"},\"result\":{\"item\":\"minecraft:charcoal\"},\"duration\":123}").getAsJsonObject();
        var old=CombinationOvenRecipe.Serializer.INSTANCE.fromJson(id("qa/old_json"),oldJson);
        h.assertTrue(old.getMode()==CombinationOvenRecipe.Mode.FLUID_INPUT_COMPAT&&old.getDuration()==123,"Legacy datapack compatibility was lost");h.succeed();
    }
    @GameTest(template="empty",batch="combination_schema")
    public static void malformedModesMixedInputsAndEmptyOrOverflowedOutputsAreRejected(GameTestHelper h){
        var fluid=BuiltInRegistries.FLUID.getKey(ModFluids.WOODOIL.getSource());var input=Ingredient.of(Items.COAL);var key=id("qa/invalid");
        h.assertTrue(invalid(()->new CombinationOvenRecipe(key,input,1,null,0,ItemStack.EMPTY,20000,null,0,CombinationOvenRecipe.Mode.THERMAL)),"An empty thermal reaction became free work");
        h.assertTrue(invalid(()->new CombinationOvenRecipe(key,input,1,fluid,10,new ItemStack(Items.CHARCOAL),20000,null,0,CombinationOvenRecipe.Mode.THERMAL)),"Thermal source accepted a compatibility fluid input");
        h.assertTrue(invalid(()->new CombinationOvenRecipe(key,input,1,null,0,ItemStack.EMPTY,200,fluid,100,CombinationOvenRecipe.Mode.FLUID_INPUT_COMPAT)),"A fluid-only reaction bypassed paid heat through compatibility mode");
        h.assertTrue(invalid(()->new CombinationOvenRecipe(key,input,1,null,0,ItemStack.EMPTY,20000,fluid,24001,CombinationOvenRecipe.Mode.THERMAL)),"Overcapacity coproduct accepted");
        var malformed=JsonParser.parseString("{\"mode\":\"future\",\"ingredient\":{\"item\":\"minecraft:coal\"},\"result\":{\"item\":\"minecraft:charcoal\"}}").getAsJsonObject();
        h.assertTrue(invalid(()->CombinationOvenRecipe.Serializer.INSTANCE.fromJson(key,malformed)),"Unknown mode silently became a fresh fixed-duration recipe");h.succeed();
    }
    private static boolean invalid(Runnable attempt){try{attempt.run();return false;}catch(IllegalArgumentException invalid){return true;}}
}
