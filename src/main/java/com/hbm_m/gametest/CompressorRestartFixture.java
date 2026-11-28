package com.hbm_m.gametest;

import com.hbm_m.api.fluids.FluidNet;
import com.hbm_m.block.ModBlocks;
import com.hbm_m.blockentity.machines.MachineCompressorBlockEntity;
import com.hbm_m.inventory.fluid.ModFluids;
import com.hbm_m.item.ModItems;
import com.hbm_m.item.liquids.FluidIdentifierItem;
import com.hbm_m.main.MainRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;

/** Two JVMs retain earned pressure-one output plus paid49/50 second-batch work. */
final class CompressorRestartFixture {
    private static final BlockPos FIRST=new BlockPos(-1984,200,8),SECOND=new BlockPos(-2016,200,8),MARKER=FIRST.north(6);
    private static final IFluidHandler.FluidAction EXECUTE=IFluidHandler.FluidAction.EXECUTE;
    private static void load(ServerLevel level,BlockPos at){for(int x:new int[]{-3,0,3})for(int z:new int[]{-3,0,3})level.getChunkAt(at.offset(x,0,z));}
    private static void clear(ServerLevel level,BlockPos at){load(level,at);level.removeBlock(at,false);for(int x=-3;x<=3;x++)for(int z=-3;z<=3;z++)for(int y=0;y<=9;y++)level.setBlock(at.offset(x,y,z),Blocks.AIR.defaultBlockState(),3);}
    private static MachineCompressorBlockEntity machine(ServerLevel level,BlockPos at){if(!(level.getBlockEntity(at) instanceof MachineCompressorBlockEntity be)||!be.isFacilityReady())throw new AssertionError("Restart compressor source60-cell body is absent at"+at);return be;}
    private static IEnergyStorage power(ServerLevel level,BlockPos core){return level.getBlockEntity(core.west()).getCapability(ForgeCapabilities.ENERGY,Direction.WEST).orElseThrow(()->new AssertionError("Physical source compressor FE port missing"));}
    private static IFluidHandler fluids(ServerLevel level,BlockPos core){return level.getBlockEntity(core.east()).getCapability(ForgeCapabilities.FLUID_HANDLER,Direction.EAST).orElseThrow(()->new AssertionError("Physical source compressor fluid port missing"));}
    private static void pay(ServerLevel level,BlockPos core,int amount){if(power(level,core).receiveEnergy(amount,false)!=amount)throw new AssertionError("Actual compressor port rejected finite paidFE"+amount);}
    static void prepare(ServerLevel level){
        clear(level,FIRST);clear(level,SECOND);load(level,MARKER);level.setBlock(MARKER,Blocks.BARREL.defaultBlockState(),3);
        level.setBlock(FIRST,ModBlocks.COMPRESSOR.get().defaultBlockState(),3);level.setBlock(SECOND,ModBlocks.COMPRESSOR.get().defaultBlockState(),3);var first=machine(level,FIRST);var second=machine(level,SECOND);var fluid=ModFluids.PERFLUOROMETHYL.getSource();
        var id=new ItemStack(ModItems.FLUID_IDENTIFIER.get());FluidIdentifierItem.setType(id,fluid,true);first.getInventory().setStackInSlot(0,id);second.getInventory().setStackInSlot(0,id.copy());
        if(!second.setInputPressure(1)||!second.setSelectedFluid(fluid)||fluids(level,FIRST).fill(new FluidStack(fluid,2000),EXECUTE)!=2000)throw new AssertionError("Actual source compressor stage selection/input failed");
        // 99 source ticks: completed50 + paid49. Exact247500HE leaves no
        // power to mutate the pending paid cycle before the first JVM stops.
        pay(level,FIRST,100000);CompressorGameTests.tick(first,40);pay(level,FIRST,100000);CompressorGameTests.tick(first,40);pay(level,FIRST,47500);CompressorGameTests.tick(first,19);
        assertPending(first,second);if(!(level.getBlockEntity(MARKER) instanceof BarrelBlockEntity barrel))throw new AssertionError("Compressor recovery barrel missing");barrel.setItem(0,new ItemStack(ModItems.FLUID_BARREL.get()));barrel.setChanged();first.setChanged();second.setChanged();
    }
    private static void assertPending(MachineCompressorBlockEntity first,MachineCompressorBlockEntity second){
        var fluid=ModFluids.PERFLUOROMETHYL.getSource();if(first.getProgress()!=49||first.getMaxProgress()!=50||first.getConsumption()!=2500||first.getEnergyStored()!=0||first.getTanks()[0].getFill()!=1000||first.getTanks()[0].getStoredFluid()!=fluid||first.getInputPressure()!=0||first.getTanks()[1].getFill()!=1000||first.getTanks()[1].getStoredFluid()!=fluid||first.getOutputPressure()!=1||!first.getInventory().getStackInSlot(0).is(ModItems.FLUID_IDENTIFIER.get()))throw new AssertionError("Earned pressure-one and paid49/50 compressor work failed disk conservation: progress="+first.getProgress()+", energy="+first.getEnergyStored());
        if(second.getInputPressure()!=1||second.getSelectedFluid()!=fluid||!second.getTanks()[0].isEmpty()||!second.getTanks()[1].isEmpty()||second.getEnergyStored()!=0||!second.getInventory().getStackInSlot(0).is(ModItems.FLUID_IDENTIFIER.get()))throw new AssertionError("Second configured source stage/identifier failed persistence");
    }
    static void recover(ServerLevel level){
        load(level,FIRST);load(level,SECOND);load(level,MARKER);var first=machine(level,FIRST);var second=machine(level,SECOND);assertPending(first,second);
        if(!fluids(level,FIRST).drain(2000,EXECUTE).isEmpty())throw new AssertionError("Disk pressure-one output was Forge-laundered");pay(level,FIRST,2500);CompressorGameTests.tick(first,1);
        if(first.getProgress()!=0||!first.getTanks()[0].isEmpty()||first.getTanks()[1].getFill()!=2000||first.getOutputPressure()!=1||first.getEnergyStored()!=0)throw new AssertionError("Paid final restart tick did not commit exact second pressure batch");
        var net=new FluidNet(ModFluids.PERFLUOROMETHYL.getSource());net.addProvider(first);net.addReceiver(second);net.update();
        if(!first.getTanks()[1].isEmpty()||second.getTanks()[0].getFill()!=2000||second.getInputPressure()!=1||!fluids(level,SECOND).drain(2000,EXECUTE).isEmpty())throw new AssertionError("Native second-stage handoff changed volume/pressure or exposed Forge drain");
        pay(level,SECOND,100000);CompressorGameTests.tick(second,40);pay(level,SECOND,100000);CompressorGameTests.tick(second,40);pay(level,SECOND,50000);CompressorGameTests.tick(second,20);
        var output=fluids(level,SECOND).drain(new FluidStack(ModFluids.PERFLUOROMETHYL_COLD.getSource(),2000),EXECUTE);
        if(output.getAmount()!=2000||second.getOutputPressure()!=0||second.getEnergyStored()!=0||second.getProgress()!=0||!second.getTanks()[0].isEmpty()||!second.getTanks()[1].isEmpty())throw new AssertionError("Recovered finite500kHE two-pass cryogen bill failed");
        if(!(level.getBlockEntity(MARKER) instanceof BarrelBlockEntity barrel)||!barrel.getItem(0).is(ModItems.FLUID_BARREL.get()))throw new AssertionError("Actual compressor output recovery item is absent");var container=barrel.getItem(0).getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).orElseThrow(AssertionError::new);if(container.fill(output,EXECUTE)!=2000)throw new AssertionError("ColdPFC pressure-zero output cannot fill actual barrel");barrel.setItem(0,container.getContainer().copy());barrel.setChanged();
        CompressorGameTests.tick(first,3);CompressorGameTests.tick(second,3);if(first.getEnergyStored()!=0||second.getEnergyStored()!=0||first.getProgress()!=0||second.getProgress()!=0||!first.getTanks()[0].isEmpty()||!first.getTanks()[1].isEmpty()||!second.getTanks()[0].isEmpty()||!second.getTanks()[1].isEmpty())throw new AssertionError("Completed restart compressor batch replayed without source/power");
        MainRegistry.LOGGER.info("HBM_COMPRESSOR_RESTART_PASS actual60CellBodies=true actualPhysicalPorts=true paid49Of50=true finite247500Plus2500Plus250000HE=true pressureOnePersisted=true nativeSecondStage=true ForgeCannotLaunder=true exact2000ColdPfc=true realBarrelRecovery=true noReplay=true");
    }
}
