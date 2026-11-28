package com.hbm_m.recipe;

import com.hbm_m.config.ModClothConfig;
import com.hbm_m.item.industrial.TypedNuclearWaste;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;

/** Original typed waste yields and six isotope decays; generic waste never gains a guessed isotope. */
public final class StorageDrumDecay {
    public record Definition(ItemStack input,ItemStack output,int liquid,int gas,boolean longLived,int divisor){
        public Definition {
            if(input==null||input.isEmpty()||output==null||output.isEmpty()||divisor<=0||liquid<0||gas<0||liquid>16000||gas>16000)throw new IllegalArgumentException("Invalid storage drum decay");
            input=input.copy();output=output.copy();
        }
        @Override public ItemStack input(){return input.copy();}
        @Override public ItemStack output(){return output.copy();}
        public int durationTicks(){var config=ModClothConfig.get();int base=longLived?config.storageDrumLongDecayTicks:config.storageDrumShortDecayTicks;return Math.max(1,Math.min(2_000_000_000,base)/divisor);}
    }
    private StorageDrumDecay(){}
    private static final class Table {
        static final List<Definition> ALL=create();
        static final Map<Item,Definition> BY_ITEM=index(ALL);
        private static List<Definition> create(){
            var result=new ArrayList<Definition>();
            for(var family:TypedNuclearWaste.Family.values())for(var isotope:TypedNuclearWaste.isotopes(family))for(boolean tiny:new boolean[]{false,true}){
                int liquid=0,gas=0;
                if(family==TypedNuclearWaste.Family.LONG){gas=switch(isotope){case U233->50;case NP237->100;case SCHRABIDIUM->250;default->0;};}
                else{liquid=switch(isotope){case U233->50;case NP237->150;case PU239->250;case PU240->350;case PU241->500;case AM242->750;case SCHRABIDIUM->1000;default->0;};gas=switch(isotope){case U235,U233->100;case NP237->500;default->1000;};}
                if(tiny){liquid/=10;gas/=10;}
                result.add(new Definition(TypedNuclearWaste.stack(family,isotope,false,tiny,1),TypedNuclearWaste.stack(family,isotope,true,tiny,1),liquid,gas,family==TypedNuclearWaste.Family.LONG,tiny?10:1));
            }
            // Legacy ingot_mercury was registered as nugget_mercury;
            // legacy nugget_mercury was registered as nugget_mercury_tiny.
            isotope(result,ModItems.getIngot(ModIngots.AU198).get(),ModItems.NUGGET_MERCURY.get(),20);
            isotope(result,ModItems.NUGGET_AU198.get(),ModItems.NUGGET_MERCURY_TINY.get(),100);
            isotope(result,ModItems.getIngot(ModIngots.PB209).get(),ModItems.getIngot(ModIngots.BISMUTH).get(),10);
            isotope(result,ModItems.NUGGET_PB209.get(),ModItems.NUGGET_BISMUTH.get(),50);
            isotope(result,ModItems.getPowder(ModIngots.SR90).get(),ModItems.getPowder(ModIngots.ZIRCONIUM).get(),10);
            isotope(result,ModItems.NUGGET_SR90.get(),ModItems.NUGGET_ZIRCONIUM.get(),50);
            return List.copyOf(result);
        }
        private static void isotope(List<Definition> result,Item source,Item target,int divisor){
            if(source==Items.AIR||target==Items.AIR)throw new IllegalStateException("Unregistered original storage drum decay");
            result.add(new Definition(new ItemStack(source),new ItemStack(target),0,0,false,divisor));
        }
        private static Map<Item,Definition> index(List<Definition> rules){var result=new IdentityHashMap<Item,Definition>();for(var rule:rules)if(result.put(rule.input().getItem(),rule)!=null)throw new IllegalStateException("Duplicate storage drum source");return result;}
    }
    public static List<Definition> all(){return Table.ALL;}
    public static @Nullable Definition find(ItemStack stack){return stack.isEmpty()?null:Table.BY_ITEM.get(stack.getItem());}
}
