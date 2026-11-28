package com.hbm_m.gametest;

import com.hbm_m.config.ModClothConfig;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.tags_and_tiers.ModPowders;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.recipe.CombinationOvenRecipe;
import java.lang.reflect.Proxy;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.RegistryAccess;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Tuple;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Optional ProjectE's real collector and solver, without optional discovery signatures. */
@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class CombinationCompletionEmcGameTests {
    private static final List<String> RESERVED=List.of("coal_briquette","lignite_briquette","wood_briquette","sugar_cane");
    private static final List<String> SOLID_ONLY=List.of("crude_tar","crack_tar","coal_tar","wood_tar","clay");
    private record Conversion(int count,Object output,Map<?,?> bill){}
    private record Graph(Object graph,Object collector){}
    private static ResourceLocation id(String path){return ResourceLocation.fromNamespaceAndPath("hbm_m",path);}
    private static Class<?> collector()throws Exception{return Class.forName("moze_intel.projecte.api.mapper.collector.IMappingCollector");}
    private static Object item(ItemStack stack)throws Exception{return Class.forName("moze_intel.projecte.api.nss.NSSItem").getMethod("createItem",ItemStack.class).invoke(null,stack.copyWithCount(1));}
    private static Object fluid(ResourceLocation id)throws Exception{return Class.forName("moze_intel.projecte.api.nss.NSSFluid").getMethod("createFluid",ResourceLocation.class).invoke(null,id);}
    private static Object groups()throws Exception{
        var type=Class.forName("moze_intel.projecte.api.mapper.recipe.INSSFakeGroupManager");var known=new HashMap<Set<?>,Object>();
        return Proxy.newProxyInstance(type.getClassLoader(),new Class<?>[]{type},(proxy,method,args)->{
            if(method.getName().equals("getOrCreateFakeGroup")){
                var choices=Set.copyOf((java.util.Collection<?>)args[0]);var old=known.get(choices);
                if(old!=null)return new Tuple<>(old,false);
                var fake=Class.forName("moze_intel.projecte.api.nss.NSSFake").getMethod("create",String.class).invoke(null,"hbm_combination_completion_qa_"+known.size());
                known.put(choices,fake);return new Tuple<>(fake,true);
            }
            return switch(method.getName()){case "toString"->"combination-real-groups";case "hashCode"->System.identityHashCode(proxy);case "equals"->proxy==args[0];default->throw new AssertionError("Unexpected group call: "+method);};
        });
    }
    private static Object recorder(List<Conversion> rows)throws Exception{
        return Proxy.newProxyInstance(collector().getClassLoader(),new Class<?>[]{collector()},(proxy,method,args)->{
            if(method.getName().equals("addConversion")&&args[2] instanceof Map<?,?> bill){
                if(args[1]==null)throw new AssertionError("Null Combination output NSS");
                rows.add(new Conversion((Integer)args[0],args[1],Map.copyOf(bill)));return null;
            }
            return switch(method.getName()){case "toString"->"combination-no-anchor-recorder";case "hashCode"->System.identityHashCode(proxy);case "equals"->proxy==args[0];default->throw new AssertionError("Combination callback published a value anchor: "+method);};
        });
    }
    private static Recipe<?> recipe(GameTestHelper h,String path){return h.getLevel().getRecipeManager().byKey(id(path)).orElseThrow();}
    private static CombinationOvenRecipe oven(GameTestHelper h,String name){return (CombinationOvenRecipe)recipe(h,"combination_oven/"+name);}
    private static void machine(GameTestHelper h,Object target,Object groups,Recipe<?> recipe)throws Exception{
        var type=Class.forName("com.hbm_m.compat.projecte.HbmMachineRecipeMapper");
        type.getMethod("handleRecipe",collector(),Recipe.class,RegistryAccess.class,Class.forName("moze_intel.projecte.api.mapper.recipe.INSSFakeGroupManager"))
                .invoke(type.getConstructor().newInstance(),target,recipe,h.getLevel().registryAccess(),groups);
    }
    private static void mapActual(String mapper,Object target)throws Exception{
        var method=Class.forName("com.hbm_m.compat.projecte."+mapper).getDeclaredMethod("mapActual",collector());
        method.setAccessible(true);method.invoke(null,target);
    }
    private static Graph graph()throws Exception{
        var arithmetic=Class.forName("moze_intel.projecte.api.mapper.arithmetic.IValueArithmetic");
        var hidden=Class.forName("moze_intel.projecte.emc.arithmetic.HiddenBigFractionArithmetic").getConstructor().newInstance();
        var graph=Class.forName("moze_intel.projecte.emc.SimpleGraphMapper").getConstructor(arithmetic).newInstance(hidden);
        var target=Class.forName("moze_intel.projecte.emc.collector.LongToBigFractionCollector").getConstructor(Class.forName("moze_intel.projecte.api.mapper.collector.IExtendedMappingCollector")).newInstance(graph);
        return new Graph(graph,target);
    }
    // Test fixtures simulate values already known to ProjectE. The production
    // callback is separately recorded above and may never publish any anchor.
    private static void seed(Graph graph,Object stack,long price)throws Exception{collector().getMethod("setValueBefore",Object.class,Comparable.class).invoke(graph.collector(),stack,price);}
    @SuppressWarnings("unchecked") private static Map<Object,Object> solve(Graph graph)throws Exception{return (Map<Object,Object>)graph.graph().getClass().getMethod("generateValues").invoke(graph.graph());}
    private static void exact(GameTestHelper h,Map<Object,Object> prices,Object stack,long price)throws Exception{
        var value=prices.get(stack);h.assertTrue(value!=null,"Actual ProjectE solver lost "+stack);
        var n=(BigInteger)value.getClass().getMethod("getNumerator").invoke(value);var d=(BigInteger)value.getClass().getMethod("getDenominator").invoke(value);
        h.assertTrue(n.equals(d.multiply(BigInteger.valueOf(price))),"Unexpected actual ProjectE value "+stack+"="+value+", expected "+price);
    }
    private static void noPositivePrice(GameTestHelper h,Map<Object,Object> prices,Object stack)throws Exception{
        var value=prices.get(stack);
        h.assertTrue(value==null||((BigInteger)value.getClass().getMethod("getNumerator").invoke(value)).signum()<=0,
                "Infeasible source coproduct invoice manufactured positive EMC: "+stack+"="+value);
    }
    private static void thermalSource(GameTestHelper h,CombinationOvenRecipe source){
        h.assertTrue(source.isThermal()&&source.getHeatRequired()==20000&&source.getInputCount()==1
                &&source.getFluidId()==null&&source.getFluidAmount()==0&&source.getInput().getItems().length>0,
                "Actual source recipe changed heat/count, gained a fluid input, or lost its ingredient: "+source.getId());
    }

    @GameTest(template="empty",batch="combination_completion_emc")
    public static void actualResidualAndFluidOnlyInvoicesRespectAllPoliciesWithoutRepricingSolids(GameTestHelper h)throws Exception{
        if(!Boolean.getBoolean("hbm_m.expectProjectE")){h.succeed();return;}
        var config=ModClothConfig.get();var before=config.projectEPolicy;
        try{for(var policy:ModClothConfig.ProjectEPolicy.values()){
            config.projectEPolicy=policy;
            for(var name:RESERVED){
                var source=oven(h,name);thermalSource(h,source);var rows=new ArrayList<Conversion>();
                machine(h,recorder(rows),policy==ModClothConfig.ProjectEPolicy.OFF?null:groups(),source);
                if(policy==ModClothConfig.ProjectEPolicy.OFF){h.assertTrue(rows.isEmpty(),"OFF emitted residual conversions");continue;}
                int amount=switch(name){case "coal_briquette"->150;case "lignite_briquette"->100;case "wood_briquette"->500;default->50;};
                int count=name.equals("sugar_cane")?2:1;var solid=item(source.getOutput());var liquid=fluid(source.getFluidOutputId());
                h.assertTrue(source.getOutput().getCount()==count&&source.getFluidOutputAmount()==amount,"Source coproduct quantities changed: "+name);
                var expected=Map.of(item(source.getInput().getItems()[0]),1,solid,-count);
                h.assertTrue(rows.size()==1&&rows.get(0).count()==amount&&rows.get(0).output().equals(liquid)&&rows.get(0).bill().equals(expected)
                        &&rows.stream().noneMatch(row->row.output().equals(solid)),"Residual callback duplicated a solid's value or changed its bill: "+name+"/"+policy);
            }
            var sodium=oven(h,"sodium");thermalSource(h,sodium);var rows=new ArrayList<Conversion>();
            machine(h,recorder(rows),policy==ModClothConfig.ProjectEPolicy.OFF?null:groups(),sodium);
            if(policy==ModClothConfig.ProjectEPolicy.OFF){h.assertTrue(rows.isEmpty(),"OFF emitted fluid-only conversions");continue;}
            var target=fluid(sodium.getFluidOutputId());var outputs=rows.stream().filter(row->row.output().equals(target)).toList();
            // The ResourceLocation overload permits an NSS comparison fixture;
            // createItem(ItemStack.EMPTY) correctly rejects AIR itself.
            var air=Class.forName("moze_intel.projecte.api.nss.NSSItem").getMethod("createItem",ResourceLocation.class)
                    .invoke(null,ResourceLocation.fromNamespaceAndPath("minecraft","air"));
            h.assertTrue(!sodium.hasItemOutput()&&sodium.hasFluidOutput()&&sodium.getFluidOutputAmount()==100&&outputs.size()==1
                    &&outputs.get(0).count()==100&&outputs.get(0).bill().size()==1&&outputs.get(0).bill().containsValue(1)
                    &&rows.stream().noneMatch(row->row.output().equals(air)||row.bill().containsKey(air)),"Fluid-only sodium became AIR, free fluid, or an incorrect quantity");
        }}finally{config.projectEPolicy=before;}
        MainRegistry.LOGGER.info("HBM_COMBINATION_OPTIONAL_EMC_INVOICES_PASS actualCallbacks=true allPolicies=true reservedSolidCoproducts=true sodium100=true noProductionAnchors=true");h.succeed();
    }

    @GameTest(template="empty",batch="combination_completion_emc")
    public static void actualItemOnlyCallbacksAvoidNullFluidAndQuarantineUnsafeWoodTarInference(GameTestHelper h)throws Exception{
        if(!Boolean.getBoolean("hbm_m.expectProjectE")){h.succeed();return;}
        var config=ModClothConfig.get();var before=config.projectEPolicy;
        try{for(var policy:ModClothConfig.ProjectEPolicy.values()){
            config.projectEPolicy=policy;
            for(var name:SOLID_ONLY){
                var source=oven(h,name);thermalSource(h,source);var rows=new ArrayList<Conversion>();
                machine(h,recorder(rows),policy==ModClothConfig.ProjectEPolicy.OFF?null:groups(),source);
                if(policy==ModClothConfig.ProjectEPolicy.OFF){h.assertTrue(rows.isEmpty(),"OFF emitted item-only conversions");continue;}
                if(name.equals("wood_tar")||name.equals("crude_tar")){
                    h.assertTrue(rows.isEmpty()&&source.hasItemOutput()&&!source.hasFluidOutput()
                            &&source.getOutput().is(name.equals("wood_tar")?ModItems.COAL_COKE.get():ModItems.PETROLEUM_COKE.get())
                            &&source.getOutput().getCount()==1,"Unsafe tar price inference was enabled or its physical source recipe changed: "+name);continue;
                }
                h.assertTrue(source.hasItemOutput()&&!source.hasFluidOutput()&&source.getFluidOutputId()==null&&source.getFluidOutputAmount()==0
                        &&source.getOutput().getCount()==1&&rows.size()==1&&rows.get(0).count()==1
                        &&rows.get(0).output().equals(item(source.getOutput()))
                        &&rows.get(0).bill().equals(Map.of(item(source.getInput().getItems()[0]),1)),"Item-only tar/clay lost its exact source invoice: "+name);
                h.assertTrue(!rows.get(0).output().getClass().getName().endsWith("NSSFluid")
                        &&rows.get(0).bill().keySet().stream().noneMatch(key->key.getClass().getName().endsWith("NSSFluid")),"Absent item-only fluid became an NSSFluid: "+name);
            }
        }
            config.projectEPolicy=ModClothConfig.ProjectEPolicy.BALANCED;var graph=graph();var groups=groups();
            for(var name:SOLID_ONLY){var source=oven(h,name);seed(graph,item(source.getInput().getItems()[0]),64);machine(h,graph.collector(),groups,source);}
            // An existing fixed vanilla brick value must not be overwritten.
            seed(graph,item(oven(h,"clay").getOutput()),64);
            var prices=solve(graph);for(var name:SOLID_ONLY)exact(h,prices,item(oven(h,name).getOutput()),64);
            var sodium=oven(h,"sodium");var sodiumGraph=graph();for(var input:sodium.getInput().getItems())seed(sodiumGraph,item(input),1000);
            machine(h,sodiumGraph.collector(),groups(),sodium);exact(h,solve(sodiumGraph),fluid(sodium.getFluidOutputId()),10);
        }finally{config.projectEPolicy=before;}
        MainRegistry.LOGGER.info("HBM_COMBINATION_ITEM_ONLY_EMC_PASS threeSafeCallbacks=true unsafeWoodAndCrudeTarInferenceQuarantined=true fivePhysicalRowsPreserved=true noNullNssFluid=true actualHiddenFractionSolver=true sodium1000To100=true fixedBrickValuePreserved=true");h.succeed();
    }

    @GameTest(template="empty",batch="combination_completion_emc")
    public static void realUpstreamBriquetteGraphReservesKnownSolidsAndLeavesInfeasibleVanillaResidualsUnpriced(GameTestHelper h)throws Exception{
        if(!Boolean.getBoolean("hbm_m.expectProjectE")){h.succeed();return;}
        var config=ModClothConfig.get();var before=config.projectEPolicy;
        try{config.projectEPolicy=ModClothConfig.ProjectEPolicy.BALANCED;
            for(boolean infeasible:new boolean[]{false,true}){
                var graph=graph();var groups=groups();
                // Deliberately divisible QA prices expose the residual exactly;
                // cheap vanilla-like inputs separately expose the real conflict.
                seed(graph,item(new ItemStack(Items.OAK_LOG)),infeasible?32:2512);
                seed(graph,item(new ItemStack(Items.OAK_PLANKS)),infeasible?8:628);
                seed(graph,item(new ItemStack(Items.CHARCOAL)),128);
                seed(graph,item(new ItemStack(Items.SUGAR)),32);
                seed(graph,item(new ItemStack(Items.SUGAR_CANE)),infeasible?32:114);
                for(var name:List.of("coal","lignite")){
                    var press=recipe(h,"briquette/"+name);
                    // These are raw dust fixtures, not finished briquette seeds.
                    for(var dust:press.getIngredients().get(1).getItems())seed(graph,item(dust),name.equals("coal")?151:101);
                }
                seed(graph,item(new ItemStack(ModItems.COAL_COKE.get())),1);
                seed(graph,item(new ItemStack(ModItems.LIGNITE_COKE.get())),1);
                for(var path:List.of("shredder/log_sawdust","shredder/plank_sawdust","briquette/coal","briquette/lignite","briquette/wood"))
                    machine(h,graph.collector(),groups,recipe(h,path));
                for(var name:RESERVED)machine(h,graph.collector(),groups,oven(h,name));
                var prices=solve(graph);
                exact(h,prices,item(new ItemStack(ModItems.COAL_BRIQUETTE.get())),151);
                exact(h,prices,item(new ItemStack(ModItems.LIGNITE_BRIQUETTE.get())),101);
                exact(h,prices,item(new ItemStack(ModItems.POWDER_SAWDUST.get())),infeasible?8:628);
                exact(h,prices,item(new ItemStack(ModItems.WOOD_BRIQUETTE.get())),infeasible?8:628);
                exact(h,prices,item(new ItemStack(Items.CHARCOAL)),128);exact(h,prices,item(new ItemStack(Items.SUGAR)),32);
                exact(h,prices,fluid(oven(h,"coal_briquette").getFluidOutputId()),1);
                for(var name:List.of("wood_briquette","sugar_cane")){
                    var output=fluid(oven(h,name).getFluidOutputId());
                    if(infeasible)noPositivePrice(h,prices,output);else exact(h,prices,output,1);
                }
                exact(h,prices,item(new ItemStack(Items.SUGAR_CANE)),infeasible?32:114);
                exact(h,prices,item(new ItemStack(Items.OAK_LOG)),infeasible?32:2512);
            }
        }finally{config.projectEPolicy=before;}
        MainRegistry.LOGGER.info("HBM_COMBINATION_RESIDUAL_EMC_GRAPH_PASS actualPressAndShredderCallbacks=true realHiddenFractionSolver=true fixedVanillaValuesPreserved=true feasibleResidualsConserved=true impossibleResidualsNotFaked=true");h.succeed();
    }

    @GameTest(template="empty",batch="combination_completion_emc")
    public static void completeWoodTarAndCokeGraphCannotEraseSourceDerivedCoalCokePrices(GameTestHelper h)throws Exception{
        if(!Boolean.getBoolean("hbm_m.expectProjectE")){h.succeed();return;}
        var config=ModClothConfig.get();var before=config.projectEPolicy;
        try{config.projectEPolicy=ModClothConfig.ProjectEPolicy.BALANCED;
            Object baselinePet=null;
            for(boolean completion:new boolean[]{false,true}){
                var graph=graph();var groups=groups();
                seed(graph,item(new ItemStack(Items.COAL)),128);
                seed(graph,item(new ItemStack(ModItems.getPowders(ModPowders.COAL).get())),128);
                seed(graph,item(new ItemStack(ModItems.LIGNITE.get())),64);
                seed(graph,item(new ItemStack(ModItems.LIGNITE_POWDER.get())),64);
                seed(graph,item(new ItemStack(Items.OAK_LOG)),32);seed(graph,item(new ItemStack(Items.OAK_PLANKS)),8);
                seed(graph,item(new ItemStack(Items.OAK_SAPLING)),32);seed(graph,item(new ItemStack(Items.CHARCOAL)),128);
                seed(graph,item(new ItemStack(Items.SUGAR_CANE)),32);seed(graph,item(new ItemStack(Items.SUGAR)),32);
                if(!completion)for(var name:List.of("coal_coke","coal_dust_coke","lignite_coke","lignite_dust_coke","log_pyrolysis","sapling_pyrolysis"))
                    machine(h,graph.collector(),groups,oven(h,name));
                mapActual("HbmSolidificationEMCMapper",graph.collector());mapActual("HbmTarProcessingEMCMapper",graph.collector());
                mapActual("HbmCokingEMCMapper",graph.collector());mapActual("HbmCrackingEMCMapper",graph.collector());
                if(completion){
                    for(var path:List.of("shredder/log_sawdust","shredder/plank_sawdust","briquette/coal","briquette/lignite","briquette/wood"))
                        machine(h,graph.collector(),groups,recipe(h,path));
                    var thermal=h.getLevel().getRecipeManager().getAllRecipesFor(CombinationOvenRecipe.Type.INSTANCE).stream().filter(CombinationOvenRecipe::isThermal).toList();
                    h.assertTrue(thermal.size()==53,"Complete coupled graph fixture lost one of the53 actual thermal rows");
                    for(var source:thermal)machine(h,graph.collector(),groups,source);
                }
                var prices=solve(graph);
                var pet=prices.get(item(new ItemStack(ModItems.PETROLEUM_COKE.get())));
                if(!completion)baselinePet=pet;
                else if(baselinePet!=null&&((BigInteger)baselinePet.getClass().getMethod("getNumerator").invoke(baselinePet)).signum()>0)
                    h.assertTrue(pet!=null&&((BigInteger)pet.getClass().getMethod("getNumerator").invoke(pet)).signum()>0,
                            "Completion erased already-positive source-derived petroleum coke; baseline="+baselinePet+", completion="+pet);
                MainRegistry.LOGGER.info("HBM_COMBINATION_COUPLED_EMC_TRACE completion={} coalCoke={} ligniteCoke={} petroleumCoke={} woodoil={} woodTar={} bitumen={} crudeTar={} crackTar={} coalTar={} creosote={}",
                        completion,prices.get(item(new ItemStack(ModItems.COAL_COKE.get()))),prices.get(item(new ItemStack(ModItems.LIGNITE_COKE.get()))),
                        prices.get(item(new ItemStack(ModItems.PETROLEUM_COKE.get()))),prices.get(fluid(id("woodoil"))),prices.get(item(new ItemStack(ModItems.WOOD_TAR.get()))),
                        prices.get(fluid(id("bitumen"))),prices.get(item(new ItemStack(ModItems.CRUDE_TAR.get()))),prices.get(item(new ItemStack(ModItems.CRACK_TAR.get()))),
                        prices.get(item(new ItemStack(ModItems.COAL_TAR.get()))),prices.get(fluid(id("coalcreosote"))));
                exact(h,prices,item(new ItemStack(ModItems.COAL_COKE.get())),1);
                exact(h,prices,item(new ItemStack(ModItems.LIGNITE_COKE.get())),1);
                exact(h,prices,item(new ItemStack(Items.COAL)),128);exact(h,prices,item(new ItemStack(ModItems.LIGNITE.get())),64);
                exact(h,prices,item(new ItemStack(Items.CHARCOAL)),128);exact(h,prices,item(new ItemStack(Items.SUGAR)),32);
            }
        }finally{config.projectEPolicy=before;}
        MainRegistry.LOGGER.info("HBM_COMBINATION_COUPLED_EMC_GRAPH_PASS actualCompleteThermalCatalog=true actualSolidifierAndAnyTarCallbacks=true noFinishedCokeAnchors=true rawCoal128Lignite64=true coalAndLigniteCokeRemainOne=true");h.succeed();
    }
}
