package com.hbm_m.gametest;

import com.hbm_m.config.ModClothConfig;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.item.tags_and_tiers.ModPowders;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.recipe.CombinationOvenRecipe;
import com.hbm_m.recipe.CokerRecipes;
import java.lang.reflect.Proxy;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Tuple;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Real optional ProjectE callbacks and arithmetic; no optional discovery signatures. */
@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class CokeEmcGameTests {
    private static final List<String> PRODUCERS=List.of("coal_coke","coal_dust_coke","lignite_coke","lignite_dust_coke");
    private record Conversion(int count,Object output,Map<?,?> bill){}
    private record Graph(Object graph,Object collector){}
    private record Fraction(BigInteger n,BigInteger d){
        Fraction times(long value){return new Fraction(n.multiply(BigInteger.valueOf(value)),d);}
        Fraction plus(Fraction other){return new Fraction(n.multiply(other.d).add(other.n.multiply(d)),d.multiply(other.d));}
        boolean atMost(long value){return n.compareTo(d.multiply(BigInteger.valueOf(value)))<=0;}
    }
    private static ResourceLocation id(String path){return ResourceLocation.fromNamespaceAndPath("hbm_m",path);}
    private static Class<?> collector()throws Exception{return Class.forName("moze_intel.projecte.api.mapper.collector.IMappingCollector");}
    private static Object item(ItemStack stack)throws Exception{return Class.forName("moze_intel.projecte.api.nss.NSSItem").getMethod("createItem",ItemStack.class).invoke(null,stack.copyWithCount(1));}
    private static Object fluid()throws Exception{return Class.forName("moze_intel.projecte.api.nss.NSSFluid").getMethod("createFluid",net.minecraft.world.level.material.Fluid.class).invoke(null,ModFluids.COALCREOSOTE.getSource());}
    private static Object recorder(List<Conversion> rows)throws Exception{
        return Proxy.newProxyInstance(collector().getClassLoader(),new Class<?>[]{collector()},(proxy,method,args)->{
            if(method.getName().equals("addConversion")&&args[2] instanceof Map<?,?> bill){rows.add(new Conversion((Integer)args[0],args[1],Map.copyOf(bill)));return null;}
            return switch(method.getName()){case "toString"->"coke-no-anchor-recorder";case "hashCode"->System.identityHashCode(proxy);case "equals"->proxy==args[0];default->throw new AssertionError("Coke mapper published an anchor or unsupported operation: "+method);};
        });
    }
    private static Object groups()throws Exception{
        var type=Class.forName("moze_intel.projecte.api.mapper.recipe.INSSFakeGroupManager");var known=new HashMap<Set<?>,Object>();
        return Proxy.newProxyInstance(type.getClassLoader(),new Class<?>[]{type},(proxy,method,args)->{
            if(method.getName().equals("getOrCreateFakeGroup")){
                var choices=Set.copyOf((java.util.Collection<?>)args[0]);var previous=known.get(choices);
                if(previous!=null)return new Tuple<>(previous,false);
                var fake=Class.forName("moze_intel.projecte.api.nss.NSSFake").getMethod("create",String.class).invoke(null,"hbm_coke_qa_"+known.size());
                known.put(choices,fake);return new Tuple<>(fake,true);
            }
            return switch(method.getName()){case "toString"->"coke-actual-ingredient-groups";case "hashCode"->System.identityHashCode(proxy);case "equals"->proxy==args[0];default->throw new AssertionError("Unexpected coke group operation: "+method);};
        });
    }
    private static Recipe<?> recipe(GameTestHelper h,String path){return h.getLevel().getRecipeManager().byKey(id(path)).orElseThrow();}
    private static void machine(GameTestHelper h,Object target,Object groups,Recipe<?> recipe)throws Exception{
        var type=Class.forName("com.hbm_m.compat.projecte.HbmMachineRecipeMapper");
        type.getMethod("handleRecipe",collector(),Recipe.class,RegistryAccess.class,Class.forName("moze_intel.projecte.api.mapper.recipe.INSSFakeGroupManager"))
                .invoke(type.getConstructor().newInstance(),target,recipe,h.getLevel().registryAccess(),groups);
    }
    private static Graph graph()throws Exception{
        var arithmetic=Class.forName("moze_intel.projecte.api.mapper.arithmetic.IValueArithmetic");
        var hidden=Class.forName("moze_intel.projecte.emc.arithmetic.HiddenBigFractionArithmetic").getConstructor().newInstance();
        var graph=Class.forName("moze_intel.projecte.emc.SimpleGraphMapper").getConstructor(arithmetic).newInstance(hidden);
        var adapter=Class.forName("moze_intel.projecte.emc.collector.LongToBigFractionCollector").getConstructor(Class.forName("moze_intel.projecte.api.mapper.collector.IExtendedMappingCollector")).newInstance(graph);
        return new Graph(graph,adapter);
    }
    private static void anchor(Graph graph,Object source,long value)throws Exception{collector().getMethod("setValueBefore",Object.class,Comparable.class).invoke(graph.collector(),source,value);}
    @SuppressWarnings("unchecked") private static Map<Object,Object> values(Graph graph)throws Exception{return (Map<Object,Object>)graph.graph().getClass().getMethod("generateValues").invoke(graph.graph());}
    private static Fraction price(GameTestHelper h,Map<Object,Object> prices,Object source)throws Exception{
        var value=prices.get(source);h.assertTrue(value!=null,"Actual ProjectE graph lost source-derived "+source);
        return new Fraction((BigInteger)value.getClass().getMethod("getNumerator").invoke(value),(BigInteger)value.getClass().getMethod("getDenominator").invoke(value));
    }
    @GameTest(template="empty",batch="coke_emc")
    public static void actualFourCokeRecipesShareTheirCompleteItemAndCreosoteInvoiceUnderEveryPolicy(GameTestHelper h)throws Exception{
        if(!Boolean.getBoolean("hbm_m.expectProjectE")){h.succeed();return;}
        var config=ModClothConfig.get();var before=config.projectEPolicy;
        try{for(var policy:ModClothConfig.ProjectEPolicy.values()){
            config.projectEPolicy=policy;
            for(var name:PRODUCERS){
                var actual=(CombinationOvenRecipe)recipe(h,"combination_oven/"+name);var rows=new ArrayList<Conversion>();
                machine(h,recorder(rows),policy==ModClothConfig.ProjectEPolicy.OFF?null:groups(),actual);
                if(policy==ModClothConfig.ProjectEPolicy.OFF){h.assertTrue(rows.isEmpty(),"OFF emitted a coke recipe/group conversion");continue;}
                boolean lignite=name.startsWith("lignite");int amount=lignite?50:100;
                h.assertTrue(actual.isPyrolysis()&&actual.getHeatRequired()==20000&&actual.getInputCount()==1
                        &&actual.getOutput().getCount()==1&&actual.getFluidOutputAmount()==amount
                        &&actual.getFluidOutput()==ModFluids.COALCREOSOTE.getSource()
                        &&actual.getOutput().is(lignite?ModItems.LIGNITE_COKE.get():ModItems.COAL_COKE.get()),"Actual coke source recipe changed its coupled invoice: "+name);
                var solid=item(actual.getOutput());var liquid=fluid();
                var a=rows.stream().filter(row->row.output().equals(solid)).findFirst().orElseThrow();
                var b=rows.stream().filter(row->row.output().equals(liquid)).findFirst().orElseThrow();
                h.assertTrue(a.count()==amount+1&&b.count()==amount+1&&a.bill().equals(b.bill())&&a.bill().size()==1
                        &&a.bill().values().stream().allMatch(value->Integer.valueOf(1).equals(value))
                        &&rows.stream().filter(row->row.output().equals(solid)||row.output().equals(liquid)).count()==2,
                        "Coke and creosote received independent prices or an unpriced negative reservation: "+name);
                h.assertTrue(a.bill().keySet().stream().noneMatch(key->key.equals(solid)||key.equals(liquid)),"Finished coke/creosote became its own price seed");
            }
        }}finally{config.projectEPolicy=before;}
        MainRegistry.LOGGER.info("HBM_COKE_EMC_INVOICES_PASS actualFourRecipeCallbacks=true sharedCoproductPools=true offAndBothActivePolicies=true noAnchors=true");h.succeed();
    }
    @GameTest(template="empty",batch="coke_emc")
    public static void realCokeCreosoteCokerSteelAndGraphiteGraphConservesEverySimultaneousProduct(GameTestHelper h)throws Exception{
        if(!Boolean.getBoolean("hbm_m.expectProjectE")){h.succeed();return;}
        var config=ModClothConfig.get();var before=config.projectEPolicy;
        try{
            config.projectEPolicy=ModClothConfig.ProjectEPolicy.BALANCED;var graph=graph();
            anchor(graph,item(new ItemStack(Items.COAL)),256);anchor(graph,item(new ItemStack(ModItems.getPowders(ModPowders.COAL).get())),256);
            anchor(graph,item(new ItemStack(ModItems.LIGNITE.get())),64);anchor(graph,item(new ItemStack(ModItems.LIGNITE_POWDER.get())),64);
            anchor(graph,item(new ItemStack(Items.IRON_INGOT)),256);anchor(graph,item(new ItemStack(Items.IRON_ORE)),768);
            var groups=groups();for(var name:PRODUCERS)machine(h,graph.collector(),groups,recipe(h,"combination_oven/"+name));
            var mapper=Class.forName("com.hbm_m.compat.projecte.HbmCokingEMCMapper").getDeclaredMethod("mapActual",collector());
            mapper.setAccessible(true);mapper.invoke(null,graph.collector());
            for(var name:List.of("graphite_from_coke","blast_furnace/steel_from_any_coke","blast_furnace/steel_from_ore_any_coke"))
                machine(h,graph.collector(),groups,recipe(h,name));
            var prices=values(graph);var creosote=price(h,prices,fluid());
            for(boolean lignite:new boolean[]{false,true}){
                var coke=price(h,prices,item(new ItemStack(lignite?ModItems.LIGNITE_COKE.get():ModItems.COAL_COKE.get())));
                h.assertTrue(coke.n().signum()>0&&creosote.n().signum()>0&&coke.plus(creosote.times(lignite?50:100)).atMost(lignite?64:256),
                        "Actual coke+all creosote exceeds its one raw-material bill");
            }
            var source=CokerRecipes.resolve(ModFluids.COALCREOSOTE.getSource());var downstream=price(h,prices,item(source.output())).times(source.output().getCount());
            var byproduct=Class.forName("moze_intel.projecte.api.nss.NSSFluid").getMethod("createFluid",net.minecraft.world.level.material.Fluid.class).invoke(null,source.byproduct());
            downstream=downstream.plus(price(h,prices,byproduct).times(source.byproductAmount()));
            h.assertTrue(downstream.n().multiply(creosote.d()).compareTo(creosote.n().multiply(BigInteger.valueOf(source.inputAmount())).multiply(downstream.d()))<=0,
                    "Actual earned-creosote Coker products duplicated the feed value");
            var graphite=price(h,prices,item(new ItemStack(ModItems.getIngot(ModIngots.GRAPHITE).get())));
            var steel=price(h,prices,item(new ItemStack(ModItems.getIngot(ModIngots.STEEL).get())));
            var cheapest=price(h,prices,item(new ItemStack(ModItems.LIGNITE_COKE.get())));
            h.assertTrue(graphite.n().signum()>0&&graphite.n().multiply(cheapest.d()).compareTo(cheapest.n().multiply(graphite.d()))<=0,
                    "Reusable graphite stamp was charged or ANY_COKE omitted a genuine cheap member");
            h.assertTrue(steel.n().signum()>0&&steel.atMost(257)&&steel.times(3).atMost(769),"Actual ANY_COKE steel lost iron input or multiplied EMC");
        }finally{config.projectEPolicy=before;}
        MainRegistry.LOGGER.info("HBM_COKE_EMC_GRAPH_PASS actualHiddenFractionSolver=true rawFeedsOnly=true cokeAndAllCreosoteConserved=true earnedCokerProductsConserved=true actualSteelAndGraphiteCallbacks=true noUtilityAnchors=true");h.succeed();
    }
    @GameTest(template="empty",batch="coke_emc")
    public static void forgedStateAndUnboundedAlternativesCannotBecomePlainCoalCokePrices(GameTestHelper h)throws Exception{
        if(!Boolean.getBoolean("hbm_m.expectProjectE")){h.succeed();return;}
        var config=ModClothConfig.get();var before=config.projectEPolicy;
        try{
            config.projectEPolicy=ModClothConfig.ProjectEPolicy.BALANCED;
            var source=(CombinationOvenRecipe)recipe(h,"combination_oven/coal_coke");
            var stateful=source.getOutput();stateful.getOrCreateTag().putLong("storedHeat",Long.MAX_VALUE);
            var oversized=BuiltInRegistries.ITEM.stream().filter(value->value!=Items.AIR&&value.getMaxDamage()==0).limit(257).map(ItemStack::new).toArray(ItemStack[]::new);
            h.assertTrue(oversized.length==257,"Oversized-tag regression fixture is not actually oversized");
            for(var candidate:List.of(
                    new CombinationOvenRecipe(source.getId(),source.getInput(),1,null,0,stateful,20000,id("coalcreosote"),100),
                    new CombinationOvenRecipe(source.getId(),Ingredient.of(oversized),1,null,0,source.getOutput(),20000,id("coalcreosote"),100))){
                var rows=new ArrayList<Conversion>();machine(h,recorder(rows),groups(),candidate);
                h.assertTrue(rows.isEmpty(),"Coke callback flattened item state or truncated an unbounded tag into a valid price");
            }
        }finally{config.projectEPolicy=before;}h.succeed();
    }
    @GameTest(template="empty",batch="coke_emc")
    public static void liveProjectePricesRestoredCokesFromRawSourcesWithoutRepricingFinishedItems(GameTestHelper h)throws Exception{
        if(!Boolean.getBoolean("hbm_m.expectProjectE")||ModClothConfig.get().projectEPolicy==ModClothConfig.ProjectEPolicy.OFF){h.succeed();return;}
        var proxy=Class.forName("moze_intel.projecte.api.ProjectEAPI").getMethod("getEMCProxy").invoke(null);
        var get=Class.forName("moze_intel.projecte.api.proxy.IEMCProxy").getMethod("getValue",ItemStack.class);
        long coal=((Number)get.invoke(proxy,new ItemStack(Items.COAL))).longValue();
        long lignite=((Number)get.invoke(proxy,new ItemStack(ModItems.LIGNITE.get()))).longValue();
        long a=((Number)get.invoke(proxy,new ItemStack(ModItems.COAL_COKE.get()))).longValue();
        long b=((Number)get.invoke(proxy,new ItemStack(ModItems.LIGNITE_COKE.get()))).longValue();
        h.assertTrue(coal>0&&lignite==64&&a>0&&b>0&&a<=coal&&b<=lignite,
                "Actual live coke prices are missing or exceed raw-source values: coal="+coal+" lignite="+lignite+" cokes="+a+"/"+b);
        MainRegistry.LOGGER.info("HBM_COKE_LIVE_EMC_PASS actualGlobalGraph=true ownedRawLignite64=true coal={} lignite={} coalCoke={} ligniteCoke={} finishedCokeAnchors=false",coal,lignite,a,b);
        h.succeed();
    }
}
