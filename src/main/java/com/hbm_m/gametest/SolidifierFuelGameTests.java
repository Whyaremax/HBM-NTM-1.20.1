package com.hbm_m.gametest;

import com.hbm_m.blockentity.machines.MachineSolidifierBlockEntity;
import com.hbm_m.inventory.fluid.FluidType;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.inventory.fluid.trait.FT_Flammable;
import com.hbm_m.item.ModItems;
import com.hbm_m.recipe.SolidificationRecipes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class SolidifierFuelGameTests {
    private static final BlockPos CORE=new BlockPos(10,1,10);
    private static void pay(MachineSolidifierBlockEntity be,int amount){
        if(be.getCapability(ForgeCapabilities.ENERGY,Direction.DOWN).orElseThrow(AssertionError::new).receiveEnergy(amount,false)!=amount)throw new AssertionError("Finite source payment rejected");
    }
    private static IFluidHandler fluid(MachineSolidifierBlockEntity be){return be.getCapability(ForgeCapabilities.FLUID_HANDLER,Direction.DOWN).orElseThrow(AssertionError::new);}

    @GameTest(template="fusion_facility",batch="solidifier_fuels")
    public static void changingHeatEvenAtTheSameRoundedQuantityInvalidatesBlockedAndSavedPaidWork(GameTestHelper h){
        var kerosene=ModFluids.KEROSENE.getSource();var old=FluidType.getTrait(kerosene,FT_Flammable.class);
        try{
            FluidType.addTrait(kerosene,new FT_Flammable(1800000));var first=SolidificationRecipes.resolve(kerosene);
            h.assertTrue(first!=null&&first.inputAmount()==1000&&SolidificationRecipes.resolve(kerosene)==first,"Stable dynamic heat did not reuse one immutable batch snapshot");
            var be=SolidifierGameTests.build(h,CORE,Direction.NORTH);h.assertTrue(fluid(be).fill(new FluidStack(kerosene,1000),IFluidHandler.FluidAction.EXECUTE)==1000,"Dynamic fuel rejected its exact source bill");pay(be,25000);SolidifierGameTests.tick(be,50);
            var snapshot=be.saveWithoutMetadata();be.getInventory().setStackInSlot(0,new ItemStack(Items.DIRT,64));long retained=be.getEnergyStored();
            FluidType.addTrait(kerosene,new FT_Flammable(1799999));var changed=SolidificationRecipes.resolve(kerosene);
            h.assertTrue(changed!=null&&changed!=first&&changed.inputAmount()==first.inputAmount()&&first.sourceEnergyPerBucket()==1800000,"Trait tuning mutated a reserved recipe or failed to publish a new semantic snapshot");
            SolidifierGameTests.tick(be,5);h.assertTrue(be.getProgressTicks()==0&&be.getEnergyStored()==retained&&be.getTank().getFill()==1000,"Blocked output concealed changed-heat work or consumed retained fluid/energy");
            var restored=SolidifierGameTests.build(h,new BlockPos(24,1,10),Direction.NORTH);restored.load(snapshot);
            h.assertTrue(restored.getProgressTicks()==0&&restored.getEnergyStored()==12500&&restored.getTank().getFill()==1000,"Reload reused stale50/100 work after semantic heat tuning");
            be.getInventory().setStackInSlot(0,ItemStack.EMPTY);pay(be,12500);SolidifierGameTests.tick(be,100);
            h.assertTrue(be.getTank().isEmpty()&&be.getEnergyStored()==0&&be.getInventory().getStackInSlot(0).is(ModItems.SOLID_FUEL.get())&&be.getInventory().getStackInSlot(0).getCount()==1,"Changed source bill failed a fresh complete25kHE cycle");
        }finally{FluidType.addTrait(kerosene,old);}h.succeed();
    }

    @GameTest(template="fusion_facility",batch="solidifier_fuels")
    public static void invalidTunedFuelPausesWithoutVoidingItsRetainedInputAndCanBeExplicitlyRecovered(GameTestHelper h){
        var kerosene=ModFluids.KEROSENE.getSource();var old=FluidType.getTrait(kerosene,FT_Flammable.class);
        try{
            FluidType.addTrait(kerosene,new FT_Flammable(1800000));var be=SolidifierGameTests.build(h,CORE,Direction.NORTH);fluid(be).fill(new FluidStack(kerosene,1000),IFluidHandler.FluidAction.EXECUTE);pay(be,25000);SolidifierGameTests.tick(be,25);
            FluidType.addTrait(kerosene,new FT_Flammable(0));SolidifierGameTests.tick(be,100);
            h.assertTrue(be.getCurrentRecipe()==null&&be.getProgressTicks()==0&&be.getTank().getFill()==1000&&be.getEnergyStored()==18750&&be.getInventory().getStackInSlot(0).isEmpty(),"Invalid tuning fabricated fuel, erased fluid or charged an unavailable recipe");
            h.assertTrue(be.setRecoveryPaused(true)&&fluid(be).drain(1000,IFluidHandler.FluidAction.SIMULATE).getAmount()==1000&&be.getTank().getFill()==1000&&fluid(be).drain(1000,IFluidHandler.FluidAction.EXECUTE).getAmount()==1000&&be.getTank().isEmpty(),"Unavailable dynamic recipe trapped or duplicated recoverable fluid");
        }finally{FluidType.addTrait(kerosene,old);}h.succeed();
    }

    @GameTest(template="fusion_facility",batch="solidifier_fuels")
    public static void normalAndBalefireDynamicBillsPayAllOneHundredTicksAcrossFreshInstanceReload(GameTestHelper h){
        int n=0;
        for(var source:new net.minecraft.world.level.material.Fluid[]{ModFluids.KEROSENE.getSource(),ModFluids.BALEFIRE.getSource()}){
            var row=SolidificationRecipes.resolve(source);h.assertTrue(row!=null&&row.sourceEnergyPerBucket()>0,"Missing actual trait-derived fuel row");
            var be=SolidifierGameTests.build(h,new BlockPos(10+n*28,1,10),Direction.NORTH);int reloadX=24+n*28;n++;
            h.assertTrue(fluid(be).fill(new FluidStack(source,row.inputAmount()),IFluidHandler.FluidAction.EXECUTE)==row.inputAmount(),"Exact dynamic source fluid did not enter physical machine");pay(be,24750);SolidifierGameTests.tick(be,99);var saved=be.saveWithoutMetadata();be=SolidifierGameTests.build(h,new BlockPos(reloadX,1,10),Direction.NORTH);be.load(saved);SolidifierGameTests.tick(be,5);
            h.assertTrue(be.getProgressTicks()==99&&be.getTank().getFill()==row.inputAmount()&&be.getEnergyStored()==0&&be.getInventory().getStackInSlot(0).isEmpty(),"Paid fuel work was lost or completed before final250HE");
            pay(be,250);SolidifierGameTests.tick(be,1);h.assertTrue(ItemStack.matches(be.getInventory().getStackInSlot(0),row.output())&&be.getTank().isEmpty()&&be.getEnergyStored()==0,"Actual dynamic fuel batch lost source mass or its25kHE bill");
            be.getInventory().setStackInSlot(0,ItemStack.EMPTY);SolidifierGameTests.tick(be,2);h.assertTrue(be.getInventory().getStackInSlot(0).isEmpty(),"Completed fuel batch replayed");
        }h.succeed();
    }
}
