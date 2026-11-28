package com.hbm_m.recipe;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import org.jetbrains.annotations.Nullable;

/** Bound original OutgasserRecipes/FluidBreederRecipes, with missing identities explicitly kept missing. */
public final class FusionBreederRecipes {
    private FusionBreederRecipes(){}
    public record Solid(ResourceLocation id,Ingredient input,ItemStack itemOutput,Fluid fluidOutput,int fluidAmount){
        public Solid {
            if(id==null||input==null||itemOutput==null||fluidOutput==null||fluidAmount<0||fluidAmount>16000
                    ||(fluidAmount==0)!=(fluidOutput==Fluids.EMPTY)||itemOutput.isEmpty()&&fluidAmount==0
                    ||!itemOutput.isEmpty()&&(itemOutput.hasTag()||itemOutput.getCount()>itemOutput.getMaxStackSize()))throw new IllegalArgumentException("Invalid fusion breeding solid row");
            itemOutput=itemOutput.copy();
        }
        @Override public ItemStack itemOutput(){return itemOutput.copy();}
    }
    public record Liquid(ResourceLocation id,Fluid input,int inputAmount,Fluid output,int outputAmount){
        public Liquid {if(id==null||!CompressorRecipes.validFluid(input)||!CompressorRecipes.validFluid(output)||inputAmount<1||inputAmount>16000||outputAmount<1||outputAmount>16000)throw new IllegalArgumentException("Invalid fusion breeding liquid row");}
    }
    private static ResourceLocation id(String path){return ResourceLocation.fromNamespaceAndPath("hbm_m","fusion_breeder/"+path);}
    private static Ingredient tagged(String path,Item... fallback){
        var array=new JsonArray();var tag=new JsonObject();tag.addProperty("tag","forge:"+path);array.add(tag);
        for(var item:fallback){var entry=new JsonObject();entry.addProperty("item",net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item).toString());array.add(entry);}return Ingredient.fromJson(array);
    }
    private static Solid gas(String key,Ingredient input,int amount){return new Solid(id(key),input,ItemStack.EMPTY,ModFluids.TRITIUM.getSource(),amount);}
    private static Solid item(String key,Ingredient input,Item output){return new Solid(id(key),input,new ItemStack(output),Fluids.EMPTY,0);}
    private static final class Table {
        private static final List<Solid> SOLIDS=List.of(
                gas("lithium_block",tagged("storage_blocks/lithium"),10000),
                gas("lithium_ingot",tagged("ingots/lithium",ModItems.LITHIUM.get()),1000),
                gas("lithium_dust",tagged("dusts/lithium",ModItems.LITHIUM_POWDER.get()),1000),
                gas("lithium_tiny",tagged("dusts/tiny/lithium",ModItems.LITHIUM_POWDER_TINY.get()),100),
                item("gold_ingot",tagged("ingots/gold",Items.GOLD_INGOT),ModItems.getIngot(ModIngots.AU198).get()),
                item("gold_nugget",tagged("nuggets/gold",Items.GOLD_NUGGET),ModItems.NUGGET_AU198.get()),
                item("gold_dust",tagged("dusts/gold"),ModItems.getPowder(ModIngots.AU198).get()),
                item("thorium_ingot",tagged("ingots/thorium",ModItems.getIngot(ModIngots.THORIUM232).get()),ModItems.getIngot(ModIngots.THORIUM_FUEL).get()),
                item("thorium_nugget",tagged("nuggets/thorium",ModItems.NUGGET_TH232.get()),ModItems.NUGGET_THORIUM_FUEL.get()),
                item("thorium_billet",tagged("billets/thorium",ModItems.BILLET_TH232.get()),ModItems.BILLET_THORIUM_FUEL.get()),
                item("brown_mushroom",Ingredient.of(Blocks.BROWN_MUSHROOM),ModBlocks.MUSH.get().asItem()),
                item("red_mushroom",Ingredient.of(Blocks.RED_MUSHROOM),ModBlocks.MUSH.get().asItem()),
                item("mushroom_stew",Ingredient.of(Items.MUSHROOM_STEW),ModItems.GLOWING_STEW.get()),
                // Original Outgasser55–57, used by the original neutron breeder as well.
                new Solid(id("coal_tar"),Ingredient.of(Items.COAL),new ItemStack(ModItems.COAL_TAR.get()),ModFluids.SYNGAS.getSource(),50),
                new Solid(id("coal_dust_tar"),tagged("dusts/coal",ModItems.getPowders(com.hbm_m.item.tags_and_tiers.ModPowders.COAL).get()),new ItemStack(ModItems.COAL_TAR.get()),ModFluids.SYNGAS.getSource(),50),
                new Solid(id("coal_block_tar"),Ingredient.of(Blocks.COAL_BLOCK),new ItemStack(ModItems.COAL_TAR.get(),9),ModFluids.SYNGAS.getSource(),500),
                new Solid(id("coal_tar_oil"),Ingredient.of(ModItems.COAL_TAR.get()),ItemStack.EMPTY,ModFluids.COALOIL.getSource(),100));
        private static final List<Liquid> LIQUIDS=List.of(
                new Liquid(id("gas_syngas"),ModFluids.GAS.getSource(),1000,ModFluids.SYNGAS.getSource(),1000),
                new Liquid(id("lightoil_reformgas"),ModFluids.LIGHTOIL.getSource(),1000,ModFluids.REFORMGAS.getSource(),1000),
                new Liquid(id("cracked_lightoil_reformgas"),ModFluids.LIGHTOIL_CRACK.getSource(),1000,ModFluids.REFORMGAS.getSource(),1000));
    }
    public static List<Solid> solids(){return Table.SOLIDS;}
    public static List<Liquid> liquids(){return Table.LIQUIDS;}
    /** Forge may display an unbound tag as a synthetic Empty Tag barrier; that is never a material feedstock. */
    public static List<ItemStack> boundInputs(Solid row){return java.util.Arrays.stream(row.input().getItems()).filter(stack->!stack.isEmpty()&&!stack.is(Items.BARRIER)&&row.input().test(stack)).map(ItemStack::copy).toList();}
    public static @Nullable Solid solidFor(ItemStack stack){return stack.isEmpty()||stack.is(Items.BARRIER)?null:solids().stream().filter(row->row.input().test(stack)).findFirst().orElse(null);}
    public static @Nullable Liquid liquidFor(Fluid fluid){return liquids().stream().filter(row->row.input()==fluid).findFirst().orElse(null);}
    public static List<String> unsupportedSourceRows(){return List.of(
            "PVC ingot ->C4 ingot +250colloid: C4 identity unported",
            "wax tar ->100radiosolvent: wax_tar identity unported",
            "irradiated meteorite sword ->fused meteorite sword: both source variants unported; normal/seared swords are not equivalents");}
}
