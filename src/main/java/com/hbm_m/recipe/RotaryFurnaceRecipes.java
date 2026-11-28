package com.hbm_m.recipe;

import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.inventory.material.MaterialType;
import com.hbm_m.item.ModItems;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.material.Fluid;
import org.jetbrains.annotations.Nullable;

/** All twelve original RotaryFurnaceRecipes rows; steam is a per-processing-tick bill. */
public final class RotaryFurnaceRecipes {
    public record CountedIngredient(Ingredient ingredient,int count){
        public CountedIngredient{if(ingredient==null||count<1||count>64)throw new IllegalArgumentException("Invalid rotary ingredient");}
    }
    public record Entry(ResourceLocation id,List<CountedIngredient> ingredients,@Nullable Fluid fluid,int fluidAmount,
                        MaterialType output,int amountMb,int duration,int steamPerTick){
        public Entry{ingredients=List.copyOf(ingredients);if(id==null||ingredients.size()>3||fluid==null&&ingredients.isEmpty()||fluid==null&&fluidAmount!=0
                ||fluid!=null&&(fluidAmount<=0||fluidAmount>16000)||output==null||amountMb<=0||amountMb>144000||duration<=0||steamPerTick<=0)
            throw new IllegalArgumentException("Invalid rotary recipe");}
        /** Exact one-stack-per-source-line matching; extra nonempty slots are not ignored. */
        public int[] match(ItemStack[] inputs){
            if(inputs.length!=3)return null;var used=new boolean[3];var slots=new int[ingredients.size()];
            return matchLine(inputs,used,slots,0)?slots:null;
        }
        private boolean matchLine(ItemStack[] inputs,boolean[] used,int[] slots,int index){
            if(index==ingredients.size()){for(int slot=0;slot<3;slot++)if(!used[slot]&&!inputs[slot].isEmpty())return false;return true;}
            var required=ingredients.get(index);
            for(int slot=0;slot<3;slot++)if(!used[slot]&&inputs[slot].getCount()>=required.count()&&required.ingredient().test(inputs[slot])){
                used[slot]=true;slots[index]=slot;if(matchLine(inputs,used,slots,index+1))return true;used[slot]=false;
            }return false;
        }
        public boolean isAvailable(){return ingredients.stream().allMatch(input->input.ingredient().getItems().length>0);}
    }
    private RotaryFurnaceRecipes(){}
    private static CountedIngredient tag(String path,int amount){return new CountedIngredient(Ingredient.of(TagKey.create(Registries.ITEM,ResourceLocation.fromNamespaceAndPath("forge",path))),amount);}
    private static CountedIngredient item(Item item,int amount){return new CountedIngredient(Ingredient.of(item),amount);}
    private static CountedIngredient coke(){return new CountedIngredient(com.hbm_m.item.industrial.CokeItem.anyCokeIngredient(),1);}
    private static void row(List<Entry> list,String name,MaterialType output,int ingots,int ticks,int steam,@Nullable Fluid fluid,int amount,CountedIngredient... items){
        list.add(new Entry(ResourceLocation.fromNamespaceAndPath("hbm_m","rotary/"+name),List.of(items),fluid,amount,output,ingots*1000,ticks,steam));
    }
    private static final class Defaults{
        static final List<Entry> ENTRIES=create();
        private static List<Entry> create(){var rows=new ArrayList<Entry>();
            row(rows,"steel_coal",MaterialType.STEEL,1,100,100,null,0,tag("ingots/iron",1),item(Items.COAL,1));
            row(rows,"steel_coke",MaterialType.STEEL,1,100,100,null,0,tag("ingots/iron",1),coke());
            // No published generic fragment is silently reinterpreted as iron.
            row(rows,"steel_fragment_coal",MaterialType.STEEL,2,200,25,null,0,tag("bedrock_ore_fragments/iron",9),item(Items.COAL,1));
            row(rows,"steel_fragment_coke",MaterialType.STEEL,3,200,25,null,0,tag("bedrock_ore_fragments/iron",9),coke());
            row(rows,"steel_fragment_flux",MaterialType.STEEL,4,400,25,null,0,tag("bedrock_ore_fragments/iron",9),coke(),item(ModItems.POWDER_FLUX.get(),1));
            row(rows,"desh",MaterialType.DESH,1,100,200,ModFluids.LIGHTOIL.getSource(),100,item(ModItems.POWDER_DESH_READY.get(),1));
            row(rows,"gunmetal",MaterialType.GUNMETAL,4,200,100,null,0,tag("ingots/copper",3),tag("ingots/aluminum",1));
            row(rows,"weapon_steel",MaterialType.WEAPON_STEEL,1,200,400,ModFluids.GAS_COKER.getSource(),100,tag("ingots/steel",1),item(ModItems.POWDER_FLUX.get(),2));
            row(rows,"saturnite",MaterialType.SATURNITE,2,200,400,ModFluids.REFORMGAS.getSource(),250,tag("dusts/dura_steel",4),tag("dusts/copper",1));
            row(rows,"saturnite_borax",MaterialType.SATURNITE,4,200,300,ModFluids.REFORMGAS.getSource(),250,tag("dusts/dura_steel",4),tag("dusts/copper",1),item(ModItems.BORAX.get(),1));
            row(rows,"aluminum",MaterialType.ALUMINIUM,2,100,400,ModFluids.SODIUM_ALUMINATE.getSource(),150);
            row(rows,"aluminum_flux",MaterialType.ALUMINIUM,3,40,200,ModFluids.SODIUM_ALUMINATE.getSource(),150,item(ModItems.POWDER_FLUX.get(),2));
            return List.copyOf(rows);
        }
    }
    public static List<Entry> all(){return Defaults.ENTRIES;}
    public static @Nullable Entry find(ItemStack[] inputs){for(var entry:all())if(entry.match(inputs)!=null)return entry;return null;}
}
