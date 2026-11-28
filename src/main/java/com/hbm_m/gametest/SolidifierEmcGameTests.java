package com.hbm_m.gametest;

import com.hbm_m.config.ModClothConfig;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.recipe.SolidificationRecipes;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Map;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Optional API types stay outside common signatures so a clean dedicated server can discover this safely. */
@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class SolidifierEmcGameTests {
    private record Conversion(int count,Object output,Map<?,?> bill){}
    @GameTest(template="pwr_vessel",batch="solidifier_emc")
    public static void actualCollectorGetsExactOwnedStaticConversionsAndNoPriceAnchorOrPolicyBypass(GameTestHelper h)throws Exception{
        if(!Boolean.getBoolean("hbm_m.expectProjectE")){h.succeed();return;}
        var type=Class.forName("moze_intel.projecte.api.mapper.collector.IMappingCollector");
        var method=Class.forName("com.hbm_m.compat.projecte.HbmSolidificationEMCMapper").getDeclaredMethod("mapActual",type);method.setAccessible(true);
        var item=Class.forName("moze_intel.projecte.api.nss.NSSItem").getMethod("createItem",ItemStack.class).invoke(null,new ItemStack(ModItems.getIngot(ModIngots.MUD).get()));
        var fluid=Class.forName("moze_intel.projecte.api.nss.NSSFluid").getMethod("createFluid",Fluid.class).invoke(null,ModFluids.WATZ.getSource());
        var config=ModClothConfig.get();var previous=config.projectEPolicy;
        try{for(var policy:ModClothConfig.ProjectEPolicy.values()){
            config.projectEPolicy=policy;var rows=new ArrayList<Conversion>();
            var collector=Proxy.newProxyInstance(type.getClassLoader(),new Class<?>[]{type},(proxy,called,args)->{
                if(called.getName().equals("addConversion")&&args[2] instanceof Map<?,?> bill){rows.add(new Conversion((Integer)args[0],args[1],Map.copyOf(bill)));return null;}
                return switch(called.getName()){case "toString"->"solidifier-exact-collector";case "hashCode"->System.identityHashCode(proxy);case "equals"->proxy==args[0];default->throw new AssertionError("Solidifier mapper published an anchor/unaccounted operation: "+called);};
            });method.invoke(null,collector);
            if(policy==ModClothConfig.ProjectEPolicy.OFF){h.assertTrue(rows.isEmpty(),"OFF policy still mapped Solidifier rows");continue;}
            int expected=policy==ModClothConfig.ProjectEPolicy.PERMISSIVE?43:16;
            h.assertTrue(rows.size()==expected&&rows.stream().allMatch(row->row.count()>0&&row.bill().size()==1&&row.bill().values().stream().allMatch(value->value instanceof Integer amount&&amount>0)),"Solidifier mapping changed owned/policy scope, rounded quantities or overwrote vanilla prices");
            h.assertTrue(rows.stream().anyMatch(row->row.count()==1&&row.output().equals(item)&&row.bill().equals(Map.of(fluid,1000))),"Actual collector did not receive exact1000WATZ→1ownedMUD invoice");
            var mercury=Class.forName("moze_intel.projecte.api.nss.NSSFluid").getMethod("createFluid",Fluid.class).invoke(null,ModFluids.MERCURY.getSource());
            var full=Class.forName("moze_intel.projecte.api.nss.NSSItem").getMethod("createItem",ItemStack.class).invoke(null,new ItemStack(ModItems.NUGGET_MERCURY.get()));
            var tiny=Class.forName("moze_intel.projecte.api.nss.NSSItem").getMethod("createItem",ItemStack.class).invoke(null,new ItemStack(ModItems.NUGGET_MERCURY_TINY.get()));
            h.assertTrue(rows.stream().anyMatch(row->row.count()==1&&row.output().equals(full)&&row.bill().equals(Map.of(mercury,125)))&&rows.stream().noneMatch(row->row.output().equals(tiny)),"125mB mercury was priced as the tiny one-ninth drop instead of its actual full source drop");
            for(var fuel:SolidificationRecipes.FuelRow.values()){
                var recipe=SolidificationRecipes.resolve(net.minecraft.core.registries.BuiltInRegistries.FLUID.get(net.minecraft.resources.ResourceLocation.parse(fuel.inputId())));
                h.assertTrue(recipe!=null&&recipe.dynamic(),"Missing eligible source fuel snapshot: "+fuel);
                var target=Class.forName("moze_intel.projecte.api.nss.NSSItem").getMethod("createItem",ItemStack.class).invoke(null,recipe.output());
                var source=Class.forName("moze_intel.projecte.api.nss.NSSFluid").getMethod("createFluid",Fluid.class).invoke(null,recipe.input());
                boolean present=rows.stream().anyMatch(row->row.count()==recipe.output().getCount()&&row.output().equals(target)&&row.bill().equals(Map.of(source,recipe.inputAmount())));
                h.assertTrue(present==(policy==ModClothConfig.ProjectEPolicy.PERMISSIVE),"Dynamic source quantity or PERMISSIVE-only fuel policy changed: "+fuel+"/"+policy);
            }
        }}finally{config.projectEPolicy=previous;}h.succeed();
    }
}
