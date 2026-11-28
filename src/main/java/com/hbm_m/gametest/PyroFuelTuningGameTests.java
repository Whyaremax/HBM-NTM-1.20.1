package com.hbm_m.gametest;

import com.hbm_m.inventory.fluid.FluidType;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.inventory.fluid.trait.FT_Flammable;
import com.hbm_m.item.ModItems;
import com.hbm_m.recipe.PyroOvenRecipes;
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
public final class PyroFuelTuningGameTests {
    @GameTest(template="solar_facility",batch="pyro_fuel_tuning")
    public static void changedDynamicHeatCannotKeepBlockedOrReloadedWorkEvenWhenSourceRoundingKeepsItsQuantity(GameTestHelper h){
        var type=ModFluids.KEROSENE.getSource();var old=FluidType.getTrait(type,FT_Flammable.class);
        try{
            FluidType.addTrait(type,new FT_Flammable(720000));var row=PyroOvenRecipes.resolve(ItemStack.EMPTY,type);
            h.assertTrue(row!=null&&row.fluidInput().amount()==1000&&PyroOvenRecipes.resolve(ItemStack.EMPTY,type)==row,"Unchanged trait rebuilt an immutable Pyro fuel snapshot");
            var be=PyroOvenGameTests.build(h,new BlockPos(12,1,10),Direction.NORTH);h.assertTrue(be.setSelectedFluid(type),"Pyro rejected actual dynamic fuel selection");var input=be.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);
            h.assertTrue(input.fill(new FluidStack(type,1000),IFluidHandler.FluidAction.EXECUTE)==1000&&be.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new).receiveEnergy(600000,false)==600000,"Actual Pyro failed finite source inputs");PyroOvenGameTests.tick(be,30);var saved=be.saveWithoutMetadata();
            h.assertTrue(be.getProgressTicks()==30&&be.getEnergyStored()==300000,"Pyro source60t×10kHE bill differs before tuning");be.getInventory().setStackInSlot(2,new ItemStack(Items.DIRT,64));
            FluidType.addTrait(type,new FT_Flammable(719999));var changed=PyroOvenRecipes.resolve(ItemStack.EMPTY,type);h.assertTrue(changed!=null&&changed!=row&&changed.fluidInput().amount()==row.fluidInput().amount()&&row.sourceEnergyPerBucket()==720000,"Pyro tuning mutated a reserved snapshot instead of publishing new semantics");
            PyroOvenGameTests.tick(be,5);h.assertTrue(be.getProgressTicks()==0&&be.getEnergyStored()==300000&&be.getTanks()[0].getFill()==1000,"Blocked Pyro reused changed-trait work or charged unusable resources");
            var next=PyroOvenGameTests.build(h,new BlockPos(28,1,10),Direction.NORTH);next.load(saved);h.assertTrue(next.getProgressTicks()==0&&next.getEnergyStored()==300000&&next.getTanks()[0].getFill()==1000,"Disk reload kept old dynamic heat work");
            h.assertTrue(next.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new).receiveEnergy(300000,false)==300000,"Fresh replacement work payment rejected");PyroOvenGameTests.tick(next,60);
            h.assertTrue(next.getProgressTicks()==0&&next.getEnergyStored()==0&&next.getTanks()[0].isEmpty()&&next.getInventory().getStackInSlot(2).is(ModItems.SOLID_FUEL.get())&&next.getInventory().getStackInSlot(2).getCount()==1,"Retuned Pyro did not pay all fresh600kHE or duplicated source fuel");
        }finally{FluidType.addTrait(type,old);}h.succeed();
    }
}
