package com.hbm_m.datagen.recipes;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.datagen.recipes.custom.AssemblerRecipeBuilder;
import com.hbm_m.datagen.recipes.custom.ChemicalPlantRecipeBuilder;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.industrial.WatzFuelDefinition;
import com.hbm_m.item.industrial.WatzPelletItem;
import com.hbm_m.item.industrial.WatzPellets;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.recipe.PurexRecipe;
import com.hbm_m.recipe.AnvilRecipe;
import com.hbm_m.recipe.ArcFurnaceRecipe;
import java.util.function.Consumer;
import net.minecraft.advancements.critereon.InventoryChangeTrigger;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;

/** Original WATZ bills. Form substitutions preserve metal mass, not merely old form names. */
public final class WatzRecipes {
    private WatzRecipes(){}
    private static ResourceLocation id(String path){return ResourceLocation.fromNamespaceAndPath("hbm_m",path);}
    private static TagKey<Item> tag(String path){return TagKey.create(Registries.ITEM,ResourceLocation.fromNamespaceAndPath("forge",path));}
    private static Item ingot(ModIngots material){return ModItems.getIngot(material).get();}
    public static void generate(Consumer<FinishedRecipe> out){
        // Original AssemblyMachineRecipes616/620: cast plates were3ingots;
        // current foundry plates are2. The6steel/12copper-ingot bill is unchanged.
        AssemblerRecipeBuilder.assemblerRecipe(new ItemStack(ModBlocks.WATZ_ELEMENT.get(),3),200,100)
                .addIngredient(ModItems.PLATE_CAST_STEEL.get(),3).addIngredient(Ingredient.of(tag("ingots/zirconium")),2)
                .addIngredient(Ingredient.of(tag("ingots/saturnite")),2)
                .addIngredient(Ingredient.of(ingot(ModIngots.PVC),ingot(ModIngots.POLYMER_COMPOSITE)),4).save(out,"watzrod");
        AssemblerRecipeBuilder.assemblerRecipe(new ItemStack(ModBlocks.WATZ_COOLER.get(),3),200,100)
                .addIngredient(ModItems.PLATE_CAST_STEEL.get(),3).addIngredient(ModItems.PLATE_CAST_COPPER.get(),6)
                .addIngredient(Ingredient.of(tag("ingots/rubber")),2).save(out,"watzcooler");
        // Original624:3ends per6resistant+12steel+3boron ingots. Double
        // batch avoids rounding the old6-ingot weld to the modern4-ingot weld.
        AssemblerRecipeBuilder.assemblerRecipe(new ItemStack(ModBlocks.WATZ_END.get(),6),200,100)
                .addIngredient(Ingredient.of(ModItems.PLATE_WELDED_TCALLOY.get(),ModItems.PLATE_WELDED_CDALLOY.get()),3)
                .addIngredient(Ingredient.of(tag("ingots/boron")),6).addIngredient(ModItems.PLATE_WELDED_STEEL.get(),6).save(out,"watzcasing");
        // Original CraftingManager718: four resistant cast plates (12ingots),
        // four advanced circuits and one cooler. Six current casts retain12.
        AssemblerRecipeBuilder.assemblerRecipe(new ItemStack(ModBlocks.STRUCT_WATZ_CORE.get()),100,100)
                .addIngredient(ModItems.ADVANCED_CIRCUIT.get(),4)
                .addIngredient(Ingredient.of(ModItems.PLATE_CAST_TCALLOY.get(),ModItems.PLATE_CAST_CDALLOY.get()),6)
                .addIngredient(ModBlocks.WATZ_COOLER.get().asItem(),1).save(out,"watz/core");
        // Original CraftingManager357:2Desh motors,5resistant casts,1Bismoid
        // and1DURA pipe per pump. Legacycasts3/welds6/pipes3 vs modern2/4/1.
        // Batch2 in the existing assembler is an explicit envelope adaptation
        // of the original free crafting bill, not an invented material chain.
        AssemblerRecipeBuilder.assemblerRecipe(new ItemStack(ModBlocks.WATZ_PUMP.get(),2),100,100)
                .addIngredient(ModItems.MOTOR_DESH.get(),4)
                .addIngredient(Ingredient.of(ModItems.PLATE_CAST_TCALLOY.get(),ModItems.PLATE_CAST_CDALLOY.get()),15)
                .addIngredient(ModItems.BISMOID_CIRCUIT.get(),2).addIngredient(ModItems.PIPE_DURA_STEEL.get(),6).save(out,"watz/pump");
        // Original CraftingManager979's2DURA->16bolt bill already had the
        // published recipeID crafting/bolt_highspeed_steel. That recipe now
        // outputs canonical bolt_dura; preserve older item IDs/door recipes
        // with explicit, material-lossless1:1 conversions rather than two
        // competing crafting outputs for the exact same ingot pattern.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC,ModItems.BOLT_DURA.get()).requires(ModItems.BOLT_HIGHSPEED_STEEL.get())
                .unlockedBy("has_legacy_bolt",InventoryChangeTrigger.TriggerInstance.hasItems(ModItems.BOLT_HIGHSPEED_STEEL.get())).save(out,id("watz/bolt_dura_from_legacy"));
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC,ModItems.BOLT_HIGHSPEED_STEEL.get()).requires(ModItems.BOLT_DURA.get())
                .unlockedBy("has_dura_bolt",InventoryChangeTrigger.TriggerInstance.hasItems(ModItems.BOLT_DURA.get())).save(out,id("watz/bolt_legacy_from_dura"));
        fuels(out);
        sourceParts(out);
        rotaryConstruction(out);
        siliconSources(out);
        recovery(out);
    }
    private static void siliconSources(Consumer<FinishedRecipe> out){
        // Original ArcFurnaceRecipes53-62 are ALTERNATIVE solid/liquid modes,
        // selected by getOutput(stack,boolean liquid), NOT two coproducts. Restore
        // the real solid-mode nugget yields in the existing modern200t/2kHE/t
        // arc envelope. This does not claim the original molten-silicon mode.
        arcSolid(out,"sand",Ingredient.of(net.minecraft.tags.ItemTags.SAND),1);
        arcSolid(out,"flint",Ingredient.of(net.minecraft.world.item.Items.FLINT),4);
        arcSolid(out,"quartz",Ingredient.of(net.minecraft.world.item.Items.QUARTZ),3);
        arcSolid(optional(out,"dusts/quartz"),"quartz_dust",Ingredient.of(tag("dusts/quartz")),3);
        arcSolid(out,"quartz_block",Ingredient.of(net.minecraft.world.level.block.Blocks.QUARTZ_BLOCK),12);
        arcSolid(out,"fiberglass",Ingredient.of(ingot(ModIngots.FIBERGLASS)),4);
        arcSolid(out,"asbestos",Ingredient.of(ingot(ModIngots.ASBESTOS)),4);
        arcSolid(optional(out,"dusts/asbestos"),"asbestos_dust",Ingredient.of(tag("dusts/asbestos")),4);
        if(ModBlocks.hasIngotBlock(ModIngots.FIBERGLASS))arcSolid(out,"fiberglass_block",Ingredient.of(ModBlocks.getIngotBlock(ModIngots.FIBERGLASS).get()),40);
        if(ModBlocks.hasIngotBlock(ModIngots.ASBESTOS))arcSolid(out,"asbestos_block",Ingredient.of(ModBlocks.getIngotBlock(ModIngots.ASBESTOS).get()),40);
    }
    private static void arcSolid(Consumer<FinishedRecipe> out,String source,Ingredient input,int amount){
        var json=new JsonObject();json.add("ingredient",input.toJson());json.addProperty("count",1);json.addProperty("duration",200);
        json.add("result",item(ModItems.NUGGET_SILICON.get(),amount));
        out.accept(new Data(id("arc_furnace/silicon_"+source),json,ArcFurnaceRecipe.Serializer.INSTANCE));
    }
    private static void rotaryConstruction(Consumer<FinishedRecipe> out){
        // Original anvil/AnvilRecipes321-331 tier2. Plain copper plates are
        // one ingot in BOTH original and the current real press/mold, not the
        // cast-plate3->2 mass substitution used by WATZ's structural recipes.
        var json=new JsonObject();json.addProperty("tier","steel");json.addProperty("overlay","construction");
        var inputs=new JsonArray();inputs.add(item(net.minecraft.world.level.block.Blocks.STONE_BRICKS.asItem(),8));
        inputs.add(item(ModItems.FIREBRICK.get(),16));inputs.add(item(net.minecraft.world.item.Items.IRON_INGOT,4));inputs.add(item(ModItems.PLATE_COPPER.get(),8));
        json.add("inventory_inputs",inputs);json.add("output",item(ModBlocks.ROTARY_FURNACE.get().asItem(),1));
        out.accept(new Data(id("watz/rotary_furnace_construction"),json,AnvilRecipe.Serializer.INSTANCE));
    }
    private static void sourceParts(Consumer<FinishedRecipe> out){
        // Original chemical222-230. These real available chemical outputs were
        // omitted from the modern recipe generator, despite their fluids existing.
        ChemicalPlantRecipeBuilder.chemicalPlantRecipe(100,1000)
                .addFluidInput(ModFluids.XYLENE.getSource(),500).addFluidInput(ModFluids.PHOSGENE.getSource(),500)
                .addItemOutput(new ItemStack(ingot(ModIngots.POLYMER_COMPOSITE))).save(out,"watz/source_pc");
        ChemicalPlantRecipeBuilder.chemicalPlantRecipe(100,1000)
                .addItemInput(Ingredient.of(tag("dusts/cadmium")),1)
                .addFluidInput(ModFluids.UNSATURATEDS.getSource(),250).addFluidInput(ModFluids.CHLORINE.getSource(),250)
                .addItemOutput(new ItemStack(ingot(ModIngots.PVC),2)).save(out,"watz/source_pvc");
        // Original AssemblyMachineRecipes129, ANY_BISMOID is Bismuth OR Arsenic.
        AssemblerRecipeBuilder.assemblerRecipe(new ItemStack(ModItems.BISMOID_CHIP.get()),100,1500)
                .addIngredient(ModItems.PLATE_POLYMER.get(),2).addIngredient(ModItems.SILICON_CIRCUIT.get(),2)
                .addIngredient(Ingredient.of(ModItems.NUGGET_BISMUTH.get(),ModItems.NUGGET_ARSENIC.get()),1)
                .addIngredient(Ingredient.of(tag("wires/gold")),2).save(out,"watz/source_bismoid_chip");
    }
    private static void pellet(Consumer<FinishedRecipe> out,WatzFuelDefinition kind,Ingredient material){
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC,WatzPellets.stack(kind,WatzPelletItem.State.FRESH,1).getItem())
                .pattern(" I ").pattern("IGI").pattern(" I ").define('I',material).define('G',tag("ingots/graphite"))
                .unlockedBy("has_graphite",InventoryChangeTrigger.TriggerInstance.hasItems(ingot(ModIngots.GRAPHITE))).save(out,id("watz/pellet_"+kind.id()));
    }
    private static void fuels(Consumer<FinishedRecipe> out){
        // Original RodRecipes123-132,255-265:4actualingots+1graphite.
        pellet(out,WatzFuelDefinition.SCHRABIDIUM,Ingredient.of(tag("ingots/schrabidium")));
        pellet(out,WatzFuelDefinition.HES,Ingredient.of(ModItems.INGOT_HES.get()));
        pellet(out,WatzFuelDefinition.MES,Ingredient.of(ingot(ModIngots.SCHRABIDIUM_FUEL)));
        pellet(out,WatzFuelDefinition.LES,Ingredient.of(ModItems.INGOT_LES.get()));
        pellet(out,WatzFuelDefinition.HEN,Ingredient.of(tag("ingots/neptunium")));
        pellet(out,WatzFuelDefinition.MEU,Ingredient.of(ingot(ModIngots.URANIUM_FUEL)));
        pellet(out,WatzFuelDefinition.MEP,Ingredient.of(ingot(ModIngots.PU_MIX)));
        pellet(out,WatzFuelDefinition.LEAD,Ingredient.of(tag("ingots/lead")));
        pellet(out,WatzFuelDefinition.BORON,Ingredient.of(tag("ingots/boron")));
        pellet(out,WatzFuelDefinition.DU,Ingredient.of(tag("ingots/u238")));
        pellet(optional(out,"ingots/naquadah_enriched"),WatzFuelDefinition.NQD,Ingredient.of(tag("ingots/naquadah_enriched")));
        pellet(optional(out,"ingots/naquadria"),WatzFuelDefinition.NQR,Ingredient.of(tag("ingots/naquadria")));
        // Original MineralRecipes445/446, not dilution of an existing fuel.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC,ModItems.INGOT_HES.get())
                .requires(ModItems.NUGGET_SCHRABIDIUM.get(),5).requires(ModItems.NUGGET_NEPTUNIUM.get(),2).requires(ModItems.NUGGET_BERYLLIUM.get(),2)
                .unlockedBy("has_schrabidium",InventoryChangeTrigger.TriggerInstance.hasItems(ModItems.NUGGET_SCHRABIDIUM.get())).save(out,id("watz/mix_hes"));
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC,ModItems.INGOT_LES.get())
                .requires(ModItems.NUGGET_SCHRABIDIUM.get()).requires(ModItems.NUGGET_NEPTUNIUM.get(),4).requires(ModItems.NUGGET_BERYLLIUM.get(),4)
                .unlockedBy("has_schrabidium",InventoryChangeTrigger.TriggerInstance.hasItems(ModItems.NUGGET_SCHRABIDIUM.get())).save(out,id("watz/mix_les"));
        // Original179:one billet eachSa/Np/Be->3MES billets (2ingots).
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC,ModItems.BILLET_SCHRABIDIUM_FUEL.get())
                .requires(ModItems.NUGGET_SCHRABIDIUM.get(),2).requires(ModItems.NUGGET_NEPTUNIUM.get(),2).requires(ModItems.NUGGET_BERYLLIUM.get(),2)
                .unlockedBy("has_schrabidium",InventoryChangeTrigger.TriggerInstance.hasItems(ModItems.NUGGET_SCHRABIDIUM.get())).save(out,id("watz/mix_mes"));
        // Original163:4Pu239nuggets+2Pu240->one6nuggetPu mix billet.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC,ModItems.BILLET_PU_MIX.get())
                .requires(ModItems.NUGGET_PU239.get(),4).requires(ModItems.NUGGET_PU240.get(),2)
                .unlockedBy("has_pu239",InventoryChangeTrigger.TriggerInstance.hasItems(ModItems.NUGGET_PU239.get())).save(out,id("watz/mix_pu"));
        forms(out,"hes",ModItems.INGOT_HES.get(),ModItems.BILLET_HES.get(),ModItems.NUGGET_HES.get());
        forms(out,"les",ModItems.INGOT_LES.get(),ModItems.BILLET_LES.get(),ModItems.NUGGET_LES.get());
        forms(out,"mes",ingot(ModIngots.SCHRABIDIUM_FUEL),ModItems.BILLET_SCHRABIDIUM_FUEL.get(),ModItems.NUGGET_SCHRABIDIUM_FUEL.get());
        forms(out,"meu",ingot(ModIngots.URANIUM_FUEL),ModItems.BILLET_URANIUM_FUEL.get(),ModItems.NUGGET_URANIUM_FUEL.get());
        forms(out,"mep",ingot(ModIngots.PU_MIX),ModItems.BILLET_PU_MIX.get(),ModItems.NUGGET_PU_MIX.get());
    }
    private static void forms(Consumer<FinishedRecipe> out,String kind,Item ingot,Item billet,Item nugget){
        // MineralRecipes554-563:exact6nuggetbillets,9nuggetingots.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC,ingot,2).requires(billet,3)
                .unlockedBy("has_billet",InventoryChangeTrigger.TriggerInstance.hasItems(billet)).save(out,id("watz/"+kind+"_billets_to_ingots"));
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC,billet,3).pattern("II").define('I',ingot)
                .unlockedBy("has_ingot",InventoryChangeTrigger.TriggerInstance.hasItems(ingot)).save(out,id("watz/"+kind+"_ingots_to_billets"));
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC,nugget,9).requires(ingot)
                .unlockedBy("has_ingot",InventoryChangeTrigger.TriggerInstance.hasItems(ingot)).save(out,id("watz/"+kind+"_ingot_to_nuggets"));
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC,ingot).pattern("NNN").pattern("NNN").pattern("NNN").define('N',nugget)
                .unlockedBy("has_nugget",InventoryChangeTrigger.TriggerInstance.hasItems(nugget)).save(out,id("watz/"+kind+"_nuggets_to_ingot"));
    }
    private static void recovery(Consumer<FinishedRecipe> out){
        recover(out,WatzFuelDefinition.SCHRABIDIUM,ModItems.NUGGET_SOLINIUM.get(),15,ModItems.NUGGET_EUPHEMIUM.get(),3);
        recover(out,WatzFuelDefinition.HES,ModItems.NUGGET_SOLINIUM.get(),17,ModItems.NUGGET_EUPHEMIUM.get(),1);
        recover(out,WatzFuelDefinition.MES,ModItems.NUGGET_SOLINIUM.get(),12,ModItems.NUGGET_TANTALIUM.get(),6);
        recover(out,WatzFuelDefinition.LES,ModItems.NUGGET_SOLINIUM.get(),9,ModItems.NUGGET_TANTALIUM.get(),9);
        recover(out,WatzFuelDefinition.HEN,ModItems.NUGGET_PU239.get(),12,ModItems.NUGGET_TECHNETIUM.get(),6);
        recover(out,WatzFuelDefinition.MEU,ModItems.NUGGET_PU239.get(),12,ModItems.NUGGET_BISMUTH.get(),6);
        recover(out,WatzFuelDefinition.MEP,ModItems.NUGGET_PU241.get(),12,ModItems.NUGGET_BISMUTH.get(),6);
        recover(out,WatzFuelDefinition.LEAD,ModItems.NUGGET_LEAD.get(),6,ModItems.NUGGET_BISMUTH.get(),12);
        recover(out,WatzFuelDefinition.BORON,ModItems.COAL_POWDER_TINY.get(),12,ModItems.NUGGET_CO60.get(),6);
        recover(out,WatzFuelDefinition.DU,ModItems.NUGGET_POLONIUM.get(),12,ModItems.NUGGET_PU238.get(),6);
        var foreign=optional(out,"nuggets/naquadria");
        recover(foreign,WatzFuelDefinition.NQD,null,12,ModItems.NUGGET_EUPHEMIUM.get(),6);
        recover(foreign,WatzFuelDefinition.NQR,ModItems.NUGGET_CO60.get(),12,ModItems.NUGGET_EUPHEMIUM.get(),6);
    }
    private static JsonObject item(Item item,int count){var json=new JsonObject();json.addProperty("item",BuiltInRegistries.ITEM.getKey(item).toString());json.addProperty("count",count);return json;}
    private static JsonObject fluid(String fluid,int amount){var json=new JsonObject();json.addProperty("fluid","hbm_m:"+fluid);json.addProperty("amount",amount);return json;}
    private static void recover(Consumer<FinishedRecipe> out,WatzFuelDefinition kind,Item first,int firstCount,Item second,int secondCount){
        // Original PUREXRecipes384-495:60t10kHE/t,500kerosene+250nitric,
        // three solid coproducts AND1000WATZ mud. No fresh pellet may match.
        var json=new JsonObject();json.addProperty("duration",60);json.addProperty("power",10_000);
        var inputs=new JsonArray();inputs.add(item(WatzPellets.stack(kind,WatzPelletItem.State.DEPLETED,1).getItem(),1));json.add("item_inputs",inputs);
        var fluids=new JsonArray();fluids.add(fluid("kerosene",500));fluids.add(fluid("nitric_acid",250));json.add("fluid_inputs",fluids);
        var outputs=new JsonArray();
        if(first!=null)outputs.add(item(first,firstCount));else{var tagged=new JsonObject();tagged.addProperty("output_tag","forge:nuggets/naquadria");tagged.addProperty("count",firstCount);outputs.add(tagged);}
        outputs.add(item(second,secondCount));outputs.add(item(ModItems.NUCLEAR_WASTE.get(),2));json.add("item_outputs",outputs);
        var fluidOutputs=new JsonArray();fluidOutputs.add(fluid("watz",1000));json.add("fluid_outputs",fluidOutputs);
        out.accept(new Data(id("purex/watz_"+kind.id()),json,PurexRecipe.Serializer.INSTANCE));
    }
    private static Consumer<FinishedRecipe> optional(Consumer<FinishedRecipe> out,String path){return recipe->{
        var json=new JsonObject();recipe.serializeRecipeData(json);
        var empty=new JsonObject();empty.addProperty("type","forge:tag_empty");empty.addProperty("tag","forge:"+path);
        var not=new JsonObject();not.addProperty("type","forge:not");not.add("value",empty);
        var conditions=new JsonArray();conditions.add(not);json.add("conditions",conditions);
        out.accept(new Data(recipe.getId(),json,recipe.getType()));
    };}
    private record Data(ResourceLocation id,JsonObject data,RecipeSerializer<?> type) implements FinishedRecipe{
        @Override public void serializeRecipeData(JsonObject json){for(var entry:data.entrySet())json.add(entry.getKey(),entry.getValue().deepCopy());}
        @Override public ResourceLocation getId(){return id;}
        @Override public RecipeSerializer<?> getType(){return type;}
        @Override public JsonObject serializeAdvancement(){return null;}
        @Override public ResourceLocation getAdvancementId(){return null;}
    }
}
