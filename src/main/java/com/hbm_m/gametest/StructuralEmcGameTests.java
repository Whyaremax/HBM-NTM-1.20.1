package com.hbm_m.gametest;

import com.hbm_m.config.ModClothConfig;
import com.hbm_m.inventory.fluid.FluidType;
import com.hbm_m.inventory.material.MaterialType;
import com.hbm_m.inventory.recipes.ArcWelderRecipes;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.material.ItemCastMold;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.recipe.CrucibleSmeltingRecipes;
import com.hbm_m.recipe.MoldCastingRecipes;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Real first-match casting/welding bills, with no molten-fluid or finished-component price anchors. */
@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class StructuralEmcGameTests {
    private record Conversion(int count,Object output,Map<?,?> inputs){}
    private static Class<?> collectorType()throws ClassNotFoundException{return Class.forName("moze_intel.projecte.api.mapper.collector.IMappingCollector");}
    private static Object recorder(List<Conversion> conversions)throws ClassNotFoundException{
        var type=collectorType();return Proxy.newProxyInstance(type.getClassLoader(),new Class<?>[]{type},(proxy,method,args)->{
            if(method.getName().equals("addConversion")&&args[2] instanceof Map<?,?> inputs){conversions.add(new Conversion((Integer)args[0],args[1],Map.copyOf(inputs)));return null;}
            if(method.getName().equals("hashCode"))return System.identityHashCode(proxy);
            if(method.getName().equals("equals"))return proxy==args[0];
            if(method.getName().equals("toString"))return "HBM structural conversion recorder";
            throw new AssertionError("Structural recipe mapper assigned a fixed price or unexpected economic operation: "+method);
        });
    }
    private static Object nss(ItemStack stack)throws Exception{return Class.forName("moze_intel.projecte.api.nss.NSSItem").getMethod("createItem",ItemStack.class).invoke(null,stack.copyWithCount(1));}
    private static List<Conversion> cast(ItemCastMold.MoldType mold)throws Exception{
        var conversions=new ArrayList<Conversion>();var method=Class.forName("com.hbm_m.compat.projecte.HbmFoundryPipeEMCMapper").getDeclaredMethod("mapMold",collectorType(),ItemCastMold.MoldType.class);
        method.setAccessible(true);method.invoke(null,recorder(conversions),mold);return conversions;
    }
    private static List<Conversion> weld()throws Exception{
        var conversions=new ArrayList<Conversion>();var method=Class.forName("com.hbm_m.compat.projecte.HbmArcWelderEMCMapper").getDeclaredMethod("mapStructuralRecipes",collectorType());
        method.setAccessible(true);method.invoke(null,recorder(conversions));return conversions;
    }
    private static ItemStack steel(){return new ItemStack(ModItems.getIngot(ModIngots.STEEL).get());}
    private static ItemStack castSteel(){return new ItemStack(ModItems.PLATE_CAST_STEEL.get());}
    private static ItemStack weldedSteel(){return new ItemStack(ModItems.PLATE_WELDED_STEEL.get());}

    @GameTest(template="pwr_vessel",batch="structural_emc")
    public static void typedFragmentCastingMapsExactRationalMassWithoutRounding(GameTestHelper h)throws Exception{
        if(!Boolean.getBoolean("hbm_m.expectProjectE")){h.succeed();return;}
        var config=ModClothConfig.get();var old=config.projectEPolicy;
        try{
            config.projectEPolicy=ModClothConfig.ProjectEPolicy.PERMISSIVE;
            var fragment=com.hbm_m.item.industrial.BedrockOreFragments.stack(com.hbm_m.item.industrial.BedrockOreFragments.Kind.IRON,1);
            var source=nss(fragment);
            for(var mold:new ItemCastMold.MoldType[]{ItemCastMold.MoldType.PIPE,ItemCastMold.MoldType.PLATE_CAST}){
                int cost=MoldCastingRecipes.getCost(mold);var output=MoldCastingRecipes.getOutput(mold,MaterialType.IRON);var target=nss(output);
                var conversions=cast(mold).stream().filter(c->c.output().equals(target)&&c.inputs().containsKey(source)).toList();
                h.assertTrue(conversions.size()==1,"Typed iron fragment cast lost or duplicated its actual EMC route");
                var conversion=conversions.get(0);long count=((Number)conversion.inputs().get(source)).longValue();
                h.assertTrue(conversion.inputs().size()==1&&count*1000L*output.getCount()==(long)conversion.count()*cost*9,
                        "Fragment casting mapper rounded 1000/9mB or created material EMC: "+conversion);
            }
        }finally{config.projectEPolicy=old;}h.succeed();
    }

    @GameTest(template="pwr_vessel",batch="structural_emc")
    public static void actualFirstMatchSteelCastingAndWeldingKeepExactMaterialBatchesAndAllPolicies(GameTestHelper h)throws Exception{
        if(!Boolean.getBoolean("hbm_m.expectProjectE")){h.succeed();return;}
        var molten=CrucibleSmeltingRecipes.smelt(steel());
        h.assertTrue(molten!=null&&molten.type==MaterialType.STEEL&&molten.amount==1000
                &&MoldCastingRecipes.getCost(ItemCastMold.MoldType.PLATE_CAST)==2000
                &&MoldCastingRecipes.getCost(ItemCastMold.MoldType.PLATES_CAST)==6000
                &&ItemStack.matches(MoldCastingRecipes.getOutput(ItemCastMold.MoldType.PLATE_CAST,molten.type),castSteel()),"Real crucible/mold material contract changed; do not preserve a fabricated cast-plate mass");
        var actual=ArcWelderRecipes.getRecipe(castSteel().copyWithCount(2),ItemStack.EMPTY,ItemStack.EMPTY);
        h.assertTrue(actual!=null&&ItemStack.matches(actual.output,weldedSteel())&&actual.fluid==null&&actual.duration==100&&actual.consumption==500,"Actual dry welded-steel bill differs from two cast plates");
        var config=ModClothConfig.get();var old=config.projectEPolicy;
        try{
            var source=nss(steel());var plate=nss(castSteel());var welded=nss(weldedSteel());
            var mapperClass=Class.forName("com.hbm_m.compat.projecte.HbmArcWelderEMCMapper");var mapper=mapperClass.getConstructor().newInstance();
            for(var policy:ModClothConfig.ProjectEPolicy.values()){
                config.projectEPolicy=policy;var one=cast(ItemCastMold.MoldType.PLATE_CAST);var three=cast(ItemCastMold.MoldType.PLATES_CAST);var welding=weld();
                boolean enabled=policy==ModClothConfig.ProjectEPolicy.PERMISSIVE;
                h.assertTrue((boolean)mapperClass.getMethod("isAvailable").invoke(mapper)&&one.isEmpty()!=enabled&&three.isEmpty()!=enabled&&welding.isEmpty()!=enabled,"Structural processing leaked outside explicit PERMISSIVE policy");
                if(!enabled)continue;
                h.assertTrue(one.stream().anyMatch(c->c.output().equals(plate)&&c.count()==1&&c.inputs().size()==1&&Integer.valueOf(2).equals(c.inputs().get(source))),"Single cast mold did not conserve2steel→1castplate");
                h.assertTrue(three.stream().anyMatch(c->c.output().equals(plate)&&c.count()==3&&c.inputs().size()==1&&Integer.valueOf(6).equals(c.inputs().get(source))),"Triple cast mold did not conserve6steel→3castplates");
                h.assertTrue(welding.stream().anyMatch(c->c.output().equals(welded)&&c.count()==1&&c.inputs().size()==1&&Integer.valueOf(2).equals(c.inputs().get(plate))),"Real ArcWelder2castplates→1welded bill was not mapped");
            }
        }finally{config.projectEPolicy=old;}h.succeed();
    }

    private static void catalog(ArcWelderRecipes.ArcWelderRecipe... recipes){ArcWelderRecipes.recipes.clear();ArcWelderRecipes.recipes.addAll(List.of(recipes));}
    @GameTest(template="pwr_vessel",batch="structural_emc")
    public static void structuralWeldingResolvesLiveFirstMatchAndRejectsStateFluidAndImpossibleBills(GameTestHelper h)throws Exception{
        if(!Boolean.getBoolean("hbm_m.expectProjectE")){h.succeed();return;}
        var config=ModClothConfig.get();var old=config.projectEPolicy;var saved=List.copyOf(ArcWelderRecipes.recipes);
        try{
            config.projectEPolicy=ModClothConfig.ProjectEPolicy.PERMISSIVE;
            var changed=new ArcWelderRecipes.ArcWelderRecipe(weldedSteel().copyWithCount(2),100,500,ArcWelderRecipes.item(castSteel().copyWithCount(3)));
            catalog(changed);var mapped=weld();var target=nss(weldedSteel());var source=nss(castSteel());
            h.assertTrue(mapped.size()==1&&mapped.get(0).output().equals(target)&&mapped.get(0).count()==2&&Integer.valueOf(3).equals(mapped.get(0).inputs().get(source)),"Changed structural source recipe reused stale2→1coefficients");
            var blocker=new ArcWelderRecipes.ArcWelderRecipe(new ItemStack(Items.IRON_INGOT),100,500,ArcWelderRecipes.item(castSteel().copyWithCount(3)));
            catalog(blocker,changed);h.assertTrue(weld().isEmpty(),"A later shadowed welding recipe got a conversion that the actual machine cannot execute");
            var tagged=weldedSteel();tagged.getOrCreateTag().putLong("energy",123);
            catalog(new ArcWelderRecipes.ArcWelderRecipe(tagged,100,500,ArcWelderRecipes.item(castSteel().copyWithCount(2))));h.assertTrue(weld().isEmpty(),"State-bearing structural output was collapsed to plain EMC");
            catalog(new ArcWelderRecipes.ArcWelderRecipe(weldedSteel(),100,500,new ArcWelderRecipes.FluidRequirement(FluidType.forFluid(Fluids.WATER),1000),ArcWelderRecipes.item(castSteel().copyWithCount(2))));
            h.assertTrue(weld().isEmpty(),"A required welding fluid was silently omitted from its economic bill");
            catalog(new ArcWelderRecipes.ArcWelderRecipe(weldedSteel(),100,500,new ArcWelderRecipes.ArcIngredient(Ingredient.of(castSteel()),Integer.MAX_VALUE)));
            h.assertTrue(weld().isEmpty(),"Impossible overflowing input count was priced as a real single-slot process");
            var taggedInput=castSteel().copyWithCount(2);taggedInput.getOrCreateTag().putBoolean("stored_state",true);
            catalog(new ArcWelderRecipes.ArcWelderRecipe(weldedSteel(),100,500,ArcWelderRecipes.item(taggedInput)));
            h.assertTrue(weld().isEmpty(),"State-bearing structural input was collapsed to a plain material price");
            catalog(new ArcWelderRecipes.ArcWelderRecipe(new ItemStack(ModItems.MOTOR.get()),100,500,ArcWelderRecipes.item(castSteel())));
            h.assertTrue(weld().isEmpty(),"Structural repair broadened into unrelated motors or weapons");
        }finally{ArcWelderRecipes.recipes.clear();ArcWelderRecipes.recipes.addAll(saved);config.projectEPolicy=old;}h.succeed();
    }

    private static long price(ItemStack stack)throws Exception{
        var proxy=Class.forName("moze_intel.projecte.api.ProjectEAPI").getMethod("getEMCProxy").invoke(null);
        return ((Number)Class.forName("moze_intel.projecte.api.proxy.IEMCProxy").getMethod("getValue",ItemStack.class).invoke(proxy,stack)).longValue();
    }
    @GameTest(template="empty",batch="structural_emc")
    public static void realProjecteCannotDuplicateOpaqueOreOrPortableSlopperBuffers(GameTestHelper h)throws Exception{
        if(!Boolean.getBoolean("hbm_m.expectProjectE")){h.succeed();return;}
        var sample=com.hbm_m.item.industrial.ItemBedrockOreBase.create(-3144,-3760,1D);
        var portable=new ItemStack(com.hbm_m.block.ModBlocks.ORE_SLOPPER.get());
        var buffers=new net.minecraft.nbt.CompoundTag();buffers.putDouble("ores_light",.75);buffers.putInt("tank_amount",1000);
        portable.getOrCreateTag().put("BlockEntityTag",buffers);
        h.assertTrue(price(sample)==0&&price(new ItemStack(ModItems.BEDROCK_ORE_BASE.get()))==0&&price(portable)==0,
                "Actual ProjectE assigned EMC to opaque ore composition or a fluid/fraction-bearing machine");h.succeed();
    }
    @GameTest(template="empty",batch="structural_emc")
    public static void realProjecteCannotClonePortableCompressorPressureBuffers(GameTestHelper h)throws Exception{
        if(!Boolean.getBoolean("hbm_m.expectProjectE")){h.succeed();return;}
        var machine=new ItemStack(com.hbm_m.block.ModBlocks.COMPRESSOR.get());var buffers=new net.minecraft.nbt.CompoundTag();
        var compressed=new com.hbm_m.inventory.fluid.tank.FluidTank(com.hbm_m.inventory.fluid.ModFluids.PERFLUOROMETHYL.getSource(),16000).withPressure(1);
        h.assertTrue(compressed.fillNativeMb(com.hbm_m.inventory.fluid.ModFluids.PERFLUOROMETHYL.getSource(),1,1000)==1000,"Actual portable pressure fixture did not earn native contents");
        compressed.writeToNBT(buffers,"output");machine.getOrCreateTag().put("BlockEntityTag",buffers);
        h.assertTrue(price(new ItemStack(com.hbm_m.block.ModBlocks.COMPRESSOR.get()))==0&&price(machine)==0,
                "Actual ProjectE assigned a clonable item value to compressed-fluid machine buffers");h.succeed();
    }
    @GameTest(template="pwr_vessel",batch="structural_emc")
    public static void realProjecteCastAndWeldedSteelHaveDerivedValueWithoutGainingMaterialEmc(GameTestHelper h)throws Exception{
        if(!Boolean.getBoolean("hbm_m.expectProjectE")||ModClothConfig.get().projectEPolicy!=ModClothConfig.ProjectEPolicy.PERMISSIVE){h.succeed();return;}
        long ingot=price(steel()),plate=price(castSteel()),welded=price(weldedSteel());
        h.assertTrue(ingot>0&&plate>0&&welded>0&&plate<=ingot*2&&welded<=plate*2&&welded<=ingot*4,
                "Actual structural EMC is missing or exceeds real material cost: ingot="+ingot+", cast="+plate+", welded="+welded);
        for(var recipe:ArcWelderRecipes.recipes){
            if(recipe.fluid!=null||recipe.ingredients.length!=1||!net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(recipe.output.getItem()).getPath().startsWith("plate_welded_"))continue;
            long smallest=Long.MAX_VALUE;var required=recipe.ingredients[0];
            for(var candidate:required.ingredient().getItems()){
                if(candidate.isEmpty()||candidate.hasTag()||ArcWelderRecipes.getRecipe(candidate.copyWithCount(required.count()),ItemStack.EMPTY,ItemStack.EMPTY)!=recipe)continue;
                long unit=price(candidate.copyWithCount(1));if(unit>0)smallest=Math.min(smallest,unit*required.count());
            }
            long result=price(recipe.output.copyWithCount(1));
            if(smallest!=Long.MAX_VALUE)h.assertTrue(result>0&&result*recipe.output.getCount()<=smallest,"Actual structural welding gained EMC or lost a priced input route: "+recipe.output);
        }h.succeed();
    }
}
