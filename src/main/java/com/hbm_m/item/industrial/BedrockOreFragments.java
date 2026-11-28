package com.hbm_m.item.industrial;

import com.hbm_m.inventory.material.MaterialType;
import com.hbm_m.item.ModItems;
import com.hbm_m.recipe.CentrifugeRecipes;
import com.hbm_m.recipe.CrucibleSmeltingRecipes;
import com.hbm_m.worldgen.BedrockOreDensity;
import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;

/** The original 43 material identities, never inferred from an untyped legacy item. */
public final class BedrockOreFragments {
    public enum Kind {
        IRON(0xFFFFFF,0x353535,"iron"),COPPER(0xFDCA88,0x601E0D,"copper"),TITANIUM(0xF7F3F2,0x4F4C4B,"titanium"),
        BAUXITE(0xF4BA30,0xAA320A,null,"powder_bauxite"),CRYOLITE(0xCBC2A4,0x8B711F,null,"cryolite"),
        CHLOROCALCITE(0xF7E761,0x475B46,null,"powder_chlorocalcite"),LITHIUM(0xFFFFFF,0x818181,"lithium"),SODIUM(0xD3BF9E,0x3A5A6B,"sodium"),
        TUNGSTEN(0x868686,0x000000,"tungsten"),LEAD(0xA6A6B2,0x03030F,"lead"),GOLD(0xFFFF8B,0xC26E00,"gold"),BERYLLIUM(0xB2B2A6,0x0F0F03,"beryllium"),
        BISMUTH(0xB200FF,0xB200FF,"bismuth"),TANTALIUM(0xFFFFFF,0x1D1D36,"tantalium"),COBALT(0xC2D1EE,0x353554,"cobalt"),
        RAREEARTH(0xC1BDBD,0x384646,null,"rareground_ore_chunk"),BORON(0xBDC8D2,0x29343E,"boron"),LANTHANIUM(0xC8E0E0,0x3B5353,"lanthanium"),
        NIOBIUM(0xB76EC9,0x2F2D42,"niobium"),NEODYMIUM(0xE6E6B6,0x1C1C00,"neodymium"),STRONTIUM(0xF1E8BA,0x271E00,"strontium"),ZIRCONIUM(0xE3DCBE,0x3E3719,"zirconium"),
        URANIUM(0xC1C7BD,0x2B3227,"uranium"),THORIUM(0xBF825F,0x1C0000,"th232"),RADIUM(0xFCFCFC,0xADBFBA,"ra226"),
        POLONIUM(0x968779,0x3D1509,"polonium"),TECHNETIUM(0xFAFFFF,0x576C6C,"technetium"),U238(0xC1C7BD,0x2B3227,"u238"),
        COAL(0x363636,0x030303,"carbon",4),SULFUR(0xFCEE80,0xBDA022,null,"sulfur"),LIGNITE(0x542D0F,0x261508,"carbon",2),
        KNO(0xD4D4D4,0x969696,null,"saltpeter"),FLUORITE(0xFFFFFF,0xB0A192,null,"fluorite"),PHOSPHORUS(0xCB0213,0x600006,null,"powder_fire"),
        SILICON(0xD1D7DF,0x1A1A3D,"silicon"),REDSTONE(0xE3260C,0x700E06,"redstone"),CINNABAR(0xD87070,0x993030,null,"cinnabar"),
        SODALITE(0xDCE5F6,0x4927B4,null,"gem_sodalite"),ASBESTOS(0xD8D9CF,0x616258,"asbestos"),
        DIAMOND(0xFFFFFF,0x1B7B6B,"carbon"),EMERALD(0xBAFFD4,0x003900,"beryllium",6),BORAX(0xFFFFFF,0x946E23,"borax"),MOLYSITE(0xF9E97B,0x216E00,null,"molysite");
        private final int light,dark,quanta;private final String molten,recovery;
        Kind(int light,int dark,String molten){this(light,dark,molten,null,8);}
        Kind(int light,int dark,String molten,int quanta){this(light,dark,molten,null,quanta);}
        Kind(int light,int dark,String molten,String recovery){this(light,dark,molten,recovery,8);}
        Kind(int light,int dark,String molten,String recovery,int quanta){this.light=light;this.dark=dark;this.molten=molten;this.recovery=recovery;this.quanta=quanta;}
        public String id(){return name().toLowerCase(Locale.ROOT);}public int colorLight(){return light;}public int colorDark(){return dark;}
        public String originalTexture(){return this==BISMUTH?"bedrock_ore_fragment_bismuth":"bedrock_ore_fragment";}
        public MaterialType moltenMaterial(){return molten==null?null:MaterialType.byName(molten);}
        public boolean requiresModernRecovery(){return recovery!=null;}
        /** Source integer floor of eight quanta after any source smeltsInto conversion. */
        public int moltenQuanta(){return quanta;}
        public ItemStack modernRecoveryOutput(){
            if(recovery==null)return ItemStack.EMPTY;var id=ResourceLocation.fromNamespaceAndPath("hbm_m",recovery);
            return BuiltInRegistries.ITEM.containsKey(id)?new ItemStack(BuiltInRegistries.ITEM.get(id)):ItemStack.EMPTY;
        }
    }
    private BedrockOreFragments(){}
    public static Map<Kind,RegistrySupplier<Item>> register(DeferredRegister<Item> registry){
        var items=new EnumMap<Kind,RegistrySupplier<Item>>(Kind.class);
        for(var kind:Kind.values())items.put(kind,registry.register("bedrock_ore_fragment_"+kind.id(),()->new BedrockOreFragmentItem(new Item.Properties(),kind)));
        return Collections.unmodifiableMap(items);
    }
    public static ItemStack stack(Kind kind,int count){return new ItemStack(ModItems.BEDROCK_FRAGMENTS.get(kind).get(),count);}
    public static void registerSmeltingRecipes(){
        for(var kind:Kind.values())if(!kind.requiresModernRecovery()){
            var material=kind.moltenMaterial();if(material==null)throw new IllegalStateException("Missing original molten material "+kind);
            CrucibleSmeltingRecipes.registerFraction(Ingredient.of(stack(kind,1)),material,kind.moltenQuanta()*125,9);
        }
    }
    private record Product(Kind kind,int count){}
    private static Product p(Kind kind,int count){return new Product(kind,count);}
    private static final Product[][] PRODUCTS={
        {p(Kind.IRON,9),p(Kind.COPPER,9),p(Kind.TITANIUM,6),p(Kind.BAUXITE,9),p(Kind.CRYOLITE,3),p(Kind.CHLOROCALCITE,5),p(Kind.LITHIUM,5),p(Kind.SODIUM,3),p(Kind.CHLOROCALCITE,6),p(Kind.LITHIUM,6),p(Kind.SODIUM,6)},
        {p(Kind.TUNGSTEN,9),p(Kind.LEAD,9),p(Kind.GOLD,2),p(Kind.GOLD,2),p(Kind.BERYLLIUM,3),p(Kind.TUNGSTEN,9),p(Kind.LEAD,9),p(Kind.GOLD,5),p(Kind.BISMUTH,2),p(Kind.TANTALIUM,2),p(Kind.GOLD,6)},
        {p(Kind.COBALT,5),p(Kind.RAREEARTH,5),p(Kind.BORON,5),p(Kind.LANTHANIUM,3),p(Kind.NIOBIUM,4),p(Kind.NEODYMIUM,3),p(Kind.STRONTIUM,3),p(Kind.ZIRCONIUM,3),p(Kind.NIOBIUM,5),p(Kind.NEODYMIUM,5),p(Kind.STRONTIUM,3)},
        {p(Kind.URANIUM,4),p(Kind.THORIUM,4),p(Kind.RADIUM,2),p(Kind.RADIUM,2),p(Kind.POLONIUM,2),p(Kind.RADIUM,2),p(Kind.RADIUM,2),p(Kind.POLONIUM,2),p(Kind.TECHNETIUM,1),p(Kind.TECHNETIUM,1),p(Kind.U238,1)},
        {p(Kind.COAL,9),p(Kind.SULFUR,9),p(Kind.LIGNITE,9),p(Kind.KNO,6),p(Kind.FLUORITE,6),p(Kind.PHOSPHORUS,5),p(Kind.FLUORITE,6),p(Kind.SULFUR,6),p(Kind.CHLOROCALCITE,6),p(Kind.SILICON,2),p(Kind.SILICON,2)},
        {p(Kind.REDSTONE,9),p(Kind.CINNABAR,4),p(Kind.SODALITE,9),p(Kind.ASBESTOS,6),p(Kind.DIAMOND,3),p(Kind.CINNABAR,3),p(Kind.ASBESTOS,5),p(Kind.EMERALD,3),p(Kind.BORAX,3),p(Kind.MOLYSITE,3),p(Kind.SODALITE,9)}
    };
    private static ItemStack fragment(Product product){return stack(product.kind(),product.count());}
    public static ItemStack grade(ItemBedrockOreGraded.Grade grade,BedrockOreDensity.Type type,int count){
        var id=ResourceLocation.fromNamespaceAndPath("hbm_m","bedrock_ore_"+grade.key+"_"+type.key());
        if(!BuiltInRegistries.ITEM.containsKey(id))throw new IllegalStateException("Missing published bedrock grade "+id);
        return new ItemStack(BuiltInRegistries.ITEM.get(id),count);
    }
    private static void row(BedrockOreDensity.Type type,ItemBedrockOreGraded.Grade input,ItemStack...outputs){CentrifugeRecipes.addItemRecipe(grade(input,type,1).getItem(),outputs);}
    /** Literal ItemBedrockOreNew tables and CentrifugeRecipes266-287, including every crumb. */
    public static void registerCentrifugeRows(){
        for(var type:BedrockOreDensity.Type.values()){
            var products=PRODUCTS[type.ordinal()];
            row(type,ItemBedrockOreGraded.Grade.BASE,grade(ItemBedrockOreGraded.Grade.PRIMARY,type,1),new ItemStack(Items.GRAVEL));
            row(type,ItemBedrockOreGraded.Grade.BASE_ROASTED,grade(ItemBedrockOreGraded.Grade.PRIMARY,type,1),new ItemStack(Items.GRAVEL));
            row(type,ItemBedrockOreGraded.Grade.BASE_WASHED,grade(ItemBedrockOreGraded.Grade.PRIMARY,type,2),new ItemStack(Items.GRAVEL));
            row(type,ItemBedrockOreGraded.Grade.PRIMARY_SULFURIC,grade(ItemBedrockOreGraded.Grade.PRIMARY_NOSULFURIC,type,2),grade(ItemBedrockOreGraded.Grade.SULFURIC_BYPRODUCT,type,2));
            row(type,ItemBedrockOreGraded.Grade.PRIMARY_SOLVENT,grade(ItemBedrockOreGraded.Grade.PRIMARY_NOSOLVENT,type,2),grade(ItemBedrockOreGraded.Grade.SULFURIC_BYPRODUCT,type,2),grade(ItemBedrockOreGraded.Grade.SOLVENT_BYPRODUCT,type,2));
            row(type,ItemBedrockOreGraded.Grade.PRIMARY_RAD,grade(ItemBedrockOreGraded.Grade.PRIMARY_NORAD,type,2),grade(ItemBedrockOreGraded.Grade.SULFURIC_BYPRODUCT,type,2),grade(ItemBedrockOreGraded.Grade.SOLVENT_BYPRODUCT,type,2),grade(ItemBedrockOreGraded.Grade.RAD_BYPRODUCT,type,2));
            for(var primary:new ItemBedrockOreGraded.Grade[]{ItemBedrockOreGraded.Grade.PRIMARY,ItemBedrockOreGraded.Grade.PRIMARY_ROASTED})row(type,primary,fragment(products[0]),fragment(products[1]));
            for(var depleted:new ItemBedrockOreGraded.Grade[]{ItemBedrockOreGraded.Grade.PRIMARY_NOSULFURIC,ItemBedrockOreGraded.Grade.PRIMARY_NOSOLVENT,ItemBedrockOreGraded.Grade.PRIMARY_NORAD})row(type,depleted,fragment(products[0]),fragment(products[1]),grade(ItemBedrockOreGraded.Grade.CRUMBS,type,1));
            row(type,ItemBedrockOreGraded.Grade.PRIMARY_FIRST,fragment(products[0]),fragment(products[0]),fragment(products[1]),grade(ItemBedrockOreGraded.Grade.CRUMBS,type,1));
            row(type,ItemBedrockOreGraded.Grade.PRIMARY_SECOND,fragment(products[0]),fragment(products[1]),fragment(products[1]),grade(ItemBedrockOreGraded.Grade.CRUMBS,type,1));
            var grades=new ItemBedrockOreGraded.Grade[]{ItemBedrockOreGraded.Grade.SULFURIC_WASHED,ItemBedrockOreGraded.Grade.SOLVENT_WASHED,ItemBedrockOreGraded.Grade.RAD_WASHED};
            for(int i=0;i<grades.length;i++)row(type,grades[i],fragment(products[2+i*3]),fragment(products[3+i*3]),fragment(products[4+i*3]),grade(ItemBedrockOreGraded.Grade.CRUMBS,type,1));
        }
        // Original CentrifugeRecipes48: RAREEARTH.ingot() is precisely this
        // chunk, not a placeable/fortune-sensitive ore block.
        CentrifugeRecipes.addItemRecipe(ModItems.RAREGROUND_ORE_CHUNK.get(),new ItemStack(ModItems.getTinyPowder(com.hbm_m.item.tags_and_tiers.ModIngots.COBALT).orElseThrow().get(),2),
                new ItemStack(ModItems.getTinyPowder(com.hbm_m.item.tags_and_tiers.ModIngots.BORON).orElseThrow().get(),2),
                new ItemStack(ModItems.getTinyPowder(com.hbm_m.item.tags_and_tiers.ModIngots.NIOBIUM).orElseThrow().get(),2),new ItemStack(ModItems.NUGGET_ZIRCONIUM.get(),3));
    }
}
