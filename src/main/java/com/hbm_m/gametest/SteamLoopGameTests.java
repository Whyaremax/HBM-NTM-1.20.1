package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.MachineIndustrialBoilerBlockEntity;
import com.hbm_m.blockentity.machines.MachineIndustrialTurbineBlockEntity;
import com.hbm_m.blockentity.machines.MachineChemicalPlantBlockEntity;
import com.hbm_m.blockentity.machines.MachineChemicalFactoryBlockEntity;
import com.hbm_m.blockentity.machines.MachineSteamCondenserBlockEntity;
import com.hbm_m.blockentity.machines.MachineSteamTurbineBlockEntity;
import com.hbm_m.blockentity.machines.MachineTurbineBlockEntity;
import com.hbm_m.capability.ModCapabilities;
import com.hbm_m.inventory.fluid.FluidType;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.inventory.fluid.trait.FT_Coolable;
import com.hbm_m.inventory.fluid.trait.FT_Coolable.CoolingType;
import com.hbm_m.inventory.fluid.trait.FT_Heatable;
import com.hbm_m.inventory.fluid.trait.FT_Heatable.HeatingType;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.fekal_electric.ModBatteryItem;
import com.hbm_m.item.liquids.FluidBarrelItem;
import com.hbm_m.recipe.SteamTurbineProcess;
import com.hbm_m.recipe.ChemicalPlantRecipe;
import com.hbm_m.recipe.ChemicalPlantRecipes;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Real steam quanta, complete cooling cascades and finite, closed secondary water loops. */
@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class SteamLoopGameTests {
    private static final BlockPos POS=new BlockPos(8,1,5);
    private static final IFluidHandler.FluidAction EXECUTE=IFluidHandler.FluidAction.EXECUTE,SIMULATE=IFluidHandler.FluidAction.SIMULATE;
    private static MachineSteamTurbineBlockEntity place(GameTestHelper h,boolean regular){
        h.setBlock(POS,Blocks.AIR);h.setBlock(POS,regular?ModBlocks.TURBINE.get():ModBlocks.STEAM_TURBINE.get());
        return (MachineSteamTurbineBlockEntity)h.getBlockEntity(POS);
    }
    private static void tick(MachineSteamTurbineBlockEntity be){MachineSteamTurbineBlockEntity.tick(be.getLevel(),be.getBlockPos(),be.getBlockState(),be);}
    private static IFluidHandler fluids(MachineSteamTurbineBlockEntity be){return be.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);}

    @GameTest(template="silex_beam",batch="steam_loop")
    public static void smallAndRegularTurbinesUseOriginalCompleteQuantaAndRealRateLimits(GameTestHelper h){
        for(boolean regular:new boolean[]{false,true}){
            var be=place(h,regular);var fluid=fluids(be);
            h.assertTrue(be.getMaxEnergyStored()==1_000_000&&be.getTanks()[0].getTankType()==ModFluids.STEAM.getSource()
                    && be.getTanks()[0].getCapacityMb()==(regular?64_000:24_000),"Turbine lost its actual default/capacity");
            h.assertTrue(fluid.fill(new FluidStack(ModFluids.STEAM.getSource(),99),EXECUTE)==99,"Turbine rejected partial stored steam");tick(be);
            h.assertTrue(be.getTanks()[0].getFill()==99&&be.getTanks()[1].isEmpty()&&be.getEnergyStored()==0,"Less than100steam created a fractional spent-steam operation");
            fluid.fill(new FluidStack(ModFluids.STEAM.getSource(),1),EXECUTE);tick(be);
            h.assertTrue(be.getTanks()[0].isEmpty()&&be.getTanks()[1].getFill()==1&&be.getEnergyStored()==(regular?170:200),"100steam did not produce exact1spent and original200HE before efficiency");
            fluid.drain(1,EXECUTE);be.setEnergyStored(0);fluid.fill(new FluidStack(ModFluids.STEAM.getSource(),10_000),EXECUTE);tick(be);
            int input=regular?6000:800;
            h.assertTrue(be.getTanks()[0].getFill()==10_000-input&&be.getTanks()[1].getFill()==input/100
                    &&be.getEnergyStored()==(regular?10_200:1600),"Turbine confused eight operations with eight mB, or exceeded original6000mB regular rate");
            be.setEnergyStored(be.getMaxEnergyStored());int before=be.getTanks()[0].getFill();tick(be);
            h.assertTrue(be.getTanks()[0].getFill()==before,"Full FE buffer consumed unpaid steam");
        }h.succeed();
    }

    @GameTest(template="silex_beam",batch="steam_loop")
    public static void actualFourCoolingStagesKeepEveryIntermediateFluidAndFullOperationEnergy(GameTestHelper h){
        var stages=List.of(ModFluids.STEAM.getSource(),ModFluids.HOTSTEAM.getSource(),ModFluids.SUPERHOTSTEAM.getSource(),ModFluids.ULTRAHOTSTEAM.getSource());
        var outputs=List.of(ModFluids.SPENTSTEAM.getSource(),ModFluids.STEAM.getSource(),ModFluids.HOTSTEAM.getSource(),ModFluids.SUPERHOTSTEAM.getSource());
        int[] expectedInput={100,8,8,8},expectedOutput={1,80,80,80};long[] rawPower={200,16,144,960};
        for(boolean regular:new boolean[]{false,true}){
            var be=place(h,regular);var fluid=fluids(be);
            for(int stage=0;stage<stages.size();stage++){
                be.setEnergyStored(0);h.assertTrue(fluid.fill(new FluidStack(stages.get(stage),expectedInput[stage]),EXECUTE)==expectedInput[stage],"Empty turbine could not select an actual cooling stage");tick(be);
                h.assertTrue(be.getTanks()[0].isEmpty()&&be.getTanks()[1].getStoredFluid()==outputs.get(stage)&&be.getTanks()[1].getFill()==expectedOutput[stage]
                        &&be.getEnergyStored()==(long)Math.floor(rawPower[stage]*(regular?.85D:1D)),"Turbine discarded an intermediate stage or applied efficiency per mB: "+stage+"/"+regular);
                var drained=fluid.drain(expectedOutput[stage],EXECUTE);
                h.assertTrue(drained.getFluid()==outputs.get(stage)&&drained.getAmount()==expectedOutput[stage],"Final-batch drain lost cooling-stage identity");
            }
        }
        h.assertTrue(SteamTurbineProcess.recoverableEnergyPerMb(stages.get(0),1)==2
                &&SteamTurbineProcess.recoverableEnergyPerMb(stages.get(1),1)==22
                &&SteamTurbineProcess.recoverableEnergyPerMb(stages.get(2),1)==238
                &&SteamTurbineProcess.recoverableEnergyPerMb(stages.get(3),1)==2500,"Full original cooling cascade valuation is wrong");h.succeed();
    }

    @GameTest(template="silex_beam",batch="steam_loop")
    public static void retainedOutputsUnsafeRetargetsNativePressureAndFeBackpressureNeverLoseSteam(GameTestHelper h){
        for(boolean regular:new boolean[]{false,true}){
            var be=place(h,regular);var fluid=fluids(be);fluid.fill(new FluidStack(ModFluids.STEAM.getSource(),100),EXECUTE);tick(be);
            var saved=be.saveWithoutMetadata();
            h.assertTrue(!be.configureInput(ModFluids.HOTSTEAM.getSource())&&fluid.fill(new FluidStack(ModFluids.HOTSTEAM.getSource(),1),EXECUTE)==0
                    &&saved.equals(be.saveWithoutMetadata()),"Input change voided retained spent steam");
            fluid.drain(100,EXECUTE);be.configureInput(ModFluids.STEAM.getSource());
            h.assertTrue(be.transferFluid(Fluids.WATER,0,100)==100&&be.transferFluid(ModFluids.STEAM.getSource(),1,100)==100,"Native turbine accepted unsupported material or pressure");
            h.assertTrue(be.transferFluid(ModFluids.STEAM.getSource(),0,100)==0,"Native turbine rejected selected actual steam");
            long quantum=regular?170:200;be.setEnergyStored(be.getMaxEnergyStored()-quantum+1);tick(be);
            h.assertTrue(be.getTanks()[0].getFill()==100&&be.getTanks()[1].isEmpty(),"Sub-operation FE room voided steam");
            be.setEnergyStored(be.getMaxEnergyStored()-quantum);tick(be);
            h.assertTrue(be.getTanks()[0].isEmpty()&&be.getTanks()[1].getFill()==1&&be.getEnergyStored()==be.getMaxEnergyStored(),"Exact FE room failed a whole paid operation");
            // A malformed/unrecognized retained input must not reset the valid output.
            be.getTanks()[0].conform(Fluids.WATER);be.getTanks()[0].fillMb(Fluids.WATER,100);tick(be);
            h.assertTrue(be.getTanks()[0].getFill()==100&&be.getTanks()[1].getFill()==1&&be.getTanks()[1].getStoredFluid()==ModFluids.SPENTSTEAM.getSource(),"Unsupported saved input erased retained output");
        }h.succeed();
    }

    @GameTest(template="silex_beam",batch="steam_loop")
    public static void allRawCapabilityGenerationsStayDeadAndSavedSteamKeepsBothStages(GameTestHelper h){
        for(boolean regular:new boolean[]{false,true}){
            var be=place(h,regular);var fluid=fluids(be);fluid.fill(new FluidStack(ModFluids.STEAM.getSource(),1001),EXECUTE);tick(be);
            var energy=be.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
            var nativeEnergy=be.getCapability(ModCapabilities.HBM_ENERGY_PROVIDER).orElseThrow(AssertionError::new);
            var items=be.getCapability(ForgeCapabilities.ITEM_HANDLER).orElseThrow(AssertionError::new);
            var saved=be.saveWithoutMetadata();
            MachineSteamTurbineBlockEntity restored=regular?new MachineTurbineBlockEntity(be.getBlockPos(),be.getBlockState()):new MachineSteamTurbineBlockEntity(be.getBlockPos(),be.getBlockState());restored.setLevel(h.getLevel());restored.load(saved);
            h.assertTrue(restored.getEnergyStored()==be.getEnergyStored()&&restored.getTanks()[0].getFill()==be.getTanks()[0].getFill()
                    &&restored.getTanks()[1].getFill()==be.getTanks()[1].getFill(),"Save/reload changed steam mass, output stage or energy");
            h.assertTrue(energy.receiveEnergy(1000,false)==0&&!be.getCapability(ModCapabilities.HBM_ENERGY_RECEIVER).isPresent(),"Generator exposed energy creation input");
            be.invalidateCaps();be.reviveCaps();
            h.assertTrue(fluid.fill(new FluidStack(ModFluids.STEAM.getSource(),100),EXECUTE)==0&&fluid.drain(100,EXECUTE).isEmpty()
                    &&energy.extractEnergy(1000,false)==0&&nativeEnergy.extractEnergy(1000,false)==0
                    &&items.insertItem(4,new ItemStack(ModItems.BATTERY_LITHIUM.get()),false).getCount()==1,"Stale raw generator capability resurrected after revival");
            h.assertTrue(be.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new).extractEnergy(100,false)>0,"Revived generator lacks a live output capability");
        }h.succeed();
    }

    @GameTest(template="silex_beam",batch="steam_loop")
    public static void batteriesChargeOnlyFromRealSteamAndFluidContainersKeepBothBills(GameTestHelper h){
        for(boolean regular:new boolean[]{false,true}){
            var be=place(h,regular);var battery=new ItemStack(ModItems.BATTERY_LITHIUM.get());ModBatteryItem.setEnergy(battery,1000);be.getInventory().setStackInSlot(4,battery);tick(be);
            h.assertTrue(be.getEnergyStored()==0&&ModBatteryItem.getEnergy(battery)==1000,"Turbine discharged a battery into artificial generation");
            fluids(be).fill(new FluidStack(ModFluids.STEAM.getSource(),100),EXECUTE);tick(be);
            h.assertTrue(be.getEnergyStored()==0&&ModBatteryItem.getEnergy(battery)==(regular?1170:1200),"Actual turbine output did not charge its battery exactly");
            fluids(be).drain(100,EXECUTE);be.getInventory().setStackInSlot(4,ItemStack.EMPTY);
            var input=new ItemStack(ModItems.FLUID_BARREL.get());FluidBarrelItem.setFluid(input,dev.architectury.fluid.FluidStack.create(ModFluids.HOTSTEAM.getSource(),1600));
            be.getInventory().setStackInSlot(2,input);be.getInventory().setStackInSlot(5,new ItemStack(ModItems.FLUID_BARREL.get()));
            // Existing portable barrels use their complete16k output quantum;
            // accumulate it honestly instead of inventing a partial container.
            for(int time=0;time<201;time++)tick(be);
            var output=be.getInventory().getStackInSlot(6);
            h.assertTrue(be.getTanks()[0].isEmpty()&&be.getTanks()[1].isEmpty()&&FluidBarrelItem.getFluid(output).getFluid()==ModFluids.STEAM.getSource()
                    &&FluidBarrelItem.getFluid(output).getAmount()==16_000&&be.getEnergyStored()==(regular?2720:3200)
                    &&be.getInventory().getStackInSlot(3).getCount()==1&&FluidBarrelItem.getFluid(be.getInventory().getStackInSlot(3)).isEmpty(),"Container IO lost intermediate steam or charged the wrong energy bill");
        }h.succeed();
    }

    @GameTest(template="silex_beam",batch="steam_loop")
    public static void boilerPricingAccountsForCumulativeCoolingResidualEnergyAndSubQuantumBatches(GameTestHelper h){
        var water=FluidType.getTrait(Fluids.WATER,FT_Heatable.class);var steam=FluidType.getTrait(ModFluids.STEAM.getSource(),FT_Coolable.class);
        try{
            h.assertTrue(MachineIndustrialBoilerBlockEntity.getElectricalHeatCostPerTU()==2,"Original boiler/turbine coefficients did not derive2FE/TU");
            FluidType.addTrait(Fluids.WATER,new FT_Heatable().setEff(HeatingType.BOILER,1).addStep(1,1,ModFluids.STEAM.getSource(),1));
            h.assertTrue(MachineIndustrialBoilerBlockEntity.getElectricalHeatCostPerTU()==3,"Sub100mB steam batches were priced at zero instead of their accumulable2FE/mB liability");
            FluidType.addTrait(ModFluids.STEAM.getSource(),new FT_Coolable(ModFluids.SPENTSTEAM.getSource(),100,1,400).setEff(CoolingType.TURBINE,1));
            h.assertTrue(SteamTurbineProcess.recoverableEnergyPerMb(ModFluids.HOTSTEAM.getSource(),1)==42
                    &&MachineIndustrialBoilerBlockEntity.getElectricalHeatCostPerTU()==5,"Tuned downstream cooling did not reprice the complete cascade");
            FluidType.addTrait(ModFluids.STEAM.getSource(),new FT_Coolable(ModFluids.HOTSTEAM.getSource(),100,1,200).setEff(CoolingType.TURBINE,1));
            h.assertTrue(MachineIndustrialBoilerBlockEntity.getElectricalHeatCostPerTU()==Long.MAX_VALUE,"Cyclic heat traits enabled an unbounded electrical steam loop");
        }finally{FluidType.addTrait(Fluids.WATER,water);FluidType.addTrait(ModFluids.STEAM.getSource(),steam);}
        h.assertTrue(MachineIndustrialBoilerBlockEntity.getElectricalHeatCostPerTU()==2,"Thermal trait fixture leaked into other machines");h.succeed();
    }

    private static int transfer(IFluidHandler source,IFluidHandler destination,int amount){
        var offer=source.drain(amount,SIMULATE);if(offer.isEmpty())return 0;int accepted=destination.fill(offer,EXECUTE);
        var requested=offer.copy();requested.setAmount(accepted);var paid=source.drain(requested,EXECUTE);
        if(accepted!=paid.getAmount()||accepted>0&&paid.getFluid()!=offer.getFluid())throw new AssertionError("Finite steam loop fluid transaction lost material");return accepted;
    }
    @GameTest(template="silex_beam",batch="steam_loop")
    public static void finitePaidWaterSteamLoopsRecoverAllWaterWithoutCreatingEnergy(GameTestHelper h){
        for(boolean regular:new boolean[]{false,true}){
            var turbine=place(h,regular);var boilerPos=new BlockPos(2,1,5);var condenserPos=new BlockPos(19,1,5);
            h.setBlock(boilerPos,Blocks.AIR);h.setBlock(boilerPos,ModBlocks.INDUSTRIAL_BOILER.get());var boiler=(MachineIndustrialBoilerBlockEntity)h.getBlockEntity(boilerPos);
            h.setBlock(condenserPos,Blocks.AIR);h.setBlock(condenserPos,ModBlocks.STEAM_CONDENSER.get());var condenser=(MachineSteamCondenserBlockEntity)h.getBlockEntity(condenserPos);
            var water=boiler.getCapability(ForgeCapabilities.FLUID_HANDLER,Direction.NORTH).orElseThrow(AssertionError::new);
            var steam=boiler.getCapability(ForgeCapabilities.FLUID_HANDLER,Direction.UP).orElseThrow(AssertionError::new);
            var turbineFluid=fluids(turbine);var condenserFluid=condenser.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);
            var turbineEnergy=turbine.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
            h.assertTrue(water.fill(new FluidStack(Fluids.WATER,1000),EXECUTE)==1000
                    &&boiler.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new).receiveEnergy(10_000,false)==10_000,"Finite loop rejected its only initial water/energy supply");
            long exported=0;int generatedSteam=0,returnedWater=0;
            for(int time=0;time<200;time++){
                MachineIndustrialBoilerBlockEntity.tick(h.getLevel(),boiler.getBlockPos(),boiler.getBlockState(),boiler);
                generatedSteam+=transfer(steam,turbineFluid,24_000);tick(turbine);
                transfer(turbineFluid,condenserFluid,8000);MachineSteamCondenserBlockEntity.tick(h.getLevel(),condenser.getBlockPos(),condenser.getBlockState(),condenser);
                returnedWater+=transfer(condenserFluid,water,8000);exported+=turbineEnergy.extractEnergy(50_000,false);
            }
            h.assertTrue(boiler.getEnergyStored()==0&&boiler.getThermalUnits()==0&&generatedSteam==2500&&returnedWater==25
                    &&boiler.getWaterAmount()==1000&&boiler.getSteamAmount()==0&&turbine.getTanks()[0].isEmpty()&&turbine.getTanks()[1].isEmpty()
                    &&condenser.getTanks()[0].isEmpty()&&condenser.getTanks()[1].isEmpty()&&turbine.getEnergyStored()==0
                    &&exported==(regular?4250:5000)&&exported*5<=10_000*4,"Actual closed water/steam loop created energy or lost water: regular="+regular+", exported="+exported+", steam="+generatedSteam+", returned="+returnedWater);
        }h.succeed();
    }

    @GameTest(template="silex_beam",batch="steam_loop")
    public static void finiteIndustrialLoopReturnsAllWaterAndConservesItsRealFlywheelEnergy(GameTestHelper h){
        h.setBlock(POS,ModBlocks.INDUSTRIAL_TURBINE.get());var turbine=(MachineIndustrialTurbineBlockEntity)h.getBlockEntity(POS);
        var boilerPos=new BlockPos(2,1,5);var condenserPos=new BlockPos(19,1,5);
        h.setBlock(boilerPos,ModBlocks.INDUSTRIAL_BOILER.get());var boiler=(MachineIndustrialBoilerBlockEntity)h.getBlockEntity(boilerPos);
        h.setBlock(condenserPos,ModBlocks.STEAM_CONDENSER.get());var condenser=(MachineSteamCondenserBlockEntity)h.getBlockEntity(condenserPos);
        var water=boiler.getCapability(ForgeCapabilities.FLUID_HANDLER,Direction.NORTH).orElseThrow(AssertionError::new);
        var steam=boiler.getCapability(ForgeCapabilities.FLUID_HANDLER,Direction.UP).orElseThrow(AssertionError::new);
        var turbineFluid=turbine.getCapability(ForgeCapabilities.FLUID_HANDLER,Direction.EAST).orElseThrow(AssertionError::new);
        var condenserFluid=condenser.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);
        var turbineEnergy=turbine.getCapability(ForgeCapabilities.ENERGY,Direction.SOUTH).orElseThrow(AssertionError::new);
        h.assertTrue(water.fill(new FluidStack(Fluids.WATER,1000),EXECUTE)==1000
                &&boiler.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new).receiveEnergy(10_000,false)==10_000,"Industrial loop rejected finite starting resources");
        long exported=0;int generatedSteam=0,returnedWater=0;
        for(int time=0;time<200;time++){
            MachineIndustrialBoilerBlockEntity.tick(h.getLevel(),boiler.getBlockPos(),boiler.getBlockState(),boiler);
            generatedSteam+=transfer(steam,turbineFluid,24_000);
            MachineIndustrialTurbineBlockEntity.tick(h.getLevel(),turbine.getBlockPos(),turbine.getBlockState(),turbine);
            transfer(turbineFluid,condenserFluid,8000);MachineSteamCondenserBlockEntity.tick(h.getLevel(),condenser.getBlockPos(),condenser.getBlockState(),condenser);
            returnedWater+=transfer(condenserFluid,water,8000);exported+=turbineEnergy.extractEnergy(50_000,false);
        }
        int residual=turbine.getSteamTank().getFill();long generated=exported+turbine.getEnergyStored()+turbine.getFlywheelEnergy();
        h.assertTrue(boiler.getEnergyStored()==0&&boiler.getThermalUnits()==0&&generatedSteam==2500&&residual==0&&returnedWater==25
                &&boiler.getWaterAmount()==1000&&boiler.getWaterAmount()*100+residual==100_000
                &&turbine.getSpentSteamTank().isEmpty()&&condenser.getTanks()[0].isEmpty()&&condenser.getTanks()[1].isEmpty()
                &&generated==5000&&generated*5<=10_000*4,"Industrial loop lost water or created flywheel energy: residue="+residual+", returned="+returnedWater+", energy="+generated);
        h.succeed();
    }

    @GameTest(template="silex_beam",batch="steam_loop")
    public static void actualChemicalSteamBridgeClosesItsFiniteWaterLoopWithoutElectricalAmplification(GameTestHelper h){
        var recipeId=ResourceLocation.fromNamespaceAndPath("hbm_m","chemplant/chem_steam");
        var recipe=(ChemicalPlantRecipe)h.getLevel().getRecipeManager().byKey(recipeId).orElseThrow();
        var fallback=ChemicalPlantRecipes.getRecipe("chem.steam");
        h.assertTrue(recipe.isElectricalHeating()&&recipe.getDuration()==10&&recipe.getPowerConsumption()==400&&recipe.getItemInputs().isEmpty()&&recipe.getItemOutputs().isEmpty()
                &&recipe.getFluidInputs().size()==1&&recipe.getFluidInputs().get(0).fluidId().equals(ResourceLocation.fromNamespaceAndPath("minecraft","water"))
                &&recipe.getFluidInputs().get(0).amount()==10&&recipe.getFluidOutputs().size()==1
                &&recipe.getFluidOutputs().get(0).getFluid()==ModFluids.STEAM.getSource()&&recipe.getFluidOutputs().get(0).getAmount()==1000
                &&fallback!=null&&fallback.getDuration()==10&&fallback.getPowerConsumption()==400&&fallback.getFluidInputs().get(0).getAmount()==10,
                "Live chemical steam recipe or raw fallback retained its invented cheap power/wrong water expansion");
        for(boolean factory:new boolean[]{false,true})for(boolean regular:new boolean[]{false,true})for(boolean powerUpgrade:new boolean[]{false,true}){
            var producerPos=new BlockPos(3,1,5);var condenserPos=new BlockPos(20,1,5);
            var turbine=place(h,regular);h.setBlock(producerPos,Blocks.AIR);
            h.setBlock(producerPos,factory?ModBlocks.CHEMICAL_FACTORY.get():ModBlocks.CHEMICAL_PLANT.get());
            h.setBlock(condenserPos,Blocks.AIR);h.setBlock(condenserPos,ModBlocks.STEAM_CONDENSER.get());
            var condenser=(MachineSteamCondenserBlockEntity)h.getBlockEntity(condenserPos);
            var condenserFluid=condenser.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);
            var turbineFluid=fluids(turbine);var turbinePower=turbine.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
            MachineChemicalPlantBlockEntity plant=factory?null:(MachineChemicalPlantBlockEntity)h.getBlockEntity(producerPos);
            MachineChemicalFactoryBlockEntity chemicalFactory=factory?(MachineChemicalFactoryBlockEntity)h.getBlockEntity(producerPos):null;
            if(factory)h.assertTrue(chemicalFactory.setSelectedRecipe(0,recipeId),"Factory refused its real electrical steam recipe");else plant.setSelectedRecipe(recipeId);
            var producer=factory?chemicalFactory:plant;
            if(powerUpgrade)producer.getInventory().setStackInSlot(1,new ItemStack(ModItems.UPGRADE_POWER_3.get()));
            var process=producer.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);
            var power=producer.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
            h.assertTrue(process.fill(new FluidStack(Fluids.WATER,10),EXECUTE)==10,"Chemical steam bridge rejected its only ten-mB initial water batch");
            IFluidHandler cooling=null;
            if(factory){
                cooling=chemicalFactory.getFluidCapabilityForPart(chemicalFactory.getBlockPos().offset(1,0,2)).orElseThrow(AssertionError::new);
                h.assertTrue(cooling.fill(new FluidStack(Fluids.WATER,500),EXECUTE)==500,"Factory rejected its finite independent cooling water");
            }
            int paidTicks=factory?5:10,paidPerTick=factory?800:400;
            for(int time=0;time<paidTicks;time++){
                h.assertTrue(power.receiveEnergy(paidPerTick,false)==paidPerTick,"Chemical steam bridge rejected actual per-tick FE");
                if(factory)MachineChemicalFactoryBlockEntity.tick(h.getLevel(),producer.getBlockPos(),producer.getBlockState(),chemicalFactory);
                else MachineChemicalPlantBlockEntity.tick(h.getLevel(),producer.getBlockPos(),producer.getBlockState(),plant);
            }
            h.assertTrue(producer.getEnergyStored()==0,"Chemical steam bridge did not consume all4000 paid FE");
            if(factory){
                h.assertTrue(chemicalFactory.getCoolingWater().isEmpty()&&chemicalFactory.getSpentSteam().getFill()==500,"Factory steam bridge lost its five cooling-water transactions");
                h.assertTrue(transfer(cooling,condenserFluid,500)==500,"Factory cooling coproduct could not be conserved");
                MachineSteamCondenserBlockEntity.tick(h.getLevel(),condenser.getBlockPos(),condenser.getBlockState(),condenser);
                h.assertTrue(transfer(condenserFluid,cooling,500)==500&&chemicalFactory.getCoolingWater().getFill()==500,"Factory cooling loop did not return all its original water");
            }
            h.assertTrue(transfer(process,turbineFluid,1000)==1000,"Chemical steam bridge did not produce exact1000normal steam");
            long exported=0;int returned=0;
            for(int time=0;time<20;time++){
                tick(turbine);transfer(turbineFluid,condenserFluid,8000);
                MachineSteamCondenserBlockEntity.tick(h.getLevel(),condenser.getBlockPos(),condenser.getBlockState(),condenser);
                returned+=transfer(condenserFluid,process,8000);exported+=turbinePower.extractEnergy(50_000,false);
            }
            var input=factory?chemicalFactory.getInputTanks()[0]:plant.getInputTanks()[0];
            var output=factory?chemicalFactory.getOutputTanks()[0]:plant.getOutputTanks()[0];
            h.assertTrue(input.getFill()==10&&input.getStoredFluid()==Fluids.WATER&&output.isEmpty()&&returned==10
                    &&turbine.getTanks()[0].isEmpty()&&turbine.getTanks()[1].isEmpty()&&turbine.getEnergyStored()==0
                    &&condenser.getTanks()[0].isEmpty()&&condenser.getTanks()[1].isEmpty()
                    &&exported==(regular?1700:2000)&&exported*5<=4000*4,
                    "Finite chemical water/steam circuit created energy or lost material: factory="+factory+", regular="+regular+", POWER3="+powerUpgrade+", FE="+exported+", water="+input.getFill()+", returned="+returned);
        }h.succeed();
    }

    @GameTest(template="pwr_vessel",batch="steam_loop")
    public static void electricalHeatingClassifierIsOwnedIdentityAndShapeScopedNotGenericChemistry(GameTestHelper h){
        String shape="""
                {"duration":10,"power":400,"item_inputs":[],"item_outputs":[],
                 "fluid_inputs":[{"fluid":"minecraft:water","amount":10}],
                 "fluid_outputs":[{"fluid":"hbm_m:steam","amount":1000}]}
                """;
        var json=com.google.gson.JsonParser.parseString(shape).getAsJsonObject();
        var serializer=ChemicalPlantRecipe.Serializer.INSTANCE;
        h.assertTrue(serializer.fromJson(ResourceLocation.fromNamespaceAndPath("hbm_m","chemplant/chem_steam"),json).isElectricalHeating()
                &&serializer.fromJson(ResourceLocation.fromNamespaceAndPath("hbm_m","chem.steam"),json).isElectricalHeating(),"Published electrical steam identities lost their explicit work floor");
        h.assertTrue(!serializer.fromJson(ResourceLocation.fromNamespaceAndPath("third_party","chemplant/chem_steam"),json).isElectricalHeating()
                &&!serializer.fromJson(ResourceLocation.fromNamespaceAndPath("hbm_m","test/ordinary_steam_reaction"),json).isElectricalHeating(),"Electrical work policy leaked into third-party or ordinary chemistry recipes");
        var modified=com.google.gson.JsonParser.parseString(shape.replace("hbm_m:steam","hbm_m:oxygen")).getAsJsonObject();
        h.assertTrue(!serializer.fromJson(ResourceLocation.fromNamespaceAndPath("hbm_m","chemplant/chem_steam"),modified).isElectricalHeating(),"Changed datapack reaction shape retained a stale electrical heating classification");
        json.getAsJsonArray("item_inputs").add(com.google.gson.JsonParser.parseString("{\"item\":\"minecraft:coal\",\"count\":1}"));
        h.assertTrue(!serializer.fromJson(ResourceLocation.fromNamespaceAndPath("hbm_m","chemplant/chem_steam"),json).isElectricalHeating(),"Fuel-consuming chemistry was classified as the water-only electrical bridge");
        h.succeed();
    }
}
