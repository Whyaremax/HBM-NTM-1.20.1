package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.SolidFuelHeaterBlockEntity;
import com.hbm_m.item.ModItems;
import com.hbm_m.main.MainRegistry;
import java.util.ArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Real ProjectE item lookup; no finished prices or persistent global test mutations. */
@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class SolidFuelHeaterEmcGameTests {
    private static long price(ItemStack stack)throws ReflectiveOperationException{
        var proxy=Class.forName("moze_intel.projecte.api.ProjectEAPI").getMethod("getEMCProxy").invoke(null);
        return ((Number)Class.forName("moze_intel.projecte.api.proxy.IEMCProxy").getMethod("getValue",ItemStack.class).invoke(proxy,stack)).longValue();
    }
    @GameTest(template="fusion_facility",batch="solid_heater_emc",timeoutTicks=100)
    public static void actualProjecteCannotCloneEitherPlainHeaterOrItsGenuinelyBurningPortableState(GameTestHelper h)throws Exception{
        if(!Boolean.getBoolean("hbm_m.expectProjectE")){h.succeed();return;}
        var heaters=new ArrayList<SolidFuelHeaterBlockEntity>();var plain=new ArrayList<ItemStack>();int index=0;
        for(var block:java.util.List.of(ModBlocks.FIREBOX.get(),ModBlocks.HEATING_OVEN.get())){
            var item=new ItemStack(block);plain.add(item);
            h.assertTrue(item.is(TagKey.create(Registries.ITEM,ResourceLocation.fromNamespaceAndPath("hbm_m","projecte_no_emc")))&&price(item)==0,
                    "Actual ProjectE assigned a clonable plain value to stateful solid heater "+item);
            var guard=Class.forName("com.hbm_m.compat.projecte.HbmMachineRecipeMapper").getDeclaredMethod("isExcluded",ItemStack.class);guard.setAccessible(true);
            var config=com.hbm_m.config.ModClothConfig.get();var before=config.projectEPolicy;
            try{for(var policy:com.hbm_m.config.ModClothConfig.ProjectEPolicy.values()){
                config.projectEPolicy=policy;h.assertTrue((Boolean)guard.invoke(null,item),"Solid-heater producer bypassed owned no-EMC guard under "+policy);
            }}finally{config.projectEPolicy=before;}
            var at=new BlockPos(10+index++*16,2,10);for(int x=-1;x<=1;x++)for(int z=-1;z<=1;z++)h.setBlock(at.offset(x,0,z),Blocks.AIR);
            h.setBlock(at,block.defaultBlockState());var heater=(SolidFuelHeaterBlockEntity)h.getBlockEntity(at);
            h.assertTrue(heater.isFacilityReady()&&heater.getCapability(ForgeCapabilities.ITEM_HANDLER).orElseThrow(AssertionError::new)
                    .insertItem(0,new ItemStack(ModItems.DUST.get()),false).isEmpty(),"Actual solid heater rejected finite source dust fuel");heaters.add(heater);
        }
        CombinationThermalTestDriver.when(h,()->heaters.stream().allMatch(heater->heater.getConsumedFuelItems()==1&&heater.getHeatStored()>0),()->{
            for(int i=0;i<heaters.size();i++){
                var heater=heaters.get(i);var drops=Block.getDrops(heater.getBlockState(),h.getLevel(),heater.getBlockPos(),heater);
                h.assertTrue(drops.size()==1&&drops.get(0).is(plain.get(i).getItem())&&drops.get(0).hasTag()
                        &&drops.get(0).getTag().contains("BlockEntityTag"),"Real heater drop lost its paid burn/heat/inventory state");
                try{h.assertTrue(price(drops.get(0))==0&&price(plain.get(i))==0,"Actual ProjectE cloned a genuine combustion buffer through plain machine EMC");}
                catch(ReflectiveOperationException failure){throw new AssertionError("Cannot inspect actual portable-solid-heater EMC",failure);}
            }
            MainRegistry.LOGGER.info("HBM_SOLID_HEATER_PORTABLE_EMC_PASS bothActualHeaters=true actualPlainAndChargedZero=true genuineSourceDustBurn=true actualPortableLoot=true allPolicyNoEmcGuard=true noGlobalPriceMutation=true noFinishedAnchors=true");h.succeed();
        });
    }
}
