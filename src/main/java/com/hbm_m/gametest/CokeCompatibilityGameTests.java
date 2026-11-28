package com.hbm_m.gametest;

import com.hbm_m.hazard.HazardRegistry;
import com.hbm_m.hazard.HazardSystem;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.item.ModItems;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.recipe.BlastFurnaceRecipe;
import com.hbm_m.recipe.CombinationOvenRecipe;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Loaded Forge conditions and an actual third-party ingredient, not tag-name assertions alone. */
@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class CokeCompatibilityGameTests {
    private static ResourceLocation id(String path){return ResourceLocation.fromNamespaceAndPath("hbm_m",path);}
    @GameTest(template="empty",batch="coke_compat")
    public static void optionalIronGemsNeverPublishAnEmptyTagBarrierInOrdinarySteel(GameTestHelper h){
        var manager=h.getLevel().getRecipeManager();
        var main=(BlastFurnaceRecipe)manager.byKey(id("blast_furnace/steel_from_any_coke")).orElseThrow();
        for(var ingredient:main.getIngredients()){
            var choices=ingredient.getItems();h.assertTrue(choices.length>0,"Primary ANY_COKE steel has an empty ingredient");
            for(var choice:choices)h.assertTrue(!choice.isEmpty()&&!choice.is(Items.BARRIER),"Primary steel displayed an optional empty-tag barrier");
        }
        var tag=TagKey.create(Registries.ITEM,ResourceLocation.fromNamespaceAndPath("forge","gems/iron"));
        boolean supplied=BuiltInRegistries.ITEM.getTagOrEmpty(tag).iterator().hasNext();
        var optional=manager.byKey(id("blast_furnace/steel_from_iron_gem_any_coke"));
        h.assertTrue(optional.isPresent()==supplied,"Forge iron-gem recipe condition differs from the actual loaded tag");
        if(supplied){
            var row=(BlastFurnaceRecipe)optional.orElseThrow();
            for(var member:BuiltInRegistries.ITEM.getTagOrEmpty(tag))
                h.assertTrue(row.getIngredients().get(0).test(new ItemStack(member.value())),"Optional iron-gem recipe lost a real compatibility member");
        }
        MainRegistry.LOGGER.info("HBM_COKE_OPTIONAL_IRON_GEM_PASS actualForgeRecipeLoading=true suppliedTag={} optionalLoaded={} primaryHasNoBarrier=true",supplied,optional.isPresent());h.succeed();
    }
    @GameTest(template="chimney_facility",batch="coke_actual_mekanism",timeoutTicks=100)
    public static void actualMekanismCoalDustPaysNaturalHeatAndKeepsBothProductsWithoutHbmHazards(GameTestHelper h){
        if(!Boolean.getBoolean("hbm_m.expectMekanism")){h.succeed();return;}
        var foreign=ResourceLocation.fromNamespaceAndPath("mekanism","dust_coal");
        h.assertTrue(BuiltInRegistries.ITEM.containsKey(foreign),"Requested actual Mekanism coal dust is absent");
        var input=new ItemStack(BuiltInRegistries.ITEM.get(foreign));
        var row=(CombinationOvenRecipe)h.getLevel().getRecipeManager().byKey(id("combination_oven/coal_dust_coke")).orElseThrow();
        h.assertTrue(row.matchesInput(input),"Real Forge coal-dust interchangeability rejected Mekanism");
        for(var hazard:List.of(HazardRegistry.RADIATION,HazardRegistry.HOT,HazardRegistry.HYDROACTIVE,HazardRegistry.BLINDING,HazardRegistry.EXPLOSIVE,HazardRegistry.DIGAMMA))
            h.assertTrue(HazardSystem.getHazardLevelFromStack(input,hazard)==0,"Recipe compatibility attached an HBM hazard to Mekanism coal dust");
        var oven=CokeGameTests.oven(h,new BlockPos(8,2,8),input);var source=CokeGameTests.heat(h,oven,1000);
        var ledger=new CombinationThermalTestDriver.Ledger(h,()->oven,source,300000);
        CombinationThermalTestDriver.when(h,()->!oven.getInventory().getStackInSlot(1).isEmpty(),()->{
            h.assertTrue(ledger.paid()==20000&&oven.getInventory().getStackInSlot(0).isEmpty()
                    &&oven.getInventory().getStackInSlot(1).is(ModItems.COAL_COKE.get())&&oven.getInventory().getStackInSlot(1).getCount()==1
                    &&oven.getTank().getStoredFluid()==ModFluids.COALCREOSOTE.getSource()&&oven.getTank().getFill()==100,
                    "Actual Mekanism dust did not pay the source20kTU and retain coke1+creosote100");
            ledger.assertConserved();
            MainRegistry.LOGGER.info("HBM_COKE_MEKANISM_DUST_PASS actualThirdPartyItem=true naturalWorldTicks=true paid20000TU=true coalCoke1Creosote100=true hbmHazardsAbsent=true");h.succeed();
        });
    }
}
