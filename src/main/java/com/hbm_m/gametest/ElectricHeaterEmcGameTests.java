package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.HeaterElectricBlock;
import com.hbm_m.blockentity.machines.HeaterElectricBlockEntity;
import com.hbm_m.config.ModClothConfig;
import com.hbm_m.main.MainRegistry;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Tuple;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Actual optional ProjectE lookup, without changing any global EMC value. */
@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class ElectricHeaterEmcGameTests {
    private static long price(ItemStack stack)throws ReflectiveOperationException{
        var proxy=Class.forName("moze_intel.projecte.api.ProjectEAPI").getMethod("getEMCProxy").invoke(null);
        return ((Number)Class.forName("moze_intel.projecte.api.proxy.IEMCProxy").getMethod("getValue",ItemStack.class).invoke(proxy,stack)).longValue();
    }
    private static void noOutputOrAnchor(GameTestHelper h,Recipe<?> recipe)throws ReflectiveOperationException{
        var collector=Class.forName("moze_intel.projecte.api.mapper.collector.IMappingCollector");var outputs=new ArrayList<Object>();
        var target=Proxy.newProxyInstance(collector.getClassLoader(),new Class<?>[]{collector},(proxy,method,args)->{
            if(method.getName().equals("addConversion")&&args[2] instanceof Map<?,?>){outputs.add(args[1]);return null;}
            return switch(method.getName()){case "toString"->"heater-no-anchor-recorder";case "hashCode"->System.identityHashCode(proxy);case "equals"->proxy==args[0];default->throw new AssertionError("Heater construction callback published an EMC anchor: "+method);};
        });
        var manager=Class.forName("moze_intel.projecte.api.mapper.recipe.INSSFakeGroupManager");int[] group={0};
        var groups=Proxy.newProxyInstance(manager.getClassLoader(),new Class<?>[]{manager},(proxy,method,args)->{
            if(method.getName().equals("getOrCreateFakeGroup"))return new Tuple<>(Class.forName("moze_intel.projecte.api.nss.NSSFake").getMethod("create",String.class).invoke(null,"hbm_heater_exclusion_qa_"+group[0]++),true);
            return switch(method.getName()){case "toString"->"heater-ingredient-groups";case "hashCode"->System.identityHashCode(proxy);case "equals"->proxy==args[0];default->throw new AssertionError("Unexpected heater fake-group operation: "+method);};
        });
        var mapper=Class.forName("com.hbm_m.compat.projecte.HbmMachineRecipeMapper");
        mapper.getMethod("handleRecipe",collector,Recipe.class,RegistryAccess.class,manager).invoke(mapper.getConstructor().newInstance(),target,recipe,h.getLevel().registryAccess(),groups);
        var heater=Class.forName("moze_intel.projecte.api.nss.NSSItem").getMethod("createItem",ItemStack.class).invoke(null,new ItemStack(ModBlocks.ELECTRIC_HEATER.get()));
        h.assertTrue(outputs.stream().noneMatch(heater::equals),"Anvil callback assigned a clonable finished Electric Heater value");
    }
    @GameTest(template="silex_beam",batch="electric_heater_emc",timeoutTicks=100)
    public static void actualProjecteRejectsPlainAndGenuinelyChargedPortableHeaterWithoutGlobalPriceMutation(GameTestHelper h)throws Exception{
        if(!Boolean.getBoolean("hbm_m.expectProjectE")){h.succeed();return;}
        var plain=new ItemStack(ModBlocks.ELECTRIC_HEATER.get());
        h.assertTrue(plain.is(TagKey.create(Registries.ITEM,ResourceLocation.fromNamespaceAndPath("hbm_m","projecte_no_emc"))),"Portable heater missing owned stateful-machine no-EMC boundary");
        var construction=h.getLevel().getRecipeManager().byKey(ResourceLocation.fromNamespaceAndPath("hbm_m","anvil/oil/electric_heater")).orElseThrow();
        var config=ModClothConfig.get();var before=config.projectEPolicy;
        try{for(var policy:ModClothConfig.ProjectEPolicy.values()){config.projectEPolicy=policy;noOutputOrAnchor(h,construction);}}
        finally{config.projectEPolicy=before;}
        h.assertTrue(price(plain)==0,"Actual global ProjectE graph assigned EMC to plain stateful heater");
        var at=new BlockPos(12,2,10);for(int x=-3;x<=3;x++)for(int z=-3;z<=3;z++)h.setBlock(at.offset(x,0,z),Blocks.AIR);
        h.setBlock(at,ModBlocks.ELECTRIC_HEATER.get().defaultBlockState().setValue(HeaterElectricBlock.FACING,Direction.NORTH));
        var heater=(HeaterElectricBlockEntity)h.getBlockEntity(at);h.assertTrue(heater.isFacilityReady()&&heater.setSetting(1),"Real portable heater fixture failed formation/control");
        var connection=heater.getPowerConnection();var facade=h.getLevel().getBlockEntity(connection.position());
        h.assertTrue(facade.getCapability(ForgeCapabilities.ENERGY,connection.side()).orElseThrow(AssertionError::new).receiveEnergy(1000,false)==1000,"Real portable fixture rejected finite paid1000FE");
        CombinationThermalTestDriver.when(h,()->heater.getConsumedHE()>=200,()->{
            h.assertTrue(heater.getPower()>0&&heater.getHeatStored()>0,"Portable EMC fixture did not genuinely retain both paid HE and generated heat");
            var drops=Block.getDrops(heater.getBlockState(),h.getLevel(),heater.getBlockPos(),heater);
            h.assertTrue(drops.size()==1&&drops.get(0).is(ModBlocks.ELECTRIC_HEATER.get().asItem())&&drops.get(0).hasTag()
                    &&drops.get(0).getTag().getCompound("BlockEntityTag").contains(HeaterElectricBlockEntity.STATE_TAG),"Actual heater loot lost portable source buffers");
            try{h.assertTrue(price(drops.get(0))==0&&price(plain)==0,"Actual ProjectE cloned charged portable heater state through a plain item fallback");}
            catch(ReflectiveOperationException failure){throw new AssertionError("Cannot query actual portable-heater ProjectE API",failure);}
            MainRegistry.LOGGER.info("HBM_ELECTRIC_HEATER_PORTABLE_EMC_PASS actualGlobalApi=true plainAndChargedZero=true genuinePaidHeAndHeat=true actualPortableLoot=true noEmcTag=true actualAnvilCallbackNoAnchorsAllPolicies=true noGlobalPriceMutation=true");h.succeed();
        });
    }
}
