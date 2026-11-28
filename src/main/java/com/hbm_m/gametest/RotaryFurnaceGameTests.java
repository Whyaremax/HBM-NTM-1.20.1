package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.block.machines.anvils.AnvilTier;
import com.hbm_m.blockentity.machines.AnvilBlockEntity;
import com.hbm_m.blockentity.machines.MachineFoundryBasinBlockEntity;
import com.hbm_m.blockentity.machines.MachineArcFurnaceBlockEntity;
import com.hbm_m.blockentity.machines.MachineRotaryFurnaceBlockEntity;
import com.hbm_m.blockentity.machines.MachineShredderBlockEntity;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.inventory.material.MaterialType;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.recipe.AnvilRecipe;
import com.hbm_m.recipe.ArcFurnaceRecipe;
import com.hbm_m.recipe.RotaryFurnaceRecipes;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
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

@GameTestHolder("hbm_m") @PrefixGameTestTemplate(false)
public final class RotaryFurnaceGameTests {
    private static final BlockPos POS=new BlockPos(6,1,5);
    private static ResourceLocation id(String path){return ResourceLocation.fromNamespaceAndPath("hbm_m",path);}
    public static MachineRotaryFurnaceBlockEntity place(GameTestHelper h){
        h.setBlock(POS,Blocks.AIR);h.setBlock(POS,ModBlocks.ROTARY_FURNACE.get());var machine=(MachineRotaryFurnaceBlockEntity)h.getBlockEntity(POS);
        h.assertTrue(machine.isFacilityReady(),"Actual rotary placement did not create its complete5x3x5facility");return machine;
    }
    private static void tick(GameTestHelper h,MachineRotaryFurnaceBlockEntity machine){MachineRotaryFurnaceBlockEntity.tick(h.getLevel(),machine.getBlockPos(),machine.getBlockState(),machine);}
    private static RotaryFurnaceRecipes.Entry recipe(String name){return RotaryFurnaceRecipes.all().stream().filter(row->row.id().equals(id("rotary/"+name))).findFirst().orElseThrow();}
    private static void inputs(MachineRotaryFurnaceBlockEntity machine,RotaryFurnaceRecipes.Entry row){
        for(int i=0;i<row.ingredients().size();i++){var required=row.ingredients().get(i);machine.getInventory().setStackInSlot(i,required.ingredient().getItems()[0].copyWithCount(required.count()));}
        machine.getInventory().setStackInSlot(4,new ItemStack(Items.COAL));
    }
    private static void paidSteamTick(GameTestHelper h,MachineRotaryFurnaceBlockEntity machine,int cost){
        int remainder=machine.getSteamRemainder();
        h.assertTrue(machine.transferFluid(ModFluids.STEAM.getSource(),0,cost)==0,"Rotary furnace rejected actual native low-pressure steam supply");
        tick(h,machine);var fluids=machine.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);
        int expected=(remainder+cost)/100;var spent=fluids.drain(new FluidStack(ModFluids.SPENTSTEAM.getSource(),expected),IFluidHandler.FluidAction.EXECUTE);
        h.assertTrue(spent.getAmount()==expected,"Rotary processing lost its100:1spent-steam return: "+spent+"/"+expected);
    }
    @GameTest(template="silex_beam",batch="rotary_furnace",timeoutTicks=400)
    public static void originalTierTwoAnvilConstructionConsumesFullFirebrickAndCopperBill(GameTestHelper h){
        var construction=(AnvilRecipe)h.getLevel().getRecipeManager().byKey(id("watz/rotary_furnace_construction")).orElseThrow();
        h.assertTrue(construction.getRequiredTier()==AnvilTier.STEEL&&!construction.usesMachineInputs()&&construction.getInventoryInputs().size()==4
                &&ItemStack.matches(construction.getInventoryInputs().get(0),new ItemStack(Blocks.STONE_BRICKS,8))
                &&ItemStack.matches(construction.getInventoryInputs().get(1),new ItemStack(ModItems.FIREBRICK.get(),16))
                &&ItemStack.matches(construction.getInventoryInputs().get(2),new ItemStack(Items.IRON_INGOT,4))
                &&ItemStack.matches(construction.getInventoryInputs().get(3),new ItemStack(ModItems.PLATE_COPPER.get(),8)),"Rotary construction changed the real original tier2 bill");
        var player=FakePlayerFactory.get(h.getLevel(),new com.mojang.authlib.GameProfile(UUID.fromString("ba3d4708-6be0-465e-9d1c-958779c2ca31"),"[hbm-rotary-qa]"));player.getInventory().clearContent();
        try{
            for(int i=0;i<4;i++)player.getInventory().setItem(i,construction.getInventoryInputs().get(i).copy());
            h.setBlock(new BlockPos(18,1,5),ModBlocks.ANVIL_IRON.get());var iron=(AnvilBlockEntity)h.getBlockEntity(new BlockPos(18,1,5));iron.setSelectedRecipeId(construction.getId());
            h.assertTrue(!iron.craft(player,false),"Rotary furnace bypassed its source steel-anvil requirement");
            h.setBlock(new BlockPos(18,1,5),Blocks.AIR);h.setBlock(new BlockPos(18,1,5),ModBlocks.ANVIL_STEEL.get());var steel=(AnvilBlockEntity)h.getBlockEntity(new BlockPos(18,1,5));steel.setSelectedRecipeId(construction.getId());
            player.getInventory().getItem(1).shrink(1);h.assertTrue(!steel.craft(player,false),"One missingfirebrick was waived");player.getInventory().getItem(1).grow(1);
            h.assertTrue(steel.craft(player,false),"Actual steel anvil could not construct the real rotary machine");
            int furnaces=0;for(var stack:player.getInventory().items){if(stack.is(ModBlocks.ROTARY_FURNACE.get().asItem()))furnaces+=stack.getCount();else h.assertTrue(stack.isEmpty(),"Rotary construction retained a paid source material");}
            h.assertTrue(furnaces==1,"Rotary anvil construction lost or duplicated its working machine output");
        }finally{player.getInventory().clearContent();}h.succeed();
    }
    @GameTest(template="silex_beam",batch="rotary_furnace",timeoutTicks=400)
    public static void everyAvailableOriginalRowActuallyConsumesFuelSteamAndFeedsAndProducesExactMoltenMaterial(GameTestHelper h){
        h.assertTrue(RotaryFurnaceRecipes.all().size()==12,"Rotary furnace lost original source rows");int tested=0;
        for(var row:RotaryFurnaceRecipes.all()){
            if(!row.isAvailable())continue;var machine=place(h);inputs(machine,row);var fluid=machine.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);
            if(row.fluid()!=null)h.assertTrue(fluid.fill(new FluidStack(row.fluid(),row.fluidAmount()),IFluidHandler.FluidAction.EXECUTE)==row.fluidAmount(),"Rotary rejected source process fluid");
            for(int time=0;time<row.duration();time++){paidSteamTick(h,machine,row.steamPerTick());if(time+1<row.duration())h.assertTrue(machine.getOutputAmount()==0,"Rotary produced metal before its original paid work finished");}
            h.assertTrue(machine.getOutputMaterial()==row.output()&&machine.getOutputAmount()==row.amountMb()&&machine.getBurnTime()==800-row.duration()
                    &&machine.getInventory().getStackInSlot(4).isEmpty()&&machine.getAllTanks()[0].isEmpty()&&machine.getAllTanks()[1].isEmpty()&&machine.getSteamRemainder()==0,
                    "Actual rotary process changed source metal/fuel/fluid costs: "+row.id()+" output="+machine.getOutputAmount()+" burn="+machine.getBurnTime()+" steam="+machine.getAllTanks()[1].getFill());
            for(int slot=0;slot<3;slot++)h.assertTrue(machine.getInventory().getStackInSlot(slot).isEmpty(),"Rotary source solids were not actually consumed");tested++;
        }
        h.assertTrue(tested>=7,"Available-content rotary source routes unexpectedly became empty-tag recipes: "+tested);h.succeed();
    }
    @GameTest(template="silex_beam",batch="rotary_furnace",timeoutTicks=400)
    public static void actualSaturniteMoltenOutputCastsTwoIngotsThenBuildsTheRealWatzFuelColumn(GameTestHelper h){
        var machine=place(h);var row=recipe("saturnite");inputs(machine,row);var fluid=machine.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);
        // Earn the copper reagent from the original ingot->dust source route,
        // not an administrative dust stack. Require its real paid machine work.
        var shredderPos=new BlockPos(18,1,5);h.setBlock(shredderPos,Blocks.AIR);h.setBlock(shredderPos,ModBlocks.SHREDDER.get());
        var shredder=(MachineShredderBlockEntity)h.getBlockEntity(shredderPos);var inventory=shredder.getInventory();
        inventory.setStackInSlot(0,new ItemStack(Items.COPPER_INGOT));
        inventory.setStackInSlot(27,new ItemStack(ModItems.BLADE_STEEL.get()));inventory.setStackInSlot(28,new ItemStack(ModItems.BLADE_STEEL.get()));
        shredder.setEnergyStored(300);
        for(int step=0;step<MachineShredderBlockEntity.PROCESSING_SPEED;step++)MachineShredderBlockEntity.tick(h.getLevel(),shredder.getBlockPos(),shredder.getBlockState(),shredder);
        h.assertTrue(inventory.getStackInSlot(0).isEmpty()&&inventory.getStackInSlot(9).is(ModItems.COPPER_POWDER.get())&&inventory.getStackInSlot(9).getCount()==1
                &&shredder.getEnergyStored()==0&&inventory.getStackInSlot(27).getDamageValue()==1&&inventory.getStackInSlot(28).getDamageValue()==1,
                "Actual copper-ingot shredding lost its1:1 mass,300HE bill, or blade wear: output="+inventory.getStackInSlot(9)+" energy="+shredder.getEnergyStored());
        machine.getInventory().setStackInSlot(1,inventory.extractItem(9,1,false));
        h.assertTrue(fluid.fill(new FluidStack(ModFluids.REFORMGAS.getSource(),250),IFluidHandler.FluidAction.EXECUTE)==250,"Saturnite cannot receive its real reformgas");
        var basinPos=POS.east(3);h.setBlock(basinPos,ModBlocks.FOUNDRY_BASIN.get());var basin=(MachineFoundryBasinBlockEntity)h.getBlockEntity(basinPos);
        h.assertTrue(basin.insertMold(new ItemStack(ModItems.MOLD_INGOT.get())),"Real basin rejected reusable ingot mold");
        for(int time=0;time<200;time++)paidSteamTick(h,machine,400);
        h.assertTrue(machine.getOutputMaterial()==MaterialType.SATURNITE&&machine.getOutputAmount()==2000,"Actual rotary Saturnite recipe did not earn two molten ingots");
        var earned=ItemStack.EMPTY;
        for(int cycle=0;cycle<2;cycle++){
            tick(h,machine);h.assertTrue(basin.amount==1000&&basin.type==MaterialType.SATURNITE,"Actual rotary spout did not pour one real ingot into its adjacent basin");
            for(int time=0;time<200;time++)MachineFoundryBasinBlockEntity.tick(h.getLevel(),basin.getBlockPos(),basin.getBlockState(),basin);
            var ingot=basin.takeOutput();h.assertTrue(ingot.is(ModItems.getIngot(ModIngots.SATURNITE).get())&&ingot.getCount()==1,"Actual foundry cooling could not cast real Saturnite");
            if(earned.isEmpty())earned=ingot;else earned.grow(ingot.getCount());
        }
        h.assertTrue(machine.getOutputAmount()==0&&basin.amount==0&&basin.getMoldSlot().is(ModItems.MOLD_INGOT.get()),"Rotary/foundry transferred material incorrectly or consumed reusable mold");
        var element=WatzProgressionGameTests.assemble(h,"watzrod",List.of(new ItemStack(ModItems.PLATE_CAST_STEEL.get(),3),new ItemStack(ModItems.getIngot(ModIngots.ZIRCONIUM).get(),2),
                earned,new ItemStack(ModItems.getIngot(ModIngots.PVC).get(),4)));
        h.assertTrue(element.is(ModBlocks.WATZ_ELEMENT.get().asItem())&&element.getCount()==3,"Genuinely produced Saturnite cannot enter real WATZ column production");h.succeed();
    }
    @GameTest(template="silex_beam",batch="rotary_furnace",timeoutTicks=400)
    public static void paidRotaryWorkAndCompressionRemainderSurviveReloadWithoutFreeNewInputs(GameTestHelper h){
        var machine=place(h);var row=recipe("saturnite");inputs(machine,row);machine.transferFluid(ModFluids.REFORMGAS.getSource(),0,250);
        for(int tick=0;tick<79;tick++)paidSteamTick(h,machine,400);
        var snapshot=machine.saveWithoutMetadata();double paid=machine.getProgressFraction();int fuel=machine.getBurnTime();
        machine.load(snapshot);h.assertTrue(machine.getProgressFraction()==paid&&machine.getBurnTime()==fuel,"Rotary reload lost paid work/fuel");
        for(int tick=79;tick<200;tick++)paidSteamTick(h,machine,400);
        h.assertTrue(machine.getOutputAmount()==2000&&machine.getBurnTime()==600,"Reload duplicated or discounted Saturnite's real200 steam-driven fuel ticks");
        // A different real bill must never inherit the paid recipe's progress.
        var changed=place(h);inputs(changed,recipe("steel_coal"));for(int tick=0;tick<50;tick++)paidSteamTick(h,changed,100);
        changed.getInventory().setStackInSlot(0,new ItemStack(Items.COPPER_INGOT,3));changed.getInventory().setStackInSlot(1,new ItemStack(ModItems.getIngot(ModIngots.ALUMINUM).get()));
        paidSteamTick(h,changed,100);h.assertTrue(changed.getOutputAmount()==0&&changed.getProgress()<100,"A different rotary alloy reused paid steel progress");
        var corrupt=changed.saveWithoutMetadata();corrupt.putDouble("rotary_progress",Double.NaN);corrupt.putInt("rotary_work_units",-1);corrupt.putInt("rotary_steamRemainder",-1);changed.load(corrupt);
        h.assertTrue(changed.getProgress()==0&&changed.getSteamRemainder()==0,"Corrupt rotary persistence fabricated progress or99mB of recoverable steam");h.succeed();
    }
    @GameTest(template="silex_beam",batch="rotary_furnace",timeoutTicks=400)
    public static void wrongAuxiliaryFluidAndSpentBackpressurePauseWithoutVoidingAndOldCapabilitiesStayInert(GameTestHelper h){
        var machine=place(h);inputs(machine,recipe("saturnite"));var fluid=machine.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);var items=machine.getCapability(ForgeCapabilities.ITEM_HANDLER).orElseThrow(AssertionError::new);
        h.assertTrue(fluid.fill(new FluidStack(ModFluids.LIGHTOIL.getSource(),100),IFluidHandler.FluidAction.EXECUTE)==100&&!machine.setSelectedFluid(ModFluids.REFORMGAS.getSource()),"Changing rotary process fluid erased retained light oil");
        machine.transferFluid(ModFluids.STEAM.getSource(),0,400);tick(h,machine);
        h.assertTrue(machine.getBurnTime()==0&&machine.getProgress()==0&&machine.getAllTanks()[1].getFill()==400&&machine.getInventory().getStackInSlot(4).getCount()==1,"Wrong process fluid consumed fuel/steam without work");
        machine.setRecoveryPaused(true);var recovered=fluid.drain(new FluidStack(ModFluids.LIGHTOIL.getSource(),100),IFluidHandler.FluidAction.EXECUTE);h.assertTrue(recovered.getAmount()==100,"Recovery mode could not recover wrong process fluid");machine.setRecoveryPaused(false);
        h.assertTrue(fluid.fill(new FluidStack(ModFluids.REFORMGAS.getSource(),250),IFluidHandler.FluidAction.EXECUTE)==250,"Recovery left auxiliary tank permanently locked");
        for(int time=0;time<30;time++){if(time>0)machine.transferFluid(ModFluids.STEAM.getSource(),0,400);tick(h,machine);}
        h.assertTrue(machine.getAllTanks()[2].getFill()==120&&machine.getProgress()==1500,"Actual rotary steam compression did not fill its original spent tank");
        machine.transferFluid(ModFluids.STEAM.getSource(),0,400);var before=machine.saveWithoutMetadata();tick(h,machine);
        h.assertTrue(machine.getProgress()==1500&&machine.getBurnTime()==770&&machine.getAllTanks()[1].getFill()==400,"Full spent-steam tank consumed hidden work/fuel or voided steam");
        var snapshot=machine.saveWithoutMetadata();machine.load(snapshot);h.assertTrue(machine.getAllTanks()[2].getFill()==120&&machine.getAllTanks()[0].getFill()==250,"Backpressured restart relabeled/erased retained fluids");
        fluid.drain(new FluidStack(ModFluids.SPENTSTEAM.getSource(),4),IFluidHandler.FluidAction.EXECUTE);tick(h,machine);h.assertTrue(machine.getProgress()==1550&&machine.getAllTanks()[1].isEmpty(),"Unclogging rotary output failed to resume exact paid work");
        machine.invalidateCaps();h.assertTrue(fluid.fill(new FluidStack(ModFluids.STEAM.getSource(),100),IFluidHandler.FluidAction.EXECUTE)==0&&items.insertItem(4,new ItemStack(Items.COAL),false).getCount()==1,"Invalidated rotary capability mutated the machine");
        machine.reviveCaps();h.assertTrue(fluid.fill(new FluidStack(ModFluids.STEAM.getSource(),100),IFluidHandler.FluidAction.EXECUTE)==0&&items.insertItem(4,new ItemStack(Items.COAL),false).getCount()==1,"Old captured rotary handlers revived with new capabilities");
        var current=machine.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new);h.assertTrue(current.fill(new FluidStack(ModFluids.STEAM.getSource(),100),IFluidHandler.FluidAction.EXECUTE)==100,"Fresh rotary capability did not revive");
        h.assertTrue(machine.getCapability(ForgeCapabilities.ENERGY).isPresent()==false,"Rotary furnace invented an electrical substitute for its actual fuel/steam source");h.succeed();
    }
    @GameTest(template="silex_beam",batch="rotary_furnace",timeoutTicks=400)
    public static void originalSolidArcSiliconActuallyPaysPowerThenBecomesBilletsAndRealBismoidChips(GameTestHelper h){
        var row=(ArcFurnaceRecipe)h.getLevel().getRecipeManager().byKey(id("arc_furnace/silicon_flint")).orElseThrow();
        h.assertTrue(row.getInputCount()==1&&row.getInput().test(new ItemStack(Items.FLINT))&&ItemStack.matches(row.getOutput(),new ItemStack(ModItems.NUGGET_SILICON.get(),4))
                &&!row.hasFluidOutput1()&&!row.hasFluidOutput2(),"Original solid/liquid Arc modes were incorrectly combined into duplicated silicon coproducts");
        var arcPos=new BlockPos(6,1,5);h.setBlock(arcPos,ModBlocks.ARC_FURNACE.get());var arc=(MachineArcFurnaceBlockEntity)h.getBlockEntity(arcPos);
        arc.getInventory().setStackInSlot(0,new ItemStack(Items.FLINT,3));var power=arc.getCapability(ForgeCapabilities.ENERGY).orElseThrow(AssertionError::new);
        for(int time=0;time<600;time++){h.assertTrue(power.receiveEnergy(2000,false)==2000,"Actual Arc rejected paid FE");MachineArcFurnaceBlockEntity.tick(h.getLevel(),arc.getBlockPos(),arc.getBlockState(),arc);}
        var nuggets=arc.getInventory().extractItem(1,64,false);
        h.assertTrue(arc.getEnergyStored()==0&&arc.getInventory().getStackInSlot(0).isEmpty()&&nuggets.is(ModItems.NUGGET_SILICON.get())&&nuggets.getCount()==12,
                "Actual solid-mode Arc failed its3flint/1200000FE→12silicon-nugget bill");
        var billets=ItemStack.EMPTY;
        for(int cycle=0;cycle<2;cycle++){
            var nugget=nuggets.copyWithCount(1);var billet=WatzProgressionGameTests.craft(h,"crafting/billet_silicon_compress",List.of(nugget,nugget,nugget,nugget,nugget,nugget));nuggets.shrink(6);
            h.assertTrue(billet.is(ModItems.BILLET_SILICON.get())&&billet.getCount()==1,"Real source silicon nuggets cannot form their6-nugget billet");
            if(billets.isEmpty())billets=billet;else billets.grow(1);
        }
        h.assertTrue(nuggets.isEmpty(),"Silicon billet packing did not consume exact source mass");
        var anvilPos=new BlockPos(18,1,5);h.setBlock(anvilPos,ModBlocks.ANVIL_STEEL.get());var anvil=(AnvilBlockEntity)h.getBlockEntity(anvilPos);anvil.setSelectedRecipeId(id("anvil/steel/craft_5silicon"));
        var player=FakePlayerFactory.get(h.getLevel(),new com.mojang.authlib.GameProfile(UUID.fromString("219ab085-8d08-4780-8dbe-de079f817e38"),"[hbm-silicon-qa]"));player.getInventory().clearContent();
        ItemStack chips=ItemStack.EMPTY;
        try{player.getInventory().setItem(0,billets);h.assertTrue(anvil.craft(player,true),"Actual steel-anvil source wafer recipe cannot use real silicon billets");
            for(int slot=0;slot<36;slot++){var stack=player.getInventory().getItem(slot);if(stack.is(ModItems.SILICON_CIRCUIT.get()))chips=player.getInventory().removeItemNoUpdate(slot);else h.assertTrue(stack.isEmpty(),"Silicon wafer fabrication retained unpaid billet mass");}
        }finally{player.getInventory().clearContent();}
        h.assertTrue(chips.is(ModItems.SILICON_CIRCUIT.get())&&chips.getCount()==2,"Silicon billets did not produce exactly two source wafers");
        var bismoid=WatzProgressionGameTests.assemble(h,"watz/source_bismoid_chip",List.of(new ItemStack(ModItems.PLATE_POLYMER.get(),2),chips,new ItemStack(ModItems.NUGGET_BISMUTH.get()),new ItemStack(ModItems.WIRE_GOLD.get(),2)));
        h.assertTrue(bismoid.is(ModItems.BISMOID_CHIP.get())&&bismoid.getCount()==1,"Real source silicon cannot enter original paid Bismoid chip construction");h.succeed();
    }
}
