package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("hbm_m")
@PrefixGameTestTemplate(false)
public final class FusionConversionSafetyGameTests {
    @GameTest(template="pwr_vessel",batch="fusion_conversion_safety")
    public static void oneIngotDenseSchrabidateWireRetainsOnlyItsExplicitHbmSourceHazards(GameTestHelper h) {
        var wire=new ItemStack(com.hbm_m.item.ModItems.WIRE_DENSE_SCHRABIDATE.get());
        var ingot=new ItemStack(com.hbm_m.item.ModItems.getIngot(com.hbm_m.item.tags_and_tiers.ModIngots.SCHRABIDATE).get());
        for(var hazard:java.util.List.of(com.hbm_m.hazard.HazardRegistry.RADIATION,com.hbm_m.hazard.HazardRegistry.BLINDING))
            h.assertTrue(com.hbm_m.hazard.HazardSystem.getHazardLevelFromStack(wire,hazard)
                    ==com.hbm_m.hazard.HazardSystem.getHazardLevelFromStack(ingot,hazard),
                    "One-ingot Schrabidate wire lost its explicitly assigned source hazard");
        h.succeed();
    }
    @GameTest(template="pwr_vessel",batch="fusion_conversion_safety")
    public static void portableEnergyCoolantAndPaidNeutronsCannotBeClonedThroughEmc(GameTestHelper h) throws Exception {
        var excluded=TagKey.create(Registries.ITEM,ResourceLocation.fromNamespaceAndPath("hbm_m","projecte_no_emc"));
        for(var item:java.util.List.of(ModBlocks.MHDT.get().asItem(),ModBlocks.BREEDER_FUSION.get().asItem(),ModBlocks.PLASMA_FORGE.get().asItem(),ModBlocks.SOLDERING_STATION.get().asItem())){
            var stack=new ItemStack(item);
            h.assertTrue(stack.is(excluded),"Stateful fusion converter is not excluded from EMC: "+item);
            if(Boolean.getBoolean("hbm_m.expectProjectE"))h.assertTrue(value(stack)==0,"Empty fusion converter obtained EMC");
            var state=new CompoundTag();state.putLong("energy",999999999);state.putDouble("progress",9999);
            state.putString("paidFingerprint","retained-paid-operation");state.putInt("t1_amount",1000);
            stack.getOrCreateTag().put("BlockEntityTag",state);
            if(Boolean.getBoolean("hbm_m.expectProjectE"))h.assertTrue(value(stack)==0,"Paid fusion converter resources obtained EMC");
        }
        for(var item:java.util.List.of(com.hbm_m.item.ModItems.I131_POWDER.get(),com.hbm_m.item.ModItems.I131_POWDER_TINY.get(),
                com.hbm_m.item.ModItems.XE135_POWDER.get(),com.hbm_m.item.ModItems.XE135_POWDER_TINY.get(),
                com.hbm_m.item.ModItems.CS137_POWDER.get(),com.hbm_m.item.ModItems.CS137_POWDER_TINY.get())){
            var stack=new ItemStack(item);
            h.assertTrue(stack.is(excluded),"Radioactive source booster is not excluded from EMC: "+item);
            if(Boolean.getBoolean("hbm_m.expectProjectE"))h.assertTrue(value(stack)==0,"Radioactive source booster obtained EMC: "+item);
        }
        h.succeed();
    }
    private static long value(ItemStack stack) throws Exception {
        var proxy=Class.forName("moze_intel.projecte.api.ProjectEAPI").getMethod("getEMCProxy").invoke(null);
        return ((Number)Class.forName("moze_intel.projecte.api.proxy.IEMCProxy").getMethod("getValue",ItemStack.class).invoke(proxy,stack)).longValue();
    }
}
