package com.hbm_m.gametest;

import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.MachineFoundryBasinBlockEntity;
import com.hbm_m.blockentity.machines.MachineRotaryFurnaceBlockEntity;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.inventory.material.MaterialType;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.liquids.FluidBarrelItem;
import com.hbm_m.item.tags_and_tiers.ModIngots;
import com.hbm_m.main.MainRegistry;
import com.hbm_m.recipe.RotaryFurnaceRecipes;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandlerItem;

/** Real paid199/200 work plus a genuine75mB compression carry survive two different server JVMs. */
final class RotaryRestartFixture {
    private static final BlockPos SATURNITE=new BlockPos(-1640,200,8),CARRY=SATURNITE.east(32),BASIN=SATURNITE.east(3),STORAGE=SATURNITE.north(6);
    private static final IFluidHandler.FluidAction EXECUTE=IFluidHandler.FluidAction.EXECUTE;
    private static RotaryFurnaceRecipes.Entry row(String path){return RotaryFurnaceRecipes.all().stream().filter(recipe->recipe.id().equals(ResourceLocation.fromNamespaceAndPath("hbm_m","rotary/"+path))).findFirst().orElseThrow();}
    private static void load(ServerLevel level,BlockPos core){for(int x:new int[]{-4,0,4})for(int z:new int[]{-4,0,4})level.getChunkAt(core.offset(x,0,z));}
    private static void clear(ServerLevel level,BlockPos core){
        load(level,core);level.setBlockAndUpdate(core,Blocks.AIR.defaultBlockState());
        for(int x=-4;x<=4;x++)for(int z=-4;z<=4;z++)for(int y=0;y<=5;y++)level.setBlock(core.offset(x,y,z),Blocks.AIR.defaultBlockState(),3);
    }
    private static MachineRotaryFurnaceBlockEntity machine(ServerLevel level,BlockPos pos){
        if(!(level.getBlockEntity(pos) instanceof MachineRotaryFurnaceBlockEntity machine)||!machine.isFacilityReady())throw new AssertionError("Actual original rotary facility is missing at "+pos);return machine;
    }
    private static IFluidHandlerItem itemFluid(ItemStack item){return item.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).orElseThrow(()->new AssertionError("Actual exhaust barrel has no fluid storage capability"));}
    private static void inputs(MachineRotaryFurnaceBlockEntity machine,RotaryFurnaceRecipes.Entry recipe){
        if(!recipe.isAvailable()||recipe.duration()!=200)throw new AssertionError("Original required rotary restart source bill unavailable");
        for(int slot=0;slot<recipe.ingredients().size();slot++){var ingredient=recipe.ingredients().get(slot);machine.getInventory().setStackInSlot(slot,ingredient.ingredient().getItems()[0].copyWithCount(ingredient.count()));}
        machine.getInventory().setStackInSlot(MachineRotaryFurnaceBlockEntity.SLOT_FUEL,new ItemStack(Items.COAL));
    }
    private static void paidTick(ServerLevel level,MachineRotaryFurnaceBlockEntity machine,RotaryFurnaceRecipes.Entry recipe,IFluidHandlerItem exhaust){
        int previous=machine.getSteamRemainder();
        if(machine.transferFluid(ModFluids.STEAM.getSource(),0,recipe.steamPerTick())!=0)throw new AssertionError("Rotary rejected actual low-pressure processing steam");
        tick(level,machine);collectExhaust(machine,exhaust,(previous+recipe.steamPerTick())/100);
    }
    private static void collectExhaust(MachineRotaryFurnaceBlockEntity machine,IFluidHandlerItem exhaust,int expected){
        var actual=machine.getCapability(ForgeCapabilities.FLUID_HANDLER).orElseThrow(AssertionError::new).drain(new FluidStack(ModFluids.SPENTSTEAM.getSource(),120),EXECUTE);
        if(actual.getAmount()!=expected||!actual.isEmpty()&&(actual.getFluid()!=ModFluids.SPENTSTEAM.getSource()||exhaust.fill(actual,EXECUTE)!=expected))
            throw new AssertionError("Actual rotary100:1exhaust was lost instead of stored in the real item barrel");
    }
    private static void tick(ServerLevel level,MachineRotaryFurnaceBlockEntity machine){MachineRotaryFurnaceBlockEntity.tick(level,machine.getBlockPos(),machine.getBlockState(),machine);}
    static void prepare(ServerLevel level){
        clear(level,SATURNITE);clear(level,CARRY);load(level,STORAGE);level.setBlock(STORAGE,Blocks.BARREL.defaultBlockState(),3);
        if(!(level.getBlockEntity(STORAGE) instanceof BarrelBlockEntity storage))throw new AssertionError("Rotary exhaust persistence container did not form");
        var saturnite=row("saturnite");var carry=row("steel_fragment_coal");
        if(saturnite.steamPerTick()!=400||carry.steamPerTick()!=25)throw new AssertionError("Original rotary steam bills changed");
        for(var position:new BlockPos[]{SATURNITE,CARRY})level.setBlock(position,ModBlocks.ROTARY_FURNACE.get().defaultBlockState(),3);
        var furnace=machine(level,SATURNITE);var fractional=machine(level,CARRY);inputs(furnace,saturnite);inputs(fractional,carry);
        if(furnace.transferFluid(ModFluids.REFORMGAS.getSource(),0,250)!=0)throw new AssertionError("Actual Saturnite reformgas bill was rejected");
        var satBarrel=new ItemStack(ModItems.FLUID_BARREL.get());var carryBarrel=new ItemStack(ModItems.FLUID_BARREL.get());
        var satExhaust=itemFluid(satBarrel);var carryExhaust=itemFluid(carryBarrel);
        for(int tick=0;tick<199;tick++){paidTick(level,furnace,saturnite,satExhaust);paidTick(level,fractional,carry,carryExhaust);}
        // Finite unused steam remains below one work quantum: natural shutdown
        // timing cannot accidentally advance the unfinished final operation.
        if(furnace.transferFluid(ModFluids.STEAM.getSource(),0,37)!=0||fractional.transferFluid(ModFluids.STEAM.getSource(),0,17)!=0)
            throw new AssertionError("Rotary saved sub-operation steam was not retained");
        storage.setItem(0,satExhaust.getContainer().copy());storage.setItem(1,carryExhaust.getContainer().copy());storage.setChanged();
        level.setBlock(BASIN,ModBlocks.FOUNDRY_BASIN.get().defaultBlockState(),3);
        if(!(level.getBlockEntity(BASIN) instanceof MachineFoundryBasinBlockEntity basin)||!basin.insertMold(new ItemStack(ModItems.MOLD_INGOT.get())))
            throw new AssertionError("Actual reusable ingot mold did not enter the real foundry basin");
        assertUnfinished(furnace,saturnite,37,0);assertUnfinished(fractional,carry,17,75);assertStoredExhaust(storage,796,49);
        if(basin.amount!=0||!basin.getOutputSlot().isEmpty())throw new AssertionError("Restart fixture injected finished molten metal or ingots");
        furnace.setChanged();fractional.setChanged();basin.setChanged();
    }
    private static void assertUnfinished(MachineRotaryFurnaceBlockEntity machine,RotaryFurnaceRecipes.Entry recipe,int steam,int remainder){
        if(!machine.isFacilityReady()||machine.getProgress()!=9950||machine.getProgressFraction()!=.995D||machine.getBurnTime()!=601
                ||machine.getMaxBurnTime()!=800||machine.getBurnHeat()!=1D||machine.getSteamRemainder()!=remainder||machine.getOutputAmount()!=0
                ||machine.getAllTanks()[1].getFill()!=steam||!machine.getAllTanks()[2].isEmpty()||!machine.getInventory().getStackInSlot(4).isEmpty())
            throw new AssertionError("Rotary paid199/200 snapshot changed: recipe="+recipe.id()+", progress="+machine.getProgress()+", burn="+machine.getBurnTime()+", carry="+machine.getSteamRemainder()+", steam="+machine.getAllTanks()[1].getFill());
        for(int slot=0;slot<3;slot++){
            var input=machine.getInventory().getStackInSlot(slot);
            if(slot>=recipe.ingredients().size()){if(!input.isEmpty())throw new AssertionError("Rotary retained an unpaid extra source ingredient");}
            else{var required=recipe.ingredients().get(slot);if(input.getCount()!=required.count()||!required.ingredient().test(input))throw new AssertionError("Rotary partially consumed or changed an unfinished source ingredient");}
        }
        if(recipe.fluid()!=null&&(machine.getAllTanks()[0].getStoredFluid()!=recipe.fluid()||machine.getAllTanks()[0].getFill()!=recipe.fluidAmount()))
            throw new AssertionError("Unfinished Saturnite work lost its unchanged250mB reformgas solvent");
    }
    private static void assertStoredExhaust(BarrelBlockEntity storage,int saturnite,int carry){
        for(int slot=0;slot<2;slot++){var item=storage.getItem(slot);var fluid=FluidBarrelItem.getFluid(item);int expected=slot==0?saturnite:carry;
            if(!item.is(ModItems.FLUID_BARREL.get())||item.getCount()!=1||fluid.getFluid()!=ModFluids.SPENTSTEAM.getSource()||fluid.getAmount()!=expected)
                throw new AssertionError("Real rotary exhaust item changed across disk storage: slot="+slot+", expected="+expected);}
    }
    static void recover(ServerLevel level){
        load(level,SATURNITE);load(level,CARRY);load(level,STORAGE);
        var furnace=machine(level,SATURNITE);var fractional=machine(level,CARRY);var saturnite=row("saturnite");var carry=row("steel_fragment_coal");
        if(!(level.getBlockEntity(STORAGE) instanceof BarrelBlockEntity storage)||!(level.getBlockEntity(BASIN) instanceof MachineFoundryBasinBlockEntity basin))
            throw new AssertionError("Rotary exhaust container or actual foundry basin did not deserialize");
        assertUnfinished(furnace,saturnite,37,0);assertUnfinished(fractional,carry,17,75);assertStoredExhaust(storage,796,49);
        if(!basin.getMoldSlot().is(ModItems.MOLD_INGOT.get())||basin.amount!=0||!basin.getOutputSlot().isEmpty())throw new AssertionError("Real foundry mold was replaced/consumed or fabricated a finished ingot across restart");
        // Supply only the missing parts of the two final paid steam quanta.
        if(furnace.transferFluid(ModFluids.STEAM.getSource(),0,363)!=0||fractional.transferFluid(ModFluids.STEAM.getSource(),0,8)!=0)
            throw new AssertionError("Restarted rotary rejected the exact remaining final steam bill");
        tick(level,furnace);tick(level,fractional);
        collectExhaust(furnace,itemFluid(storage.getItem(0)),4);collectExhaust(fractional,itemFluid(storage.getItem(1)),1);storage.setChanged();assertStoredExhaust(storage,800,50);
        assertFinished(furnace,MaterialType.SATURNITE);assertFinished(fractional,MaterialType.STEEL);
        ItemStack earned=ItemStack.EMPTY;
        for(int cycle=0;cycle<2;cycle++){
            tick(level,furnace);
            if(basin.type!=MaterialType.SATURNITE||basin.amount!=1000)throw new AssertionError("Actual rotary spout failed to pour one earned1000mB ingot into its adjacent real basin");
            for(int cool=0;cool<200;cool++)MachineFoundryBasinBlockEntity.tick(level,BASIN,basin.getBlockState(),basin);
            var ingot=basin.takeOutput();if(!ingot.is(ModItems.getIngot(ModIngots.SATURNITE).get())||ingot.getCount()!=1)throw new AssertionError("Actual basin cooling did not cast exactly one earned Saturnite ingot");
            if(earned.isEmpty())earned=ingot.copy();else earned.grow(1);
        }
        storage.setItem(2,earned.copy());storage.setChanged();
        for(int tick=0;tick<5;tick++){tick(level,furnace);tick(level,fractional);MachineFoundryBasinBlockEntity.tick(level,BASIN,basin.getBlockState(),basin);}
        if(earned.getCount()!=2||furnace.getOutputAmount()!=0||fractional.getOutputMaterial()!=MaterialType.STEEL||fractional.getOutputAmount()!=2000
                ||basin.amount!=0||!basin.getOutputSlot().isEmpty()||!basin.getMoldSlot().is(ModItems.MOLD_INGOT.get())||basin.getMoldSlot().getCount()!=1
                ||furnace.getBurnTime()!=600||fractional.getBurnTime()!=600||!furnace.getInventory().getStackInSlot(4).isEmpty()||!fractional.getInventory().getStackInSlot(4).isEmpty())
            throw new AssertionError("Completed rotary/foundry recovery replayed paid work, lost molten metal or duplicated reusable fuel/mold");
        assertStoredExhaust(storage,800,50);
        MainRegistry.LOGGER.info("HBM_ROTARY_RESTART_PASS paid199of200=true coalBurn601to600=true unchangedSolvent=true nativeLowPressureSteam=true carry75to0=true exactSpent800and50=true realSaturniteMolten2000=true realBasinTwoIngots=true reusableMold=true noFuelDuplication=true noReplay=true");
    }
    private static void assertFinished(MachineRotaryFurnaceBlockEntity machine,MaterialType output){
        if(machine.getOutputMaterial()!=output||machine.getOutputAmount()!=2000||machine.getBurnTime()!=600||machine.getProgress()!=0||machine.getSteamRemainder()!=0
                ||!machine.getAllTanks()[0].isEmpty()||!machine.getAllTanks()[1].isEmpty()||!machine.getAllTanks()[2].isEmpty())
            throw new AssertionError("Actual final rotary processing bill did not complete exactly once: "+output);
        for(int slot=0;slot<5;slot++)if(!machine.getInventory().getStackInSlot(slot).isEmpty())throw new AssertionError("Finished rotary batch retained unpaid solid inputs/fuel");
    }
}
