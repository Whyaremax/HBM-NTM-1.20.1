package com.hbm_m.recipe;

import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.google.gson.JsonArray;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.material.Fluid;
import org.jetbrains.annotations.Nullable;

/** Original PlasmaForgeRecipes; unavailable systems are listed, never represented by inert outputs. */
public final class PlasmaForgeRecipes {
    private PlasmaForgeRecipes(){}
    public record Booster(ResourceLocation id, Ingredient ingredient, int ticks) {
        public Booster {
            if(id==null || ingredient==null || ticks<1 || ticks>1_200) throw new IllegalArgumentException("Invalid plasma booster");
        }
        public boolean matches(ItemStack stack){return !stack.isEmpty() && !stack.is(Items.BARRIER)
                && !stack.hasTag() && ingredient.test(stack);}
    }
    public record UnsupportedSourceRow(ResourceLocation id, String reason){}
    public record WeldBatch(int castCount,int weldedCount,int duration,int fluidAmount){}
    public static WeldBatch sourceWeldBatch(int sourceDuration,int sourceFluid){
        if(sourceDuration<1||sourceDuration>500_000||sourceFluid<0||sourceFluid>500_000)
            throw new IllegalArgumentException("Invalid source welding operation");
        return new WeldBatch(6,3,sourceDuration*2,sourceFluid*2);
    }
    private static ResourceLocation id(String key){return ResourceLocation.fromNamespaceAndPath("hbm_m",key);}
    private static Ingredient tag(String path){return Ingredient.of(TagKey.create(Registries.ITEM,
            ResourceLocation.fromNamespaceAndPath("forge",path)));}
    private static PlasmaForgeRecipe.CountedIngredient input(Ingredient ingredient,int count){
        return new PlasmaForgeRecipe.CountedIngredient(ingredient,count);
    }
    private static PlasmaForgeRecipe.CountedIngredient material(String shape,String material,int count){
        return input(tag(shape+"/"+material),count);
    }
    private static PlasmaForgeRecipe.CountedIngredient item(Item item,int count){return input(Ingredient.of(item),count);}
    private static ItemStack stack(Item item,int count){return new ItemStack(item,count);}
    private static PlasmaForgeRecipe row(String key,long ignition,int duration,long power,ItemStack output,
            List<PlasmaForgeRecipe.CountedIngredient> inputs,@Nullable Fluid fluid,int amount,@Nullable String group){
        return new PlasmaForgeRecipe(id("plasma_forge/"+key),inputs,
                fluid==null?null:new PlasmaForgeRecipe.FluidInput(fluid,0,amount),output,duration,power,ignition,null,group);
    }
    private static void weld(List<PlasmaForgeRecipe> rows,String key,Item cast,Item welded,
            int sourceDuration,long power,@Nullable Fluid fluid,int sourceFluid){
        // Two source operations:2*(2cast*3ingots)=2*1weld*6ingots.
        // Existing modern forms are2ingot cast/4ingot welded:6cast→3weld exactly.
        var batch=sourceWeldBatch(sourceDuration,sourceFluid);
        rows.add(row("weld"+key,500_000,batch.duration(),power,stack(welded,batch.weldedCount()),
                List.of(item(cast,batch.castCount())),fluid,batch.fluidAmount(),"weldPlates"));
    }
    private static final class Table {
        private static final List<PlasmaForgeRecipe> RECIPES=build();
        private static List<PlasmaForgeRecipe> build(){
            var rows=new ArrayList<PlasmaForgeRecipe>();
            rows.add(row("plateeuphemium",1_000_000,600,10_000_000,stack(ModItems.PLATE_EUPHEMIUM.get(),4),
                    List.of(material("ingots","euphemium",4),material("dusts","astatine",3),material("dusts","bismuth",1),
                            item(ModItems.GEM_VOLCANIC.get(),1),material("ingots","osmiridium",1)),null,0,null));
            rows.add(row("platednt",1_000_000,600,10_000_000,stack(ModItems.PLATE_DINEUTRONIUM.get(),4),
                    List.of(material("ingots","dineutronium",4),item(ModItems.POWDER_SPARK_MIX.get(),2),
                            material("ingots","desh",1)),null,0,null));
            // Two original HDE operations preserve12ingots each of bronze cast and CMB welded
            // using existing modern2/4-ingot forms. Stellar flux remains a real ICF prerequisite.
            rows.add(row("hde",10_000_000,1_200,25_000_000,stack(ModItems.HEAVY_DUTY_ELEMENT.get(),2),
                    List.of(input(Ingredient.of(ModItems.PLATE_CAST_BBRONZE.get(),ModItems.PLATE_CAST_ABRONZE.get()),6),
                            item(ModItems.PLATE_WELDED_CMB.get(),3),material("ingots","cft",2)),
                    ModFluids.STELLAR_FLUX.getSource(),8_000,null));
            weld(rows,"iron",ModItems.PLATE_CAST_IRON.get(),ModItems.PLATE_WELDED_IRON.get(),50,100,null,0);
            weld(rows,"steel",ModItems.PLATE_CAST_STEEL.get(),ModItems.PLATE_WELDED_STEEL.get(),50,500,null,0);
            weld(rows,"copper",ModItems.PLATE_CAST_COPPER.get(),ModItems.PLATE_WELDED_COPPER.get(),50,1_000,null,0);
            weld(rows,"titanium",ModItems.PLATE_CAST_TITANIUM.get(),ModItems.PLATE_WELDED_TITANIUM.get(),300,50_000,null,0);
            weld(rows,"zirconium",ModItems.PLATE_CAST_ZIRCONIUM.get(),ModItems.PLATE_WELDED_ZIRCONIUM.get(),300,10_000,null,0);
            weld(rows,"aluminium",ModItems.PLATE_CAST_ALUMINIUM.get(),ModItems.PLATE_WELDED_ALUMINIUM.get(),150,10_000,null,0);
            weld(rows,"tcalloy",ModItems.PLATE_CAST_TCALLOY.get(),ModItems.PLATE_WELDED_TCALLOY.get(),600,1_000_000,ModFluids.OXYGEN.getSource(),1_000);
            weld(rows,"cdalloy",ModItems.PLATE_CAST_CDALLOY.get(),ModItems.PLATE_WELDED_CDALLOY.get(),600,1_000_000,ModFluids.OXYGEN.getSource(),1_000);
            weld(rows,"tungsten",ModItems.PLATE_CAST_TUNGSTEN.get(),ModItems.PLATE_WELDED_TUNGSTEN.get(),600,250_000,ModFluids.OXYGEN.getSource(),1_000);
            weld(rows,"cmb",ModItems.PLATE_CAST_CMB.get(),ModItems.PLATE_WELDED_CMB.get(),600,10_000_000,ModFluids.REFORMGAS.getSource(),1_000);
            weld(rows,"osmiridium",ModItems.PLATE_CAST_OSMIRIDIUM.get(),ModItems.PLATE_WELDED_OSMIRIDIUM.get(),3_000,50_000_000,ModFluids.REFORMGAS.getSource(),16_000);
            addIcf(rows);
            addDarkFusion(rows);
            rows.add(row("gerald",25_000_000,12_000,50_000_000,new ItemStack(ModItems.SAT_GERALD.get()),List.of(
                    item(ModItems.PLATE_CAST_SCHRABIDATE.get(),64),item(ModItems.PLATE_CAST_SCHRABIDATE.get(),64),item(ModItems.PLATE_CAST_SCHRABIDATE.get(),64),
                    item(ModItems.WIRE_DENSE_BSCCO.get(),64),item(ModItems.WIRE_DENSE_BSCCO.get(),64),item(com.hbm_m.block.ModBlocks.DET_NUKE.get().asItem(),64),
                    item(ModItems.HEAVY_DUTY_ELEMENT.get(),64),item(ModItems.HEAVY_DUTY_ELEMENT.get(),64),item(ModItems.HEAVY_DUTY_ELEMENT.get(),64),item(ModItems.HEAVY_DUTY_ELEMENT.get(),64),
                    item(ModItems.QUANTUM_COMPUTER.get(),64),item(ModItems.COIN_UFO.get(),1)),null,0,null)
                    .withBlueprintPool(id("discover.gerald")));
            return List.copyOf(rows);
        }
    }
    public static List<PlasmaForgeRecipe> all(){return Table.RECIPES;}

    private static void addDarkFusion(List<PlasmaForgeRecipe> rows) {
        // A legacy welded plate costs six ingots, and a cast plate costs three.
        // Modern forms cost four and two respectively. Preserve the material bill.
        var shell = item(ModItems.PLATE_WELDED_OSMIRIDIUM.get(), 24);
        var control = item(ModItems.QUANTUM_COMPUTER.get(), 8);
        Fluid flux = ModFluids.STELLAR_FLUX.getSource();
        rows.add(row("dfccore", 50_000_000, 12_000, 100_000_000, stack(ModBlocks.DFC_CORE.get().asItem(), 1),
                List.of(shell, material("wires/dense", "dineutronium", 16), item(ModItems.QUANTUM_COMPUTER.get(), 12),
                        item(ModItems.SINGULARITY_SPARK.get(), 1), item(ModItems.POWDER_CHLOROPHYTE.get(), 64)),
                flux, 12_000, null));
        rows.add(row("dfcemitter", 50_000_000, 1_200, 10_000_000, stack(ModBlocks.DFC_EMITTER.get().asItem(), 1),
                List.of(shell, item(ModItems.WIRE_DENSE_STAR_METAL.get(), 16), control, item(ModItems.CRYSTAL_CIRCUIT.get(), 4)),
                flux, 4_000, null));
        rows.add(row("dfcreceiver", 50_000_000, 1_200, 10_000_000, stack(ModBlocks.DFC_RECEIVER.get().asItem(), 1),
                List.of(shell, item(ModItems.PLATE_CAST_STAR_METAL.get(), 24), control), flux, 4_000, null));
        rows.add(row("dfcinjector", 50_000_000, 1_200, 10_000_000, stack(ModBlocks.DFC_INJECTOR.get().asItem(), 1),
                List.of(shell, item(ModItems.PLATE_CAST_SATURNITE.get(), 24), item(ModItems.CONTROLLER_ADVANCED.get(), 4)),
                flux, 4_000, null));
        rows.add(row("dfcstabilizer", 50_000_000, 1_200, 10_000_000, stack(ModBlocks.DFC_STABILIZER.get().asItem(), 1),
                List.of(shell, item(ModItems.WIRE_DENSE_SCHRABIDATE.get(), 16), control), flux, 4_000, null));
    }

    /** Source construction costs, normalized from3/6-ingot legacy plates to2/4-ingot forms.
     * Odd source plate counts use two complete operations, not rounded-down material costs. */
    private static void addIcf(List<PlasmaForgeRecipe> rows){
        Ingredient bronze=Ingredient.of(ModItems.PLATE_CAST_BBRONZE.get(),ModItems.PLATE_CAST_ABRONZE.get());
        Ingredient resistant=Ingredient.of(ModItems.PLATE_WELDED_TCALLOY.get(),ModItems.PLATE_WELDED_CDALLOY.get());
        Ingredient plastic=Ingredient.fromJson(mergeTags("ingots/pc","ingots/pvc"));
        rows.add(row("icfcell",1_000_000,800,10_000_000,new ItemStack(com.hbm_m.block.ModBlocks.ICF_LASER_CELL.get()),
                List.of(material("ingots","cft",2),input(bronze,6),item(com.hbm_m.block.ModBlocks.GLASS_QUARTZ.get().asItem(),16)),null,0,null));
        rows.add(row("icfemitter",1_000_000,800,10_000_000,new ItemStack(com.hbm_m.block.ModBlocks.ICF_LASER_EMITTER.get()),
                List.of(item(ModItems.PLATE_WELDED_TUNGSTEN.get(),6),material("wires/dense","magnetized_tungsten",16)),ModFluids.XENON.getSource(),16_000,null));
        rows.add(row("icfcapacitor",1_000_000,1_600,10_000_000,new ItemStack(com.hbm_m.block.ModBlocks.ICF_LASER_CAPACITOR.get(),2),
                List.of(input(resistant,3),material("wires/dense","neodymium",32),item(ModItems.WIRE_DENSE_SCHRABIDATE.get(),4)),null,0,null));
        rows.add(row("icfturbo",1_000_000,800,10_000_000,new ItemStack(com.hbm_m.block.ModBlocks.ICF_LASER_TURBOCHARGER.get()),
                List.of(input(resistant,3),material("wires/dense","dineutronium",4),item(ModItems.WIRE_DENSE_SCHRABIDATE.get(),4)),null,0,null));
        rows.add(row("icfcasing",1_000_000,800,10_000_000,new ItemStack(com.hbm_m.block.ModBlocks.ICF_LASER_CASING.get()),
                List.of(input(bronze,6),item(ModItems.PLATE_CAST_SATURNITE.get(),6),input(plastic,16)),null,0,null));
        rows.add(row("icfport",1_000_000,800,10_000_000,new ItemStack(com.hbm_m.block.ModBlocks.ICF_LASER_PORT.get()),
                List.of(input(bronze,6),input(plastic,16),material("wires/dense","neodymium",16)),null,0,null));
        rows.add(row("icfcontroller",1_000_000,800,10_000_000,new ItemStack(com.hbm_m.block.ModBlocks.ICF_CONTROLLER.get()),
                List.of(material("ingots","cft",16),input(bronze,6),input(plastic,16),item(ModItems.BISMOID_CIRCUIT.get(),16)),null,0,null));
        rows.add(row("icfscaffold",1_000_000,800,10_000_000,new ItemStack(com.hbm_m.block.ModBlocks.ICF_COMPONENT.get()),
                List.of(item(ModItems.PLATE_WELDED_STEEL.get(),6),item(ModItems.PLATE_WELDED_TITANIUM.get(),3)),null,0,null));
        rows.add(row("icfvessel",1_000_000,1_600,10_000_000,new ItemStack(com.hbm_m.block.ModBlocks.ICF_COMPONENT_VESSEL.get(),2),
                List.of(material("ingots","cft",2),item(ModItems.PLATE_CAST_CMB.get(),3),item(ModItems.PLATE_WELDED_TUNGSTEN.get(),6)),null,0,null));
        rows.add(row("icfstructural",1_000_000,1_600,10_000_000,new ItemStack(com.hbm_m.block.ModBlocks.ICF_COMPONENT_STRUCTURE.get(),2),
                List.of(item(ModItems.PLATE_WELDED_STEEL.get(),6),item(ModItems.PLATE_WELDED_COPPER.get(),6),input(bronze,3)),null,0,null));
        rows.add(row("icfcore",1_000_000,3_000,10_000_000,new ItemStack(com.hbm_m.block.ModBlocks.STRUCT_ICF_CORE.get()),
                List.of(item(ModItems.PLATE_WELDED_CMB.get(),24),input(resistant,24),input(bronze,24),item(ModItems.WIRE_DENSE_SCHRABIDATE.get(),32),
                        item(ModItems.BISMOID_CIRCUIT.get(),32),item(ModItems.QUANTUM_CIRCUIT.get(),16)),null,0,null));
        rows.add(row("icfpress",1_000_000,800,10_000_000,new ItemStack(com.hbm_m.block.ModBlocks.MACHINE_ICF_PRESS.get()),
                List.of(item(ModItems.PLATE_CAST_GOLD.get(),12),item(ModItems.MOTOR.get(),4),item(ModItems.BISMOID_CIRCUIT.get(),1)),null,0,null));
    }
    private static JsonArray mergeTags(String... paths){var json=new JsonArray();for(String path:paths)json.add(tag(path).toJson());return json;}
    public static @Nullable PlasmaForgeRecipe get(ResourceLocation id){return all().stream().filter(r->r.getId().equals(id)).findFirst().orElse(null);}

    private static Booster booster(String shape,String isotope,int ticks){
        var choices=new JsonArray();
        choices.add(tag(shape+"/"+isotope).toJson());
        String itemPath=switch(shape){
            case "nuggets" -> "nugget_"+isotope;
            case "billets" -> "billet_"+isotope;
            case "ingots" -> isotope+"_ingot";
            case "dusts" -> isotope+"_powder";
            case "dusts/tiny" -> isotope+"_powder_tiny";
            default -> throw new IllegalArgumentException("Unknown source booster form");
        };
        var itemId=id(itemPath);
        if(BuiltInRegistries.ITEM.containsKey(itemId)) choices.add(Ingredient.of(BuiltInRegistries.ITEM.get(itemId)).toJson());
        return new Booster(id("plasma_booster/"+shape.replace('/','_')+"_"+isotope),Ingredient.fromJson(choices),ticks);
    }
    private static final class Boosters {
        private static final List<Booster> ROWS=List.of(
                booster("nuggets","co60",20),booster("billets","co60",120),booster("ingots","co60",200),booster("dusts","co60",200),
                booster("nuggets","sr90",40),booster("dusts/tiny","sr90",40),booster("billets","sr90",240),booster("ingots","sr90",400),booster("dusts","sr90",400),
                booster("nuggets","au198",60),booster("billets","au198",360),booster("ingots","au198",600),booster("dusts","au198",600),
                booster("dusts/tiny","i131",60),booster("dusts","i131",600),booster("dusts/tiny","xe135",60),booster("dusts","xe135",600),
                booster("dusts/tiny","cs137",50),booster("dusts","cs137",500),booster("dusts","at209",1_200));
    }
    public static List<Booster> boosters(){return Boosters.ROWS;}
    public static @Nullable Booster boosterFor(ItemStack stack){return boosters().stream().filter(b->b.matches(stack)).findFirst().orElse(null);}
    public static List<ItemStack> boundInputs(Ingredient ingredient){return java.util.Arrays.stream(ingredient.getItems())
            .filter(s->!s.isEmpty()&&!s.is(Items.BARRIER)).map(ItemStack::copy).toList();}
    public static List<UnsupportedSourceRow> unsupportedSourceRows(){
        var rows=new ArrayList<UnsupportedSourceRow>();
        rows.add(new UnsupportedSourceRow(id("plasma_forge/fusionvessel"),"Legacy single vessel is not the published925-cell torus; physical assembly remains authoritative"));
        rows.add(new UnsupportedSourceRow(id("plasma_forge/schrabhammer"),"Published hammer is a plain item, not the original functional weapon"));
        rows.add(new UnsupportedSourceRow(id("plasma_forge/fensusan"),"FEnSU facility is not ported"));
        return List.copyOf(rows);
    }
}
