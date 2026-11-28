package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.MachineAssemblerBlockEntity;
import com.hbm_m.blockentity.machines.MachineChemicalPlantBlockEntity;
import com.hbm_m.blockentity.machines.MachinePoweredCondenserBlockEntity;
import com.hbm_m.blockentity.machines.MachineSteamCondenserBlockEntity;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.industrial.ItemAssemblyTemplate;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.recipe.AssemblerRecipe;
import com.hbm_m.recipe.ChemicalPlantRecipe;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Original steam-facility bills must pass through actual paid machines, including all lubricant. */
@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class SteamFacilityProgressionGameTests {
    private static final BlockPos ASSEMBLER=new BlockPos(4,1,5),CHEMICAL=new BlockPos(13,1,5),CONDENSER=new BlockPos(27,1,5);
    private static final IFluidHandler.FluidAction EXECUTE=IFluidHandler.FluidAction.EXECUTE;
    private static ResourceLocation id(String path){return ResourceLocation.fromNamespaceAndPath("hbm_m",path);}
    private static ItemStack assembled(GameTestHelper h,AssemblerRecipe recipe,List<ItemStack> bill){
        h.setBlock(ASSEMBLER,Blocks.AIR);h.setBlock(ASSEMBLER,ModBlocks.MACHINE_ASSEMBLER.get());
        var be=(MachineAssemblerBlockEntity)h.getBlockEntity(ASSEMBLER);
        var expected=recipe.getResultItem(h.getLevel().registryAccess());var template=new ItemStack(ModItems.ASSEMBLY_TEMPLATE.get());
        ItemAssemblyTemplate.writeRecipeOutput(template,expected);be.getInventory().setStackInSlot(4,template);
        h.assertTrue(recipe.getInputDisplaySlots().size()==bill.size(),"Steam facility material bill changed its number of real input stacks");
        for(int i=0;i<bill.size();i++){
            var input=recipe.getInputDisplaySlots().get(i);var stack=bill.get(i);
            h.assertTrue(input.count()==stack.getCount()&&input.ingredient().test(stack)&&input.ingredient().getItems().length>0,
                    "Actual facility recipe does not accept its complete source bill: "+recipe.getId()+" / "+i);
            be.getInventory().setStackInSlot(6+i,stack.copy());
        }
        var power=be.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
        for(int time=0;time<recipe.getDuration();time++){
            h.assertTrue(power.receiveEnergy(recipe.getPowerConsumption(),false)==recipe.getPowerConsumption(),"Facility assembler refused exact paid FE");
            MachineAssemblerBlockEntity.tick(h.getLevel(),be.getBlockPos(),be.getBlockState(),be);
            if(time<recipe.getDuration()-1)h.assertTrue(be.getInventory().getStackInSlot(5).isEmpty(),"Facility assembly completed before all paid original ticks");
        }
        h.assertTrue(be.getEnergyStored()==0&&ItemStack.matches(be.getInventory().getStackInSlot(5),expected),
                "Actual paid facility assembly failed: "+recipe.getId()+" selected="+be.getCurrentRecipeId()+" output="+be.getInventory().getStackInSlot(5)+" retainedFE="+be.getEnergyStored());
        for(int slot=6;slot<18;slot++)h.assertTrue(be.getInventory().getStackInSlot(slot).isEmpty(),"Facility construction did not consume its full solid bill");
        return be.getInventory().extractItem(5,expected.getCount(),false);
    }

    @GameTest(template="silex_beam",batch="steam_facility_progression",timeoutTicks=400)
    public static void originalPoweredCondenserPaysBothResistantPlateBillsAndAllFourBucketsBeforeWorking(GameTestHelper h){
        var assembly=(AssemblerRecipe)h.getLevel().getRecipeManager().byKey(id("steam_facility/powered_condenser_assembly")).orElseThrow();
        var finishing=(ChemicalPlantRecipe)h.getLevel().getRecipeManager().byKey(id("steam_facility/powered_condenser_lubrication")).orElseThrow();
        h.assertTrue(assembly.getDuration()==500&&assembly.getPowerConsumption()==100&&finishing.getDuration()==100&&finishing.getPowerConsumption()==100
                &&assembly.getResultItem(h.getLevel().registryAccess()).is(ModItems.POWERED_CONDENSER_UNLUBRICATED.get())
                &&finishing.getItemInputs().size()==1&&finishing.getItemInputs().get(0).count()==1
                &&finishing.getItemInputs().get(0).ingredient().test(new ItemStack(ModItems.POWERED_CONDENSER_UNLUBRICATED.get()))
                &&finishing.getFluidInputs().size()==1&&finishing.getFluidInputs().get(0).fluidId().equals(id("lubricant"))&&finishing.getFluidInputs().get(0).amount()==4000
                &&finishing.getItemOutputs().size()==1&&ItemStack.matches(finishing.getItemOutputs().get(0),new ItemStack(ModBlocks.CONDENSER_POWERED.get()))
                &&finishing.getFluidOutputs().isEmpty(),"Powered condenser did not preserve its original600ticks/60kHE/four-bucket bill");
        for(var resistant:List.of(ModItems.PLATE_WELDED_TCALLOY.get(),ModItems.PLATE_WELDED_CDALLOY.get())){
            var unlubricated=assembled(h,assembly,List.of(new ItemStack(ModItems.PLATE_WELDED_STEEL.get(),8),new ItemStack(resistant,4),
                    new ItemStack(ModItems.PLATE_COPPER.get(),16),new ItemStack(ModItems.MOTOR_DESH.get(),3),new ItemStack(ModItems.PIPE_STEEL.get(),24)));
            h.setBlock(CHEMICAL,Blocks.AIR);h.setBlock(CHEMICAL,ModBlocks.CHEMICAL_PLANT.get());var plant=(MachineChemicalPlantBlockEntity)h.getBlockEntity(CHEMICAL);
            plant.setSelectedRecipe(finishing.getId());plant.getInventory().setStackInSlot(4,unlubricated.copy());
            var fluids=plant.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);
            var power=plant.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
            h.assertTrue(power.receiveEnergy(1000,false)==1000,"Chemical finishing rejected its first ten paid ticks");
            for(int time=0;time<10;time++)MachineChemicalPlantBlockEntity.tick(h.getLevel(),plant.getBlockPos(),plant.getBlockState(),plant);
            h.assertTrue(plant.getEnergyStored()==1000&&plant.getProgress()==0&&plant.getInventory().getStackInSlot(7).isEmpty()
                    &&ItemStack.matches(plant.getInventory().getStackInSlot(4),unlubricated),"Powered condenser completed without lubricant or consumed the waiting assembly");
            h.assertTrue(fluids.fill(new FluidStack(ModFluids.KEROSENE.getSource(),4000),EXECUTE)==0&&plant.getInputTanks()[0].isEmpty(),"Wrong oil bypassed real lubricant input validation");
            h.assertTrue(fluids.fill(new FluidStack(ModFluids.LUBRICANT.getSource(),3999),EXECUTE)==3999,"Chemical plant rejected genuine partial lubricant storage");
            for(int time=0;time<10;time++)MachineChemicalPlantBlockEntity.tick(h.getLevel(),plant.getBlockPos(),plant.getBlockState(),plant);
            h.assertTrue(plant.getProgress()==0&&plant.getEnergyStored()==1000&&plant.getInputTanks()[0].getFill()==3999&&plant.getInventory().getStackInSlot(7).isEmpty(),"A one-mB-short lubricant batch completed or consumed paid energy");
            h.assertTrue(fluids.fill(new FluidStack(ModFluids.LUBRICANT.getSource(),1),EXECUTE)==1,"Chemical plant rejected the required final lubricant mB");
            // A plain empty container is not proof of lubricant or assembly.
            plant.getInventory().setStackInSlot(4,new ItemStack(ModItems.FLUID_BARREL.get()));
            for(int time=0;time<10;time++)MachineChemicalPlantBlockEntity.tick(h.getLevel(),plant.getBlockPos(),plant.getBlockState(),plant);
            h.assertTrue(plant.getEnergyStored()==1000&&plant.getProgress()==0&&plant.getInputTanks()[0].getFill()==4000&&plant.getInventory().getStackInSlot(7).isEmpty(),"An empty-container item ID bypassed the genuine assembly/lubricant bill");
            plant.getInventory().setStackInSlot(4,unlubricated);
            // The initial1000FE was retained, not invented or paid twice.
            for(int time=0;time<100;time++){
                if(time>=10)h.assertTrue(power.receiveEnergy(100,false)==100,"Chemical finishing rejected its remaining paid ticks");
                MachineChemicalPlantBlockEntity.tick(h.getLevel(),plant.getBlockPos(),plant.getBlockState(),plant);
                if(time<99)h.assertTrue(plant.getInventory().getStackInSlot(7).isEmpty(),"Lubrication completed before its hundred paid finishing ticks");
            }
            h.assertTrue(plant.getEnergyStored()==0&&plant.getProgress()==0&&plant.getInputTanks()[0].isEmpty()&&plant.getInventory().getStackInSlot(4).isEmpty()
                    &&ItemStack.matches(plant.getInventory().getStackInSlot(7),new ItemStack(ModBlocks.CONDENSER_POWERED.get())),"Paid finishing did not consume exactly one assembly,4000lubricant and10000FE");
            var product=plant.getInventory().extractItem(7,1,false);
            h.assertTrue(product.getItem() instanceof BlockItem&&((BlockItem)product.getItem()).getBlock()==ModBlocks.CONDENSER_POWERED.get(),"Crafted condenser is not its actual placeable facility");
            h.setBlock(CONDENSER,Blocks.AIR);h.setBlock(CONDENSER,((BlockItem)product.getItem()).getBlock());
            var condenser=(MachinePoweredCondenserBlockEntity)h.getBlockEntity(CONDENSER);h.assertTrue(condenser.isFacilityReady(),"Actually crafted powered condenser did not form its real multiblock");
            var condensed=condenser.getCapability(ForgeCapabilities.FLUID_HANDLER,Direction.EAST).orElseThrow(AssertionError::new);
            var powered=condenser.getCapability(ForgeCapabilities.ENERGY,Direction.EAST).orElseThrow(AssertionError::new);
            h.assertTrue(condensed.fill(new FluidStack(ModFluids.SPENTSTEAM.getSource(),500),EXECUTE)==500&&powered.receiveEnergy(5000,false)==5000,"Crafted powered condenser rejected finite real process inputs");
            MachineSteamCondenserBlockEntity.tick(h.getLevel(),condenser.getBlockPos(),condenser.getBlockState(),condenser);
            var recovered=condensed.drain(500,EXECUTE);
            h.assertTrue(recovered.getFluid()==net.minecraft.world.level.material.Fluids.WATER&&recovered.getAmount()==500
                    &&condenser.getEnergyStored()==0&&condenser.getTanks()[0].isEmpty()&&condenser.getTanks()[1].isEmpty(),"Crafted powered condenser did not perform its exact paid500spent→500vanilla-water recovery");
        }h.succeed();
    }

    @GameTest(template="silex_beam",batch="steam_facility_progression",timeoutTicks=400)
    public static void publishedRegularTurbineReallyAssemblesWithHbmRubberAndAvailableRecipeTagSubstitutes(GameTestHelper h){
        var recipe=(AssemblerRecipe)h.getLevel().getRecipeManager().byKey(id("turbine")).orElseThrow();
        h.assertTrue(recipe.getDuration()==160&&recipe.getPowerConsumption()==250&&recipe.getResultItem(h.getLevel().registryAccess()).is(ModItems.TURBINE.get()),"Published regular turbine recipe identity or legacy cost changed");
        var rubber=TagKey.create(Registries.ITEM,ResourceLocation.fromNamespaceAndPath("forge","ingots/rubber"));
        var sources=new ArrayList<Item>();sources.add(ModItems.getIngot(ModIngots.RUBBER).get());
        BuiltInRegistries.ITEM.getTag(rubber).ifPresent(tag->tag.stream().map(holder->holder.value())
                .filter(item->!BuiltInRegistries.ITEM.getKey(item).getNamespace().equals("hbm_m")).findFirst().ifPresent(sources::add));
        for(var source:sources){
            h.assertTrue(new ItemStack(source).is(rubber),"Actual HBM/optional rubber source lacks its intended compatibility tag");
            var product=assembled(h,recipe,List.of(new ItemStack(ModItems.PLATE_STEEL.get(),8),new ItemStack(source,4),
                    new ItemStack(ModItems.TURBINE_TITANIUM.get(),2),new ItemStack(ModItems.WIRE_DENSE_GOLD.get(),4),
                    new ItemStack(ModItems.PIPE_COPPER.get(),4),new ItemStack(ModItems.INTEGRATED_CIRCUIT.get())));
            h.assertTrue(product.is(ModItems.TURBINE.get())&&product.getCount()==1,"Real recipe tag substitution cannot construct the published regular turbine");
        }h.succeed();
    }
}
