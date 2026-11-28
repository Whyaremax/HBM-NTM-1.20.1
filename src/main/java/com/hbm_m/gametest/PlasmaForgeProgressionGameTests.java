package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.MachineSolderingStationBlockEntity;
import com.hbm_m.blockentity.machines.MachineCrucibleBlockEntity;
import com.hbm_m.blockentity.machines.MachineFoundryBasinBlockEntity;
import com.hbm_m.blockentity.machines.UniversalMachinePartBlockEntity;
import com.hbm_m.inventory.material.MaterialType;
import com.hbm_m.hazard.HazardRegistry;
import com.hbm_m.hazard.HazardSystem;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.inventory.recipes.SolderingRecipes;
import com.hbm_m.item.ModItems;
import com.hbm_m.recipe.PlasmaForgeRecipe;
import com.hbm_m.recipe.PlasmaForgeRecipes;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class PlasmaForgeProgressionGameTests {
    private static ItemStack stack(Item item,int count){return new ItemStack(item,count);}
    private static ResourceLocation id(String key){return ResourceLocation.fromNamespaceAndPath("hbm_m",key);}

    @GameTest(template="solar_facility",batch="plasma_progression",timeoutTicks=400)
    public static void allSourceRowsRemainAccountedWithoutFakeTorusOrUnportedReactorOutputs(GameTestHelper h){
        h.assertTrue(PlasmaForgeRecipes.all().size()==32&&PlasmaForgeRecipes.unsupportedSourceRows().size()==3,
                "Original35PlasmaForge rows were silently omitted or unsupported systems counted as functional");
        var ids=new java.util.HashSet<ResourceLocation>();
        for(var row:PlasmaForgeRecipes.all()){
            h.assertTrue(ids.add(row.getId())&&row.getItemInputs().size()<=12,"Duplicate or oversized plasma recipe");
            h.assertTrue(row.getOutput().getCount()<=64&&!row.getOutput().isEmpty(),"Invalid source plasma output");
            for(var input:row.getItemInputs())h.assertTrue(!PlasmaForgeRecipes.boundInputs(input.ingredient()).isEmpty(),
                    "Source plasma recipe bound a missing material identity: "+row.getId()+" "+input.ingredient().toJson());
            var mutable=row.getOutput();mutable.setCount(1);
            h.assertTrue(row.getOutput().getCount()>=1,"Client mutated immutable source output");
        }
        var gerald=PlasmaForgeRecipes.get(id("plasma_forge/gerald"));
        var capacitor=PlasmaForgeRecipes.get(id("plasma_forge/icfcapacitor"));
        h.assertTrue(capacitor.getOutput().is(com.hbm_m.block.ModBlocks.ICF_LASER_CAPACITOR.get().asItem())
                &&capacitor.getOutput().getCount()==2&&capacitor.getDuration()==1600
                &&capacitor.getItemInputs().get(0).count()==3,
                "Odd source six-ingot plate cost was rounded away instead of producing a two-operation batch");
        var casing=PlasmaForgeRecipes.get(id("plasma_forge/icfcasing"));
        h.assertTrue(casing.getItemInputs().get(1).matches(stack(ModItems.PLATE_CAST_SATURNITE.get(),6))
                &&!casing.getItemInputs().get(1).matches(stack(ModItems.PLATE_CAST_CMB.get(),6)),
                "Original BIGMT (Saturnite) was confused with CMB steel");
        h.assertTrue(gerald.getItemInputs().size()==12&&gerald.getOutput().is(ModItems.SAT_GERALD.get())
                &&gerald.getDuration()==12_000&&gerald.getPowerConsumption()==50_000_000&&gerald.getIgnitionPlasma()==25_000_000,
                "Genuine Horizons construction was replaced with the cheaper compatibility fallback");
        h.assertTrue(gerald.getItemInputs().subList(0,3).stream().allMatch(i->i.matches(stack(ModItems.PLATE_CAST_SCHRABIDATE.get(),64)))
                &&!gerald.getItemInputs().get(0).matches(stack(ModItems.PLATE_CAST_SCHRABIDIUM.get(),64)),
                "Gerald confused Schrabidate with Schrabidium or lost384ingots of source plate mass");
        var hde=PlasmaForgeRecipes.get(id("plasma_forge/hde"));
        h.assertTrue(hde.getOutput().is(ModItems.HEAVY_DUTY_ELEMENT.get())&&hde.getOutput().getCount()==2
                &&hde.getItemInputs().get(0).count()==6&&hde.getItemInputs().get(1).count()==3
                &&hde.getFluidInput().fluid()==ModFluids.STELLAR_FLUX.getSource()&&hde.getFluidInput().amount()==8_000,
                "HDE did not preserve exact source input/output/stellar-fluid mass");
        h.assertTrue(PlasmaForgeRecipes.boosters().size()==20&&PlasmaForgeRecipes.boosterFor(new ItemStack(Items.BARRIER))==null,
                "Original booster table or empty-tag barrier protection was lost");
        int bound=0;
        for(var booster:PlasmaForgeRecipes.boosters())if(!PlasmaForgeRecipes.boundInputs(booster.ingredient()).isEmpty())bound++;
        h.assertTrue(bound==19,"Expected19genuine isotope booster forms; onlyAt209 remains source-unbound, got"+bound);
        h.succeed();
    }

    @GameTest(template="solar_facility",batch="plasma_progression",timeoutTicks=400)
    public static void genuineSourceForgeConstructionPaysBothResistantAndBronzeAlternatives(GameTestHelper h){
        for(var alloy:List.of(ModItems.PLATE_WELDED_TCALLOY.get(),ModItems.PLATE_WELDED_CDALLOY.get()))
            for(var bronze:List.of(ModItems.PLATE_CAST_BBRONZE.get(),ModItems.PLATE_CAST_ABRONZE.get())){
                var result=WatzProgressionGameTests.assemble(h,"fusionplasmaforge",List.of(stack(alloy,12),
                        stack(ModItems.WIRE_DENSE_BSCCO.get(),32),stack(bronze,24),stack(ModItems.BISMOID_CIRCUIT.get(),4)));
                h.assertTrue(result.is(ModBlocks.PLASMA_FORGE.get().asItem())&&result.getCount()==1,
                        "Source1200t/120000HE construction lost its published PlasmaForge block");
            }
        h.succeed();
    }

    private static CraftingContainer grid(){return new TransientCraftingContainer(new AbstractContainerMenu(MenuType.CRAFTING,-1){
        @Override public ItemStack quickMoveStack(Player player,int slot){return ItemStack.EMPTY;}
        @Override public boolean stillValid(Player player){return true;}
    },3,3);}
    private static float radiation(Item item){return HazardSystem.getHazardsFromStack(new ItemStack(item)).stream()
            .filter(e->e.type==HazardRegistry.RADIATION).map(e->e.baseLevel).reduce(0f,Float::sum);}
    @GameTest(template="solar_facility",batch="plasma_progression")
    public static void isotopePowdersPackAndUnpackWithoutInventingIsotopesOrLosingSourceRadiation(GameTestHelper h){
        var tiny=List.of(ModItems.I131_POWDER_TINY.get(),ModItems.XE135_POWDER_TINY.get(),ModItems.CS137_POWDER_TINY.get());
        var full=List.of(ModItems.I131_POWDER.get(),ModItems.XE135_POWDER.get(),ModItems.CS137_POWDER.get());
        for(int i=0;i<3;i++){
            var grid=grid();for(int slot=0;slot<9;slot++)grid.setItem(slot,new ItemStack(tiny.get(i)));
            CraftingRecipe pack=h.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING,grid,h.getLevel()).orElseThrow();
            var result=pack.assemble(grid,h.getLevel().registryAccess());
            h.assertTrue(result.is(full.get(i))&&result.getCount()==1,"Actual9tiny isotope packing failed");
            for(int slot=0;slot<9;slot++)grid.setItem(slot,ItemStack.EMPTY);grid.setItem(0,result);
            CraftingRecipe unpack=h.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING,grid,h.getLevel()).orElseThrow();
            var returned=unpack.assemble(grid,h.getLevel().registryAccess());
            h.assertTrue(returned.is(tiny.get(i))&&returned.getCount()==9,"Isotope packing created or lost radioactive material");
            h.assertTrue(Math.abs(radiation(full.get(i))-9*radiation(tiny.get(i)))<.01f&&radiation(full.get(i))>0,
                    "Packing9tiny source powders removed radiation for"+full.get(i));
            h.assertTrue(PlasmaForgeRecipes.boosterFor(new ItemStack(full.get(i))).ticks()==(i==2?500:600),
                    "Full isotope booster lost its source duration");
        }
        h.assertTrue(PlasmaForgeRecipes.boosterFor(new ItemStack(com.hbm_m.item.ModItems.getPowder(com.hbm_m.item.tags_and_tiers.ModIngots.IODINE).get()))==null
                &&PlasmaForgeRecipes.boosterFor(new ItemStack(com.hbm_m.item.ModItems.getPowder(com.hbm_m.item.tags_and_tiers.ModIngots.ASTATINE).get()))==null,
                "Natural iodine/astatine were silently treated as specific source isotopes");
        h.succeed();
    }

    private static MachineSolderingStationBlockEntity solderer(GameTestHelper h){
        var pos=new BlockPos(16,1,8);h.setBlock(pos,Blocks.AIR);h.setBlock(pos,ModBlocks.SOLDERING_STATION.get());
        return (MachineSolderingStationBlockEntity)h.getBlockEntity(pos);
    }
    private static SolderingRecipes.SolderingRecipe loadRecipe(MachineSolderingStationBlockEntity machine,Item output){
        var recipe=SolderingRecipes.recipes.stream().filter(r->r.output.is(output)).findFirst().orElseThrow();
        for(int i=0;i<11;i++)machine.getItemHandler().setStackInSlot(i,ItemStack.EMPTY);
        var groups=List.of(recipe.toppings,recipe.pcb,recipe.solder);int[] starts={0,3,5};
        for(int i=0;i<3;i++){int slot=starts[i];for(var line:groups.get(i)){
            var source=java.util.Arrays.stream(line.ingredient().getItems()).filter(s->!s.isEmpty()&&!s.is(Items.BARRIER)).findFirst().orElseThrow();
            machine.getItemHandler().setStackInSlot(slot++,source.copyWithCount(line.count()));
        }
        }
        return recipe;
    }
    private static void tick(GameTestHelper h,MachineSolderingStationBlockEntity machine){
        MachineSolderingStationBlockEntity.tick(h.getLevel(),machine.getBlockPos(),machine.getBlockState(),machine);
    }
    @GameTest(template="solar_facility",batch="plasma_progression",timeoutTicks=400)
    public static void actualExternalEnergyAndColdPfcMakeQuantumComputerAcrossPaidBackpressureAndReload(GameTestHelper h){
        var machine=solderer(h);var recipe=loadRecipe(machine,ModItems.QUANTUM_COMPUTER.get());
        h.assertTrue(recipe.duration==600&&recipe.consumption==250_000&&recipe.fluid.amount()==6_000,
                "Normal-mode source quantum computer recipe was changed into a shortcut");
        var power=machine.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
        var fluid=machine.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);
        h.assertTrue(machine.getMaxEnergyStored()==5_000_000&&power.receiveEnergy(250_000,true)==250_000&&machine.getEnergyStored()==0,
                "Actual source20tick buffer or250kFE simulation cannot sustain quantum soldering");
        h.assertTrue(fluid.fill(new FluidStack(ModFluids.PERFLUOROMETHYL_COLD.getSource(),6_000),IFluidHandler.FluidAction.EXECUTE)==6_000,
                "Real source solderer cannot intake6000coldPFC");
        machine.collisionPrevention=true; // Source protection must not block the valid wet recipe.
        for(int i=0;i<300;i++){
            h.assertTrue(power.receiveEnergy(250_000,false)==250_000,"Actual externalcap starved source quantum computer at tick"+i);
            tick(h,machine);
        }
        h.assertTrue(machine.getProgress()==300&&machine.getEnergyStored()==0,"Quantum solderer did not pay75MHE for half its source work");
        machine.getItemHandler().setStackInSlot(6,stack(Items.DIRT,64));
        h.assertTrue(power.receiveEnergy(250_000,false)==250_000,"Blocked machine could not retain its next finite payment");
        tick(h,machine);
        h.assertTrue(machine.getProgress()==300&&machine.getEnergyStored()==250_000,"Output backpressure destroyed paid work or energy");
        var drops=net.minecraft.world.level.block.Block.getDrops(machine.getBlockState(),h.getLevel(),machine.getBlockPos(),machine,null,ItemStack.EMPTY);
        h.assertTrue(drops.size()==1&&drops.get(0).is(ModItems.SOLDERING_STATION.get())&&drops.get(0).hasTag(),
                "Real solderer loot duplicated its controller or discarded its paid-state ledger");
        var saved=drops.get(0).getTag().getCompound("BlockEntityTag");
        h.assertTrue(saved.getInt("progress")==300&&saved.getLong("energy")==250_000&&saved.contains("inventory"),
                "Portable solderer lost paid work, finite energy, or source components");
        var oldPower=power;var oldFluid=fluid;
        machine.invalidateCaps();machine.reviveCaps();
        h.assertTrue(oldPower.receiveEnergy(250_000,false)==0&&oldFluid.fill(new FluidStack(ModFluids.PERFLUOROMETHYL_COLD.getSource(),1),IFluidHandler.FluidAction.EXECUTE)==0,
                "Captured old solderer capability revived with the new generation");
        h.setBlock(new BlockPos(16,1,8),Blocks.AIR);h.setBlock(new BlockPos(16,1,8),ModBlocks.SOLDERING_STATION.get());
        machine=(MachineSolderingStationBlockEntity)h.getBlockEntity(new BlockPos(16,1,8));machine.load(saved);
        tick(h,machine);
        h.assertTrue(machine.getProgress()==300&&machine.getEnergyStored()==250_000&&machine.tank.getFill()==6_000,
                "Saved quantum work/power/cold coolant did not resume with backpressure");
        machine.getItemHandler().setStackInSlot(6,ItemStack.EMPTY);
        power=machine.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
        for(int i=300;i<600;i++){
            if(i>300)h.assertTrue(power.receiveEnergy(250_000,false)==250_000,"Reloaded quantum solderer rejected its remaining source payment");
            tick(h,machine);
            if(i<599)h.assertTrue(machine.getItemHandler().getStackInSlot(6).isEmpty(),"Quantum computer appeared before600paid ticks");
        }
        h.assertTrue(machine.getItemHandler().getStackInSlot(6).is(ModItems.QUANTUM_COMPUTER.get())
                &&machine.getItemHandler().getStackInSlot(6).getCount()==1&&machine.getEnergyStored()==0&&machine.tank.getFill()==0,
                "Actual source solderer did not finish exactlyone computer for150MHE+6000coldPFC");
        for(int i=0;i<6;i++)h.assertTrue(machine.getItemHandler().getStackInSlot(i).isEmpty(),"Quantum solderer duplicated source components");
        // The same original250k/t recipe must work from a finite, genuinely chargeable battery too.
        machine=solderer(h);loadRecipe(machine,ModItems.QUANTUM_COMPUTER.get());
        fluid=machine.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);
        h.assertTrue(fluid.fill(new FluidStack(ModFluids.PERFLUOROMETHYL_COLD.getSource(),6_000),IFluidHandler.FluidAction.EXECUTE)==6_000,
                "Battery-fed quantum solderer rejected its actual source coolant");
        var battery=new ItemStack(ModItems.BATTERY_SPARK_CELL_6.get());
        var charge=battery.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
        long remaining=150_000_000;
        while(remaining>0){int accepted=charge.receiveEnergy((int)Math.min(Integer.MAX_VALUE,remaining),false);
            h.assertTrue(accepted>0,"Finite battery cannot accept the source computer's150MHE invoice");remaining-=accepted;}
        machine.getItemHandler().setStackInSlot(MachineSolderingStationBlockEntity.SLOT_BAT,battery);
        for(int i=0;i<600;i++){
            long stored=(long)charge.getEnergyStored()+machine.getEnergyStored();tick(h,machine);
            h.assertTrue(stored-charge.getEnergyStored()-machine.getEnergyStored()==250_000,
                    "Finite battery quantum soldering lost its exact250kHE/t paid ledger");
        }
        h.assertTrue(charge.getEnergyStored()==0&&machine.getEnergyStored()==0&&machine.tank.getFill()==0
                &&machine.getItemHandler().getStackInSlot(6).is(ModItems.QUANTUM_COMPUTER.get()),
                "Finite battery source computer did not consume exactly150MHE+6000coldPFC");
        h.succeed();
    }

    @GameTest(template="solar_facility",batch="plasma_progression",timeoutTicks=400)
    public static void sourceSchrabidateCastUsesActualTwoIngotMoltenMassAndRemeltsWithoutProfit(GameTestHelper h){
        var pos=new BlockPos(25,1,10);var basinPos=pos.west(2);
        h.setBlock(basinPos,Blocks.AIR);h.setBlock(pos,Blocks.AIR);h.setBlock(pos,ModBlocks.CRUCIBLE.get());
        var crucible=(MachineCrucibleBlockEntity)h.getBlockEntity(pos);
        var source=stack(ModItems.getIngot(com.hbm_m.item.tags_and_tiers.ModIngots.SCHRABIDATE).get(),2);
        var inputs=crucible.getCapability(ForgeCapabilities.ITEM_HANDLER).orElseThrow(AssertionError::new);
        h.assertTrue(inputs.insertItem(0,source,false).isEmpty(),"Actual crucible rejected two source Schrabidate ingots");
        var power=crucible.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
        for(int i=0;i<MachineCrucibleBlockEntity.PROCESS_TIME*2;i++){
            h.assertTrue(power.receiveEnergy(3,false)==3,"Source Schrabidate melting rejected finite heat payment");
            MachineCrucibleBlockEntity.serverTick(h.getLevel(),crucible.getBlockPos(),crucible.getBlockState(),crucible);
        }
        h.assertTrue(crucible.getMaterialNinths(MaterialType.SCHRABIDATE)==18_000,"Actual two-ingot Schrabidate melt lost material");
        h.setBlock(basinPos,ModBlocks.FOUNDRY_BASIN.get());var basin=(MachineFoundryBasinBlockEntity)h.getBlockEntity(basinPos);
        h.assertTrue(basin.insertMold(new ItemStack(ModItems.MOLD_PLATE_CAST.get())),"Actual casting basin rejected its cast-plate mold");
        // Actual crucible throughput is333mB/t: six pours leave2mB in the source,
        // not a completed2000mB mold. Preserve and prove that exact intermediate mass.
        for(int i=0;i<6;i++)MachineCrucibleBlockEntity.serverTick(h.getLevel(),crucible.getBlockPos(),crucible.getBlockState(),crucible);
        h.assertTrue(crucible.getMaterialNinths(MaterialType.SCHRABIDATE)==18
                &&basin.saveWithoutMetadata().getInt("mat_amount")==1_998&&basin.getOutputSlot().isEmpty(),
                "Actual six333mB pours did not preserve1998mB basin+2mB source before casting");
        for(int i=0;i<MachineFoundryBasinBlockEntity.COOLOFF_TIME;i++)MachineFoundryBasinBlockEntity.tick(h.getLevel(),basin.getBlockPos(),basin.getBlockState(),basin);
        h.assertTrue(basin.getOutputSlot().isEmpty(),"Source cast appeared before its full2000mB material payment");
        MachineCrucibleBlockEntity.serverTick(h.getLevel(),crucible.getBlockPos(),crucible.getBlockState(),crucible);
        h.assertTrue(crucible.getMaterialNinths(MaterialType.SCHRABIDATE)==0
                &&basin.saveWithoutMetadata().getInt("mat_amount")==2_000,"Final2mB source pour lost exact cast mass");
        for(int i=0;i<MachineFoundryBasinBlockEntity.COOLOFF_TIME;i++)MachineFoundryBasinBlockEntity.tick(h.getLevel(),basin.getBlockPos(),basin.getBlockState(),basin);
        var cast=basin.takeOutput();h.assertTrue(cast.is(ModItems.PLATE_CAST_SCHRABIDATE.get())&&cast.getCount()==1
                &&crucible.getMaterialNinths(MaterialType.SCHRABIDATE)==0,"Genuine Schrabidate cast did not consume exactly2000mB");
        h.setBlock(basinPos,Blocks.AIR);
        h.assertTrue(inputs.insertItem(0,cast,false).isEmpty(),"Real crucible rejected its source cast for recovery");
        for(int i=0;i<MachineCrucibleBlockEntity.PROCESS_TIME;i++){
            power.receiveEnergy(3,false);MachineCrucibleBlockEntity.serverTick(h.getLevel(),crucible.getBlockPos(),crucible.getBlockState(),crucible);
        }
        h.assertTrue(crucible.getMaterialNinths(MaterialType.SCHRABIDATE)==18_000,"Cast/remelt duplicated or deleted Schrabidate mass");
        h.succeed();
    }

    @GameTest(template="solar_facility",batch="plasma_progression",timeoutTicks=400)
    public static void soldererRecipeRetargetFutureStateAndPhysicalPortsCannotReplayCheapWorkOrReviveStalePower(GameTestHelper h){
        var machine=solderer(h);
        var prefill=machine.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);
        var identifier=new ItemStack(ModItems.FLUID_IDENTIFIER.get());
        com.hbm_m.item.liquids.FluidIdentifierItem.setType(identifier,ModFluids.PERFLUOROMETHYL_COLD.getSource(),true);
        machine.getItemHandler().setStackInSlot(8,identifier);
        var beforeType=machine.tank.getTankType();
        h.assertTrue(prefill.fill(new FluidStack(ModFluids.PERFLUOROMETHYL_COLD.getSource(),1_000),IFluidHandler.FluidAction.SIMULATE)==1_000
                &&machine.tank.isEmpty()&&machine.tank.getTankType()==beforeType&&machine.getProgress()==0,
                "Identifier prefill simulation changed tank type/contents/paidwork before any item inputs");
        tick(h,machine);
        h.assertTrue(machine.getCurrentRecipe()==null&&machine.tank.getTankType()==ModFluids.PERFLUOROMETHYL_COLD.getSource()
                &&prefill.fill(new FluidStack(ModFluids.PERFLUOROMETHYL_COLD.getSource(),1_000),IFluidHandler.FluidAction.EXECUTE)==1_000,
                "Source fluid identifier did not allow safe supported coldPFC prefill without recipe items");
        var other=new ItemStack(ModItems.FLUID_IDENTIFIER.get());
        com.hbm_m.item.liquids.FluidIdentifierItem.setType(other,ModFluids.HELIUM4.getSource(),true);
        machine.getItemHandler().setStackInSlot(8,other);tick(h,machine);
        h.assertTrue(machine.tank.getTankType()==ModFluids.PERFLUOROMETHYL_COLD.getSource()&&machine.tank.getFill()==1_000
                &&prefill.fill(new FluidStack(ModFluids.HELIUM4.getSource(),1_000),IFluidHandler.FluidAction.EXECUTE)==0,
                "Changing source identifier erased or relabeled retained coldPFC");
        h.assertTrue(prefill.drain(1_000,IFluidHandler.FluidAction.EXECUTE).getAmount()==1_000,
                "Identifier-retargeted source fluid could not be recovered intact");
        var unsupported=new ItemStack(ModItems.FLUID_IDENTIFIER.get());
        com.hbm_m.item.liquids.FluidIdentifierItem.setType(unsupported,ModFluids.KEROSENE.getSource(),true);
        machine.getItemHandler().setStackInSlot(8,unsupported);beforeType=machine.tank.getTankType();tick(h,machine);
        h.assertTrue(machine.tank.isEmpty()&&machine.tank.getTankType()==beforeType
                &&prefill.fill(new FluidStack(ModFluids.KEROSENE.getSource(),1_000),IFluidHandler.FluidAction.EXECUTE)==0,
                "Unsupported identifier opted an arbitrary substance into source solderer fluids");
        loadRecipe(machine,ModItems.ANALOG_CIRCUIT.get());
        h.assertTrue(!machine.getItemHandler().isItemValid(7,new ItemStack(Items.DIRT))
                &&!machine.getItemHandler().isItemValid(8,new ItemStack(Items.DIRT))
                &&machine.getItemHandler().isItemValid(8,new ItemStack(ModItems.FLUID_IDENTIFIER.get()))
                &&!machine.getItemHandler().isItemValid(9,new ItemStack(ModItems.UPGRADE_SPEED_3.get()))
                &&!machine.getItemHandler().isItemValid(10,new ItemStack(ModItems.UPGRADE_POWER_3.get())),
                "Solderer special slots accepted junk batteries, fake identifiers, or nonfunctional reserved upgrades");
        var power=machine.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
        for(int i=0;i<10;i++){h.assertTrue(power.receiveEnergy(100,false)==100,"Real analog soldering rejected paid setup");tick(h,machine);}
        h.assertTrue(machine.getProgress()==10,"Cheap source recipe did not establish real paid work");
        loadRecipe(machine,ModItems.QUANTUM_COMPUTER.get());tick(h,machine);
        h.assertTrue(machine.getProgress()==0&&machine.getItemHandler().getStackInSlot(6).isEmpty(),
                "Cheap analog work was transferred to the expensive source quantum computer");
        h.assertTrue(machine.tank.isEmpty()&&machine.tank.getTankType()==ModFluids.PERFLUOROMETHYL_COLD.getSource(),
                "An empty source tank did not advertise the selected coldPFC to native pipe subscriptions");
        var fluid=machine.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);
        loadRecipe(machine,ModItems.QUANTUM_CIRCUIT.get());
        h.assertTrue(fluid.fill(new FluidStack(ModFluids.HELIUM4.getSource(),1_000),IFluidHandler.FluidAction.SIMULATE)==1_000
                &&machine.tank.isEmpty()&&machine.tank.getTankType()==ModFluids.PERFLUOROMETHYL_COLD.getSource()
                &&machine.getProgress()==0,"Simulated empty-tank retarget mutated stored type or paid work");
        h.assertTrue(machine.transferFluid(ModFluids.HELIUM4.getSource(),0,1_000)==0
                &&machine.tank.getFill()==1_000&&machine.tank.getTankType()==ModFluids.HELIUM4.getSource(),
                "Actual native empty-tank retarget rejected the selected source helium");
        loadRecipe(machine,ModItems.QUANTUM_COMPUTER.get());
        h.assertTrue(fluid.fill(new FluidStack(ModFluids.PERFLUOROMETHYL_COLD.getSource(),1_000),IFluidHandler.FluidAction.EXECUTE)==0
                &&machine.tank.getFill()==1_000&&machine.tank.getTankType()==ModFluids.HELIUM4.getSource(),
                "Retargeting a source recipe erased or relabeled retained helium");
        h.assertTrue(fluid.drain(1_000,IFluidHandler.FluidAction.EXECUTE).getAmount()==1_000,
                "Safe source-fluid recovery did not return the retained helium");
        h.assertTrue(fluid.fill(new FluidStack(ModFluids.PERFLUOROMETHYL_COLD.getSource(),1_000),IFluidHandler.FluidAction.SIMULATE)==1_000
                &&machine.tank.getTankType()==ModFluids.HELIUM4.getSource()&&machine.tank.isEmpty(),
                "Simulated Forge empty-tank retarget relabeled its previous source substance");
        h.assertTrue(fluid.fill(new FluidStack(ModFluids.PERFLUOROMETHYL_COLD.getSource(),1_000),IFluidHandler.FluidAction.EXECUTE)==1_000
                &&machine.tank.getTankType()==ModFluids.PERFLUOROMETHYL_COLD.getSource(),
                "Actual Forge empty-tank retarget did not atomically accept the selected coldPFC");
        UniversalMachinePartBlockEntity part=null;
        for(var candidate:BlockPos.betweenClosed(machine.getBlockPos().offset(-2,0,-2),machine.getBlockPos().offset(2,0,2))){
            if(h.getLevel().getBlockEntity(candidate) instanceof UniversalMachinePartBlockEntity found
                    &&machine.getBlockPos().equals(found.getControllerPos())){part=found;break;}
        }
        h.assertTrue(part!=null,"Real solderer did not create its source physical connector parts");
        part.setAllowedEnergySides(java.util.Set.of(net.minecraft.core.Direction.EAST));
        h.assertTrue(!part.getCapability(ForgeCapabilities.ENERGY,net.minecraft.core.Direction.NORTH).isPresent(),
                "Physical solderer port accepted an explicitly forbidden external face");
        var partPower=part.getCapability(ForgeCapabilities.ENERGY,net.minecraft.core.Direction.EAST).orElseThrow(AssertionError::new);
        h.assertTrue(partPower.receiveEnergy(250_000,true)==250_000&&machine.getEnergyStored()==0,
                "Physical source connector could not simulate the actual250k external input");
        part.invalidateCaps();part.reviveCaps();
        h.assertTrue(partPower.receiveEnergy(250_000,false)==0,"Old raw physical port revived after its part capability generation changed");
        var fresh=part.getCapability(ForgeCapabilities.ENERGY,net.minecraft.core.Direction.EAST).orElseThrow(AssertionError::new);
        h.assertTrue(fresh.receiveEnergy(250_000,false)==250_000,"New physical connector generation did not recover legitimate paid intake");
        var future=machine.saveWithFullMetadata();future.putInt("solderWorkVersion",2);future.putInt("progress",599);
        future.putLong("energy",Long.MAX_VALUE);future.putLong("capacity",Long.MAX_VALUE);machine.load(future);
        tick(h,machine);
        h.assertTrue(machine.getEnergyStored()<=MachineSolderingStationBlockEntity.MAX_BUFFER&&machine.getProgress()==0
                &&machine.getItemHandler().getStackInSlot(6).isEmpty()&&fresh.receiveEnergy(250_000,false)==0,
                "Unsupported future saved work/capacity was accepted as usable free soldering state");
        h.succeed();
    }
}
