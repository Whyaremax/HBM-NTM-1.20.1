package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.anvils.AnvilTier;
import com.hbm_m.blockentity.machines.AnvilBlockEntity;
import com.hbm_m.blockentity.machines.MachineAssemblerBlockEntity;
import com.hbm_m.blockentity.machines.MachineChemicalPlantBlockEntity;
import com.hbm_m.blockentity.machines.MachinePressBlockEntity;
import com.hbm_m.compat.jei.JeiAnvilLayout;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.industrial.ItemAssemblyTemplate;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.item.tags_and_tiers.ModPowders;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.recipe.AnvilRecipe;
import com.hbm_m.recipe.AssemblerRecipe;
import com.hbm_m.recipe.ChemicalPlantRecipe;
import io.netty.buffer.Unpooled;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Original tier3 construction and paid, naturally ticking material producers. */
@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class ElectricHeaterProgressionGameTests {
    private static ResourceLocation id(String path){return ResourceLocation.fromNamespaceAndPath("hbm_m",path);}
    private static AnvilRecipe construction(GameTestHelper h){return (AnvilRecipe)h.getLevel().getRecipeManager().byKey(id("anvil/oil/electric_heater")).orElseThrow();}
    private static void assertBill(GameTestHelper h,AnvilRecipe recipe){
        var requirements=recipe.getInventoryRequirements();
        h.assertTrue(recipe.getRequiredTier()==AnvilTier.OIL&&!recipe.canCraftOn(AnvilTier.STEEL)&&recipe.canCraftOn(AnvilTier.OIL)
                &&!recipe.usesMachineInputs()&&!recipe.requiresBlueprint()&&recipe.getOverlay()==AnvilRecipe.OverlayType.CONSTRUCTION
                &&requirements.size()==5&&recipe.getOutputs().size()==1&&recipe.getOutputs().get(0).chance()==1F
                &&recipe.getOutputs().get(0).stack().is(ModBlocks.ELECTRIC_HEATER.get().asItem())&&recipe.getOutputs().get(0).stack().getCount()==1,
                "Electric Heater lost its original tier3 inventory-construction contract");
        int[] counts={4,8,8,8,1};ItemStack[] examples={new ItemStack(ModItems.getIngot(ModIngots.POLYMER).get()),new ItemStack(Items.COPPER_INGOT),
                new ItemStack(ModItems.PLATE_STEEL.get()),new ItemStack(ModItems.COIL_TUNGSTEN.get()),new ItemStack(ModItems.INTEGRATED_CIRCUIT.get())};
        for(int i=0;i<5;i++){
            var requirement=requirements.get(i);
            h.assertTrue(requirement.count()==counts[i]&&requirement.matches(examples[i])&&!requirement.displayStacks().isEmpty()
                    &&requirement.displayStacks().stream().allMatch(stack->!stack.isEmpty()&&!stack.is(Items.BARRIER)&&stack.getCount()==requirement.count()),
                    "Electric Heater source material/count/display alternatives changed at requirement"+i);
        }
        h.assertTrue(requirements.get(0).matches(new ItemStack(ModItems.getIngot(ModIngots.BAKELITE).get()))
                &&!requirements.get(0).matches(new ItemStack(ModItems.getIngot(ModIngots.PVC).get()))
                &&!requirements.get(3).matches(new ItemStack(ModItems.COIL_MAGNETIZED_TUNGSTEN.get()))
                &&!requirements.get(4).matches(new ItemStack(ModItems.ANALOG_CIRCUIT.get())),"Source ANY_PLASTIC, ordinary tungsten coil or BASIC circuit identity was broadened incorrectly");
        var slots=JeiAnvilLayout.inputAlternatives(recipe);var layout=JeiAnvilLayout.resolve(recipe.getOverlay(),slots.size(),1);
        h.assertTrue(slots.size()==5&&layout.shape()==AnvilRecipe.OverlayType.CONSTRUCTION&&slots.get(0).size()>=2
                &&slots.get(0).stream().allMatch(stack->stack.getCount()==4),"JEI flattened counted plastic alternatives into separate requirements or hid construction inputs");
    }
    @GameTest(template="empty",batch="electric_heater_progression")
    public static void sourceTierThreeTaggedBillSurvivesActualRecipeNetworkAndCountedJeiLayout(GameTestHelper h){
        var source=construction(h);assertBill(h,source);var buffer=new FriendlyByteBuf(Unpooled.buffer());
        try{AnvilRecipe.Serializer.INSTANCE.toNetwork(buffer,source);assertBill(h,AnvilRecipe.Serializer.INSTANCE.fromNetwork(source.getId(),buffer));}
        finally{buffer.release();}
        h.assertTrue(h.getLevel().getRecipeManager().getRecipes().stream().filter(recipe->recipe.getResultItem(h.getLevel().registryAccess()).is(ModBlocks.ELECTRIC_HEATER.get().asItem()))
                .allMatch(recipe->recipe instanceof AnvilRecipe),"Crafting or assembler fallback bypasses the original tier3 construction gate");
        MainRegistry.LOGGER.info("HBM_ELECTRIC_HEATER_CONSTRUCTION_CATALOG_PASS originalTier3=true plastic4Copper8SteelPlate8TungstenCoil8BasicCircuit1=true forgeRecipeTagsOnly=true networkAndJeiAlternatives=true noFallback=true");h.succeed();
    }
    @GameTest(template="silex_beam",batch="electric_heater_progression")
    public static void actualDeshAnvilCombinesMixedPlasticTagsAndRejectsShortBillsWithoutConsumingAnything(GameTestHelper h){
        var recipe=construction(h);var player=FakePlayerFactory.get(h.getLevel(),new com.mojang.authlib.GameProfile(UUID.fromString("56d10e20-2517-45d0-852c-2720d24ab940"),"[hbm-heater-anvil]"));
        player.getInventory().clearContent();
        try{
            player.getInventory().setItem(0,new ItemStack(ModItems.getIngot(ModIngots.POLYMER).get(),2));
            player.getInventory().setItem(1,new ItemStack(ModItems.getIngot(ModIngots.BAKELITE).get(),2));
            player.getInventory().setItem(2,new ItemStack(Items.COPPER_INGOT,8));player.getInventory().setItem(3,new ItemStack(ModItems.PLATE_STEEL.get(),8));
            player.getInventory().setItem(4,new ItemStack(ModItems.COIL_TUNGSTEN.get(),8));player.getInventory().setItem(5,new ItemStack(ModItems.INTEGRATED_CIRCUIT.get()));
            var at=new BlockPos(18,1,5);h.setBlock(at,ModBlocks.ANVIL_STEEL.get());var steel=(AnvilBlockEntity)h.getBlockEntity(at);steel.setSelectedRecipeId(recipe.getId());
            var before=player.getInventory().save(new net.minecraft.nbt.ListTag());
            h.assertTrue(!steel.craft(player,false)&&before.equals(player.getInventory().save(new net.minecraft.nbt.ListTag())),"Tier2 crafted tier3 heater or consumed rejected materials");
            h.setBlock(at,Blocks.AIR);h.setBlock(at,ModBlocks.ANVIL_DESH.get());var desh=(AnvilBlockEntity)h.getBlockEntity(at);desh.setSelectedRecipeId(recipe.getId());
            for(int slot=0;slot<6;slot++){
                var stack=player.getInventory().getItem(slot);stack.shrink(1);var shortBill=player.getInventory().save(new net.minecraft.nbt.ListTag());
                h.assertTrue(!desh.craft(player,false)&&shortBill.equals(player.getInventory().save(new net.minecraft.nbt.ListTag())),"Short mixed-tag bill consumed partial inputs or crafted: slot"+slot);
                if(stack.isEmpty())player.getInventory().setItem(slot,new ItemStack(ModItems.INTEGRATED_CIRCUIT.get()));else stack.grow(1);
            }
            h.assertTrue(desh.craft(player,false),"Real tier3 desh anvil could not combine2polymer+2bakelite with the complete source bill");
            int count=0;for(var stack:player.getInventory().items){if(stack.is(ModBlocks.ELECTRIC_HEATER.get().asItem()))count+=stack.getCount();else h.assertTrue(stack.isEmpty(),"Original electric-heater material remained after successful construction");}
            h.assertTrue(count==1,"Anvil construction lost or duplicated the working Electric Heater item");
        }finally{player.getInventory().clearContent();}
        MainRegistry.LOGGER.info("HBM_ELECTRIC_HEATER_ACTUAL_ANVIL_PASS mixedPlastic2Plus2=true tier2Rejected=true everyShortBillAtomic=true actualTier3Craft=true exactConsumption=true");h.succeed();
    }
    @GameTest(template="fusion_facility",batch="electric_heater_progression",timeoutTicks=1800)
    public static void genuineChemistryPressesCoilsAndCircuitAssemblyEarnTheOriginalHeaterConstruction(GameTestHelper h){
        var chemicalPos=new BlockPos(8,2,8);h.setBlock(chemicalPos,ModBlocks.CHEMICAL_PLANT.get());var chemical=(MachineChemicalPlantBlockEntity)h.getBlockEntity(chemicalPos);
        var polymer=(ChemicalPlantRecipe)h.getLevel().getRecipeManager().byKey(id("chemplant/chem_polymer")).orElseThrow();
        h.assertTrue(polymer.getDuration()==100&&polymer.getPowerConsumption()==100,"Existing polymer chemistry work bill changed");chemical.setSelectedRecipe(polymer.getId());
        chemical.getInventory().setStackInSlot(4,new ItemStack(ModItems.getPowders(ModPowders.COAL).get(),2));chemical.getInventory().setStackInSlot(5,new ItemStack(ModItems.FLUORITE.get()));
        h.assertTrue(chemical.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new).fill(new FluidStack(ModFluids.PETROLEUM.getSource(),1000),IFluidHandler.FluidAction.EXECUTE)==1000
                &&chemical.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new).receiveEnergy(10000,false)==10000,"Actual polymer chemistry refused finite material/power");
        var wire=press(h,new BlockPos(20,2,8),new ItemStack(ModItems.STAMP_IRON_WIRE.get()),new ItemStack(ModItems.getIngot(ModIngots.TUNGSTEN).get(),8));
        var plate=press(h,new BlockPos(32,2,8),new ItemStack(ModItems.STAMP_IRON_PLATE.get()),new ItemStack(ModItems.getIngot(ModIngots.STEEL).get(),8));
        var assemblyPos=new BlockPos(8,2,22);h.setBlock(assemblyPos,ModBlocks.MACHINE_ASSEMBLER.get());var assembler=(MachineAssemblerBlockEntity)h.getBlockEntity(assemblyPos);
        var circuit=(AssemblerRecipe)h.getLevel().getRecipeManager().byKey(id("integrated_circuit")).orElseThrow();
        h.assertTrue(circuit.getDuration()==80&&circuit.getPowerConsumption()==150,"Existing BASIC circuit assembly work bill changed");
        var template=new ItemStack(ModItems.ASSEMBLY_TEMPLATE.get());ItemAssemblyTemplate.writeRecipeOutput(template,new ItemStack(ModItems.INTEGRATED_CIRCUIT.get()));assembler.getInventory().setStackInSlot(4,template);
        for(int i=0;i<circuit.getInputDisplaySlots().size();i++){var required=circuit.getInputDisplaySlots().get(i);assembler.getInventory().setStackInSlot(6+i,required.ingredient().getItems()[0].copyWithCount(required.count()));}
        h.assertTrue(assembler.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new).receiveEnergy(12000,false)==12000,"Actual BASIC circuit assembler refused finite12000HE");
        CombinationThermalTestDriver.when(h,()->chemical.getInventory().getStackInSlot(7).getCount()==4&&wire.getInventory().getStackInSlot(3).getCount()==64
                &&plate.getInventory().getStackInSlot(3).getCount()==8&&assembler.getInventory().getStackInSlot(5).is(ModItems.INTEGRATED_CIRCUIT.get()),()->{
            h.assertTrue(chemical.getEnergyStored()==0&&chemical.getInventory().getStackInSlot(4).isEmpty()&&chemical.getInventory().getStackInSlot(5).isEmpty()
                    &&java.util.Arrays.stream(chemical.getInputTanks()).allMatch(tank->tank.isEmpty())&&assembler.getEnergyStored()==0,
                    "Actual polymer/circuit production did not consume its exact finite22000HE/chemistry bill");
            for(var press:List.of(wire,plate))h.assertTrue(press.getInventory().getStackInSlot(0).isEmpty()&&press.getInventory().getStackInSlot(2).isEmpty()
                    &&press.getInventory().getStackInSlot(1).getDamageValue()==8&&press.saveWithoutMetadata().getInt("burnTime")==0,"Eight genuine press cycles skipped stamp wear or1600coal-fuel units");
            var wires=wire.getCapability(ForgeCapabilities.ITEM_HANDLER).orElseThrow(AssertionError::new).extractItem(3,64,false);var coils=new ItemStack(ModItems.COIL_TUNGSTEN.get(),0);
            for(int i=0;i<8;i++){
                var grid=new ArrayList<ItemStack>();for(int slot=0;slot<9;slot++)grid.add(slot==4?new ItemStack(Items.IRON_INGOT):wires.split(1));
                var earned=WatzProgressionGameTests.craft(h,"crafting/coil_tungsten",grid);h.assertTrue(earned.is(ModItems.COIL_TUNGSTEN.get())&&earned.getCount()==1,"Source tungsten coil crafting changed");
                if(coils.isEmpty())coils=earned;else coils.grow(earned.getCount());
            }
            h.assertTrue(wires.isEmpty()&&coils.getCount()==8,"Eight coil craftings failed to consume all64 earned tungsten wires");
            var player=FakePlayerFactory.get(h.getLevel(),new com.mojang.authlib.GameProfile(UUID.fromString("e8fc6e16-e95f-414b-a70f-69f8504d70ac"),"[hbm-heater-earned]"));player.getInventory().clearContent();
            try{
                player.getInventory().setItem(0,chemical.getCapability(ForgeCapabilities.ITEM_HANDLER).orElseThrow(AssertionError::new).extractItem(7,4,false));
                player.getInventory().setItem(1,new ItemStack(Items.COPPER_INGOT,8));player.getInventory().setItem(2,plate.getCapability(ForgeCapabilities.ITEM_HANDLER).orElseThrow(AssertionError::new).extractItem(3,8,false));
                player.getInventory().setItem(3,coils);player.getInventory().setItem(4,assembler.getInventory().extractItem(5,1,false));
                var at=new BlockPos(20,2,22);h.setBlock(at,ModBlocks.ANVIL_DESH.get());var anvil=(AnvilBlockEntity)h.getBlockEntity(at);anvil.setSelectedRecipeId(construction(h).getId());
                h.assertTrue(anvil.craft(player,false),"Genuinely produced chemistry/press/coil/circuit outputs could not construct the source heater");
                int built=0;for(var stack:player.getInventory().items){if(stack.is(ModBlocks.ELECTRIC_HEATER.get().asItem()))built+=stack.getCount();else h.assertTrue(stack.isEmpty(),"Earned heater materials were not consumed");}
                h.assertTrue(built==1,"Earned original construction lost or duplicated Electric Heater");
            }finally{player.getInventory().clearContent();}
            MainRegistry.LOGGER.info("HBM_ELECTRIC_HEATER_UPSTREAM_PASS naturalPolymerChemistry10000HE=true naturalCircuitAssembly12000HE=true actualWireAndPlatePresses16=true coal2AndStampWear16=true earnedWires64ToCoils8=true actualTier3Construction=true");h.succeed();
        });
    }
    private static MachinePressBlockEntity press(GameTestHelper h,BlockPos at,ItemStack stamp,ItemStack material){
        h.setBlock(at,ModBlocks.PRESS.get());var press=(MachinePressBlockEntity)h.getBlockEntity(at);var cap=press.getCapability(ForgeCapabilities.ITEM_HANDLER).orElseThrow(AssertionError::new);
        h.assertTrue(cap.insertItem(0,new ItemStack(Items.COAL),false).isEmpty()&&cap.insertItem(1,stamp,false).isEmpty()&&cap.insertItem(2,material,false).isEmpty(),"Actual material press rejected heater upstream inputs");return press;
    }
}
