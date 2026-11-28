package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.MachineFelBlock;
import com.hbm_m.block.machines.MachineSilexBlock;
import com.hbm_m.blockentity.machines.MachineCrystallizerBlockEntity;
import com.hbm_m.blockentity.machines.MachineFelBlockEntity;
import com.hbm_m.blockentity.machines.MachineMixerBlockEntity;
import com.hbm_m.blockentity.machines.MachinePressBlockEntity;
import com.hbm_m.blockentity.machines.MachinePurexBlockEntity;
import com.hbm_m.blockentity.machines.MachineSilexBlockEntity;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.recipe.MixerRecipes;
import com.hbm_m.recipe.PressRecipe;
import com.hbm_m.recipe.PurexRecipe;
import com.hbm_m.recipe.SilexWavelength;
import java.util.Arrays;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** CFT is an ordinary paid chemistry/laser/crystallization chain, not an ICF-only shortcut. */
@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class IcfFoundationGameTests {
    private static ResourceLocation id(String path){return ResourceLocation.fromNamespaceAndPath("hbm_m",path);}
    private static final BlockPos POS=new BlockPos(3,1,3);
    private static MachineMixerBlockEntity mixer(GameTestHelper h){return mixer(h,POS);}
    private static MachineMixerBlockEntity mixer(GameTestHelper h,BlockPos pos){h.setBlock(pos,Blocks.AIR);h.setBlock(pos,ModBlocks.MIXER.get());return (MachineMixerBlockEntity)h.getBlockEntity(pos);}
    private static void mix(GameTestHelper h,MachineMixerBlockEntity be,int ticks){for(int t=0;t<ticks;t++)MachineMixerBlockEntity.tick(h.getLevel(),be.getBlockPos(),be.getBlockState(),be);}
    private static TransientCraftingContainer grid(){return new TransientCraftingContainer(new AbstractContainerMenu(null,-1){
        @Override public ItemStack quickMoveStack(Player player,int slot){return ItemStack.EMPTY;}
        @Override public boolean stillValid(Player player){return true;}
    },3,3);}
    @GameTest(template="pwr_vessel",batch="icf_foundation")
    public static void requiredOriginalDenseWireFormsActuallyCastOneIngotAndRemeltWithoutMassGain(GameTestHelper h){
        var materials=new com.hbm_m.inventory.material.MaterialType[]{com.hbm_m.inventory.material.MaterialType.NEODYMIUM,
            com.hbm_m.inventory.material.MaterialType.DINEUTRONIUM,com.hbm_m.inventory.material.MaterialType.MAGNETIZED_TUNGSTEN};
        var ingots=new ModIngots[]{ModIngots.NEODYMIUM,ModIngots.DINEUTRONIUM,ModIngots.MAGNETIZED_TUNGSTEN};
        var wires=new net.minecraft.world.item.Item[]{ModItems.WIRE_DENSE_NEODYMIUM.get(),ModItems.WIRE_DENSE_DINEUTRONIUM.get(),ModItems.WIRE_DENSE_MAGNETIZED_TUNGSTEN.get()};
        for(int i=0;i<materials.length;i++){
            var source=com.hbm_m.recipe.CrucibleSmeltingRecipes.resolve(new ItemStack(ModItems.getIngot(ingots[i]).get()));
            h.assertTrue(source!=null&&source.output()==materials[i]&&source.amountNinths()==9000,"Dense source ingot lost its actual material/mass: "+ingots[i]);
            h.setBlock(POS,Blocks.AIR);h.setBlock(POS,ModBlocks.FOUNDRY_BASIN.get());
            var basin=(com.hbm_m.blockentity.machines.MachineFoundryBasinBlockEntity)h.getBlockEntity(POS);
            h.assertTrue(basin.insertMold(new ItemStack(ModItems.MOLD_WIRE_DENSE.get())),"Dense-wire mold refused actual installation");
            var material=new com.hbm_m.inventory.material.MaterialStack(materials[i],1000);
            h.assertTrue(basin.canAcceptPartialPour(h.getLevel(),basin.getBlockPos(),Direction.UP,material)
                &&basin.pour(h.getLevel(),basin.getBlockPos(),Direction.UP,material)==null,"Actual basin did not accept exactly one molten ingot");
            for(int tick=0;tick<100;tick++)com.hbm_m.blockentity.machines.MachineFoundryBasinBlockEntity.tick(h.getLevel(),basin.getBlockPos(),basin.getBlockState(),basin);
            var result=basin.getOutputSlot();var melted=com.hbm_m.recipe.CrucibleSmeltingRecipes.resolve(result);
            h.assertTrue(result.is(wires[i])&&result.getCount()==1&&basin.amount==0&&melted!=null
                &&melted.output()==materials[i]&&melted.amountNinths()==9000,"Source dense-wire casting/remelting changed1000mB bill: "+materials[i]);
            var ingot=new ItemStack(ModItems.getIngot(ingots[i]).get());
            for(var hazard:new com.hbm_m.hazard.type.HazardTypeBase[]{com.hbm_m.hazard.HazardRegistry.RADIATION,com.hbm_m.hazard.HazardRegistry.HOT,
                    com.hbm_m.hazard.HazardRegistry.HYDROACTIVE,com.hbm_m.hazard.HazardRegistry.BLINDING,com.hbm_m.hazard.HazardRegistry.DIGAMMA,com.hbm_m.hazard.HazardRegistry.EXPLOSIVE})
                h.assertTrue(com.hbm_m.hazard.HazardSystem.getHazardLevelFromStack(result,hazard)==com.hbm_m.hazard.HazardSystem.getHazardLevelFromStack(ingot,hazard),
                    "Owned dense wire did not preserve its actual one-ingot hazard (or invented one): "+materials[i]);
        }h.succeed();
    }
    @GameTest(template="pwr_vessel",batch="icf_foundation")
    public static void crystallizerIdentifierRetargetsOnlyEmptyOrdinaryTanksAndPreservesRecoverableFluid(GameTestHelper h){
        h.setBlock(POS,ModBlocks.CRYSTALLIZER.get());var be=(MachineCrystallizerBlockEntity)h.getBlockEntity(POS);
        var identifier=new ItemStack(ModItems.FLUID_IDENTIFIER.get());
        com.hbm_m.item.liquids.FluidIdentifierItem.setType(identifier,ModFluids.XYLENE.getSource(),true);
        be.getInventory().setStackInSlot(7,identifier);be.getTank().conform(ModFluids.PEROXIDE.getSource());be.getTank().fillNativeMb(ModFluids.PEROXIDE.getSource(),0,500);
        MachineCrystallizerBlockEntity.tick(h.getLevel(),be.getBlockPos(),be.getBlockState(),be);
        h.assertTrue(be.getTank().getStoredFluid()==ModFluids.PEROXIDE.getSource()&&be.getTank().getFill()==500,"Changing crystallizer identifier erased retained fluid");
        var fluid=be.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);
        h.assertTrue(fluid.drain(new FluidStack(ModFluids.PEROXIDE.getSource(),500),FluidAction.EXECUTE).getAmount()==500,"Retarget protection prevented explicit fluid recovery");
        MachineCrystallizerBlockEntity.tick(h.getLevel(),be.getBlockPos(),be.getBlockState(),be);
        h.assertTrue(be.getTank().isEmpty()&&be.getTank().getTankType()==ModFluids.XYLENE.getSource(),"Recovered empty crystallizer could not select xylene");
        be.getTank().withPressure(1);com.hbm_m.item.liquids.FluidIdentifierItem.setType(identifier,ModFluids.PEROXIDE.getSource(),true);
        MachineCrystallizerBlockEntity.tick(h.getLevel(),be.getBlockPos(),be.getBlockState(),be);
        h.assertTrue(be.getTank().getPressure()==1&&be.getTank().getTankType()==ModFluids.XYLENE.getSource(),"Identifier laundered retained pressure");h.succeed();
    }
    @GameTest(template="pwr_vessel",batch="icf_foundation")
    public static void sourceLeadAndZirconiumWireActuallyPressThenCraftCapsulesButCarbonNeverActsAsLead(GameTestHelper h){
        var wires=new ItemStack[2];String[] paths={"wire_lead","wire_zirconium"};
        for(int metal=0;metal<2;metal++){
            h.setBlock(POS,Blocks.AIR);h.setBlock(POS,ModBlocks.PRESS.get());var be=(MachinePressBlockEntity)h.getBlockEntity(POS);
            var recipe=(PressRecipe)h.getLevel().getRecipeManager().byKey(id(paths[metal])).orElseThrow();
            var ingot=Arrays.stream(recipe.getIngredients().get(1).getItems()).filter(s->!s.is(Items.BARRIER)&&!s.isEmpty()).findFirst().orElseThrow();
            be.getInventory().setStackInSlot(0,new ItemStack(Items.COAL));be.getInventory().setStackInSlot(1,new ItemStack(ModItems.STAMP_IRON_WIRE.get()));
            be.getInventory().setStackInSlot(2,ingot.copyWithCount(1));
            int ticks=0;while(ticks++<1000&&be.getInventory().getStackInSlot(3).isEmpty())MachinePressBlockEntity.tick(h.getLevel(),be.getBlockPos(),be.getBlockState(),be);
            wires[metal]=be.getInventory().getStackInSlot(3).copy();
            h.assertTrue(wires[metal].is(metal==0?ModItems.WIRE_LEAD.get():ModItems.WIRE_ZIRCONIUM.get())&&wires[metal].getCount()==8
                &&be.getInventory().getStackInSlot(2).isEmpty()&&be.getInventory().getStackInSlot(0).isEmpty(),"Actual fueled press did not pay one ingot for eight source fine wires: "+paths[metal]+", output="+wires[metal]+", input="+be.getInventory().getStackInSlot(2));
        }
        var recipe=(CraftingRecipe)h.getLevel().getRecipeManager().byKey(id("icf/empty_pellet")).orElseThrow();var grid=grid();
        for(int slot:new int[]{0,2,6,8})grid.setItem(slot,wires[1].copyWithCount(1));
        for(int slot:new int[]{1,3,5,7})grid.setItem(slot,wires[0].copyWithCount(1));
        h.assertTrue(recipe.matches(grid,h.getLevel())&&recipe.assemble(grid,h.getLevel().registryAccess()).is(ModItems.ICF_PELLET_EMPTY.get()),"Exact half-ingot Pb/Zr source capsule bill could not craft");
        for(int slot:new int[]{1,3,5,7})grid.setItem(slot,new ItemStack(ModItems.WIRE_CARBON.get()));
        h.assertTrue(!recipe.matches(grid,h.getLevel()),"Published carbon wire still impersonates lead");
        var leadTag=net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ITEM,ResourceLocation.fromNamespaceAndPath("forge","wires_fine/lead"));
        h.assertTrue(new ItemStack(ModItems.WIRE_LEAD.get()).is(leadTag)&&!new ItemStack(ModItems.WIRE_CARBON.get()).is(leadTag),"Fine-lead compatibility tag is still malformed");
        for(var candidate:BuiltInRegistries.ITEM){var stack=new ItemStack(candidate);if(!stack.is(leadTag))continue;
            for(int slot:new int[]{1,3,5,7})grid.setItem(slot,stack.copy());
            h.assertTrue(recipe.matches(grid,h.getLevel()),"A genuine lead-tag compatibility wire was rejected: "+candidate);}
        h.succeed();
    }
    @GameTest(template="pwr_vessel",batch="icf_foundation")
    public static void restoredMixerPaysExactSootReactionAndPreservesPaidWorkStocksAndCapabilityGenerations(GameTestHelper h){
        var be=mixer(h);var fluids=be.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);var power=be.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
        var before=be.saveWithoutMetadata();h.assertTrue(fluids.fill(new FluidStack(ModFluids.RADIOSOLVENT.getSource(),500),FluidAction.SIMULATE)==500
            &&before.equals(be.saveWithoutMetadata()),"Mixer SIMULATE retargeted source tanks");
        h.assertTrue(fluids.fill(new FluidStack(ModFluids.RADIOSOLVENT.getSource(),1000),FluidAction.EXECUTE)==1000,"Mixer rejected actual source solvent");
        be.setEnergyStored(5000);mix(h,be,50);h.assertTrue(be.getEnergyStored()==5000&&be.getTanks()[2].isEmpty(),"Missing SOOT produced free fullerene or spent power");
        be.getInventory().setStackInSlot(1,new ItemStack(ModItems.SOOT_POWDER.get(),2));mix(h,be,25);
        h.assertTrue(be.getProgress()==25&&be.getEnergyStored()==3750&&be.getTanks()[0].getFill()==1000,"Mixer source paid work ledger changed");
        be.getTanks()[2].conform(ModFluids.FULLERENE.getSource());be.getTanks()[2].fillNativeMb(ModFluids.FULLERENE.getSource(),0,24000);
        mix(h,be,10);h.assertTrue(be.getProgress()==25&&be.getEnergyStored()==3750,"Backpressure erased or charged paid work");
        var saved=be.saveWithoutMetadata();be.load(saved);h.assertTrue(be.getProgress()==25&&be.getInventory().getSlots()==5,"Source five-slot work did not survive load");
        h.assertTrue(fluids.drain(new FluidStack(ModFluids.FULLERENE.getSource(),24000),FluidAction.EXECUTE).getAmount()==24000,"Mixer could not recover actual blocked output");
        mix(h,be,25);h.assertTrue(be.getProgress()==0&&be.getEnergyStored()==2500&&be.getTanks()[0].getFill()==500
            &&be.getTanks()[2].getFill()==250&&be.getInventory().getStackInSlot(1).getCount()==1,"Exact source fullerene completion lost material/paid HE");
        h.assertTrue(be.transferFluid(ModFluids.RADIOSOLVENT.getSource(),1,500)==500,"Mixer accepted compressed solvent as ordinary fluid");
        be.invalidateCaps();be.reviveCaps();h.assertTrue(power.receiveEnergy(100,false)==0&&fluids.fill(new FluidStack(ModFluids.RADIOSOLVENT.getSource(),500),FluidAction.EXECUTE)==0,"Stale Mixer ports revived");
        var live=be.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);h.assertTrue(live.drain(new FluidStack(ModFluids.RADIOSOLVENT.getSource(),500),FluidAction.EXECUTE).isEmpty()
            &&be.setRecoveryPaused(true)&&live.drain(new FluidStack(ModFluids.RADIOSOLVENT.getSource(),500),FluidAction.EXECUTE).getAmount()==500,"Mixer normal/recovery routing confused source and output");
        h.succeed();
    }
    @GameTest(template="pwr_vessel",batch="icf_foundation")
    public static void everyPublishedFluidOnlyMixerRecipeStillProcessesInEitherPhysicalTankOrderWithoutDoubleSwappingCosts(GameTestHelper h){
        h.assertTrue(MixerRecipes.getAll().size()==12&&MixerRecipes.getAll().stream().filter(row->row.solidInput()==null).count()==6,"Published Mixer compatibility rows disappeared or genuine diesel blends were lost");
        for(var row:MixerRecipes.getAll())if(row.solidInput()==null)for(boolean swapped:new boolean[]{false,true}){
            var be=mixer(h);int a=swapped?1:0,b=swapped?0:1;
            be.getTanks()[a].conform(row.inputA());be.getTanks()[a].fillNativeMb(row.inputA(),0,row.amountA());
            be.getTanks()[b].conform(row.inputB());be.getTanks()[b].fillNativeMb(row.inputB(),0,row.amountB());
            be.setEnergyStored(row.duration()*row.energyPerTick());mix(h,be,row.duration());
            h.assertTrue(be.getTanks()[0].isEmpty()&&be.getTanks()[1].isEmpty()&&be.getTanks()[2].getStoredFluid()==row.output()
                &&be.getTanks()[2].getFill()==row.outputAmount()&&be.getEnergyStored()==0,"Compatibility Mixer row lost material/cost in "+(swapped?"swapped":"direct")+" order: "+row);
        }h.succeed();
    }
    @GameTest(template="silex_beam",batch="icf_foundation",timeoutTicks=400)
    public static void ordinaryPaidMixerVisibleSilexAndCrystallizerActuallyProduceCftWithoutAnIcfShortcut(GameTestHelper h){
        // Keep the source Mixer outside the FEL's real 5×7 footprint, not only its visible core.
        var be=mixer(h,new BlockPos(3,1,9));be.getInventory().setStackInSlot(1,new ItemStack(ModItems.SOOT_POWDER.get(),16));
        h.assertTrue(be.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new).fill(new FluidStack(ModFluids.RADIOSOLVENT.getSource(),8000),FluidAction.EXECUTE)==8000,"Mixer could not accept the real CFT solvent bill");
        be.setEnergyStored(40000);mix(h,be,800);
        h.assertTrue(be.getEnergyStored()==0&&be.getInventory().getStackInSlot(1).isEmpty()&&be.getTanks()[0].isEmpty()
            &&be.getTanks()[2].getStoredFluid()==ModFluids.FULLERENE.getSource()&&be.getTanks()[2].getFill()==4000,"Sixteen paid source SOOT batches did not produce exactly4000 fullerene");
        var laserPos=new BlockPos(6,1,4);var chamberPos=new BlockPos(14,1,4);
        h.setBlock(laserPos,ModBlocks.FEL.get().defaultBlockState().setValue(MachineFelBlock.FACING,Direction.EAST));
        h.setBlock(chamberPos,ModBlocks.SILEX.get().defaultBlockState().setValue(MachineSilexBlock.FACING,Direction.EAST));
        var laser=(MachineFelBlockEntity)h.getBlockEntity(laserPos);var chamber=(MachineSilexBlockEntity)h.getBlockEntity(chamberPos);
        laser.getInventory().setStackInSlot(1,new ItemStack(ModItems.LASER_CRYSTAL_BISMUTH.get()));laser.setOn(true);
        var produced=be.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new).drain(new FluidStack(ModFluids.FULLERENE.getSource(),4000),FluidAction.EXECUTE);
        h.assertTrue(chamber.setInputFluid(ModFluids.FULLERENE.getSource())&&chamber.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new).fill(produced,FluidAction.EXECUTE)==4000,"Actual fullerene transfer to SILEX lost material");
        int ash=0,paidTicks=0;var energy=laser.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);var output=chamber.getCapability(ForgeCapabilities.ITEM_HANDLER).orElseThrow(AssertionError::new);
        while(ash<4&&paidTicks<2000){
            h.assertTrue(energy.receiveEnergy((int)SilexWavelength.VISIBLE.energyPerTick(),false)==SilexWavelength.VISIBLE.energyPerTick(),"FEL rejected finite paid VISIBLE pulse");
            MachineFelBlockEntity.tick(h.getLevel(),laser.getBlockPos(),laser.getBlockState(),laser);
            MachineSilexBlockEntity.tick(h.getLevel(),chamber.getBlockPos(),chamber.getBlockState(),chamber);paidTicks++;
            // Capability indices1..6 map to physical queue slots5..10; they are
            // not the raw inventory/staging indices printed by the source GUI.
            for(int slot=1;slot<output.getSlots();slot++){var stack=output.extractItem(slot,64,false);if(stack.isEmpty())continue;
                h.assertTrue(stack.is(ModItems.FULLERENE_ASH.get()),"Genuine fullerene source yielded an unrelated material");ash+=stack.getCount();}
        }
        laser.setOn(false);h.assertTrue(ash==4&&paidTicks<2000&&laser.getEnergyStored()==0&&chamber.getTank().isEmpty()
            &&chamber.getCurrentFill()==0&&be.getTanks()[2].isEmpty(),"Paid VISIBLE fullerene separation did not conserve its four1000mB source batches: ash="+ash+", paidTicks="+paidTicks
                +", laserHE="+laser.getEnergyStored()+", mode="+laser.getMode()+", distance="+laser.getDistance()+", hasLaser="+chamber.hasLaser()
                +", chamberTank="+chamber.getTank().getStoredFluid()+"/"+chamber.getTank().getFill()+", solution="+chamber.getCurrentFill()+", progress="+chamber.getProgress()
                +", recipe="+chamber.getSolutionRecipeId()+", compatible="+chamber.isRecipeCompatible()+", mixerOut="+be.getTanks()[2].getFill());
        var crystalPos=new BlockPos(25,1,8);h.setBlock(crystalPos,ModBlocks.CRYSTALLIZER.get());var crystal=(MachineCrystallizerBlockEntity)h.getBlockEntity(crystalPos);
        crystal.getInventory().setStackInSlot(0,new ItemStack(ModItems.FULLERENE_ASH.get(),ash));crystal.getTank().conform(ModFluids.XYLENE.getSource());
        h.assertTrue(crystal.getTank().fillNativeMb(ModFluids.XYLENE.getSource(),0,1000)==1000,"Crystallizer rejected exact xylene");
        var power=crystal.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
        for(int tick=0;tick<600;tick++){
            h.assertTrue(power.receiveEnergy(1000,false)==1000,"Crystallizer rejected paid HE");
            MachineCrystallizerBlockEntity.tick(h.getLevel(),crystal.getBlockPos(),crystal.getBlockState(),crystal);
            if(tick<599)h.assertTrue(crystal.getInventory().getStackInSlot(2).isEmpty(),"CFT completed before its source600paidticks");
        }
        h.assertTrue(crystal.getInventory().getStackInSlot(2).is(ModItems.getIngot(ModIngots.CFT).get())&&crystal.getInventory().getStackInSlot(2).getCount()==1
            &&crystal.getInventory().getStackInSlot(0).isEmpty()&&crystal.getTank().isEmpty()&&crystal.getEnergyStored()==0,"Ordinary baseline CFT crystallization did not consume4real ash/1000xylene/600kHE");h.succeed();
    }
    @GameTest(template="pwr_vessel",batch="icf_foundation")
    public static void actualPurexSpentPelletRecoveryKeepsEverySourceCoproductWithoutInventedSolvents(GameTestHelper h){
        h.setBlock(POS,ModBlocks.MACHINE_PUREX.get());var be=(MachinePurexBlockEntity)h.getBlockEntity(POS);
        var recipe=(PurexRecipe)h.getLevel().getRecipeManager().byKey(id("purex/icf")).orElseThrow();
        h.assertTrue(recipe.getDuration()==300&&recipe.getPowerConsumption()==10000&&recipe.getFluidInputs().isEmpty()
            &&be.setSelectedRecipeId(recipe.getId()),"Source ICF PUREX recipe changed its actual bill");
        be.getInventory().setStackInSlot(MachinePurexBlockEntity.INPUT_START,new ItemStack(ModItems.ICF_PELLET_DEPLETED.get()));
        var power=be.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
        for(int tick=0;tick<300;tick++){h.assertTrue(power.receiveEnergy(10000,false)==10000,"PUREX rejected paid source ICF recovery HE");MachinePurexBlockEntity.tick(h.getLevel(),be.getBlockPos(),be.getBlockState(),be);}
        var inv=be.getInventory();int out=MachinePurexBlockEntity.OUTPUT_START;
        h.assertTrue(inv.getStackInSlot(MachinePurexBlockEntity.INPUT_START).isEmpty()&&be.getEnergyStored()==0
            &&inv.getStackInSlot(out).is(ModItems.ICF_PELLET_EMPTY.get())&&inv.getStackInSlot(out).getCount()==1
            &&inv.getStackInSlot(out+1).is(ModItems.PELLET_CHARGED.get())&&inv.getStackInSlot(out+1).getCount()==1
            &&inv.getStackInSlot(out+2).is(BuiltInRegistries.ITEM.get(id("iron_powder")))&&inv.getStackInSlot(out+2).getCount()==1
            &&be.getOutputTanks()[0].getStoredFluid()==ModFluids.HELIUM4.getSource()&&be.getOutputTanks()[0].getFill()==1250,"Actual spent ICF recovery lost/duplicated source products");h.succeed();
    }
}
